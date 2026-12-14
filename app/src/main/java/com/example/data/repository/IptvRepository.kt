package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.IptvDao
import com.example.data.model.ChannelEntity
import com.example.data.model.PlaylistEntity
import com.example.data.parser.M3uParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class IptvRepository(
    private val context: Context,
    private val dao: IptvDao
) {
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    val playlists: Flow<List<PlaylistEntity>> = dao.observePlaylists()
    val allChannels: Flow<List<ChannelEntity>> = dao.observeAllChannels()
    val favoriteChannels: Flow<List<ChannelEntity>> = dao.observeFavoriteChannels()
    val recentChannels: Flow<List<ChannelEntity>> = dao.observeRecentChannels()

    fun channelsForPlaylist(playlistId: Long): Flow<List<ChannelEntity>> =
        dao.observeChannelsForPlaylist(playlistId)

    suspend fun importRemotePlaylist(
        name: String,
        url: String,
        userAgent: String = "",
        referer: String = ""
    ): Result<PlaylistEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmedUrl = url.trim()
            require(trimmedUrl.isNotBlank()) { "Please enter a valid M3U, M3U8, or IP stream URL." }

            val normalizedUrl = if (!trimmedUrl.contains("://")) "http://$trimmedUrl" else trimmedUrl
            val playlistTitle = name.trim().ifBlank { M3uParser.deriveNameFromUrl(normalizedUrl) }

            val rawBody = fetchTextFromUrl(normalizedUrl, userAgent, referer)
            val parsed = M3uParser.parse(
                rawContent = rawBody,
                sourceUrl = normalizedUrl,
                defaultPlaylistName = playlistTitle,
                defaultUserAgent = userAgent.trim(),
                defaultReferer = referer.trim()
            )

            val effectiveChannels = if (parsed.isNotEmpty()) {
                parsed
            } else if (M3uParser.isSupportedStreamLine(normalizedUrl)) {
                // Treat direct stream URLs (e.g., direct IP MPEG-TS/MP4/DASH) as a 1-channel playlist
                listOf(
                    com.example.data.parser.ParsedChannel(
                        name = playlistTitle,
                        streamUrl = normalizedUrl,
                        groupTitle = "Direct IP",
                        userAgent = userAgent.trim(),
                        referer = referer.trim(),
                        protocolTag = M3uParser.detectProtocolTag(normalizedUrl)
                    )
                )
            } else {
                throw IllegalArgumentException("No playable channels found in this playlist.")
            }

            val now = System.currentTimeMillis()
            val existing = dao.getPlaylistBySourceUrl(normalizedUrl)
            val playlistId = if (existing != null) {
                dao.updatePlaylist(
                    existing.copy(
                        name = playlistTitle,
                        userAgent = userAgent.trim(),
                        referer = referer.trim(),
                        lastUpdatedMillis = now
                    )
                )
                existing.id
            } else {
                dao.insertPlaylist(
                    PlaylistEntity(
                        name = playlistTitle,
                        sourceUrl = normalizedUrl,
                        isLocalFile = false,
                        userAgent = userAgent.trim(),
                        referer = referer.trim(),
                        channelCount = effectiveChannels.size,
                        lastUpdatedMillis = now
                    )
                )
            }

            val entities = effectiveChannels.map { ch ->
                ChannelEntity(
                    playlistId = playlistId,
                    name = ch.name,
                    streamUrl = ch.streamUrl,
                    logoUrl = ch.logoUrl,
                    groupTitle = ch.groupTitle,
                    tvgId = ch.tvgId,
                    userAgent = ch.userAgent,
                    referer = ch.referer,
                    protocolTag = ch.protocolTag
                )
            }
            dao.replacePlaylistChannels(playlistId, entities, now)
            dao.getPlaylistById(playlistId)!!
        }
    }

    suspend fun importLocalM3uUri(
        uri: Uri,
        customName: String = ""
    ): Result<PlaylistEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = resolveFileName(uri) ?: "Imported Playlist"
            val title = customName.trim().ifBlank { fileName.substringBeforeLast('.') }
            val rawText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                it.readText()
            } ?: throw IOException("Unable to read selected file.")

            val parsed = M3uParser.parse(
                rawContent = rawText,
                sourceUrl = "local://$fileName",
                defaultPlaylistName = title
            )
            if (parsed.isEmpty()) {
                throw IllegalArgumentException("No playable M3U/M3U8 entries found in this file.")
            }

            val now = System.currentTimeMillis()
            val playlistId = dao.insertPlaylist(
                PlaylistEntity(
                    name = title,
                    sourceUrl = "local://$fileName",
                    isLocalFile = true,
                    channelCount = parsed.size,
                    lastUpdatedMillis = now
                )
            )
            val entities = parsed.map { ch ->
                ChannelEntity(
                    playlistId = playlistId,
                    name = ch.name,
                    streamUrl = ch.streamUrl,
                    logoUrl = ch.logoUrl,
                    groupTitle = ch.groupTitle,
                    tvgId = ch.tvgId,
                    userAgent = ch.userAgent,
                    referer = ch.referer,
                    protocolTag = ch.protocolTag
                )
            }
            dao.replacePlaylistChannels(playlistId, entities, now)
            dao.getPlaylistById(playlistId)!!
        }
    }

    suspend fun importPublicTestStreams(): Result<PlaylistEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val m3uSample = """
                #EXTM3U
                #EXTINF:-1 tvg-id="bipbop" group-title="HLS Adaptive",Apple BipBop Multi-Audio HLS (4x3)
                https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8
                #EXTINF:-1 tvg-id="bbb" group-title="Open Cinema",Big Buck Bunny (HLS Live Demo)
                https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8
                #EXTINF:-1 tvg-id="sintel" group-title="Open Cinema",Sintel Multi-Track 1080p (HLS)
                https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8
                #EXTINF:-1 tvg-id="tears" group-title="MPEG-DASH",Tears of Steel (MPEG-DASH)
                https://dash.akamaized.net/akamai/bbb_30fps/bbb_30fps.mpd
                #EXTINF:-1 tvg-id="fmp4" group-title="HLS Adaptive",Mux Adaptive Stream Test
                https://test-streams.mux.dev/pts_shift/master.m3u8
            """.trimIndent()

            val parsed = M3uParser.parse(m3uSample, sourceUrl = "public://open-test-streams")
            val now = System.currentTimeMillis()
            val existing = dao.getPlaylistBySourceUrl("public://open-test-streams")
            val playlistId = existing?.id ?: dao.insertPlaylist(
                PlaylistEntity(
                    name = "Public Open Test Streams",
                    sourceUrl = "public://open-test-streams",
                    isLocalFile = true,
                    channelCount = parsed.size,
                    lastUpdatedMillis = now
                )
            )
            val entities = parsed.map { ch ->
                ChannelEntity(
                    playlistId = playlistId,
                    name = ch.name,
                    streamUrl = ch.streamUrl,
                    logoUrl = ch.logoUrl,
                    groupTitle = ch.groupTitle,
                    tvgId = ch.tvgId,
                    protocolTag = ch.protocolTag
                )
            }
            dao.replacePlaylistChannels(playlistId, entities, now)
            dao.getPlaylistById(playlistId)!!
        }
    }

    suspend fun refreshPlaylist(playlist: PlaylistEntity): Result<PlaylistEntity> {
        if (playlist.isLocalFile) {
            return Result.failure(IllegalStateException("Local imported files cannot be refreshed from the network."))
        }
        return importRemotePlaylist(
            name = playlist.name,
            url = playlist.sourceUrl,
            userAgent = playlist.userAgent,
            referer = playlist.referer
        )
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylistById(playlistId)
    }

    suspend fun toggleFavorite(channel: ChannelEntity) {
        dao.setFavorite(channel.id, !channel.isFavorite)
    }

    suspend fun markChannelPlayed(channelId: Long) {
        dao.markPlayed(channelId, System.currentTimeMillis())
    }

    suspend fun upsertDirectStream(
        streamUrl: String,
        title: String,
        userAgent: String,
        referer: String
    ): ChannelEntity = withContext(Dispatchers.IO) {
        val (cleanUrl, inlineUa, inlineRef) = M3uParser.extractInlineHeaders(streamUrl.trim())
        val normalizedUrl = if (!cleanUrl.contains("://")) "http://$cleanUrl" else cleanUrl
        val resolvedUa = inlineUa.ifBlank { userAgent.trim() }
        val resolvedRef = inlineRef.ifBlank { referer.trim() }

        val existing = dao.findChannelByUrl(normalizedUrl)
        val now = System.currentTimeMillis()
        if (existing != null) {
            dao.markPlayed(existing.id, now)
            return@withContext existing.copy(
                userAgent = resolvedUa.ifBlank { existing.userAgent },
                referer = resolvedRef.ifBlank { existing.referer },
                lastPlayedAt = now
            )
        }

        val directSourceKey = "direct://streams"
        val directPlaylist = dao.getPlaylistBySourceUrl(directSourceKey)
        val playlistId = directPlaylist?.id ?: dao.insertPlaylist(
            PlaylistEntity(
                name = "Direct IP Streams",
                sourceUrl = directSourceKey,
                isLocalFile = true,
                channelCount = 0,
                lastUpdatedMillis = now
            )
        )

        val channelTitle = title.trim().ifBlank { M3uParser.deriveNameFromUrl(normalizedUrl) }
        val channel = ChannelEntity(
            playlistId = playlistId,
            name = channelTitle,
            streamUrl = normalizedUrl,
            groupTitle = "Direct IP",
            userAgent = resolvedUa,
            referer = resolvedRef,
            protocolTag = M3uParser.detectProtocolTag(normalizedUrl),
            lastPlayedAt = now
        )
        val insertedId = dao.insertChannel(channel)
        val updatedPlaylist = dao.getPlaylistById(playlistId)
        if (updatedPlaylist != null) {
            dao.updatePlaylist(
                updatedPlaylist.copy(
                    channelCount = updatedPlaylist.channelCount + 1,
                    lastUpdatedMillis = now
                )
            )
        }
        channel.copy(id = insertedId)
    }

    private fun fetchTextFromUrl(url: String, userAgent: String, referer: String): String {
        val requestBuilder = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                userAgent.ifBlank { "LuminaStream/1.0 (Android; IPTV Player)" }
            )
        if (referer.isNotBlank()) {
            requestBuilder.header("Referer", referer)
        }

        okHttpClient.newCall(requestBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Server returned HTTP ${response.code} ${response.message}")
            }
            val contentType = response.header("Content-Type").orEmpty().lowercase()
            // Avoid downloading a multi-gigabyte video file as text if user pasted a direct MP4/TS link
            if (contentType.startsWith("video/") || contentType.startsWith("audio/")) {
                return ""
            }
            val body = response.body ?: throw IOException("Empty response from server")
            val source = body.source()
            // Cap playlist text read at 12MB to stay fast and memory-safe even for huge IPTV files
            source.request(12L * 1024L * 1024L)
            return source.buffer.clone().readUtf8()
        }
    }

    private fun resolveFileName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        return uri.lastPathSegment
    }
}
