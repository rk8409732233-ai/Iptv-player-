package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PlaylistEntity
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.LiquidGlassTextField
import com.example.ui.components.LiquidPrimaryButton
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.DeepGlassNavy
import com.example.ui.theme.FrostedSilver
import com.example.ui.theme.IceWhite
import com.example.ui.theme.IridescentViolet
import com.example.ui.theme.LiquidCobalt
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LivePulseRed
import com.example.ui.theme.MutedSteel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistEntity>,
    totalChannelCount: Int,
    favoriteCount: Int,
    isImporting: Boolean,
    bottomContentPadding: PaddingValues,
    onImportRemote: (name: String, url: String, userAgent: String, referer: String) -> Unit,
    onImportLocalUri: (Uri) -> Unit,
    onLoadPublicTestStreams: () -> Unit,
    onOpenPlaylist: (Long?) -> Unit,
    onRefreshPlaylist: (PlaylistEntity) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddSheet by rememberSaveable { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportLocalUri(uri)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("playlists_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            // Hero Header Card
            LiquidGlassCard(
                elevated = true,
                highlightAccent = LiquidCyan,
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.displaySmall,
                                color = IceWhite
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.tagline),
                                style = MaterialTheme.typography.bodyMedium,
                                color = FrostedSilver
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(LiquidCyan.copy(alpha = 0.25f), LiquidCobalt.copy(alpha = 0.25f))
                                    )
                                )
                                .border(1.dp, LiquidCyan.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlaylistPlay,
                                contentDescription = null,
                                tint = LiquidCyan,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Telemetry summary strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatGlassChip(
                            label = "PLAYLISTS",
                            value = playlists.size.toString(),
                            accent = LiquidCyan,
                            modifier = Modifier.weight(1f)
                        )
                        StatGlassChip(
                            label = "STREAMS",
                            value = totalChannelCount.toString(),
                            accent = LiquidCobalt,
                            modifier = Modifier.weight(1f)
                        )
                        StatGlassChip(
                            label = "FAVORITES",
                            value = favoriteCount.toString(),
                            accent = AuroraMint,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidPrimaryButton(
                            text = stringResource(R.string.import_m3u_url),
                            icon = Icons.Rounded.Add,
                            onClick = { showAddSheet = true },
                            enabled = !isImporting,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_m3u_url_button")
                        )
                        LiquidGlassPillButton(
                            label = "File",
                            icon = Icons.Rounded.FolderOpen,
                            onClick = {
                                filePickerLauncher.launch(
                                    arrayOf(
                                        "audio/x-mpegurl",
                                        "application/vnd.apple.mpegurl",
                                        "application/x-mpegurl",
                                        "text/plain",
                                        "*/*"
                                    )
                                )
                            },
                            modifier = Modifier.testTag("import_local_file_button")
                        )
                    }
                }
            }
        }

        if (isImporting) {
            item {
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    highlightAccent = LiquidCyan,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(
                            color = LiquidCyan,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "Parsing M3U / M3U8 Playlist…",
                                style = MaterialTheme.typography.titleMedium,
                                color = IceWhite
                            )
                            Text(
                                text = "Extracting channels, logos, groups, and IPTV headers",
                                style = MaterialTheme.typography.bodySmall,
                                color = FrostedSilver
                            )
                        }
                    }
                }
            }
        }

        if (playlists.isEmpty()) {
            item {
                LiquidGlassCard(
                    cornerRadius = 26.dp,
                    highlightAccent = IridescentViolet,
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(IridescentViolet.copy(alpha = 0.16f))
                                .border(1.dp, IridescentViolet.copy(alpha = 0.45f), RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = LiquidCyan,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.empty_playlists_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = IceWhite
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.empty_playlists_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = FrostedSilver
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        LiquidGlassPillButton(
                            label = stringResource(R.string.load_demo_streams),
                            icon = Icons.Rounded.PlayCircle,
                            selected = true,
                            accent = AuroraMint,
                            onClick = onLoadPublicTestStreams,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("load_public_streams_button")
                        )
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your M3U Libraries",
                        style = MaterialTheme.typography.titleLarge,
                        color = IceWhite
                    )
                    TextButton(
                        onClick = { onOpenPlaylist(null) },
                        modifier = Modifier.testTag("browse_all_channels_button")
                    ) {
                        Text(
                            text = "Browse All",
                            style = MaterialTheme.typography.labelLarge,
                            color = LiquidCyan
                        )
                    }
                }
            }

            items(playlists, key = { it.id }) { playlist ->
                PlaylistGlassItem(
                    playlist = playlist,
                    onClick = { onOpenPlaylist(playlist.id) },
                    onRefresh = { onRefreshPlaylist(playlist) },
                    onDelete = { onDeletePlaylist(playlist.id) }
                )
            }

            item {
                LiquidGlassPillButton(
                    label = stringResource(R.string.load_demo_streams),
                    icon = Icons.Rounded.PlayCircle,
                    onClick = onLoadPublicTestStreams,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("load_public_streams_footer_button")
                )
            }
        }
    }

    if (showAddSheet) {
        AddPlaylistBottomSheet(
            onDismiss = { showAddSheet = false },
            onSubmit = { name, url, ua, ref ->
                showAddSheet = false
                onImportRemote(name, url, ua, ref)
            }
        )
    }
}

@Composable
private fun StatGlassChip(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.10f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = IceWhite
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
    }
}

@Composable
private fun PlaylistGlassItem(
    playlist: PlaylistEntity,
    onClick: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()) }
    val updatedText = remember(playlist.lastUpdatedMillis) {
        dateFormatter.format(Date(playlist.lastUpdatedMillis))
    }

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("playlist_card_${playlist.id}"),
        cornerRadius = 22.dp,
        highlightAccent = if (playlist.isLocalFile) IridescentViolet else LiquidCyan,
        onClick = onClick,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        (if (playlist.isLocalFile) IridescentViolet else LiquidCyan).copy(alpha = 0.16f)
                    )
                    .border(
                        1.dp,
                        (if (playlist.isLocalFile) IridescentViolet else LiquidCyan).copy(alpha = 0.42f),
                        RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (playlist.isLocalFile) Icons.Rounded.FolderOpen else Icons.Rounded.Link,
                    contentDescription = null,
                    tint = if (playlist.isLocalFile) IridescentViolet else LiquidCyan,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = IceWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${playlist.channelCount} streams • $updatedText",
                    style = MaterialTheme.typography.labelMedium,
                    color = LiquidCyan.copy(alpha = 0.9f),
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = playlist.sourceUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSteel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!playlist.isLocalFile) {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("refresh_playlist_${playlist.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.refresh_playlist),
                        tint = LiquidCyan
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("delete_playlist_${playlist.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.delete_playlist),
                    tint = LivePulseRed.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPlaylistBottomSheet(
    onDismiss: () -> Unit,
    onSubmit: (name: String, url: String, userAgent: String, referer: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("") }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    var userAgent by rememberSaveable { mutableStateOf("") }
    var referer by rememberSaveable { mutableStateOf("") }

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.add_playlist),
                style = MaterialTheme.typography.headlineSmall,
                color = IceWhite
            )
            Text(
                text = "Supports .m3u, .m3u8, Xtream M3U URLs, IP links, and direct HLS manifests.",
                style = MaterialTheme.typography.bodySmall,
                color = FrostedSilver
            )

            LiquidGlassTextField(
                value = url,
                onValueChange = { url = it },
                label = stringResource(R.string.playlist_url_label),
                placeholder = "http://192.168.1.10:8080/playlist.m3u8",
                leadingIcon = Icons.Rounded.Link,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.testTag("input_playlist_url")
            )

            LiquidGlassTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.playlist_name_label),
                placeholder = "My IPTV Channels",
                leadingIcon = Icons.Rounded.Title,
                modifier = Modifier.testTag("input_playlist_name")
            )

            TextButton(
                onClick = { showAdvanced = !showAdvanced },
                modifier = Modifier.testTag("toggle_advanced_headers_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = LiquidCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Custom IPTV Headers (User-Agent / Referer)",
                    style = MaterialTheme.typography.labelLarge,
                    color = LiquidCyan
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = LiquidCyan
                )
            }

            AnimatedVisibility(visible = showAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassTextField(
                        value = userAgent,
                        onValueChange = { userAgent = it },
                        label = stringResource(R.string.playlist_user_agent_label),
                        placeholder = "VLC/3.0.18 LibVLC/3.0.18",
                        leadingIcon = Icons.Rounded.Http,
                        modifier = Modifier.testTag("input_playlist_ua")
                    )
                    LiquidGlassTextField(
                        value = referer,
                        onValueChange = { referer = it },
                        label = stringResource(R.string.playlist_referer_label),
                        placeholder = "https://provider.example.com/",
                        leadingIcon = Icons.Rounded.Link,
                        modifier = Modifier.testTag("input_playlist_referer")
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassPillButton(
                    label = stringResource(R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(0.4f)
                )
                LiquidPrimaryButton(
                    text = stringResource(R.string.import_action),
                    icon = Icons.Rounded.CloudDownload,
                    enabled = url.isNotBlank(),
                    onClick = { onSubmit(name, url, userAgent, referer) },
                    modifier = Modifier
                        .weight(0.6f)
                        .testTag("confirm_import_playlist_button")
                )
            }
        }
    }
}
