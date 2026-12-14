package com.example.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import androidx.media3.exoplayer.smoothstreaming.SsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import com.example.data.model.ChannelEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import okhttp3.OkHttpClient
import java.util.Locale

data class SelectableTrack(
    val id: String,
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSelected: Boolean,
    val isAuto: Boolean = false,
    val isOff: Boolean = false
)

enum class ResizePreset(val label: String, val mode: Int) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    FILL("Stretch", AspectRatioFrameLayout.RESIZE_MODE_FILL),
    ZOOM("Zoom", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    FIXED_WIDTH("Wide", AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH),
    FIXED_HEIGHT("Tall", AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT)
}

data class PlayerUiState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isLive: Boolean = false,
    val isEnded: Boolean = false,
    val isMuted: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val resizePreset: ResizePreset = ResizePreset.FIT,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val videoCodec: String = "",
    val audioCodec: String = "",
    val bitrateKbps: Int = 0,
    val videoTracks: List<SelectableTrack> = emptyList(),
    val audioTracks: List<SelectableTrack> = emptyList(),
    val subtitleTracks: List<SelectableTrack> = emptyList(),
    val errorMessage: String? = null
)

@OptIn(UnstableApi::class)
class StreamPlayerEngine(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val equalizerController: AudioEqualizerController
) {
    private val trackSelector = DefaultTrackSelector(context).apply {
        setParameters(
            buildUponParameters()
                .setPreferredTextLanguage(Locale.getDefault().language)
                .setTunnelingEnabled(false)
        )
    }

    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            15_000, // minBufferMs
            50_000, // maxBufferMs
            1_200,  // bufferForPlaybackMs (snappy IPTV zapping)
            2_500   // bufferForPlaybackAfterRebufferMs
        )
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()

    private val renderersFactory = DefaultRenderersFactory(context)
        .setEnableDecoderFallback(true)
        .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(context, renderersFactory)
        .setTrackSelector(trackSelector)
        .setLoadControl(loadControl)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var lastLoadedChannel: ChannelEntity? = null
    private var savedVolume: Float = 1f
    private var currentVideoGroups: List<TrackGroup> = emptyList()
    private var currentAudioGroups: List<TrackGroup> = emptyList()
    private var currentTextGroups: List<TrackGroup> = emptyList()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    isEnded = playbackState == Player.STATE_ENDED,
                    isLive = exoPlayer.isCurrentMediaItemLive,
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                )
            }
            if (playbackState == Player.STATE_READY) {
                val sid = exoPlayer.audioSessionId
                if (sid != C.AUDIO_SESSION_ID_UNSET && sid > 0) {
                    equalizerController.attachToSession(sid)
                }
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId > 0) {
                equalizerController.attachToSession(audioSessionId)
            }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            _state.update {
                it.copy(
                    videoWidth = videoSize.width,
                    videoHeight = videoSize.height
                )
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            parseTracks(tracks)
        }

        override fun onPlayerError(error: PlaybackException) {
            val friendly = buildString {
                append(error.errorCodeName.replace('_', ' '))
                error.cause?.localizedMessage?.takeIf { it.isNotBlank() }?.let { msg ->
                    append(" • ")
                    append(msg.take(120))
                }
            }
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = friendly
                )
            }
        }
    }

    init {
        exoPlayer.addListener(listener)
        val initialSession = exoPlayer.audioSessionId
        if (initialSession != C.AUDIO_SESSION_ID_UNSET && initialSession > 0) {
            equalizerController.attachToSession(initialSession)
        }
    }

    fun playChannel(channel: ChannelEntity) {
        lastLoadedChannel = channel
        _state.update {
            it.copy(
                errorMessage = null,
                isBuffering = true,
                isEnded = false,
                currentPositionMs = 0L,
                durationMs = 0L,
                videoWidth = 0,
                videoHeight = 0
            )
        }

        runCatching {
            val mediaSource = buildUniversalMediaSource(channel)
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            exoPlayer.setMediaSource(mediaSource)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }.onFailure { err ->
            _state.update {
                it.copy(
                    isBuffering = false,
                    errorMessage = err.localizedMessage ?: "Unsupported or unreachable stream URL"
                )
            }
        }
    }

    fun retryCurrentStream() {
        lastLoadedChannel?.let { playChannel(it) }
    }

    fun togglePlayPause() {
        if (exoPlayer.playbackState == Player.STATE_ENDED) {
            exoPlayer.seekTo(0)
            exoPlayer.playWhenReady = true
        } else if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            exoPlayer.play()
        }
    }

    fun pause() {
        exoPlayer.pause()
    }

    fun seekTo(positionMs: Long) {
        val dur = exoPlayer.duration
        val safePos = if (dur > 0) positionMs.coerceIn(0L, dur) else positionMs.coerceAtLeast(0L)
        exoPlayer.seekTo(safePos)
        pollProgress()
    }

    fun seekBy(deltaMs: Long) {
        seekTo(exoPlayer.currentPosition + deltaMs)
    }

    fun jumpToLiveEdge() {
        if (exoPlayer.isCurrentMediaItemLive) {
            exoPlayer.seekToDefaultPosition()
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 2.5f)
        exoPlayer.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun setResizePreset(preset: ResizePreset) {
        _state.update { it.copy(resizePreset = preset) }
    }

    fun cycleResizePreset(): ResizePreset {
        val presets = ResizePreset.entries
        val next = presets[(_state.value.resizePreset.ordinal + 1) % presets.size]
        setResizePreset(next)
        return next
    }

    fun toggleMute() {
        if (exoPlayer.volume > 0f) {
            savedVolume = exoPlayer.volume
            exoPlayer.volume = 0f
            _state.update { it.copy(isMuted = true) }
        } else {
            exoPlayer.volume = savedVolume.coerceAtLeast(0.5f)
            _state.update { it.copy(isMuted = false) }
        }
    }

    fun selectVideoTrack(track: SelectableTrack) {
        val builder = trackSelector.buildUponParameters()
        if (track.isAuto) {
            builder.clearOverridesOfType(C.TRACK_TYPE_VIDEO)
        } else {
            val group = currentVideoGroups.getOrNull(track.groupIndex) ?: return
            builder.setOverrideForType(TrackSelectionOverride(group, listOf(track.trackIndex)))
        }
        trackSelector.setParameters(builder)
    }

    fun selectAudioTrack(track: SelectableTrack) {
        val builder = trackSelector.buildUponParameters()
        if (track.isAuto) {
            builder.clearOverridesOfType(C.TRACK_TYPE_AUDIO)
        } else {
            val group = currentAudioGroups.getOrNull(track.groupIndex) ?: return
            builder.setOverrideForType(TrackSelectionOverride(group, listOf(track.trackIndex)))
        }
        trackSelector.setParameters(builder)
    }

    fun selectSubtitleTrack(track: SelectableTrack) {
        val builder = trackSelector.buildUponParameters()
        if (track.isOff) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            builder.clearOverridesOfType(C.TRACK_TYPE_TEXT)
        } else {
            val group = currentTextGroups.getOrNull(track.groupIndex) ?: return
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setOverrideForType(TrackSelectionOverride(group, listOf(track.trackIndex)))
        }
        trackSelector.setParameters(builder)
    }

    fun pollProgress() {
        _state.update {
            it.copy(
                currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                durationMs = exoPlayer.duration.coerceAtLeast(0L),
                bufferedPositionMs = exoPlayer.bufferedPosition.coerceAtLeast(0L),
                isLive = exoPlayer.isCurrentMediaItemLive
            )
        }
    }

    fun stopPlayback() {
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        _state.update {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = null
            )
        }
    }

    fun release() {
        exoPlayer.removeListener(listener)
        exoPlayer.release()
    }

    private fun buildUniversalMediaSource(channel: ChannelEntity): MediaSource {
        val uri = Uri.parse(channel.streamUrl)
        val lower = channel.streamUrl.lowercase()
        val mediaItem = MediaItem.Builder().setUri(uri).build()

        if (lower.startsWith("rtsp://") || lower.startsWith("rtsps://")) {
            return RtspMediaSource.Factory()
                .setUserAgent(channel.userAgent.ifBlank { "LuminaStream/1.0" })
                .createMediaSource(mediaItem)
        }

        val headers = mutableMapOf<String, String>()
        if (channel.referer.isNotBlank()) {
            headers["Referer"] = channel.referer
        }

        val okHttpFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent(
                channel.userAgent.ifBlank {
                    "Mozilla/5.0 (Linux; Android 14) LuminaStream/1.0 ExoPlayer"
                }
            )
            .apply {
                if (headers.isNotEmpty()) {
                    setDefaultRequestProperties(headers)
                }
            }

        val dataSourceFactory = DefaultDataSource.Factory(context, okHttpFactory)
        val cleanPath = lower.substringBefore("?")

        return when {
            cleanPath.endsWith(".m3u8") || channel.protocolTag == "HLS" -> {
                HlsMediaSource.Factory(dataSourceFactory)
                    .setAllowChunklessPreparation(true)
                    .createMediaSource(mediaItem)
            }
            cleanPath.endsWith(".mpd") || channel.protocolTag == "DASH" -> {
                DashMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(mediaItem)
            }
            cleanPath.contains(".ism/manifest") || cleanPath.contains(".isml") || channel.protocolTag == "SS" -> {
                SsMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(mediaItem)
            }
            else -> {
                DefaultMediaSourceFactory(dataSourceFactory)
                    .createMediaSource(mediaItem)
            }
        }
    }

    private fun parseTracks(tracks: Tracks) {
        val vGroups = mutableListOf<TrackGroup>()
        val aGroups = mutableListOf<TrackGroup>()
        val tGroups = mutableListOf<TrackGroup>()

        val videoOptions = mutableListOf<SelectableTrack>()
        val audioOptions = mutableListOf<SelectableTrack>()
        val subtitleOptions = mutableListOf<SelectableTrack>()

        var detectedVideoCodec = ""
        var detectedAudioCodec = ""
        var detectedBitrateKbps = 0

        val hasManualVideoOverride = trackSelector.parameters.overrides.values.any {
            it.type == C.TRACK_TYPE_VIDEO
        }
        val isTextDisabled = trackSelector.parameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)

        videoOptions.add(
            SelectableTrack(
                id = "video_auto",
                label = "Auto (Adaptive)",
                groupIndex = -1,
                trackIndex = -1,
                isSelected = !hasManualVideoOverride,
                isAuto = true
            )
        )

        var anyTextSelected = false

        for (group in tracks.groups) {
            when (group.type) {
                C.TRACK_TYPE_VIDEO -> {
                    val gIdx = vGroups.size
                    vGroups.add(group.mediaTrackGroup)
                    for (tIdx in 0 until group.length) {
                        if (!group.isTrackSupported(tIdx)) continue
                        val format = group.getTrackFormat(tIdx)
                        val selected = group.isTrackSelected(tIdx)
                        if (selected) {
                            detectedVideoCodec = format.codecs ?: format.sampleMimeType.orEmpty()
                            if (format.bitrate > 0) detectedBitrateKbps = format.bitrate / 1000
                        }
                        val label = buildString {
                            if (format.height > 0) append("${format.height}p") else append("Video ${tIdx + 1}")
                            if (format.frameRate > 0f) append(" ${format.frameRate.toInt()}fps")
                            if (format.bitrate > 0) append(" • ${format.bitrate / 1000} kbps")
                        }
                        videoOptions.add(
                            SelectableTrack(
                                id = "v_${gIdx}_$tIdx",
                                label = label,
                                groupIndex = gIdx,
                                trackIndex = tIdx,
                                isSelected = hasManualVideoOverride && selected
                            )
                        )
                    }
                }

                C.TRACK_TYPE_AUDIO -> {
                    val gIdx = aGroups.size
                    aGroups.add(group.mediaTrackGroup)
                    for (tIdx in 0 until group.length) {
                        if (!group.isTrackSupported(tIdx)) continue
                        val format = group.getTrackFormat(tIdx)
                        val selected = group.isTrackSelected(tIdx)
                        if (selected) {
                            detectedAudioCodec = format.codecs ?: format.sampleMimeType.orEmpty()
                        }
                        val lang = format.language?.let { Locale(it).displayLanguage }
                            ?.takeIf { it.isNotBlank() && it != "und" }
                        val channels = when (format.channelCount) {
                            1 -> "Mono"
                            2 -> "Stereo"
                            6 -> "5.1"
                            8 -> "7.1"
                            else -> if (format.channelCount > 0) "${format.channelCount}ch" else ""
                        }
                        val label = listOfNotNull(
                            format.label?.takeIf { it.isNotBlank() } ?: lang ?: "Track ${audioOptions.size + 1}",
                            channels.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")

                        audioOptions.add(
                            SelectableTrack(
                                id = "a_${gIdx}_$tIdx",
                                label = label,
                                groupIndex = gIdx,
                                trackIndex = tIdx,
                                isSelected = selected
                            )
                        )
                    }
                }

                C.TRACK_TYPE_TEXT -> {
                    val gIdx = tGroups.size
                    tGroups.add(group.mediaTrackGroup)
                    for (tIdx in 0 until group.length) {
                        if (!group.isTrackSupported(tIdx)) continue
                        val format = group.getTrackFormat(tIdx)
                        val selected = !isTextDisabled && group.isTrackSelected(tIdx)
                        if (selected) anyTextSelected = true
                        val lang = format.language?.let { Locale(it).displayLanguage }
                            ?.takeIf { it.isNotBlank() && it != "und" }
                        val label = format.label?.takeIf { it.isNotBlank() } ?: lang ?: "Subtitle ${subtitleOptions.size + 1}"
                        subtitleOptions.add(
                            SelectableTrack(
                                id = "t_${gIdx}_$tIdx",
                                label = label,
                                groupIndex = gIdx,
                                trackIndex = tIdx,
                                isSelected = selected
                            )
                        )
                    }
                }
            }
        }

        val finalSubtitles = buildList {
            add(
                SelectableTrack(
                    id = "sub_off",
                    label = "Off",
                    groupIndex = -1,
                    trackIndex = -1,
                    isSelected = isTextDisabled || !anyTextSelected,
                    isOff = true
                )
            )
            addAll(subtitleOptions)
        }

        currentVideoGroups = vGroups
        currentAudioGroups = aGroups
        currentTextGroups = tGroups

        _state.update {
            it.copy(
                videoCodec = detectedVideoCodec,
                audioCodec = detectedAudioCodec,
                bitrateKbps = detectedBitrateKbps,
                videoTracks = videoOptions,
                audioTracks = audioOptions,
                subtitleTracks = finalSubtitles
            )
        }
    }
}
