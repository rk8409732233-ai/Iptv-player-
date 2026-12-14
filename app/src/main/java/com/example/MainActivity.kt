package com.example

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainTab
import com.example.ui.MainViewModel
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassBottomBar
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.MiniPlayerGlassBar
import com.example.ui.player.VideoPlayerScreen
import com.example.ui.screens.ChannelsScreen
import com.example.ui.screens.DirectStreamScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.DeepGlassNavy
import com.example.ui.theme.FrostedSilver
import com.example.ui.theme.IceWhite
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LivePulseRed
import com.example.ui.theme.LuminaStreamTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var isInPipMode by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            LuminaStreamTheme {
                LuminaStreamApp(
                    viewModel = viewModel,
                    isInPipMode = isInPipMode,
                    onFullscreenChanged = { fullscreen ->
                        setImmersiveSystemBars(fullscreen)
                    },
                    onRequestPip = {
                        enterPipIfSupported()
                    }
                )
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (viewModel.uiState.value.isPlayerFullscreen && viewModel.playerState.value.isPlaying) {
            enterPipIfSupported()
        }
    }

    private fun enterPipIfSupported() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val state = viewModel.playerState.value
                val ratio = if (state.videoWidth > 0 && state.videoHeight > 0) {
                    val w = state.videoWidth.coerceAtMost(239)
                    val h = (state.videoHeight.toFloat() / state.videoWidth * w).toInt().coerceIn(100, 239)
                    Rational(w, h)
                } else {
                    Rational(16, 9)
                }
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(ratio)
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }

    private fun setImmersiveSystemBars(immersive: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (immersive) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
private fun LuminaStreamApp(
    viewModel: MainViewModel,
    isInPipMode: Boolean,
    onFullscreenChanged: (Boolean) -> Unit,
    onRequestPip: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val allChannels by viewModel.allChannels.collectAsStateWithLifecycle()
    val favoriteChannels by viewModel.favoriteChannels.collectAsStateWithLifecycle()
    val recentChannels by viewModel.recentChannels.collectAsStateWithLifecycle()
    val filteredChannels by viewModel.filteredChannels.collectAsStateWithLifecycle()
    val availableGroups by viewModel.availableGroups.collectAsStateWithLifecycle()
    val eqSettings by viewModel.eqSettings.collectAsStateWithLifecycle()
    val hardwareEqStatus by viewModel.hardwareEqStatus.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isPlayerFullscreen) {
        onFullscreenChanged(uiState.isPlayerFullscreen)
    }

    // Auto-dismiss feedback banners after 4 seconds
    LaunchedEffect(uiState.statusBanner, uiState.errorBanner) {
        if (uiState.statusBanner != null || uiState.errorBanner != null) {
            delay(4000L)
            viewModel.clearBanners()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Main Liquid Glass App Shell
        LiquidGlassBackdrop {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 700.dp
                val hasMiniPlayer = uiState.activeChannel != null && !uiState.isPlayerFullscreen
                val bottomPadding = PaddingValues(
                    bottom = when {
                        isWideScreen && hasMiniPlayer -> 96.dp
                        isWideScreen -> 24.dp
                        hasMiniPlayer -> 168.dp
                        else -> 98.dp
                    }
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWideScreen) {
                        AdaptiveGlassNavRail(
                            selectedTab = uiState.selectedTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .statusBarsPadding(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 860.dp)
                        ) {
                            when (uiState.selectedTab) {
                                MainTab.PLAYLISTS -> PlaylistsScreen(
                                    playlists = playlists,
                                    totalChannelCount = allChannels.size,
                                    favoriteCount = favoriteChannels.size,
                                    isImporting = uiState.isImporting,
                                    bottomContentPadding = bottomPadding,
                                    onImportRemote = viewModel::importRemotePlaylist,
                                    onImportLocalUri = viewModel::importLocalFile,
                                    onLoadPublicTestStreams = viewModel::loadPublicTestStreams,
                                    onOpenPlaylist = viewModel::openPlaylistChannels,
                                    onRefreshPlaylist = viewModel::refreshPlaylist,
                                    onDeletePlaylist = viewModel::deletePlaylist
                                )

                                MainTab.CHANNELS -> ChannelsScreen(
                                    channels = filteredChannels,
                                    playlists = playlists,
                                    selectedPlaylistId = uiState.selectedPlaylistId,
                                    availableGroups = availableGroups,
                                    selectedGroup = uiState.selectedGroup,
                                    filterMode = uiState.channelFilterMode,
                                    searchQuery = uiState.searchQuery,
                                    activeChannelId = uiState.activeChannel?.id,
                                    bottomContentPadding = bottomPadding,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onSelectPlaylistFilter = { plId ->
                                        viewModel.openPlaylistChannels(plId)
                                    },
                                    onSelectFilterMode = viewModel::setChannelFilterMode,
                                    onSelectGroup = viewModel::setSelectedGroup,
                                    onPlayChannel = { ch -> viewModel.playChannel(ch, filteredChannels) },
                                    onToggleFavorite = viewModel::toggleFavorite
                                )

                                MainTab.STREAM -> DirectStreamScreen(
                                    recentChannels = recentChannels,
                                    bottomContentPadding = bottomPadding,
                                    onPlayDirectStream = viewModel::playDirectStream,
                                    onPlayChannel = { ch -> viewModel.playChannel(ch, recentChannels) }
                                )

                                MainTab.EQUALIZER -> EqualizerScreen(
                                    eqSettings = eqSettings,
                                    hardwareStatus = hardwareEqStatus,
                                    bottomContentPadding = bottomPadding,
                                    onToggleEnabled = viewModel::setEqualizerEnabled,
                                    onSelectPreset = viewModel::applyEqualizerPreset,
                                    onBandChange = viewModel::setEqualizerBand,
                                    onBassBoostChange = viewModel::setBassBoost,
                                    onVirtualizerChange = viewModel::setVirtualizer,
                                    onResetFlat = viewModel::resetEqualizerFlat
                                )
                            }
                        }

                        // Floating Status / Error Toast Glass Pill
                        val bannerText = uiState.errorBanner ?: uiState.statusBanner
                        val isError = uiState.errorBanner != null
                        androidx.compose.animation.AnimatedVisibility(
                            visible = bannerText != null,
                            enter = fadeIn() + slideInVertically { -it },
                            exit = fadeOut() + slideOutVertically { -it },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            LiquidGlassCard(
                                cornerRadius = 20.dp,
                                elevated = true,
                                highlightAccent = if (isError) LivePulseRed else AuroraMint,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isError) LivePulseRed else AuroraMint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = bannerText.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = IceWhite,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = viewModel::clearBanners,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.close),
                                            tint = FrostedSilver,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Mini-Player + Bottom Liquid Glass Dock (Compact/Portrait screens)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    AnimatedVisibility(
                        visible = hasMiniPlayer,
                        enter = fadeIn() + slideInVertically { it },
                        exit = fadeOut() + slideOutVertically { it }
                    ) {
                        uiState.activeChannel?.let { active ->
                            Column {
                                MiniPlayerGlassBar(
                                    channel = active,
                                    isPlaying = playerState.isPlaying,
                                    isLive = playerState.isLive,
                                    onExpand = viewModel::expandPlayer,
                                    onTogglePlayPause = viewModel.playerEngine::togglePlayPause,
                                    onClose = viewModel::closePlayer
                                )
                                Spacer(modifier = Modifier.height(if (isWideScreen) 16.dp else 4.dp))
                            }
                        }
                    }

                    if (!isWideScreen) {
                        LiquidGlassBottomBar(
                            selectedTab = uiState.selectedTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                }
            }
        }

        // Fullscreen Hardware Video Player Overlay
        AnimatedVisibility(
            visible = uiState.isPlayerFullscreen && uiState.activeChannel != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            uiState.activeChannel?.let { channel ->
                VideoPlayerScreen(
                    exoPlayer = viewModel.playerEngine.exoPlayer,
                    channel = channel,
                    queue = uiState.playbackQueue,
                    playerState = playerState,
                    eqSettings = eqSettings,
                    hardwareEqStatus = hardwareEqStatus,
                    sleepTimerRemainingSec = uiState.sleepTimerRemainingSec,
                    isInPipMode = isInPipMode,
                    onMinimize = viewModel::minimizePlayer,
                    onTogglePlayPause = viewModel.playerEngine::togglePlayPause,
                    onSeekTo = viewModel.playerEngine::seekTo,
                    onSeekBy = viewModel.playerEngine::seekBy,
                    onJumpToLive = viewModel.playerEngine::jumpToLiveEdge,
                    onRetry = viewModel.playerEngine::retryCurrentStream,
                    onPreviousChannel = viewModel::playPreviousChannel,
                    onNextChannel = viewModel::playNextChannel,
                    onSelectChannel = { ch -> viewModel.playChannel(ch, uiState.playbackQueue) },
                    onToggleFavorite = { viewModel.toggleFavorite(channel) },
                    onToggleMute = viewModel.playerEngine::toggleMute,
                    onCycleAspectRatio = { viewModel.cycleResizePreset() },
                    onSetSpeed = viewModel::setPlaybackSpeed,
                    onSelectVideoTrack = viewModel::selectVideoTrack,
                    onSelectAudioTrack = viewModel::selectAudioTrack,
                    onSelectSubtitleTrack = viewModel::selectSubtitleTrack,
                    onEqToggle = viewModel::setEqualizerEnabled,
                    onEqPreset = viewModel::applyEqualizerPreset,
                    onEqBandChange = viewModel::setEqualizerBand,
                    onEqBassBoost = viewModel::setBassBoost,
                    onEqVirtualizer = viewModel::setVirtualizer,
                    onEqReset = viewModel::resetEqualizerFlat,
                    onSetSleepTimer = viewModel::setSleepTimerMinutes,
                    onRequestPip = onRequestPip
                )
            }
        }
    }
}

@Composable
private fun AdaptiveGlassNavRail(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val items = listOf(
        Triple(MainTab.PLAYLISTS, stringResource(R.string.nav_playlists), Icons.Rounded.PlaylistPlay),
        Triple(MainTab.CHANNELS, stringResource(R.string.nav_channels), Icons.Rounded.LiveTv),
        Triple(MainTab.STREAM, stringResource(R.string.nav_direct_stream), Icons.Rounded.Podcasts),
        Triple(MainTab.EQUALIZER, stringResource(R.string.nav_equalizer), Icons.Rounded.Equalizer)
    )
    NavigationRail(
        containerColor = DeepGlassNavy.copy(alpha = 0.85f),
        contentColor = IceWhite,
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        items.forEach { (tab, label, icon) ->
            NavigationRailItem(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = { Text(text = label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = LiquidCyan,
                    selectedTextColor = IceWhite,
                    indicatorColor = LiquidCyan.copy(alpha = 0.2f),
                    unselectedIconColor = FrostedSilver,
                    unselectedTextColor = FrostedSilver
                )
            )
        }
    }
}
