package com.example.data.parser

import java.net.URI
import java.net.URLDecoder

data class ParsedChannel(
    val name: String,
    val streamUrl: String,
    val logoUrl: String = "",
    val groupTitle: String = "Uncategorized",
    val tvgId: String = "",
    val userAgent: String = "",
    val referer: String = "",
    val protocolTag: String = "AUTO"
)

object M3uParser {

    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s,]+))""")

    /**
     * Parses M3U, M3U8, or plain line-by-line IPTV link lists.
     * Also detects HLS media/variant manifests (.m3u8) so pasting a direct HLS stream link
     * as a playlist creates a single playable HLS channel instead of splitting .ts segments.
     */
    fun parse(
        rawContent: String,
        sourceUrl: String = "",
        defaultPlaylistName: String = "Live Stream",
        defaultUserAgent: String = "",
        defaultReferer: String = ""
    ): List<ParsedChannel> {
        val cleaned = rawContent.removePrefix("\uFEFF")
        val lines = cleaned.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.isEmpty()) return emptyList()

        // Detect direct HLS master or media playlist (not an IPTV channel directory)
        val isHlsManifest = lines.any { line ->
            line.startsWith("#EXT-X-TARGETDURATION", ignoreCase = true) ||
                line.startsWith("#EXT-X-STREAM-INF", ignoreCase = true) ||
                line.startsWith("#EXT-X-MEDIA-SEQUENCE", ignoreCase = true) ||
                line.startsWith("#EXT-X-PLAYLIST-TYPE", ignoreCase = true)
        }
        if (isHlsManifest && sourceUrl.isNotBlank() && !sourceUrl.startsWith("local://")) {
            val (cleanUrl, inlineUa, inlineRef) = extractInlineHeaders(sourceUrl)
            return listOf(
                ParsedChannel(
                    name = defaultPlaylistName.ifBlank { deriveNameFromUrl(cleanUrl) },
                    streamUrl = cleanUrl,
                    groupTitle = "HLS Stream",
                    userAgent = inlineUa.ifBlank { defaultUserAgent },
                    referer = inlineRef.ifBlank { defaultReferer },
                    protocolTag = "HLS"
                )
            )
        }

        val channels = mutableListOf<ParsedChannel>()
        var pendingName: String? = null
        var pendingLogo = ""
        var pendingGroup = ""
        var pendingTvgId = ""
        var pendingUserAgent = ""
        var pendingReferer = ""

        for (line in lines) {
            when {
                line.startsWith("#EXTM3U", ignoreCase = true) -> Unit

                line.startsWith("#EXTINF:", ignoreCase = true) -> {
                    val infoPart = line.substringAfter(":", "")
                    val commaIndex = findMetadataCommaIndex(infoPart)
                    val attributesSection = if (commaIndex >= 0) infoPart.substring(0, commaIndex) else infoPart
                    val titleSection = if (commaIndex >= 0) infoPart.substring(commaIndex + 1).trim() else ""

                    val attrs = mutableMapOf<String, String>()
                    attrRegex.findAll(attributesSection).forEach { match ->
                        val key = match.groupValues[1].lowercase()
                        val value = match.groupValues[2].ifEmpty {
                            match.groupValues[3].ifEmpty { match.groupValues[4] }
                        }
                        attrs[key] = value.trim()
                    }

                    pendingLogo = attrs["tvg-logo"].orEmpty().ifBlank { attrs["logo"].orEmpty() }
                    pendingGroup = attrs["group-title"].orEmpty().ifBlank { pendingGroup }
                    pendingTvgId = attrs["tvg-id"].orEmpty()
                    pendingName = titleSection.ifBlank { attrs["tvg-name"].orEmpty() }
                }

                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    val grp = line.substringAfter(":", "").trim()
                    if (grp.isNotEmpty()) pendingGroup = grp
                }

                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                    val opt = line.substringAfter(":", "").trim()
                    when {
                        opt.startsWith("http-user-agent=", ignoreCase = true) ->
                            pendingUserAgent = opt.substringAfter("=", "").trim()
                        opt.startsWith("http-referrer=", ignoreCase = true) ->
                            pendingReferer = opt.substringAfter("=", "").trim()
                        opt.startsWith("http-referer=", ignoreCase = true) ->
                            pendingReferer = opt.substringAfter("=", "").trim()
                    }
                }

                line.startsWith("#KODIPROP:", ignoreCase = true) -> {
                    val prop = line.substringAfter(":", "").trim()
                    if (prop.startsWith("inputstream.adaptive.stream_headers=", ignoreCase = true)) {
                        val headersStr = prop.substringAfter("=", "")
                        headersStr.split("&").forEach { pair ->
                            val k = pair.substringBefore("=").trim().lowercase()
                            val v = pair.substringAfter("=", "").trim()
                            if (k == "user-agent" && v.isNotEmpty()) pendingUserAgent = v
                            if (k == "referer" && v.isNotEmpty()) pendingReferer = v
                        }
                    }
                }

                line.startsWith("#") -> Unit

                isSupportedStreamLine(line) -> {
                    val (cleanUrl, inlineUa, inlineRef) = extractInlineHeaders(line)
                    val resolvedUrl = resolveRelativeUrl(cleanUrl, sourceUrl)
                    val channelName = pendingName?.takeIf { it.isNotBlank() } ?: deriveNameFromUrl(resolvedUrl)

                    channels.add(
                        ParsedChannel(
                            name = channelName,
                            streamUrl = resolvedUrl,
                            logoUrl = pendingLogo,
                            groupTitle = pendingGroup.ifBlank { "General" },
                            tvgId = pendingTvgId,
                            userAgent = inlineUa.ifBlank { pendingUserAgent }.ifBlank { defaultUserAgent },
                            referer = inlineRef.ifBlank { pendingReferer }.ifBlank { defaultReferer },
                            protocolTag = detectProtocolTag(resolvedUrl)
                        )
                    )

                    // Reset per-channel state
                    pendingName = null
                    pendingLogo = ""
                    pendingGroup = ""
                    pendingTvgId = ""
                    pendingUserAgent = ""
                    pendingReferer = ""
                }
            }
        }

        return channels
    }

    private fun findMetadataCommaIndex(infoPart: String): Int {
        var inSingleQuote = false
        var inDoubleQuote = false
        for (i in infoPart.indices) {
            when (infoPart[i]) {
                '"' -> if (!inSingleQuote) inDoubleQuote = !inDoubleQuote
                '\'' -> if (!inDoubleQuote) inSingleQuote = !inSingleQuote
                ',' -> if (!inSingleQuote && !inDoubleQuote) return i
            }
        }
        return -1
    }

    fun extractInlineHeaders(rawUrl: String): Triple<String, String, String> {
        val pipeIndex = rawUrl.indexOf('|')
        if (pipeIndex < 0) return Triple(rawUrl.trim(), "", "")

        val baseUrl = rawUrl.substring(0, pipeIndex).trim()
        val headerPart = rawUrl.substring(pipeIndex + 1).trim()
        var ua = ""
        var ref = ""

        headerPart.split("&").forEach { segment ->
            val key = segment.substringBefore("=").trim().lowercase()
            val rawValue = segment.substringAfter("=", "").trim()
            val value = runCatching { URLDecoder.decode(rawValue, "UTF-8") }.getOrDefault(rawValue)
            when (key) {
                "user-agent" -> ua = value
                "referer", "referrer" -> ref = value
            }
        }
        return Triple(baseUrl, ua, ref)
    }

    private fun resolveRelativeUrl(streamUrl: String, sourceUrl: String): String {
        if (streamUrl.contains("://") || sourceUrl.isBlank() || sourceUrl.startsWith("local://")) {
            return streamUrl
        }
        return runCatching {
            URI(sourceUrl).resolve(streamUrl).toString()
        }.getOrDefault(streamUrl)
    }

    fun isSupportedStreamLine(line: String): Boolean {
        val lower = line.lowercase()
        return lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("rtsp://") ||
            lower.startsWith("rtsps://") ||
            lower.startsWith("rtmp://") ||
            lower.startsWith("udp://") ||
            lower.startsWith("rtp://") ||
            lower.startsWith("mms://") ||
            lower.startsWith("file://") ||
            lower.startsWith("content://") ||
            lower.endsWith(".m3u8") ||
            lower.endsWith(".mpd") ||
            lower.endsWith(".ts") ||
            lower.endsWith(".mp4") ||
            lower.endsWith(".mkv")
    }

    fun detectProtocolTag(url: String): String {
        val lower = url.lowercase().substringBefore("?").substringBefore("|")
        return when {
            lower.startsWith("rtsp://") || lower.startsWith("rtsps://") -> "RTSP"
            lower.endsWith(".m3u8") || lower.contains(".m3u8") || lower.contains("/hls/") -> "HLS"
            lower.endsWith(".mpd") || lower.contains(".mpd") || lower.contains("/dash/") -> "DASH"
            lower.endsWith(".ism/manifest") || lower.contains(".isml") -> "SS"
            lower.endsWith(".ts") -> "MPEG-TS"
            lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".webm") -> "VOD"
            lower.matches(Regex("^https?://\\d{1,3}(\\.\\d{1,3}){3}.*")) -> "IPTV"
            lower.startsWith("http://") || lower.startsWith("https://") -> "HTTP"
            else -> "STREAM"
        }
    }

    fun deriveNameFromUrl(url: String): String {
        val clean = url.substringBefore("?").substringBefore("|").trimEnd('/')
        val segment = clean.substringAfterLast('/', "")
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
        return if (segment.isNotBlank() && segment.length <= 40) {
            segment.replaceFirstChar { it.uppercase() }
        } else {
            runCatching { URI(url).host }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Live Stream"
        }
    }
}
