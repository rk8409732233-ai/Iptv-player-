package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.ChannelEntity
import com.example.data.preferences.EqualizerPreset
import com.example.data.preferences.EqualizerSettings
import com.example.player.HardwareEqStatus
import com.example.player.PlayerUiState
import com.example.player.SelectableTrack
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidPrimaryButton
import com.example.ui.components.ProtocolBadge
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.DeepGlassNavy
import com.example.ui.theme.FrostedSilver
import com.example.ui.theme.IceWhite
import com.example.ui.theme.IridescentViolet
import com.example.ui.theme.LiquidCobalt
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LivePulseRed
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpecularWhite
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class ActivePlayerSheet {
    NONE, EQUALIZER, TRACKS, SPEED, SLEEP_TIMER, CHANNEL_GUIDE
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    exoPlayer: ExoPlayer,
    channel: ChannelEntity,
    queue: List<ChannelEntity>,
    playerState: PlayerUiState,
    eqSettings: EqualizerSettings,
    hardwareEqStatus: HardwareEqStatus,
    sleepTimerRemainingSec: Int?,
    isInPipMode: Boolean,
    onMinimize: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onJumpToLive: () -> Unit,
    onRetry: () -> Unit,
    onPreviousChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onSelectChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleMute: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSelectVideoTrack: (SelectableTrack) -> Unit,
    onSelectAudioTrack: (SelectableTrack) -> Unit,
    onSelectSubtitleTrack: (SelectableTrack) -> Unit,
    onEqToggle: (Boolean) -> Unit,
    onEqPreset: (EqualizerPreset) -> Unit,
    onEqBandChange: (Int, Float) -> Unit,
    onEqBassBoost: (Int) -> Unit,
    onEqVirtualizer: (Int) -> Unit,
    onEqReset: () -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onRequestPip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(ActivePlayerSheet.NONE) }

    // Gesture feedback HUD
    var gestureHudLabel by remember { mutableStateOf<String?>(null) }
    var gestureHudProgress by remember { mutableFloatStateOf(0f) }
    var gestureHudIsBrightness by remember { mutableStateOf(true) }
    var seekFeedbackText by remember { mutableStateOf<String?>(null) }

    // Auto-hide controls after 4.5s while playing
    LaunchedEffect(controlsVisible, playerState.isPlaying, activeSheet, isLocked) {
        if (controlsVisible && playerState.isPlaying && activeSheet == ActivePlayerSheet.NONE) {
            delay(4500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(seekFeedbackText) {
        if (seekFeedbackText != null) {
            delay(850L)
            seekFeedbackText = null
        }
    }

    // Restore orientation cleanly when leaving fullscreen player
    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    BackHandler {
        if (activeSheet != ActivePlayerSheet.NONE) {
            activeSheet = ActivePlayerSheet.NONE
        } else if (isLocked) {
            controlsVisible = true
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            onMinimize()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("fullscreen_video_player")
    ) {
        // Media3 Hardware-Accelerated PlayerView Surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    keepScreenOn = true
                    resizeMode = playerState.resizePreset.mode
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
                view.resizeMode = playerState.resizePreset.mode
            },
            modifier = Modifier.fillMaxSize()
        )

        // Gesture Interceptor Layer (Tap, Double-Tap Seek, Brightness Left, Volume Right)
        if (!isInPipMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isLocked) {
                        detectTapGestures(
                            onTap = {
                                controlsVisible = !controlsVisible
                            },
                            onDoubleTap = { offset ->
                                if (isLocked) return@detectTapGestures
                                if (offset.x < size.width / 2f) {
                                    onSeekBy(-10_000L)
                                    seekFeedbackText = "-10s"
                                } else {
                                    onSeekBy(10_000L)
                                    seekFeedbackText = "+10s"
                                }
                            }
                        )
                    }
                    .pointerInput(isLocked) {
                        if (isLocked) return@pointerInput
                        var dragAccumulator = 0f
                        var isLeftSide = true
                        var currentBrightness = 0.5f
                        var currentVolFraction = 0.5f

                        detectVerticalDragGestures(
                            onDragStart = { startOffset ->
                                isLeftSide = startOffset.x < size.width / 2f
                                dragAccumulator = 0f
                                if (isLeftSide) {
                                    val attr = activity?.window?.attributes?.screenBrightness ?: -1f
                                    currentBrightness = if (attr in 0f..1f) attr else 0.5f
                                } else {
                                    val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                    currentVolFraction = curVol.toFloat() / maxVol.toFloat()
                                }
                            },
                            onVerticalDrag = { _, dragAmount ->
                                val deltaFraction = -dragAmount / (size.height.coerceAtLeast(1) * 0.65f)
                                dragAccumulator += deltaFraction
                                if (isLeftSide) {
                                    val next = (currentBrightness + dragAccumulator).coerceIn(0.05f, 1f)
                                    activity?.window?.let { win ->
                                        val lp = win.attributes
                                        lp.screenBrightness = next
                                        win.attributes = lp
                                    }
                                    gestureHudIsBrightness = true
                                    gestureHudProgress = next
                                    gestureHudLabel = "Brightness ${(next * 100).roundToInt()}%"
                                } else {
                                    val next = (currentVolFraction + dragAccumulator).coerceIn(0f, 1f)
                                    val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    val targetVol = (next * maxVol).roundToInt().coerceIn(0, maxVol)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                    gestureHudIsBrightness = false
                                    gestureHudProgress = next
                                    gestureHudLabel = "Volume ${(next * 100).roundToInt()}%"
                                }
                            },
                            onDragEnd = { gestureHudLabel = null },
                            onDragCancel = { gestureHudLabel = null }
                        )
                    }
            )
        }

        // Buffering Indicator
        if (playerState.isBuffering && playerState.errorMessage == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(DeepGlassNavy.copy(alpha = 0.72f))
                    .border(1.dp, LiquidCyan.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = LiquidCyan,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        // Error Glass Card with Retry
        if (playerState.errorMessage != null && !isInPipMode) {
            LiquidGlassCard(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                cornerRadius = 24.dp,
                elevated = true,
                highlightAccent = LivePulseRed,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = LivePulseRed,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Stream Playback Error",
                        style = MaterialTheme.typography.titleLarge,
                        color = IceWhite
                    )
                    Text(
                        text = playerState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = FrostedSilver,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    LiquidPrimaryButton(
                        text = stringResource(R.string.player_retry),
                        icon = Icons.Rounded.Refresh,
                        onClick = onRetry,
                        modifier = Modifier.testTag("player_retry_button")
                    )
                }
            }
        }

        // Gesture Brightness / Volume Glass Pill
        AnimatedVisibility(
            visible = gestureHudLabel != null && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 74.dp)
        ) {
            LiquidGlassCard(
                cornerRadius = 50.dp,
                elevated = true,
                highlightAccent = LiquidCyan,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (gestureHudIsBrightness) Icons.Rounded.Brightness6 else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = LiquidCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = gestureHudLabel.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = IceWhite
                    )
                }
            }
        }

        // Double-Tap Seek Feedback Badge
        AnimatedVisibility(
            visible = seekFeedbackText != null && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(DeepGlassNavy.copy(alpha = 0.8f))
                    .border(1.dp, LiquidCyan.copy(alpha = 0.65f), RoundedCornerShape(50))
                    .padding(horizontal = 22.dp, vertical = 12.dp)
            ) {
                Text(
                    text = seekFeedbackText.orEmpty(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = LiquidCyan
                )
            }
        }

        // Stream Diagnostics Floating Card
        AnimatedVisibility(
            visible = showDiagnostics && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 74.dp)
        ) {
            StreamDiagnosticsCard(
                channel = channel,
                playerState = playerState,
                hardwareEqStatus = hardwareEqStatus,
                onClose = { showDiagnostics = false }
            )
        }

        // Main Liquid Glass HUD Controls
        AnimatedVisibility(
            visible = controlsVisible && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            if (isLocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(20.dp),
                    contentAlignment = Alignment.TopEnd
                ) {
                    LiquidGlassCard(
                        cornerRadius = 50.dp,
                        elevated = true,
                        highlightAccent = LiquidCyan,
                        onClick = { isLocked = false },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("player_unlock_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = stringResource(R.string.player_unlock_screen),
                                tint = LiquidCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.player_unlock_screen),
                                style = MaterialTheme.typography.labelLarge,
                                color = IceWhite
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianVoid.copy(alpha = 0.78f),
                                    Color.Transparent,
                                    Color.Transparent,
                                    ObsidianVoid.copy(alpha = 0.88f)
                                )
                            )
                        )
                ) {
                    // TOP BAR
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassCircleIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            onClick = {
                                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                                onMinimize()
                            },
                            modifier = Modifier.testTag("player_back_button")
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = IceWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (playerState.isLive) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(LivePulseRed)
                                    )
                                    Text(
                                        text = stringResource(R.string.player_live),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LivePulseRed
                                    )
                                }
                                ProtocolBadge(protocol = channel.protocolTag)
                                if (playerState.videoHeight > 0) {
                                    Text(
                                        text = "${playerState.videoHeight}p",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AuroraMint
                                    )
                                }
                            }
                        }

                        GlassCircleIconButton(
                            icon = if (channel.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(R.string.favorite_toggle),
                            tint = if (channel.isFavorite) LivePulseRed else IceWhite,
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("player_favorite_button")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        GlassCircleIconButton(
                            icon = Icons.Rounded.Info,
                            contentDescription = stringResource(R.string.player_stream_info),
                            tint = if (showDiagnostics) LiquidCyan else IceWhite,
                            onClick = { showDiagnostics = !showDiagnostics },
                            modifier = Modifier.testTag("player_diagnostics_button")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        GlassCircleIconButton(
                            icon = Icons.Rounded.PictureInPictureAlt,
                            contentDescription = stringResource(R.string.player_pip),
                            onClick = onRequestPip,
                            modifier = Modifier.testTag("player_pip_button")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        GlassCircleIconButton(
                            icon = Icons.Rounded.ScreenRotation,
                            contentDescription = "Toggle Orientation",
                            tint = if (isLandscape) LiquidCyan else IceWhite,
                            onClick = {
                                isLandscape = !isLandscape
                                activity?.requestedOrientation = if (isLandscape) {
                                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                } else {
                                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                }
                            },
                            modifier = Modifier.testTag("player_rotate_button")
                        )
                    }

                    // CENTER TRANSPORT CONTROLS
                    if (playerState.errorMessage == null) {
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (queue.size > 1) {
                                GlassCircleIconButton(
                                    icon = Icons.Rounded.SkipPrevious,
                                    contentDescription = stringResource(R.string.player_previous_channel),
                                    onClick = onPreviousChannel,
                                    modifier = Modifier.testTag("player_prev_channel")
                                )
                            }
                            GlassCircleIconButton(
                                icon = Icons.Rounded.Replay10,
                                contentDescription = "Rewind 10 seconds",
                                onClick = {
                                    onSeekBy(-10_000L)
                                    seekFeedbackText = "-10s"
                                },
                                modifier = Modifier.testTag("player_rewind_10")
                            )

                            // Primary Liquid Glass Play/Pause Orb
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                LiquidCyan.copy(alpha = 0.85f),
                                                LiquidCobalt.copy(alpha = 0.88f)
                                            )
                                        )
                                    )
                                    .border(1.5.dp, SpecularWhite.copy(alpha = 0.65f), CircleShape)
                                    .clickable(onClick = onTogglePlayPause)
                                    .testTag("player_play_pause_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                    tint = ObsidianVoid,
                                    modifier = Modifier.size(36.dp)
                                )
                            }

                            GlassCircleIconButton(
                                icon = Icons.Rounded.Forward10,
                                contentDescription = "Forward 10 seconds",
                                onClick = {
                                    onSeekBy(10_000L)
                                    seekFeedbackText = "+10s"
                                },
                                modifier = Modifier.testTag("player_forward_10")
                            )
                            if (queue.size > 1) {
                                GlassCircleIconButton(
                                    icon = Icons.Rounded.SkipNext,
                                    contentDescription = stringResource(R.string.player_next_channel),
                                    onClick = onNextChannel,
                                    modifier = Modifier.testTag("player_next_channel")
                                )
                            }
                        }
                    }

                    // BOTTOM TIMELINE + ADVANCED PRO ACTION STRIP
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Timeline / Live Indicator Bar
                        if (playerState.isLive && playerState.durationMs <= 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(LivePulseRed.copy(alpha = 0.22f))
                                        .border(1.dp, LivePulseRed.copy(alpha = 0.6f), RoundedCornerShape(50))
                                        .clickable(onClick = onJumpToLive)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(LivePulseRed)
                                    )
                                    Text(
                                        text = "LIVE BROADCAST • SYNC EDGE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IceWhite
                                    )
                                }
                                Text(
                                    text = "${playerState.resizePreset.label} • ${playerState.playbackSpeed}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FrostedSilver
                                )
                            }
                        } else {
                            val dur = playerState.durationMs.coerceAtLeast(1L)
                            val pos = playerState.currentPositionMs.coerceIn(0L, dur)
                            Column {
                                Slider(
                                    value = pos.toFloat(),
                                    onValueChange = { onSeekTo(it.toLong()) },
                                    valueRange = 0f..dur.toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = LiquidCyan,
                                        activeTrackColor = LiquidCyan,
                                        inactiveTrackColor = SpecularWhite.copy(alpha = 0.22f)
                                    ),
                                    modifier = Modifier.testTag("player_seek_slider")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = formatDurationMs(pos),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = IceWhite
                                    )
                                    Text(
                                        text = formatDurationMs(dur),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = FrostedSilver
                                    )
                                }
                            }
                        }

                        // Scrollable Liquid Glass Pro-Controls Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PlayerGlassChip(
                                label = if (eqSettings.enabled) "EQ: ${eqSettings.presetName}" else "EQ Off",
                                icon = Icons.Rounded.Equalizer,
                                highlighted = eqSettings.enabled,
                                onClick = { activeSheet = ActivePlayerSheet.EQUALIZER },
                                modifier = Modifier.testTag("player_eq_button")
                            )
                            PlayerGlassChip(
                                label = "Tracks",
                                icon = Icons.Rounded.Tune,
                                onClick = { activeSheet = ActivePlayerSheet.TRACKS },
                                modifier = Modifier.testTag("player_tracks_button")
                            )
                            PlayerGlassChip(
                                label = playerState.resizePreset.label,
                                icon = Icons.Rounded.AspectRatio,
                                onClick = onCycleAspectRatio,
                                modifier = Modifier.testTag("player_aspect_button")
                            )
                            PlayerGlassChip(
                                label = "${playerState.playbackSpeed}x",
                                icon = Icons.Rounded.Speed,
                                highlighted = playerState.playbackSpeed != 1.0f,
                                onClick = { activeSheet = ActivePlayerSheet.SPEED },
                                modifier = Modifier.testTag("player_speed_button")
                            )
                            if (queue.size > 1) {
                                PlayerGlassChip(
                                    label = "Guide",
                                    icon = Icons.Rounded.List,
                                    onClick = { activeSheet = ActivePlayerSheet.CHANNEL_GUIDE },
                                    modifier = Modifier.testTag("player_guide_button")
                                )
                            }
                            PlayerGlassChip(
                                label = sleepTimerRemainingSec?.let { "${it / 60}m" } ?: "Sleep",
                                icon = Icons.Rounded.Bedtime,
                                highlighted = sleepTimerRemainingSec != null,
                                accent = IridescentViolet,
                                onClick = { activeSheet = ActivePlayerSheet.SLEEP_TIMER },
                                modifier = Modifier.testTag("player_sleep_button")
                            )
                            PlayerGlassChip(
                                label = if (playerState.isMuted) "Muted" else "Audio",
                                icon = if (playerState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                highlighted = playerState.isMuted,
                                onClick = onToggleMute,
                                modifier = Modifier.testTag("player_mute_button")
                            )
                            PlayerGlassChip(
                                label = "Lock",
                                icon = Icons.Rounded.Lock,
                                onClick = { isLocked = true },
                                modifier = Modifier.testTag("player_lock_button")
                            )
                        }
                    }
                }
            }
        }
    }

    // Bottom Sheets inside Player
    when (activeSheet) {
        ActivePlayerSheet.EQUALIZER -> {
            PlayerEqualizerSheet(
                eqSettings = eqSettings,
                hardwareStatus = hardwareEqStatus,
                onDismiss = { activeSheet = ActivePlayerSheet.NONE },
                onToggleEnabled = onEqToggle,
                onSelectPreset = onEqPreset,
                onBandChange = onEqBandChange,
                onBassBoostChange = onEqBassBoost,
                onVirtualizerChange = onEqVirtualizer,
                onResetFlat = onEqReset
            )
        }
        ActivePlayerSheet.TRACKS -> {
            TrackSelectionSheet(
                playerState = playerState,
                onSelectVideo = onSelectVideoTrack,
                onSelectAudio = onSelectAudioTrack,
                onSelectSubtitle = onSelectSubtitleTrack,
                onDismiss = { activeSheet = ActivePlayerSheet.NONE }
            )
        }
        ActivePlayerSheet.SPEED -> {
            PlaybackSpeedSheet(
                currentSpeed = playerState.playbackSpeed,
                onSelectSpeed = onSetSpeed,
                onDismiss = { activeSheet = ActivePlayerSheet.NONE }
            )
        }
        ActivePlayerSheet.SLEEP_TIMER -> {
            SleepTimerSheet(
                remainingSeconds = sleepTimerRemainingSec,
                onSelectMinutes = onSetSleepTimer,
                onDismiss = { activeSheet = ActivePlayerSheet.NONE }
            )
        }
        ActivePlayerSheet.CHANNEL_GUIDE -> {
            PlayerChannelGuideSheet(
                queue = queue,
                activeChannelId = channel.id,
                onSelectChannel = onSelectChannel,
                onDismiss = { activeSheet = ActivePlayerSheet.NONE }
            )
        }
        ActivePlayerSheet.NONE -> Unit
    }
}

@Composable
private fun GlassCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = IceWhite
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(DeepGlassNavy.copy(alpha = 0.62f))
            .border(1.dp, SpecularWhite.copy(alpha = 0.24f), CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun PlayerGlassChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    accent: Color = LiquidCyan
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(
                if (highlighted) accent.copy(alpha = 0.24f) else DeepGlassNavy.copy(alpha = 0.68f)
            )
            .border(
                1.dp,
                if (highlighted) accent.copy(alpha = 0.7f) else SpecularWhite.copy(alpha = 0.22f),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) accent else IceWhite,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = IceWhite
        )
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
