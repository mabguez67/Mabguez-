package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.ChannelEntity
import com.example.data.local.IptvDao
import com.example.data.local.PlaylistEntity
import com.example.data.m3u.M3uParser
import com.example.data.m3u.PasteKind
import com.example.data.network.M3uDownloader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class ImportResult {
    data class Success(val playlistId: Long, val playlistName: String, val channelCount: Int) : ImportResult()
    data class Error(val reason: ImportErrorKind, val detail: String? = null) : ImportResult()
}

enum class ImportErrorKind {
    EMPTY_INPUT,
    NO_CHANNELS,
    NETWORK_ERROR,
    FILE_ERROR
}

class IptvRepository(
    private val context: Context,
    private val dao: IptvDao
) {
    val playlists: Flow<List<PlaylistEntity>> = dao.observePlaylists()
    val allChannels: Flow<List<ChannelEntity>> = dao.observeAllChannels()
    val favoriteChannels: Flow<List<ChannelEntity>> = dao.observeFavoriteChannels()
    val lastPlayedChannel: Flow<ChannelEntity?> = dao.observeLastPlayedChannel()

    suspend fun importFromPaste(
        rawText: String,
        playlistName: String,
        replaceExisting: Boolean
    ): ImportResult = withContext(Dispatchers.IO) {
        val inspection = M3uParser.inspectPastedInput(rawText)
        when (inspection.kind) {
            PasteKind.EMPTY -> ImportResult.Error(ImportErrorKind.EMPTY_INPUT)
            PasteKind.PLAYLIST_URL -> {
                importFromUrl(
                    url = rawText.trim(),
                    playlistName = playlistName,
                    userAgent = null,
                    replaceExisting = replaceExisting
                )
            }
            PasteKind.DIRECT_STREAM_URL -> {
                val url = rawText.trim()
                val channelName = playlistName.trim().ifBlank { M3uParser.deriveNameFromUrl(url, 1) }
                val finalPlaylistName = playlistName.trim().ifBlank { "Flux collé" }
                val channels = listOf(
                    ChannelEntity(
                        playlistId = 0L,
                        name = channelName,
                        streamUrl = url,
                        groupTitle = "Direct",
                        orderIndex = 0
                    )
                )
                val id = dao.insertPlaylistWithChannels(
                    playlist = PlaylistEntity(
                        name = finalPlaylistName,
                        sourceType = "PASTE",
                        sourceUrl = url
                    ),
                    channels = channels,
                    replaceExisting = replaceExisting
                )
                ImportResult.Success(id, finalPlaylistName, channels.size)
            }
            PasteKind.M3U_CONTENT -> {
                val channels = M3uParser.parse(rawText)
                if (channels.isEmpty()) {
                    return@withContext ImportResult.Error(ImportErrorKind.NO_CHANNELS)
                }
                val finalName = playlistName.trim().ifBlank { defaultPlaylistName("Liste collée") }
                val id = dao.insertPlaylistWithChannels(
                    playlist = PlaylistEntity(
                        name = finalName,
                        sourceType = "PASTE"
                    ),
                    channels = channels,
                    replaceExisting = replaceExisting
                )
                ImportResult.Success(id, finalName, channels.size)
            }
        }
    }

    suspend fun importFromUrl(
        url: String,
        playlistName: String,
        userAgent: String?,
        replaceExisting: Boolean
    ): ImportResult = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty() || (!cleanUrl.startsWith("http://", true) && !cleanUrl.startsWith("https://", true))) {
            return@withContext ImportResult.Error(ImportErrorKind.EMPTY_INPUT)
        }
        val text = try {
            M3uDownloader.downloadPlaylistText(cleanUrl, userAgent)
        } catch (e: Exception) {
            return@withContext ImportResult.Error(ImportErrorKind.NETWORK_ERROR, e.localizedMessage)
        }

        val channels = M3uParser.parse(text)
        if (channels.isEmpty()) {
            return@withContext ImportResult.Error(ImportErrorKind.NO_CHANNELS)
        }
        val finalName = playlistName.trim().ifBlank { derivePlaylistNameFromUrl(cleanUrl) }
        val id = dao.insertPlaylistWithChannels(
            playlist = PlaylistEntity(
                name = finalName,
                sourceType = "URL",
                sourceUrl = cleanUrl,
                userAgent = userAgent?.takeIf { it.isNotBlank() }
            ),
            channels = channels,
            replaceExisting = replaceExisting
        )
        ImportResult.Success(id, finalName, channels.size)
    }

    suspend fun importFromUri(
        uri: Uri,
        playlistName: String,
        replaceExisting: Boolean
    ): ImportResult = withContext(Dispatchers.IO) {
        val content = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: throw IOException("Flux introuvable")
        } catch (e: Exception) {
            return@withContext ImportResult.Error(ImportErrorKind.FILE_ERROR, e.localizedMessage)
        }

        val channels = M3uParser.parse(content)
        if (channels.isEmpty()) {
            return@withContext ImportResult.Error(ImportErrorKind.NO_CHANNELS)
        }
        val fileName = getDisplayName(uri)
            ?.substringBeforeLast('.')
            ?.takeIf { it.isNotBlank() }
        val finalName = playlistName.trim().ifBlank { fileName ?: defaultPlaylistName("Fichier M3U") }
        val id = dao.insertPlaylistWithChannels(
            playlist = PlaylistEntity(
                name = finalName,
                sourceType = "FILE"
            ),
            channels = channels,
            replaceExisting = replaceExisting
        )
        ImportResult.Success(id, finalName, channels.size)
    }

    suspend fun refreshUrlPlaylist(playlist: PlaylistEntity): ImportResult = withContext(Dispatchers.IO) {
        val url = playlist.sourceUrl ?: return@withContext ImportResult.Error(ImportErrorKind.EMPTY_INPUT)
        val text = try {
            M3uDownloader.downloadPlaylistText(url, playlist.userAgent)
        } catch (e: Exception) {
            return@withContext ImportResult.Error(ImportErrorKind.NETWORK_ERROR, e.localizedMessage)
        }
        val channels = M3uParser.parse(text)
        if (channels.isEmpty()) {
            return@withContext ImportResult.Error(ImportErrorKind.NO_CHANNELS)
        }
        dao.replacePlaylistChannels(playlist.id, channels)
        ImportResult.Success(playlist.id, playlist.name, channels.size)
    }

    suspend fun toggleFavorite(channel: ChannelEntity) = withContext(Dispatchers.IO) {
        dao.setFavorite(channel.id, !channel.isFavorite)
    }

    suspend fun markChannelPlayed(channelId: Long) = withContext(Dispatchers.IO) {
        dao.updateLastPlayed(channelId, System.currentTimeMillis())
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) = withContext(Dispatchers.IO) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            dao.renamePlaylist(playlistId, trimmed)
        }
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        dao.deletePlaylistById(playlistId)
    }

    suspend fun exportPlaylistM3u(playlistId: Long): String = withContext(Dispatchers.IO) {
        M3uParser.exportToM3u(dao.getChannelsByPlaylist(playlistId))
    }

    suspend fun exportFavoritesM3u(): String = withContext(Dispatchers.IO) {
        M3uParser.exportToM3u(dao.getFavoriteChannelsOnce())
    }

    fun getDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun derivePlaylistNameFromUrl(url: String): String {
        return runCatching {
            val host = URI(url).host?.removePrefix("www.")
            if (!host.isNullOrBlank()) "Liste $host" else defaultPlaylistName("Liste URL")
        }.getOrDefault(defaultPlaylistName("Liste URL"))
    }

    private fun defaultPlaylistName(prefix: String): String {
        val dateStr = SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE).format(Date())
        return "$prefix ($dateStr)"
    }
}
