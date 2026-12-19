package com.example.data.m3u

import com.example.data.local.ChannelEntity
import java.net.URI

enum class PasteKind {
    EMPTY,
    M3U_CONTENT,
    PLAYLIST_URL,
    DIRECT_STREAM_URL
}

data class PasteInspection(
    val kind: PasteKind,
    val detectedEntries: Int = 0
)

object M3uParser {

    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s,]+))""")
    private val streamSchemeRegex = Regex("""^(https?|rtsp|rtmp|mms|udp)://\S+$""", RegexOption.IGNORE_CASE)

    fun inspectPastedInput(raw: String): PasteInspection {
        val trimmed = raw.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) return PasteInspection(PasteKind.EMPTY)

        val lines = trimmed.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.size == 1 && streamSchemeRegex.matches(lines.first())) {
            val url = lines.first().lowercase()
            val looksLikePlaylist = (url.contains(".m3u") && !url.contains(".m3u8")) ||
                url.contains("get.php") ||
                url.contains("type=m3u") ||
                url.contains("output=m3u") ||
                url.contains("playlist")
            return if (looksLikePlaylist) {
                PasteInspection(PasteKind.PLAYLIST_URL)
            } else {
                PasteInspection(PasteKind.DIRECT_STREAM_URL, detectedEntries = 1)
            }
        }

        val count = countChannelsFast(trimmed)
        return PasteInspection(PasteKind.M3U_CONTENT, detectedEntries = count)
    }

    fun countChannelsFast(raw: String): Int {
        val clean = raw.removePrefix("\uFEFF")
        var extInfCount = 0
        var urlLines = 0
        clean.lineSequence().forEach { line ->
            val t = line.trim()
            if (t.startsWith("#EXTINF", ignoreCase = true)) {
                extInfCount++
            } else if (isLikelyStreamUrl(t)) {
                urlLines++
            }
        }
        return if (extInfCount > 0) minOf(extInfCount, maxOf(urlLines, extInfCount)) else urlLines
    }

    fun parse(rawContent: String, defaultGroup: String = "Général"): List<ChannelEntity> {
        val content = rawContent.removePrefix("\uFEFF")
        if (content.isBlank()) return emptyList()

        val channels = ArrayList<ChannelEntity>()
        var pendingName: String? = null
        var pendingLogo: String? = null
        var pendingGroup: String? = null
        var pendingTvgId: String? = null
        var pendingUserAgent: String? = null
        var pendingReferrer: String? = null
        var order = 0

        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach

            when {
                line.startsWith("#EXTM3U", ignoreCase = true) -> {
                    // Header line — ignore optional x-tvg-url metadata
                }

                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val headerBody = line.substringAfter(":", "")
                    val commaIndex = findMetadataCommaIndex(headerBody)
                    val attributesPart = if (commaIndex >= 0) headerBody.substring(0, commaIndex) else headerBody
                    val displayPart = if (commaIndex >= 0) headerBody.substring(commaIndex + 1).trim() else ""

                    val attrs = parseAttributes(attributesPart)
                    pendingTvgId = attrs["tvg-id"]?.takeIf { it.isNotBlank() }
                    pendingLogo = (attrs["tvg-logo"] ?: attrs["logo"])?.takeIf { it.isNotBlank() }
                    pendingGroup = (attrs["group-title"] ?: attrs["group"])?.takeIf { it.isNotBlank() } ?: pendingGroup
                    pendingName = displayPart.ifBlank { attrs["tvg-name"] ?: attrs["tvg-id"] }.orEmpty().ifBlank { null }
                    attrs["http-user-agent"]?.takeIf { it.isNotBlank() }?.let { pendingUserAgent = it }
                    attrs["http-referrer"]?.takeIf { it.isNotBlank() }?.let { pendingReferrer = it }
                }

                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    val grp = line.substringAfter(":", "").trim()
                    if (grp.isNotEmpty()) pendingGroup = grp
                }

                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                    val opt = line.substringAfter(":", "").trim()
                    val key = opt.substringBefore("=").lowercase()
                    val value = opt.substringAfter("=", "").trim()
                    if (value.isNotEmpty()) {
                        when (key) {
                            "http-user-agent" -> pendingUserAgent = value
                            "http-referrer", "http-referer" -> pendingReferrer = value
                        }
                    }
                }

                line.startsWith("#") -> {
                    // Ignore other directives / comments
                }

                isLikelyStreamUrl(line) -> {
                    val (cleanUrl, inlineUa, inlineRef) = extractKodiStyleHeaders(line)
                    val finalName = pendingName?.takeIf { it.isNotBlank() } ?: deriveNameFromUrl(cleanUrl, order + 1)
                    val finalGroup = pendingGroup?.takeIf { it.isNotBlank() } ?: defaultGroup
                    channels.add(
                        ChannelEntity(
                            playlistId = 0L,
                            name = finalName,
                            streamUrl = cleanUrl,
                            logoUrl = pendingLogo,
                            groupTitle = finalGroup,
                            tvgId = pendingTvgId,
                            userAgent = inlineUa ?: pendingUserAgent,
                            referrer = inlineRef ?: pendingReferrer,
                            orderIndex = order++
                        )
                    )
                    pendingName = null
                    pendingLogo = null
                    pendingGroup = null
                    pendingTvgId = null
                    pendingUserAgent = null
                    pendingReferrer = null
                }
            }
        }

        return channels
    }

    fun exportToM3u(channels: List<ChannelEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("#EXTM3U")
        channels.forEach { channel ->
            sb.append("#EXTINF:-1")
            if (!channel.tvgId.isNullOrBlank()) {
                sb.append(" tvg-id=\"").append(escapeAttr(channel.tvgId)).append("\"")
            }
            sb.append(" tvg-name=\"").append(escapeAttr(channel.name)).append("\"")
            if (!channel.logoUrl.isNullOrBlank()) {
                sb.append(" tvg-logo=\"").append(escapeAttr(channel.logoUrl)).append("\"")
            }
            if (channel.groupTitle.isNotBlank()) {
                sb.append(" group-title=\"").append(escapeAttr(channel.groupTitle)).append("\"")
            }
            sb.append(",").appendLine(channel.name.replace("\n", " ").trim())
            if (!channel.userAgent.isNullOrBlank()) {
                sb.append("#EXTVLCOPT:http-user-agent=").appendLine(channel.userAgent)
            }
            if (!channel.referrer.isNullOrBlank()) {
                sb.append("#EXTVLCOPT:http-referrer=").appendLine(channel.referrer)
            }
            sb.appendLine(channel.streamUrl)
        }
        return sb.toString().trimEnd()
    }

    private fun escapeAttr(value: String): String =
        value.replace("\"", "'").replace("\n", " ").trim()

    private fun isLikelyStreamUrl(line: String): Boolean {
        val lower = line.lowercase()
        return lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("rtsp://") ||
            lower.startsWith("rtmp://") ||
            lower.startsWith("mms://") ||
            lower.startsWith("udp://")
    }

    private fun findMetadataCommaIndex(input: String): Int {
        var inDoubleQuote = false
        var inSingleQuote = false
        for (i in input.indices) {
            val c = input[i]
            when (c) {
                '"' -> if (!inSingleQuote) inDoubleQuote = !inDoubleQuote
                '\'' -> if (!inDoubleQuote) inSingleQuote = !inSingleQuote
                ',' -> if (!inDoubleQuote && !inSingleQuote) return i
            }
        }
        return -1
    }

    private fun parseAttributes(input: String): Map<String, String> {
        val result = HashMap<String, String>()
        attrRegex.findAll(input).forEach { match ->
            val key = match.groupValues[1].lowercase()
            val value = match.groupValues[2].ifEmpty {
                match.groupValues[3].ifEmpty { match.groupValues[4] }
            }
            result[key] = value.trim()
        }
        return result
    }

    private fun extractKodiStyleHeaders(urlLine: String): Triple<String, String?, String?> {
        val pipeIndex = urlLine.indexOf('|')
        if (pipeIndex == -1) return Triple(urlLine, null, null)
        val cleanUrl = urlLine.substring(0, pipeIndex).trim()
        val headerPart = urlLine.substring(pipeIndex + 1)
        var ua: String? = null
        var ref: String? = null
        headerPart.split('&').forEach { pair ->
            val k = pair.substringBefore('=').trim().lowercase()
            val v = pair.substringAfter('=', "").trim()
            if (v.isNotEmpty()) {
                when (k) {
                    "user-agent" -> ua = v
                    "referer", "referrer" -> ref = v
                }
            }
        }
        return Triple(cleanUrl, ua, ref)
    }

    fun deriveNameFromUrl(url: String, index: Int): String {
        return runCatching {
            val uri = URI(url)
            val segment = uri.path
                ?.trimEnd('/')
                ?.substringAfterLast('/')
                ?.substringBeforeLast('.')
                ?.replace('_', ' ')
                ?.replace('-', ' ')
                ?.trim()
            if (!segment.isNullOrBlank() && segment.length >= 2) {
                segment.replaceFirstChar { it.uppercaseChar() }
            } else {
                uri.host?.removePrefix("www.") ?: "Chaîne $index"
            }
        }.getOrDefault("Chaîne $index")
    }
}
