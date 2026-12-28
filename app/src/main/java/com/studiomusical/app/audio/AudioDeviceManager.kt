package com.studiomusical.app.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager

data class AudioDeviceItem(
    val id: Int,
    val name: String,
    val typeLabel: String,
    val isBluetooth: Boolean,
    val isSpeaker: Boolean
)

object AudioDeviceManager {
    fun getInputDevices(context: Context): List<AudioDeviceItem> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return am.getDevices(AudioManager.GET_DEVICES_INPUTS).map { dev ->
            AudioDeviceItem(
                id = dev.id,
                name = dev.productName?.toString()?.ifBlank { typeToFrench(dev.type) } ?: typeToFrench(dev.type),
                typeLabel = typeToFrench(dev.type),
                isBluetooth = dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET,
                isSpeaker = false
            )
        }.distinctBy { it.id }
    }

    fun getOutputDevices(context: Context): List<AudioDeviceItem> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { dev ->
            AudioDeviceItem(
                id = dev.id,
                name = dev.productName?.toString()?.ifBlank { typeToFrench(dev.type) } ?: typeToFrench(dev.type),
                typeLabel = typeToFrench(dev.type),
                isBluetooth = dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER,
                isSpeaker = dev.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            )
        }.distinctBy { it.id }
    }

    private fun typeToFrench(type: Int): String = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Micro intégré"
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Haut-parleur"
        AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Casque filaire (Micro+Écoute)"
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Écouteurs filaires"
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "Interface / Micro USB"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth Audio (A2DP)"
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth Micro/Écoute (SCO)"
        AudioDeviceInfo.TYPE_BLE_HEADSET -> "Bluetooth LE"
        else -> "Périphérique audio"
    }
}
