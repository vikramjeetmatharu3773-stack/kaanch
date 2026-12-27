package com.zonehunterx.kaanch.playback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.os.Build
import com.zonehunterx.kaanch.core.CrashLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Requests Android 14+ bit-perfect mixer attributes on a connected USB DAC.
 * Uses reflection for the API-34 methods so unsupported devices fail quietly without crashing.
 */
class UsbBitPerfect(private val context: Context) {
    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()
    private var desired = false

    fun setEnabled(enabled: Boolean): Boolean {
        desired = enabled
        if (!enabled) {
            _active.value = false
            runCatching { clear() }
            return false
        }
        if (Build.VERSION.SDK_INT < 34) return false
        val ok = runCatching { request() }.onFailure {
            CrashLog.log("UsbBitPerfect", "Bit-perfect request failed", it)
        }.getOrDefault(false)
        _active.value = ok
        return ok
    }

    private fun legacyAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private fun usbDevice(am: AudioManager, attrs: AudioAttributes): Any? {
        val method = am.javaClass.getMethod("getAudioDevicesForAttributes", AudioAttributes::class.java)
        @Suppress("UNCHECKED_CAST")
        val devices = method.invoke(am, attrs) as? List<Any?> ?: return null
        return devices.filterNotNull().firstOrNull { device ->
            val type = runCatching { device.javaClass.getMethod("getType").invoke(device) as? Int }.getOrNull()
            type == AudioDeviceInfo.TYPE_USB_DEVICE || type == AudioDeviceInfo.TYPE_USB_HEADSET || type == AudioDeviceInfo.TYPE_USB_ACCESSORY
        }
    }

    private fun request(): Boolean {
        val am = context.getSystemService(AudioManager::class.java) ?: return false
        val attrs = legacyAttributes()
        val device = usbDevice(am, attrs) ?: return false
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(48_000)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .build()
        val builderClass = Class.forName("android.media.AudioMixerAttributes\$Builder")
        val builder = builderClass.getConstructor(AudioFormat::class.java).newInstance(format)
        builderClass.getMethod("setMixerBehavior", Int::class.javaPrimitiveType).invoke(builder, 1)
        val mixer = builderClass.getMethod("build").invoke(builder)
        val mixerClass = Class.forName("android.media.AudioMixerAttributes")
        val deviceClass = Class.forName("android.media.AudioDevice")
        val method = am.javaClass.getMethod("setPreferredMixerAttributes", AudioAttributes::class.java, deviceClass, mixerClass)
        return method.invoke(am, attrs, device, mixer) as? Boolean ?: false
    }

    private fun clear() {
        if (Build.VERSION.SDK_INT < 34) return
        val am = context.getSystemService(AudioManager::class.java) ?: return
        val attrs = legacyAttributes()
        val device = usbDevice(am, attrs) ?: return
        val deviceClass = Class.forName("android.media.AudioDevice")
        am.javaClass.getMethod("clearPreferredMixerAttributes", AudioAttributes::class.java, deviceClass)
            .invoke(am, attrs, device)
    }

    /** Re-applies the desired state after an audio route change. */
    fun refresh() {
        if (desired) setEnabled(true)
    }
}
