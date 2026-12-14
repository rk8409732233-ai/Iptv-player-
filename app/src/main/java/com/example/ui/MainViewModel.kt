package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.ChannelEntity
import com.example.data.model.PlaylistEntity
import com.example.data.preferences.BUILT_IN_EQ_PRESETS
import com.example.data.preferences.EqualizerPreset
import com.example.data.preferences.EqualizerPreferencesRepository
import com.example.data.preferences.EqualizerSettings
import com.example.data.repository.IptvRepository
import com.example.player.AudioEqualizerController
import com.example.player.HardwareEqStatus
import com.example.player.PlayerUiState
import com.example.player.ResizePreset
import com.example.player.SelectableTrack
import com.example.player.StreamPlayerEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class MainTab {
    PLAYLISTS,
    CHANNELS,
    STREAM,
    EQUALIZER
}

enum class ChannelFilterMode {
    ALL,
    FAVORITES,
    RECENT
}

data class AppUiState(
    val selectedTab: MainTab = MainTab.PLAYLISTS,
    val selectedPlaylistId: Long? = null,
    val selectedGroup: String = "All",
    val channelFilterMode: ChannelFilterMode = ChannelFilterMode.ALL,
    val searchQuery: String = "",
    val isImporting: Boolean = false,
    val statusBanner: String? = null,
    val errorBanner: String? = null,
    val activeChannel: ChannelEntity? = null,
    val playbackQueue: List<ChannelEntity> = emptyList(),
    val isPlayerFullscreen: Boolean = false,
    val sleepTimerRemainingSec: Int? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val repository = IptvRepository(application, database.iptvDao())
    private val eqPrefs = EqualizerPreferencesRepository(application)

    val equalizerController = AudioEqualizerController()
    val playerEngine = StreamPlayerEngine(application, repository.okHttpClient, equalizerController)

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    val playlists: StateFlow<List<PlaylistEntity>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allChannels: StateFlow<List<ChannelEntity>> = repository.allChannels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteChannels: StateFlow<List<ChannelEntity>> = repository.favoriteChannels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentChannels: StateFlow<List<ChannelEntity>> = repository.recentChannels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val eqSettings: StateFlow<EqualizerSettings> = eqPrefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EqualizerSettings())

    val hardwareEqStatus: StateFlow<HardwareEqStatus> = equalizerController.hardwareStatus
    val playerState: StateFlow<PlayerUiState> = playerEngine.state

    val availableGroups: StateFlow<List<String>> = combine(
        allChannels,
        uiState
    ) { channels, state ->
        val scoped = if (state.selectedPlaylistId != null) {
            channels.filter { it.playlistId == state.selectedPlaylistId }
        } else {
            channels
        }
        val groups = scoped.map { it.groupTitle.ifBlank { "General" } }.distinct().sorted()
        listOf("All") + groups
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("All"))

    val filteredChannels: StateFlow<List<ChannelEntity>> = combine(
        allChannels,
        recentChannels,
        uiState
    ) { channels, recents, state ->
        val base = when (state.channelFilterMode) {
            ChannelFilterMode.ALL -> channels
            ChannelFilterMode.FAVORITES -> channels.filter { it.isFavorite }
            ChannelFilterMode.RECENT -> recents
        }
        val byPlaylist = if (state.selectedPlaylistId != null) {
            base.filter { it.playlistId == state.selectedPlaylistId }
        } else {
            base
        }
        val byGroup = if (state.selectedGroup != "All") {
            byPlaylist.filter { it.groupTitle.equals(state.selectedGroup, ignoreCase = true) }
        } else {
            byPlaylist
        }
        val q = state.searchQuery.trim()
        if (q.isEmpty()) {
            byGroup
        } else {
            byGroup.filter { ch ->
                ch.name.contains(q, ignoreCase = true) ||
                    ch.groupTitle.contains(q, ignoreCase = true) ||
                    ch.protocolTag.contains(q, ignoreCase = true) ||
                    ch.streamUrl.contains(q, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var sleepTimerJob: Job? = null

    init {
        viewModelScope.launch {
            eqPrefs.settingsFlow.collect { settings ->
                equalizerController.applySettings(settings)
                playerEngine.setPlaybackSpeed(settings.playbackSpeed)
                val resize = ResizePreset.entries.getOrElse(settings.resizeModeIndex) { ResizePreset.FIT }
                playerEngine.setResizePreset(resize)
            }
        }

        // Poll player playback position smoothly while playing
        viewModelScope.launch {
            while (isActive) {
                if (_uiState.value.activeChannel != null) {
                    playerEngine.pollProgress()
                }
                delay(500L)
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun openPlaylistChannels(playlistId: Long?) {
        _uiState.update {
            it.copy(
                selectedPlaylistId = playlistId,
                selectedGroup = "All",
                channelFilterMode = ChannelFilterMode.ALL,
                selectedTab = MainTab.CHANNELS
            )
        }
    }

    fun setChannelFilterMode(mode: ChannelFilterMode) {
        _uiState.update { it.copy(channelFilterMode = mode) }
    }

    fun setSelectedGroup(group: String) {
        _uiState.update { it.copy(selectedGroup = group) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearBanners() {
        _uiState.update { it.copy(statusBanner = null, errorBanner = null) }
    }

    fun importRemotePlaylist(
        name: String,
        url: String,
        userAgent: String = "",
        referer: String = ""
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, errorBanner = null, statusBanner = null) }
            val result = repository.importRemotePlaylist(name, url, userAgent, referer)
            result.onSuccess { playlist ->
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        statusBanner = "Imported \"${playlist.name}\" (${playlist.channelCount} streams)",
                        selectedPlaylistId = playlist.id,
                        selectedGroup = "All",
                        selectedTab = MainTab.CHANNELS
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        errorBanner = err.localizedMessage ?: "Failed to import playlist"
                    )
                }
            }
        }
    }

    fun importLocalFile(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, errorBanner = null, statusBanner = null) }
            val result = repository.importLocalM3uUri(uri)
            result.onSuccess { playlist ->
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        statusBanner = "Imported \"${playlist.name}\" (${playlist.channelCount} streams)",
                        selectedPlaylistId = playlist.id,
                        selectedGroup = "All",
                        selectedTab = MainTab.CHANNELS
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        errorBanner = err.localizedMessage ?: "Failed to read M3U/M3U8 file"
                    )
                }
            }
        }
    }

    fun loadPublicTestStreams() {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, errorBanner = null, statusBanner = null) }
            val result = repository.importPublicTestStreams()
            result.onSuccess { playlist ->
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        statusBanner = "Loaded ${playlist.channelCount} public HLS/DASH test streams",
                        selectedPlaylistId = playlist.id,
                        selectedGroup = "All",
                        selectedTab = MainTab.CHANNELS
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        errorBanner = err.localizedMessage ?: "Could not load test streams"
                    )
                }
            }
        }
    }

    fun refreshPlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, errorBanner = null, statusBanner = null) }
            val result = repository.refreshPlaylist(playlist)
            result.onSuccess { updated ->
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        statusBanner = "Refreshed \"${updated.name}\" (${updated.channelCount} streams)"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        errorBanner = err.localizedMessage ?: "Refresh failed"
                    )
                }
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            _uiState.update {
                if (it.selectedPlaylistId == playlistId) {
                    it.copy(selectedPlaylistId = null, selectedGroup = "All")
                } else {
                    it
                }
            }
        }
    }

    fun toggleFavorite(channel: ChannelEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(channel)
            _uiState.update { state ->
                val updatedActive = if (state.activeChannel?.id == channel.id) {
                    state.activeChannel.copy(isFavorite = !channel.isFavorite)
                } else {
                    state.activeChannel
                }
                state.copy(activeChannel = updatedActive)
            }
        }
    }

    fun playChannel(channel: ChannelEntity, queue: List<ChannelEntity> = filteredChannels.value) {
        val effectiveQueue = if (queue.any { it.id == channel.id }) queue else listOf(channel) + queue
        _uiState.update {
            it.copy(
                activeChannel = channel,
                playbackQueue = effectiveQueue,
                isPlayerFullscreen = true
            )
        }
        playerEngine.playChannel(channel)
        viewModelScope.launch {
            if (channel.id > 0L) {
                repository.markChannelPlayed(channel.id)
            }
        }
    }

    fun playDirectStream(url: String, title: String, userAgent: String, referer: String) {
        if (url.isBlank()) {
            _uiState.update { it.copy(errorBanner = "Enter an IP, M3U8, DASH, RTSP, or HTTP stream URL.") }
            return
        }
        viewModelScope.launch {
            val saved = repository.upsertDirectStream(url, title, userAgent, referer)
            playChannel(saved, listOf(saved) + recentChannels.value)
        }
    }

    fun playNextChannel() {
        val state = _uiState.value
        val active = state.activeChannel ?: return
        val queue = state.playbackQueue
        if (queue.size <= 1) return
        val idx = queue.indexOfFirst { it.id == active.id }
        val next = queue[(idx + 1) % queue.size]
        playChannel(next, queue)
    }

    fun playPreviousChannel() {
        val state = _uiState.value
        val active = state.activeChannel ?: return
        val queue = state.playbackQueue
        if (queue.size <= 1) return
        val idx = queue.indexOfFirst { it.id == active.id }
        val prev = queue[if (idx <= 0) queue.lastIndex else idx - 1]
        playChannel(prev, queue)
    }

    fun minimizePlayer() {
        _uiState.update { it.copy(isPlayerFullscreen = false) }
    }

    fun expandPlayer() {
        if (_uiState.value.activeChannel != null) {
            _uiState.update { it.copy(isPlayerFullscreen = true) }
        }
    }

    fun closePlayer() {
        playerEngine.stopPlayback()
        cancelSleepTimer()
        _uiState.update {
            it.copy(
                activeChannel = null,
                isPlayerFullscreen = false
            )
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        playerEngine.setPlaybackSpeed(speed)
        viewModelScope.launch {
            eqPrefs.updatePlaybackPreferences(speed, playerEngine.state.value.resizePreset.ordinal)
        }
    }

    fun cycleResizePreset(): ResizePreset {
        val next = playerEngine.cycleResizePreset()
        viewModelScope.launch {
            eqPrefs.updatePlaybackPreferences(playerEngine.state.value.playbackSpeed, next.ordinal)
        }
        return next
    }

    fun selectVideoTrack(track: SelectableTrack) = playerEngine.selectVideoTrack(track)
    fun selectAudioTrack(track: SelectableTrack) = playerEngine.selectAudioTrack(track)
    fun selectSubtitleTrack(track: SelectableTrack) = playerEngine.selectSubtitleTrack(track)

    // --- Equalizer Controls ---

    fun setEqualizerEnabled(enabled: Boolean) {
        val next = eqSettings.value.copy(enabled = enabled)
        applyAndSaveEq(next)
    }

    fun applyEqualizerPreset(preset: EqualizerPreset) {
        val next = eqSettings.value.copy(
            enabled = true,
            presetName = preset.name,
            bandLevelsDb = preset.bandsDb,
            bassBoostStrength = preset.bassBoost,
            virtualizerStrength = preset.virtualizer
        )
        applyAndSaveEq(next)
    }

    fun setEqualizerBand(bandIndex: Int, levelDb: Float) {
        val current = eqSettings.value
        val updatedBands = current.bandLevelsDb.toMutableList()
        if (bandIndex in updatedBands.indices) {
            updatedBands[bandIndex] = levelDb.coerceIn(-12f, 12f)
        }
        applyAndSaveEq(
            current.copy(
                enabled = true,
                presetName = "Custom",
                bandLevelsDb = updatedBands
            )
        )
    }

    fun setBassBoost(strength: Int) {
        val current = eqSettings.value
        applyAndSaveEq(
            current.copy(
                enabled = true,
                presetName = "Custom",
                bassBoostStrength = strength.coerceIn(0, 1000)
            )
        )
    }

    fun setVirtualizer(strength: Int) {
        val current = eqSettings.value
        applyAndSaveEq(
            current.copy(
                enabled = true,
                presetName = "Custom",
                virtualizerStrength = strength.coerceIn(0, 1000)
            )
        )
    }

    fun resetEqualizerFlat() {
        applyEqualizerPreset(BUILT_IN_EQ_PRESETS.first())
    }

    private fun applyAndSaveEq(settings: EqualizerSettings) {
        equalizerController.applySettings(settings)
        viewModelScope.launch {
            eqPrefs.updateEqualizerSettings(settings)
        }
    }

    // --- Sleep Timer ---

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _uiState.update { it.copy(sleepTimerRemainingSec = null) }
            return
        }
        sleepTimerJob = viewModelScope.launch {
            var remaining = minutes * 60
            while (remaining > 0 && isActive) {
                _uiState.update { it.copy(sleepTimerRemainingSec = remaining) }
                delay(1000L)
                remaining--
            }
            _uiState.update { it.copy(sleepTimerRemainingSec = null) }
            playerEngine.pause()
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        _uiState.update { it.copy(sleepTimerRemainingSec = null) }
    }

    override fun onCleared() {
        sleepTimerJob?.cancel()
        equalizerController.release()
        playerEngine.release()
        super.onCleared()
    }
}
