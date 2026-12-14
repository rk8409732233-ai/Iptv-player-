package com.example.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import com.example.data.preferences.EqualizerSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

data class HardwareEqStatus(
    val isAttached: Boolean = false,
    val audioSessionId: Int = 0,
    val bandLabels: List<String> = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz"),
    val minDb: Float = -12f,
    val maxDb: Float = 12f
)

/**
 * Real Android AudioEffect DSP controller attaching Equalizer, BassBoost, and Virtualizer
 * directly to Media3 ExoPlayer's audio session ID.
 */
class AudioEqualizerController {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var currentSessionId: Int = 0
    private var latestSettings: EqualizerSettings = EqualizerSettings()

    private val _hardwareStatus = MutableStateFlow(HardwareEqStatus())
    val hardwareStatus: StateFlow<HardwareEqStatus> = _hardwareStatus.asStateFlow()

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == currentSessionId) return
        releaseEffectsOnly()
        currentSessionId = audioSessionId

        val eq = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
        val bass = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
        val virt = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()

        equalizer = eq
        bassBoost = bass
        virtualizer = virt

        if (eq != null) {
            val range = runCatching { eq.bandLevelRange }.getOrNull()
            val minDb = (range?.getOrNull(0)?.toFloat() ?: -1200f) / 100f
            val maxDb = (range?.getOrNull(1)?.toFloat() ?: 1200f) / 100f
            val hwBands = runCatching { eq.numberOfBands.toInt() }.getOrDefault(5)
            val labels = if (hwBands == 5) {
                (0 until hwBands).map { idx ->
                    val hz = runCatching { eq.getCenterFreq(idx.toShort()) / 1000 }.getOrDefault(0)
                    formatFrequency(hz)
                }
            } else {
                listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
            }

            _hardwareStatus.value = HardwareEqStatus(
                isAttached = true,
                audioSessionId = audioSessionId,
                bandLabels = labels,
                minDb = minDb.coerceIn(-15f, -6f),
                maxDb = maxDb.coerceIn(6f, 15f)
            )
        } else {
            _hardwareStatus.value = HardwareEqStatus(
                isAttached = false,
                audioSessionId = audioSessionId
            )
        }

        applySettings(latestSettings)
    }

    fun applySettings(settings: EqualizerSettings) {
        latestSettings = settings

        equalizer?.let { eq ->
            runCatching {
                eq.enabled = settings.enabled
                val numBands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()

                for (i in 0 until numBands) {
                    val mappedIdx = if (numBands <= 1) 0 else {
                        ((i.toFloat() / (numBands - 1)) * (settings.bandLevelsDb.size - 1)).roundToInt()
                    }.coerceIn(0, settings.bandLevelsDb.lastIndex)

                    val targetMb = (settings.bandLevelsDb[mappedIdx] * 100f)
                        .roundToInt()
                        .coerceIn(minMb, maxMb)
                        .toShort()
                    eq.setBandLevel(i.toShort(), targetMb)
                }
            }
        }

        bassBoost?.let { bass ->
            runCatching {
                val active = settings.enabled && settings.bassBoostStrength > 0
                bass.enabled = active
                if (bass.strengthSupported) {
                    bass.setStrength(settings.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        }

        virtualizer?.let { virt ->
            runCatching {
                val active = settings.enabled && settings.virtualizerStrength > 0
                virt.enabled = active
                if (virt.strengthSupported) {
                    virt.setStrength(settings.virtualizerStrength.coerceIn(0, 1000).toShort())
                }
            }
        }
    }

    private fun releaseEffectsOnly() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
    }

    fun release() {
        releaseEffectsOnly()
        currentSessionId = 0
        _hardwareStatus.value = HardwareEqStatus(isAttached = false)
    }

    private fun formatFrequency(hz: Int): String {
        return when {
            hz >= 1000 -> {
                val khz = hz / 1000f
                if (khz % 1f == 0f) "${khz.toInt()}kHz" else "${"%.1f".format(khz)}kHz"
            }
            hz > 0 -> "${hz}Hz"
            else -> "Band"
        }
    }
}
