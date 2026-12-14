package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.BUILT_IN_EQ_PRESETS
import com.example.data.preferences.EqualizerPreset
import com.example.data.preferences.EqualizerSettings
import com.example.player.HardwareEqStatus
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.DeepGlassNavy
import com.example.ui.theme.FrostedSilver
import com.example.ui.theme.IceWhite
import com.example.ui.theme.IridescentViolet
import com.example.ui.theme.LiquidCobalt
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpecularWhite
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
    eqSettings: EqualizerSettings,
    hardwareStatus: HardwareEqStatus,
    bottomContentPadding: PaddingValues,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onResetFlat: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("equalizer_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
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

/**
 * Reusable Liquid Glass Acoustic Equalizer Console used both on the main Equalizer tab
 * and inside the fullscreen video player's audio sheet.
 */
@Composable
fun EqualizerConsoleContent(
    eqSettings: EqualizerSettings,
    hardwareStatus: HardwareEqStatus,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onResetFlat: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Master Toggle + Hardware Status Card
        LiquidGlassCard(
            elevated = true,
            highlightAccent = if (eqSettings.enabled) LiquidCyan else MutedSteel,
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(LiquidCyan.copy(alpha = if (eqSettings.enabled) 0.22f else 0.08f))
                                .border(
                                    1.dp,
                                    if (eqSettings.enabled) LiquidCyan.copy(alpha = 0.6f) else MutedSteel.copy(alpha = 0.35f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Equalizer,
                                contentDescription = null,
                                tint = if (eqSettings.enabled) LiquidCyan else MutedSteel
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.equalizer_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = IceWhite
                            )
                            Text(
                                text = if (hardwareStatus.isAttached) {
                                    "Hardware DSP Linked • Session #${hardwareStatus.audioSessionId}"
                                } else {
                                    "DSP Standby • Auto-links on stream playback"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hardwareStatus.isAttached) AuroraMint else FrostedSilver
                            )
                        }
                    }

                    Switch(
                        checked = eqSettings.enabled,
                        onCheckedChange = onToggleEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = LiquidCyan,
                            uncheckedThumbColor = FrostedSilver,
                            uncheckedTrackColor = DeepGlassNavy
                        ),
                        modifier = Modifier.testTag("eq_master_switch")
                    )
                }

                // Live Frequency Response Curve Visualizer
                FrequencyCurveCanvas(
                    bandsDb = eqSettings.bandLevelsDb,
                    bandLabels = hardwareStatus.bandLabels,
                    enabled = eqSettings.enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                )
            }
        }

        // Preset Pills
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(R.string.eq_presets)} • ${eqSettings.presetName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = IceWhite
                )
                TextButton(
                    onClick = onResetFlat,
                    modifier = Modifier.testTag("eq_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = LiquidCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.eq_reset),
                        style = MaterialTheme.typography.labelLarge,
                        color = LiquidCyan
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(BUILT_IN_EQ_PRESETS, key = { it.name }) { preset ->
                    LiquidGlassPillButton(
                        label = preset.name,
                        selected = eqSettings.presetName.equals(preset.name, ignoreCase = true),
                        accent = LiquidCyan,
                        onClick = { onSelectPreset(preset) },
                        modifier = Modifier.testTag("eq_preset_${preset.name.lowercase().replace(' ', '_')}")
                    )
                }
            }
        }

        // 5-Band Parametric Sliders Card
        LiquidGlassCard(
            cornerRadius = 24.dp,
            highlightAccent = LiquidCobalt,
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "5-Band Frequency Gain (-12 dB to +12 dB)",
                    style = MaterialTheme.typography.titleMedium,
                    color = IceWhite
                )

                eqSettings.bandLevelsDb.forEachIndexed { idx, gainDb ->
                    val freqLabel = hardwareStatus.bandLabels.getOrElse(idx) { "Band ${idx + 1}" }
                    val formattedDb = if (gainDb >= 0f) "+${"%.1f".format(gainDb)} dB" else "${"%.1f".format(gainDb)} dB"

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = freqLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (eqSettings.enabled) IceWhite else MutedSteel
                            )
                            Text(
                                text = formattedDb,
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    !eqSettings.enabled -> MutedSteel
                                    gainDb > 0.2f -> LiquidCyan
                                    gainDb < -0.2f -> IridescentViolet
                                    else -> FrostedSilver
                                }
                            )
                        }
                        Slider(
                            value = gainDb,
                            onValueChange = { onBandChange(idx, it) },
                            valueRange = -12f..12f,
                            enabled = eqSettings.enabled,
                            colors = SliderDefaults.colors(
                                thumbColor = LiquidCyan,
                                activeTrackColor = LiquidCyan,
                                inactiveTrackColor = SpecularWhite.copy(alpha = 0.14f)
                            ),
                            modifier = Modifier.testTag("eq_band_slider_$idx")
                        )
                    }
                }
            }
        }

        // Bass Boost & 3D Surround Cards
        LiquidGlassCard(
            cornerRadius = 24.dp,
            highlightAccent = IridescentViolet,
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Bass Boost
                val bassPercent = (eqSettings.bassBoostStrength / 10f).roundToInt()
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = LiquidCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.eq_bass_boost),
                                style = MaterialTheme.typography.titleMedium,
                                color = IceWhite
                            )
                        }
                        Text(
                            text = "$bassPercent%",
                            style = MaterialTheme.typography.labelMedium,
                            color = LiquidCyan
                        )
                    }
                    Slider(
                        value = eqSettings.bassBoostStrength.toFloat(),
                        onValueChange = { onBassBoostChange(it.roundToInt()) },
                        valueRange = 0f..1000f,
                        enabled = eqSettings.enabled,
                        colors = SliderDefaults.colors(
                            thumbColor = LiquidCyan,
                            activeTrackColor = LiquidCyan,
                            inactiveTrackColor = SpecularWhite.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.testTag("eq_bass_boost_slider")
                    )
                }

                // 3D Surround Virtualizer
                val virtPercent = (eqSettings.virtualizerStrength / 10f).roundToInt()
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.SurroundSound,
                                contentDescription = null,
                                tint = IridescentViolet,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.eq_virtualizer),
                                style = MaterialTheme.typography.titleMedium,
                                color = IceWhite
                            )
                        }
                        Text(
                            text = "$virtPercent%",
                            style = MaterialTheme.typography.labelMedium,
                            color = IridescentViolet
                        )
                    }
                    Slider(
                        value = eqSettings.virtualizerStrength.toFloat(),
                        onValueChange = { onVirtualizerChange(it.roundToInt()) },
                        valueRange = 0f..1000f,
                        enabled = eqSettings.enabled,
                        colors = SliderDefaults.colors(
                            thumbColor = IridescentViolet,
                            activeTrackColor = IridescentViolet,
                            inactiveTrackColor = SpecularWhite.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.testTag("eq_virtualizer_slider")
                    )
                }
            }
        }
    }
}

@Composable
private fun FrequencyCurveCanvas(
    bandsDb: List<Float>,
    bandLabels: List<String>,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val curveColor = if (enabled) LiquidCyan else MutedSteel
    val secondaryColor = if (enabled) IridescentViolet else MutedSteel

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianVoid.copy(alpha = 0.65f))
            .border(1.dp, SpecularWhite.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val centerY = h / 2f

            // Subtle reference grid lines (+6dB, 0dB, -6dB)
            listOf(0.25f, 0.5f, 0.75f).forEach { fraction ->
                val y = h * fraction
                drawLine(
                    color = SpecularWhite.copy(alpha = if (fraction == 0.5f) 0.18f else 0.08f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = if (fraction == 0.5f) 1.5f else 1f
                )
            }

            if (bandsDb.size < 2) return@Canvas

            val points = bandsDb.mapIndexed { i, db ->
                val x = (i.toFloat() / (bandsDb.size - 1)) * w
                val normalized = (db.coerceIn(-12f, 12f) / 12f)
                val y = centerY - (normalized * (h * 0.38f))
                Offset(x, y)
            }

            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, h)
                lineTo(points.first().x, h)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        curveColor.copy(alpha = 0.28f),
                        secondaryColor.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                )
            )

            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(listOf(curveColor, LiquidCobalt, secondaryColor)),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )

            points.forEach { pt ->
                drawCircle(
                    color = curveColor.copy(alpha = 0.35f),
                    radius = 9.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = IceWhite,
                    radius = 4.dp.toPx(),
                    center = pt
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            bandLabels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = FrostedSilver.copy(alpha = 0.75f)
                )
            }
        }
    }
}
