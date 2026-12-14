package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChannelEntity
import com.example.ui.MainTab
import com.example.ui.theme.AmberSignal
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

/**
 * Full-bleed atmospheric Liquid Glass backdrop combining our bundled caustic wave art
 * with subtle radial refraction glows so every translucent glass surface has real depth.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_glass_backdrop_1797253939455),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.34f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LiquidCyan.copy(alpha = 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.14f, size.height * 0.10f),
                            radius = size.width * 0.72f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LiquidCobalt.copy(alpha = 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.42f),
                            radius = size.width * 0.68f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                IridescentViolet.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.35f, size.height * 0.90f),
                            radius = size.width * 0.65f
                        )
                    )
                }
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianVoid.copy(alpha = 0.42f),
                            DeepGlassNavy.copy(alpha = 0.62f),
                            ObsidianVoid.copy(alpha = 0.85f)
                        )
                    )
                )
        )
        content()
    }
}

/**
 * Translucent refractive Liquid Glass container with specular highlight rim and layered frosted fill.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    highlightAccent: Color = LiquidCyan,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val fillBrush = Brush.linearGradient(
        colors = if (elevated) {
            listOf(
                SpecularWhite.copy(alpha = 0.16f),
                highlightAccent.copy(alpha = 0.08f),
                DeepGlassNavy.copy(alpha = 0.66f)
            )
        } else {
            listOf(
                SpecularWhite.copy(alpha = 0.11f),
                SpecularWhite.copy(alpha = 0.04f),
                DeepGlassNavy.copy(alpha = 0.56f)
            )
        }
    )
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            SpecularWhite.copy(alpha = if (elevated) 0.42f else 0.28f),
            highlightAccent.copy(alpha = if (elevated) 0.34f else 0.16f),
            SpecularWhite.copy(alpha = 0.06f)
        )
    )

    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(clickMod)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Glossy interactive Liquid Glass pill button/chip with 48.dp accessible min touch height.
 */
@Composable
fun LiquidGlassPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    accent: Color = LiquidCyan
) {
    val shape = RoundedCornerShape(50)
    val bgBrush = if (selected) {
        Brush.horizontalGradient(
            colors = listOf(
                accent.copy(alpha = 0.36f),
                LiquidCobalt.copy(alpha = 0.30f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                SpecularWhite.copy(alpha = 0.12f),
                SpecularWhite.copy(alpha = 0.04f)
            )
        )
    }
    val borderBrush = if (selected) {
        Brush.linearGradient(
            colors = listOf(
                SpecularWhite.copy(alpha = 0.55f),
                accent.copy(alpha = 0.72f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                SpecularWhite.copy(alpha = 0.24f),
                SpecularWhite.copy(alpha = 0.06f)
            )
        )
    }
    val textColor by animateColorAsState(
        targetValue = if (selected) IceWhite else FrostedSilver,
        label = "pill_text_color"
    )

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderBrush, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else FrostedSilver,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Primary luminous glass CTA button with glowing cyan-cobalt gradient.
 */
@Composable
fun LiquidPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(18.dp)
    val alpha by animateFloatAsState(if (enabled) 1f else 0.45f, label = "btn_alpha")
    val brush = Brush.horizontalGradient(
        colors = listOf(
            LiquidCyan.copy(alpha = 0.92f * alpha),
            LiquidCobalt.copy(alpha = 0.95f * alpha)
        )
    )

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .clip(shape)
            .background(brush)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        SpecularWhite.copy(alpha = 0.65f * alpha),
                        Color.Transparent
                    )
                ),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ObsidianVoid,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = ObsidianVoid
        )
    }
}

@Composable
fun LiquidGlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val shape = RoundedCornerShape(18.dp)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        placeholder = if (placeholder.isNotBlank()) {
            { Text(placeholder, color = FrostedSilver.copy(alpha = 0.55f)) }
        } else null,
        leadingIcon = leadingIcon?.let { icon ->
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LiquidCyan.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        trailingIcon = trailingContent,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = shape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = IceWhite,
            unfocusedTextColor = IceWhite,
            focusedContainerColor = SpecularWhite.copy(alpha = 0.08f),
            unfocusedContainerColor = SpecularWhite.copy(alpha = 0.05f),
            focusedBorderColor = LiquidCyan.copy(alpha = 0.78f),
            unfocusedBorderColor = SpecularWhite.copy(alpha = 0.20f),
            focusedLabelColor = LiquidCyan,
            unfocusedLabelColor = FrostedSilver,
            cursorColor = LiquidCyan
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun ProtocolBadge(
    protocol: String,
    modifier: Modifier = Modifier
) {
    val accent = when (protocol.uppercase()) {
        "HLS" -> LiquidCyan
        "DASH" -> IridescentViolet
        "RTSP" -> AmberSignal
        "IPTV", "MPEG-TS" -> AuroraMint
        else -> LiquidCobalt
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = protocol.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
    }
}

/**
 * Floating Liquid Glass bottom dock respecting system navigation bars.
 */
@Composable
fun LiquidGlassBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        Triple(MainTab.PLAYLISTS, stringResource(R.string.nav_playlists), Icons.Rounded.PlaylistPlay),
        Triple(MainTab.CHANNELS, stringResource(R.string.nav_channels), Icons.Rounded.LiveTv),
        Triple(MainTab.STREAM, stringResource(R.string.nav_direct_stream), Icons.Rounded.Podcasts),
        Triple(MainTab.EQUALIZER, stringResource(R.string.nav_equalizer), Icons.Rounded.Equalizer)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val dockShape = RoundedCornerShape(30.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(dockShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xCC13223F),
                            Color(0xE6081022)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            SpecularWhite.copy(alpha = 0.35f),
                            LiquidCyan.copy(alpha = 0.22f),
                            SpecularWhite.copy(alpha = 0.08f)
                        )
                    ),
                    shape = dockShape
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (tab, label, icon) ->
                val isSelected = selectedTab == tab
                val tint by animateColorAsState(
                    targetValue = if (isSelected) LiquidCyan else FrostedSilver,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "tab_tint"
                )
                val pillBg by animateColorAsState(
                    targetValue = if (isSelected) LiquidCyan.copy(alpha = 0.18f) else Color.Transparent,
                    label = "tab_bg"
                )
                val pillBorder by animateColorAsState(
                    targetValue = if (isSelected) LiquidCyan.copy(alpha = 0.45f) else Color.Transparent,
                    label = "tab_border"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 52.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(pillBg)
                        .border(1.dp, pillBorder, RoundedCornerShape(22.dp))
                        .clickable { onSelectTab(tab) }
                        .testTag("nav_tab_${tab.name.lowercase()}")
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) IceWhite else FrostedSilver.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Floating Liquid Glass mini-player docked above the bottom bar when playback is minimized.
 */
@Composable
fun MiniPlayerGlassBar(
    channel: ChannelEntity,
    isPlaying: Boolean,
    isLive: Boolean,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("mini_player_bar"),
        cornerRadius = 22.dp,
        elevated = true,
        highlightAccent = LiquidCyan,
        onClick = onExpand,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(LiquidCyan.copy(alpha = 0.20f))
                    .border(1.dp, LiquidCyan.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isLive) LivePulseRed else LiquidCyan)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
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
                    Text(
                        text = if (isLive) "LIVE • ${channel.protocolTag}" else channel.protocolTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = LiquidCyan
                    )
                    Text(
                        text = "• Tap to expand",
                        style = MaterialTheme.typography.bodySmall,
                        color = FrostedSilver
                    )
                }
            }
            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("mini_player_play_pause")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = IceWhite
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("mini_player_close")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.close),
                    tint = FrostedSilver
                )
            }
        }
    }
}
