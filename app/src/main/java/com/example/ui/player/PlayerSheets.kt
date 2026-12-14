package com.example.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChannelEntity
import com.example.data.preferences.EqualizerPreset
import com.example.data.preferences.EqualizerSettings
import com.example.player.HardwareEqStatus
import com.example.player.PlayerUiState
import com.example.player.SelectableTrack
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.ProtocolBadge
import com.example.ui.screens.EqualizerConsoleContent
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.DeepGlassNavy
import com.example.ui.theme.FrostedSilver
import com.example.ui.theme.IceWhite
import com.example.ui.theme.IridescentViolet
import com.example.ui.theme.LiquidCobalt
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpecularWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerEqualizerSheet(
    eqSettings: EqualizerSettings,
    hardwareStatus: HardwareEqStatus,
    onDismiss: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onResetFlat: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepGlassNavy,
        contentColor = IceWhite,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
        ) {
            EqualizerConsoleContent(
                eqSettings = eqSettings,
                hardwareStatus = hardwareStatus,
                onToggleEnabled = onToggleEnabled,
                onSelectPreset = onSelectPreset,
                onBandChange = onBandChange,
                onBassBoostChange = onBassBoostChange,
                onVirtualizerChange = onVirtualizerChange,
                onResetFlat = onResetFlat
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackSelectionSheet(
    playerState: PlayerUiState,
    onSelectVideo: (SelectableTrack) -> Unit,
    onSelectAudio: (SelectableTrack) -> Unit,
    onSelectSubtitle: (SelectableTrack) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepGlassNavy,
        contentColor = IceWhite,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.player_tracks),
                style = MaterialTheme.typography.headlineSmall,
                color = IceWhite
            )

            TrackSection(
                title = "Video Quality",
                icon = Icons.Rounded.HighQuality,
                tracks = playerState.videoTracks,
                onSelect = onSelectVideo
            )

            if (playerState.audioTracks.isNotEmpty()) {
                TrackSection(
                    title = "Audio Tracks",
                    icon = Icons.Rounded.Audiotrack,
                    tracks = playerState.audioTracks,
                    onSelect = onSelectAudio
                )
            }

            if (playerState.subtitleTracks.size > 1) {
                TrackSection(
                    title = "Subtitles / Captions",
                    icon = Icons.Rounded.Subtitles,
                    tracks = playerState.subtitleTracks,
                    onSelect = onSelectSubtitle
                )
            }
        }
    }
}

@Composable
private fun TrackSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tracks: List<SelectableTrack>,
    onSelect: (SelectableTrack) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = LiquidCyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = IceWhite
            )
        }
        tracks.forEach { track ->
            val shape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(shape)
                    .background(
                        if (track.isSelected) LiquidCyan.copy(alpha = 0.18f) else SpecularWhite.copy(alpha = 0.05f)
                    )
                    .border(
                        1.dp,
                        if (track.isSelected) LiquidCyan.copy(alpha = 0.55f) else SpecularWhite.copy(alpha = 0.12f),
                        shape
                    )
                    .clickable { onSelect(track) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = track.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (track.isSelected) IceWhite else FrostedSilver
                )
                if (track.isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = LiquidCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlaybackSpeedSheet(
    currentSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = DeepGlassNavy,
        contentColor = IceWhite,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = LiquidCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.player_speed),
                    style = MaterialTheme.typography.headlineSmall,
                    color = IceWhite
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                speeds.forEach { spd ->
                    val label = if (spd == 1.0f) "1.0x Normal" else "${spd}x"
                    LiquidGlassPillButton(
                        label = label,
                        selected = kotlin.math.abs(currentSpeed - spd) < 0.05f,
                        onClick = {
                            onSelectSpeed(spd)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("speed_option_$spd")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SleepTimerSheet(
    remainingSeconds: Int?,
    onSelectMinutes: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(null to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m", 90 to "90m")
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = DeepGlassNavy,
        contentColor = IceWhite,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = IridescentViolet)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = stringResource(R.string.player_sleep_timer),
                        style = MaterialTheme.typography.headlineSmall,
                        color = IceWhite
                    )
                    if (remainingSeconds != null) {
                        val mins = remainingSeconds / 60
                        val secs = remainingSeconds % 60
                        Text(
                            text = "Pausing playback in %02d:%02d".format(mins, secs),
                            style = MaterialTheme.typography.labelMedium,
                            color = AuroraMint
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                options.forEach { (mins, label) ->
                    val isSelected = if (mins == null) remainingSeconds == null else false
                    LiquidGlassPillButton(
                        label = label,
                        selected = isSelected,
                        accent = IridescentViolet,
                        onClick = {
                            onSelectMinutes(mins)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerChannelGuideSheet(
    queue: List<ChannelEntity>,
    activeChannelId: Long,
    onSelectChannel: (ChannelEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepGlassNavy,
        contentColor = IceWhite,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "${stringResource(R.string.player_channel_drawer)} (${queue.size})",
                style = MaterialTheme.typography.headlineSmall,
                color = IceWhite,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(queue, key = { it.id }) { ch ->
                    val active = ch.id == activeChannelId
                    LiquidGlassCard(
                        cornerRadius = 16.dp,
                        elevated = active,
                        highlightAccent = if (active) LiquidCyan else LiquidCobalt,
                        onClick = {
                            onSelectChannel(ch)
                            onDismiss()
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (active) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (active) LiquidCyan else FrostedSilver,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ch.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (active) LiquidCyan else IceWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ch.groupTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FrostedSilver,
                                    maxLines = 1
                                )
                            }
                            ProtocolBadge(protocol = ch.protocolTag)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StreamDiagnosticsCard(
    channel: ChannelEntity,
    playerState: PlayerUiState,
    hardwareEqStatus: HardwareEqStatus,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(0.92f),
        cornerRadius = 20.dp,
        elevated = true,
        highlightAccent = LiquidCyan,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.player_stream_info),
                    style = MaterialTheme.typography.labelLarge,
                    color = LiquidCyan
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = FrostedSilver,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            val resolution = if (playerState.videoWidth > 0 && playerState.videoHeight > 0) {
                "${playerState.videoWidth} × ${playerState.videoHeight}"
            } else "Detecting…"
            val bitrate = if (playerState.bitrateKbps > 0) "${playerState.bitrateKbps} kbps" else "Adaptive"

            DiagRow("Protocol", channel.protocolTag)
            DiagRow("Resolution", resolution)
            DiagRow("Video Codec", playerState.videoCodec.ifBlank { "Hardware Auto" })
            DiagRow("Audio Codec", playerState.audioCodec.ifBlank { "Auto" })
            DiagRow("Bitrate", bitrate)
            DiagRow(
                "DSP Audio",
                if (hardwareEqStatus.isAttached) "Active (Session #${hardwareEqStatus.audioSessionId})" else "Standby"
            )
            DiagRow("Endpoint", channel.streamUrl)
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ObsidianVoid.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = FrostedSilver
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = IceWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
