package com.specttre404.lastxwave.audio

import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class BluetoothCodecTelemetry(
    val isConnected: Boolean = false,
    val codecName: String = "SBC",
    val sampleRateHz: Int = 44100,
    val bitDepth: Int = 16,
    val deviceName: String? = null,
) {
    val formattedInfo: String
        get() = if (isConnected) "$codecName • ${sampleRateHz / 1000} kHz / ${bitDepth}-bit" else "Speaker / Wired"
}

@Singleton
class BluetoothCodecMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val _telemetry = MutableStateFlow(BluetoothCodecTelemetry())
    val telemetry: StateFlow<BluetoothCodecTelemetry> = _telemetry.asStateFlow()

    private var bluetoothA2dp: BluetoothA2dp? = null

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            if (profile == BluetoothProfile.A2DP) {
                bluetoothA2dp = proxy as? BluetoothA2dp
                updateCodecTelemetry()
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.A2DP) {
                bluetoothA2dp = null
                _telemetry.value = BluetoothCodecTelemetry(isConnected = false)
            }
        }
    }

    init {
        runCatching {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = bm?.adapter
            adapter?.getProfileProxy(context, profileListener, BluetoothProfile.A2DP)
        }
    }

    @SuppressLint("MissingPermission")
    fun updateCodecTelemetry() {
        runCatching {
            val a2dp = bluetoothA2dp ?: return@runCatching
            val device = a2dp.connectedDevices.firstOrNull()
            if (device == null) {
                _telemetry.value = BluetoothCodecTelemetry(isConnected = false)
                return@runCatching
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val codecStatusMethod = a2dp.javaClass.getMethod("getCodecStatus", device.javaClass)
                val codecStatus = codecStatusMethod.invoke(a2dp, device)
                if (codecStatus != null) {
                    val configMethod = codecStatus.javaClass.getMethod("getCodecConfig")
                    val config = configMethod.invoke(codecStatus)
                    if (config != null) {
                        val typeMethod = config.javaClass.getMethod("getCodecType")
                        val rateMethod = config.javaClass.getMethod("getSampleRate")
                        val bitsMethod = config.javaClass.getMethod("getBitsPerSample")
                        val type = (typeMethod.invoke(config) as? Int) ?: 0
                        val rate = (rateMethod.invoke(config) as? Int) ?: 44100
                        val bits = (bitsMethod.invoke(config) as? Int) ?: 16
                        _telemetry.value = BluetoothCodecTelemetry(
                            isConnected = true,
                            codecName = parseCodecName(type),
                            sampleRateHz = parseSampleRate(rate),
                            bitDepth = parseBitDepth(bits),
                            deviceName = device.name ?: "Bluetooth Device",
                        )
                        return@runCatching
                    }
                }
            }

            _telemetry.value = BluetoothCodecTelemetry(
                isConnected = true,
                codecName = "AAC / SBC",
                sampleRateHz = 44100,
                bitDepth = 16,
                deviceName = device.name ?: "Bluetooth Device",
            )
        }.onFailure {
            _telemetry.value = BluetoothCodecTelemetry(isConnected = false)
        }
    }

    private fun parseCodecName(type: Int): String = when (type) {
        4 -> "LDAC (Hi-Res 24/96)"
        3 -> "aptX HD"
        2 -> "aptX"
        1 -> "AAC"
        0 -> "SBC"
        else -> "Bluetooth Audio"
    }

    private fun parseSampleRate(rate: Int): Int = when (rate) {
        0x01 -> 44100
        0x02 -> 48000
        0x04 -> 88200
        0x08 -> 96000
        else -> 44100
    }

    private fun parseBitDepth(bits: Int): Int = when (bits) {
        0x01 -> 16
        0x02 -> 24
        0x04 -> 32
        else -> 16
    }
}
