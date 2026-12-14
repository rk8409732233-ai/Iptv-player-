package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.model.ChannelEntity
import com.example.data.model.PlaylistEntity
import com.example.ui.ChannelFilterMode
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.LiquidGlassTextField
import com.example.ui.components.ProtocolBadge
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.FrostedSilver
import com.example.ui.theme.IceWhite
import com.example.ui.theme.IridescentViolet
import com.example.ui.theme.LiquidCobalt
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LivePulseRed
import com.example.ui.theme.MutedSteel

@Composable
fun ChannelsScreen(
    channels: List<ChannelEntity>,
    playlists: List<PlaylistEntity>,
    selectedPlaylistId: Long?,
    availableGroups: List<String>,
    selectedGroup: String,
    filterMode: ChannelFilterMode,
    searchQuery: String,
    activeChannelId: Long?,
    bottomContentPadding: PaddingValues,
    onSearchQueryChange: (String) -> Unit,
    onSelectPlaylistFilter: (Long?) -> Unit,
    onSelectFilterMode: (ChannelFilterMode) -> Unit,
    onSelectGroup: (String) -> Unit,
    onPlayChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 12.dp)
    ) {
        // Header + Search
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.channels_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = IceWhite
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(LiquidCyan.copy(alpha = 0.14f))
                        .border(1.dp, LiquidCyan.copy(alpha = 0.4f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${channels.size} live",
                        style = MaterialTheme.typography.labelMedium,
                        color = LiquidCyan
                    )
                }
            }

            LiquidGlassTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                label = stringResource(R.string.search_channels_hint),
                leadingIcon = Icons.Rounded.Search,
                trailingContent = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.testTag("clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear search",
                                tint = FrostedSilver
                            )
                        }
                    }
                } else null,
                modifier = Modifier.testTag("channel_search_input")
            )

            // Filter Mode Row (All / Favorites / Recent)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassPillButton(
                    label = stringResource(R.string.filter_all),
                    icon = Icons.Rounded.LiveTv,
                    selected = filterMode == ChannelFilterMode.ALL,
                    onClick = { onSelectFilterMode(ChannelFilterMode.ALL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("filter_mode_all")
                )
                LiquidGlassPillButton(
                    label = stringResource(R.string.filter_favorites),
                    icon = Icons.Rounded.Favorite,
                    selected = filterMode == ChannelFilterMode.FAVORITES,
                    accent = LivePulseRed,
                    onClick = { onSelectFilterMode(ChannelFilterMode.FAVORITES) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("filter_mode_favorites")
                )
                LiquidGlassPillButton(
                    label = stringResource(R.string.filter_recent),
                    icon = Icons.Rounded.History,
                    selected = filterMode == ChannelFilterMode.RECENT,
                    accent = AuroraMint,
                    onClick = { onSelectFilterMode(ChannelFilterMode.RECENT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("filter_mode_recent")
                )
            }
        }

        // Playlist selector strip if multiple playlists exist
        if (playlists.size > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    LiquidGlassPillButton(
                        label = "All Libraries",
                        selected = selectedPlaylistId == null,
                        accent = IridescentViolet,
                        onClick = { onSelectPlaylistFilter(null) }
                    )
                }
                items(playlists, key = { it.id }) { pl ->
                    LiquidGlassPillButton(
                        label = pl.name,
                        selected = selectedPlaylistId == pl.id,
                        accent = IridescentViolet,
                        onClick = { onSelectPlaylistFilter(pl.id) }
                    )
                }
            }
        }

        // Category / Group chips
        if (availableGroups.size > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(availableGroups, key = { it }) { group ->
                    LiquidGlassPillButton(
                        label = group,
                        selected = selectedGroup.equals(group, ignoreCase = true),
                        accent = LiquidCyan,
                        onClick = { onSelectGroup(group) },
                        modifier = Modifier.testTag("group_chip_$group")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (channels.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LiveTv,
                            contentDescription = null,
                            tint = LiquidCyan.copy(alpha = 0.75f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.empty_channels_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = IceWhite
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.empty_channels_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = FrostedSilver
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("channels_lazy_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(channels, key = { it.id }) { channel ->
                    ChannelGlassRow(
                        channel = channel,
                        isActive = activeChannelId == channel.id,
                        onClick = { onPlayChannel(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelGlassRow(
    channel: ChannelEntity,
    isActive: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("channel_item_${channel.id}"),
        cornerRadius = 20.dp,
        elevated = isActive,
        highlightAccent = if (isActive) LiquidCyan else LiquidCobalt,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Channel Logo or Glossy Monogram
            ChannelLogoBox(
                logoUrl = channel.logoUrl,
                name = channel.name,
                isActive = isActive
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isActive) LiquidCyan else IceWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProtocolBadge(protocol = channel.protocolTag)
                    Text(
                        text = channel.groupTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = FrostedSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("favorite_channel_${channel.id}")
            ) {
                Icon(
                    imageVector = if (channel.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(R.string.favorite_toggle),
                    tint = if (channel.isFavorite) LivePulseRed else MutedSteel
                )
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (isActive) LiquidCyan.copy(alpha = 0.24f) else LiquidCobalt.copy(alpha = 0.16f)
                    )
                    .border(
                        1.dp,
                        if (isActive) LiquidCyan.copy(alpha = 0.7f) else LiquidCobalt.copy(alpha = 0.35f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isActive) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                    contentDescription = "Play channel",
                    tint = if (isActive) LiquidCyan else IceWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ChannelLogoBox(
    logoUrl: String,
    name: String,
    isActive: Boolean
) {
    val shape = RoundedCornerShape(14.dp)
    val monogram = name.trim().take(2).uppercase().ifBlank { "TV" }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        LiquidCobalt.copy(alpha = 0.28f),
                        IridescentViolet.copy(alpha = 0.20f)
                    )
                )
            )
            .border(
                1.dp,
                if (isActive) LiquidCyan.copy(alpha = 0.75f) else IceWhite.copy(alpha = 0.18f),
                shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (logoUrl.isNotBlank()) {
            SubcomposeAsyncImage(
                model = logoUrl,
                contentDescription = name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                error = {
                    Text(
                        text = monogram,
                        style = MaterialTheme.typography.labelLarge,
                        color = IceWhite
                    )
                },
                loading = {
                    Text(
                        text = monogram,
                        style = MaterialTheme.typography.labelLarge,
                        color = FrostedSilver
                    )
                }
            )
        } else {
            Text(
                text = monogram,
                style = MaterialTheme.typography.labelLarge,
                color = IceWhite
            )
        }
    }
}
