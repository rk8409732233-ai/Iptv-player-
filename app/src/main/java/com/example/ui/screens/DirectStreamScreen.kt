package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChannelEntity
import com.example.data.parser.M3uParser
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassTextField
import com.example.ui.components.LiquidPrimaryButton
import com.example.ui.components.ProtocolBadge
import com.example.ui.theme.FrostedSilver
import com.example.ui.theme.IceWhite
import com.example.ui.theme.LiquidCobalt
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.MutedSteel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DirectStreamScreen(
    recentChannels: List<ChannelEntity>,
    bottomContentPadding: PaddingValues,
    onPlayDirectStream: (url: String, title: String, userAgent: String, referer: String) -> Unit,
    onPlayChannel: (ChannelEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var streamUrl by rememberSaveable { mutableStateOf("") }
    var streamTitle by rememberSaveable { mutableStateOf("") }
    var userAgent by rememberSaveable { mutableStateOf("") }
    var referer by rememberSaveable { mutableStateOf("") }
    var showHeaders by rememberSaveable { mutableStateOf(false) }

    val detectedProtocol = remember(streamUrl) {
        if (streamUrl.isBlank()) "AUTO" else M3uParser.detectProtocolTag(streamUrl)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("direct_stream_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LiquidGlassCard(
                elevated = true,
                highlightAccent = LiquidCyan,
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.direct_stream_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = IceWhite
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.direct_stream_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = FrostedSilver
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        ProtocolBadge(protocol = detectedProtocol)
                    }

                    LiquidGlassTextField(
                        value = streamUrl,
                        onValueChange = { streamUrl = it },
                        label = stringResource(R.string.stream_url_label),
                        placeholder = "http://192.168.1.50:8080/live/stream.m3u8",
                        leadingIcon = Icons.Rounded.Podcasts,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                if (streamUrl.isNotBlank()) {
                                    onPlayDirectStream(streamUrl, streamTitle, userAgent, referer)
                                }
                            }
                        ),
                        modifier = Modifier.testTag("direct_stream_url_input")
                    )

                    LiquidGlassTextField(
                        value = streamTitle,
                        onValueChange = { streamTitle = it },
                        label = stringResource(R.string.stream_title_label),
                        placeholder = "Sports HD / Local IP Cam",
                        leadingIcon = Icons.Rounded.Title,
                        modifier = Modifier.testTag("direct_stream_title_input")
                    )

                    TextButton(
                        onClick = { showHeaders = !showHeaders },
                        modifier = Modifier.testTag("direct_stream_headers_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = LiquidCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Custom HTTP Headers (User-Agent / Referer)",
                            style = MaterialTheme.typography.labelLarge,
                            color = LiquidCyan
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (showHeaders) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = LiquidCyan
                        )
                    }

                    AnimatedVisibility(visible = showHeaders) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidGlassTextField(
                                value = userAgent,
                                onValueChange = { userAgent = it },
                                label = stringResource(R.string.playlist_user_agent_label),
                                placeholder = "VLC/3.0.18",
                                leadingIcon = Icons.Rounded.Http
                            )
                            LiquidGlassTextField(
                                value = referer,
                                onValueChange = { referer = it },
                                label = stringResource(R.string.playlist_referer_label),
                                placeholder = "https://stream-host.example/",
                                leadingIcon = Icons.Rounded.Link
                            )
                        }
                    }

                    LiquidPrimaryButton(
                        text = stringResource(R.string.play_now),
                        icon = Icons.Rounded.PlayArrow,
                        enabled = streamUrl.isNotBlank(),
                        onClick = {
                            onPlayDirectStream(streamUrl, streamTitle, userAgent, referer)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("launch_direct_stream_button")
                    )
                }
            }
        }

        // Universal IPTV Protocol Support Strip
        item {
            LiquidGlassCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Universal IPTV Engine Protocols",
                        style = MaterialTheme.typography.titleMedium,
                        color = IceWhite
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("HLS", "M3U8", "DASH", "RTSP", "IPTV", "MPEG-TS", "VOD", "HTTP").forEach { tag ->
                            ProtocolBadge(protocol = tag)
                        }
                    }
                    Text(
                        text = "Supports direct IPv4/IPv6 URLs, cleartext HTTP streams, inline |User-Agent=&Referer= pipe syntax, and adaptive bitrate switching.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FrostedSilver
                    )
                }
            }
        }

        if (recentChannels.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.recent_streams),
                    style = MaterialTheme.typography.titleLarge,
                    color = IceWhite,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            items(recentChannels.take(12), key = { it.id }) { channel ->
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recent_stream_${channel.id}"),
                    cornerRadius = 18.dp,
                    onClick = { onPlayChannel(channel) },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(LiquidCobalt.copy(alpha = 0.22f))
                                .border(1.dp, LiquidCyan.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Replay stream",
                                tint = LiquidCyan,
                                modifier = Modifier.size(20.dp)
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
                            Text(
                                text = channel.streamUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSteel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        ProtocolBadge(protocol = channel.protocolTag)
                    }
                }
            }
        }
    }
}
