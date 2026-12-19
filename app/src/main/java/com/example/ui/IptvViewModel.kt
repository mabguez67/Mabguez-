package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.local.IptvDatabase
import com.example.data.local.PlaylistEntity
import com.example.data.m3u.M3uParser
import com.example.data.m3u.PasteInspection
import com.example.data.repository.ImportErrorKind
import com.example.data.repository.ImportResult
import com.example.data.repository.IptvRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ImportMethod { PASTE, URL, FILE }
enum class ViewMode { GRID, LIST }

data class GroupChipItem(
    val name: String,
    val count: Int
)

data class IptvFilterState(
    val selectedPlaylistId: Long? = null,
    val selectedGroup: String? = null,
    val searchQuery: String = "",
    val viewMode: ViewMode = ViewMode.GRID,
    val isSearchExpanded: Boolean = false
)

data class ImportUiState(
    val method: ImportMethod = ImportMethod.PASTE,
    val playlistName: String = "",
    val pasteText: String = "",
    val urlText: String = "",
    val customUserAgent: String = "",
    val selectedFileUri: Uri? = null,
    val selectedFileName: String? = null,
    val replaceExisting: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val pasteInspection: PasteInspection = PasteInspection(com.example.data.m3u.PasteKind.EMPTY)
)

data class ChannelsUiState(
    val playlists: List<PlaylistEntity> = emptyList(),
    val allChannelsCount: Int = 0,
    val favoritesCount: Int = 0,
    val groupsCount: Int = 0,
    val groups: List<GroupChipItem> = emptyList(),
    val filteredChannels: List<ChannelEntity> = emptyList(),
    val lastPlayedChannel: ChannelEntity? = null,
    val filter: IptvFilterState = IptvFilterState()
)

sealed class UiEvent {
    data class ShowMessage(val message: String) : UiEvent()
    data class CopyToClipboard(val label: String, val text: String, val toastMessage: String) : UiEvent()
    data object NavigateToChannels : UiEvent()
}

class IptvViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = IptvRepository(
        context = application,
        dao = IptvDatabase.getInstance(application).iptvDao()
    )

    private val _filter = MutableStateFlow(IptvFilterState())
    private val _importState = MutableStateFlow(ImportUiState())
    val importState: StateFlow<ImportUiState> = _importState.asStateFlow()

    private val _refreshingPlaylistId = MutableStateFlow<Long?>(null)
    val refreshingPlaylistId: StateFlow<Long?> = _refreshingPlaylistId.asStateFlow()

    private val _currentPlayerChannelId = MutableStateFlow<Long?>(null)
    val currentPlayerChannelId: StateFlow<Long?> = _currentPlayerChannelId.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    val playlists: StateFlow<List<PlaylistEntity>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allChannels: StateFlow<List<ChannelEntity>> = repository.allChannels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteChannels: StateFlow<List<ChannelEntity>> = repository.favoriteChannels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _favSearchQuery = MutableStateFlow("")
    val favSearchQuery: StateFlow<String> = _favSearchQuery.asStateFlow()

    val filteredFavorites: StateFlow<List<ChannelEntity>> = combine(
        repository.favoriteChannels,
        _favSearchQuery
    ) { favs, query ->
        val q = query.trim().lowercase()
        if (q.isEmpty()) favs
        else favs.filter { it.name.lowercase().contains(q) || it.groupTitle.lowercase().contains(q) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val channelsUiState: StateFlow<ChannelsUiState> = combine(
        repository.playlists,
        repository.allChannels,
        repository.lastPlayedChannel,
        _filter
    ) { playlists, allChannels, lastPlayed, filter ->
        val activePlaylistId = filter.selectedPlaylistId?.takeIf { id ->
            playlists.any { it.id == id }
        }
        val scopedChannels = if (activePlaylistId == null) {
            allChannels
        } else {
            allChannels.filter { it.playlistId == activePlaylistId }
        }

        val groupCounts = linkedMapOf<String, Int>()
        scopedChannels.forEach { ch ->
            val g = ch.groupTitle.ifBlank { "Général" }
            groupCounts[g] = (groupCounts[g] ?: 0) + 1
        }
        val groups = groupCounts.entries
            .sortedByDescending { it.value }
            .map { GroupChipItem(it.key, it.value) }

        val activeGroup = filter.selectedGroup?.takeIf { selected ->
            groups.any { it.name == selected }
        }

        val query = filter.searchQuery.trim().lowercase()
        val filtered = scopedChannels.filter { ch ->
            val matchesGroup = activeGroup == null || ch.groupTitle.ifBlank { "Général" } == activeGroup
            val matchesQuery = query.isEmpty() ||
                ch.name.lowercase().contains(query) ||
                ch.groupTitle.lowercase().contains(query)
            matchesGroup && matchesQuery
        }

        ChannelsUiState(
            playlists = playlists,
            allChannelsCount = scopedChannels.size,
            favoritesCount = allChannels.count { it.isFavorite },
            groupsCount = groups.size,
            groups = groups,
            filteredChannels = filtered,
            lastPlayedChannel = lastPlayed,
            filter = filter.copy(
                selectedPlaylistId = activePlaylistId,
                selectedGroup = activeGroup
            )
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ChannelsUiState())

    // --- Filters & Navigation ---

    fun selectPlaylistFilter(playlistId: Long?) {
        _filter.update { it.copy(selectedPlaylistId = playlistId, selectedGroup = null) }
    }

    fun selectGroupFilter(groupName: String?) {
        _filter.update { it.copy(selectedGroup = groupName) }
    }

    fun updateSearchQuery(query: String) {
        _filter.update { it.copy(searchQuery = query) }
    }

    fun toggleSearchExpanded() {
        _filter.update {
            if (it.isSearchExpanded) it.copy(isSearchExpanded = false, searchQuery = "")
            else it.copy(isSearchExpanded = true)
        }
    }

    fun toggleViewMode() {
        _filter.update {
            it.copy(viewMode = if (it.viewMode == ViewMode.GRID) ViewMode.LIST else ViewMode.GRID)
        }
    }

    fun updateFavoritesSearch(query: String) {
        _favSearchQuery.value = query
    }

    // --- Playback ---

    fun openChannel(channel: ChannelEntity) {
        _currentPlayerChannelId.value = channel.id
        viewModelScope.launch {
            repository.markChannelPlayed(channel.id)
        }
    }

    fun closePlayer() {
        _currentPlayerChannelId.value = null
    }

    fun toggleFavorite(channel: ChannelEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(channel)
        }
    }

    fun copyChannelUrl(channel: ChannelEntity) {
        val app = getApplication<Application>()
        _events.tryEmit(
            UiEvent.CopyToClipboard(
                label = channel.name,
                text = channel.streamUrl,
                toastMessage = app.getString(R.string.copied_url_toast)
            )
        )
    }

    // --- Import State & Actions ---

    fun setImportMethod(method: ImportMethod) {
        _importState.update { it.copy(method = method, errorMessage = null) }
    }

    fun updateImportPlaylistName(name: String) {
        _importState.update { it.copy(playlistName = name, errorMessage = null) }
    }

    fun updateImportPasteText(text: String) {
        _importState.update {
            it.copy(
                pasteText = text,
                errorMessage = null,
                pasteInspection = M3uParser.inspectPastedInput(text)
            )
        }
    }

    fun updateImportUrlText(url: String) {
        _importState.update { it.copy(urlText = url, errorMessage = null) }
    }

    fun updateImportUserAgent(ua: String) {
        _importState.update { it.copy(customUserAgent = ua) }
    }

    fun setImportReplaceExisting(replace: Boolean) {
        _importState.update { it.copy(replaceExisting = replace) }
    }

    fun onFileSelected(uri: Uri?) {
        if (uri == null) return
        val name = repository.getDisplayName(uri) ?: "playlist.m3u"
        _importState.update {
            it.copy(
                method = ImportMethod.FILE,
                selectedFileUri = uri,
                selectedFileName = name,
                errorMessage = null
            )
        }
    }

    fun clearImportFields() {
        _importState.update {
            ImportUiState(method = it.method, replaceExisting = it.replaceExisting)
        }
    }

    fun performImport() {
        val snapshot = _importState.value
        if (snapshot.isLoading) return
        val app = getApplication<Application>()

        viewModelScope.launch {
            _importState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = when (snapshot.method) {
                ImportMethod.PASTE -> repository.importFromPaste(
                    rawText = snapshot.pasteText,
                    playlistName = snapshot.playlistName,
                    replaceExisting = snapshot.replaceExisting
                )
                ImportMethod.URL -> repository.importFromUrl(
                    url = snapshot.urlText,
                    playlistName = snapshot.playlistName,
                    userAgent = snapshot.customUserAgent,
                    replaceExisting = snapshot.replaceExisting
                )
                ImportMethod.FILE -> {
                    val uri = snapshot.selectedFileUri
                    if (uri == null) {
                        ImportResult.Error(ImportErrorKind.FILE_ERROR)
                    } else {
                        repository.importFromUri(
                            uri = uri,
                            playlistName = snapshot.playlistName,
                            replaceExisting = snapshot.replaceExisting
                        )
                    }
                }
            }

            when (result) {
                is ImportResult.Success -> {
                    _importState.update {
                        ImportUiState(method = it.method)
                    }
                    _filter.update {
                        it.copy(selectedPlaylistId = result.playlistId, selectedGroup = null, searchQuery = "")
                    }
                    _events.emit(
                        UiEvent.ShowMessage(
                            app.getString(R.string.import_success_format, result.playlistName, result.channelCount)
                        )
                    )
                    _events.emit(UiEvent.NavigateToChannels)
                }
                is ImportResult.Error -> {
                    val msg = when (result.reason) {
                        ImportErrorKind.EMPTY_INPUT -> app.getString(R.string.import_error_empty)
                        ImportErrorKind.NO_CHANNELS -> app.getString(R.string.import_error_no_channels)
                        ImportErrorKind.NETWORK_ERROR -> {
                            val base = app.getString(R.string.import_error_network)
                            if (result.detail.isNullOrBlank()) base else "$base (${result.detail})"
                        }
                        ImportErrorKind.FILE_ERROR -> app.getString(R.string.import_error_file)
                    }
                    _importState.update { it.copy(isLoading = false, errorMessage = msg) }
                }
            }
        }
    }

    // --- Playlists CRUD & Export ---

    fun refreshPlaylist(playlist: PlaylistEntity) {
        if (_refreshingPlaylistId.value != null) return
        val app = getApplication<Application>()
        viewModelScope.launch {
            _refreshingPlaylistId.value = playlist.id
            when (val result = repository.refreshUrlPlaylist(playlist)) {
                is ImportResult.Success -> {
                    _events.emit(
                        UiEvent.ShowMessage(app.getString(R.string.playlist_refreshed_toast, result.channelCount))
                    )
                }
                is ImportResult.Error -> {
                    _events.emit(UiEvent.ShowMessage(app.getString(R.string.import_error_network)))
                }
            }
            _refreshingPlaylistId.value = null
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            if (_filter.value.selectedPlaylistId == playlistId) {
                _filter.update { it.copy(selectedPlaylistId = null, selectedGroup = null) }
            }
        }
    }

    fun copyPlaylistAsM3u(playlist: PlaylistEntity) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val m3u = repository.exportPlaylistM3u(playlist.id)
            if (m3u.lines().size <= 1) {
                _events.emit(UiEvent.ShowMessage(app.getString(R.string.playlist_export_empty)))
            } else {
                _events.emit(
                    UiEvent.CopyToClipboard(
                        label = playlist.name,
                        text = m3u,
                        toastMessage = app.getString(R.string.copied_m3u_toast)
                    )
                )
            }
        }
    }

    fun copyFavoritesAsM3u() {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val m3u = repository.exportFavoritesM3u()
            if (m3u.lines().size <= 1) {
                _events.emit(UiEvent.ShowMessage(app.getString(R.string.playlist_export_empty)))
            } else {
                _events.emit(
                    UiEvent.CopyToClipboard(
                        label = "Favoris Le Roi de l'IPTV",
                        text = m3u,
                        toastMessage = app.getString(R.string.copied_m3u_toast)
                    )
                )
            }
        }
    }

    fun notifyMessage(message: String) {
        _events.tryEmit(UiEvent.ShowMessage(message))
    }
}
