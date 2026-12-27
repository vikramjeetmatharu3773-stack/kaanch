package com.zonehunterx.kaanch.ui.glass

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.kyant.backdrop.isRenderEffectSupported
import com.zonehunterx.kaanch.ui.theme.LocalSettings

enum class GlassTier { LIQUID, FROSTED, SOLID }

/** Pure tier selection so the Android version / battery-saver rules can be unit tested. */
object GlassTiers {
    fun resolve(
        pref: String,
        sdk: Int,
        renderEffectSupported: Boolean,
        batterySaver: Boolean,
        offOnBatterySaver: Boolean
    ): GlassTier {
        val saverSolid = batterySaver && offOnBatterySaver
        if (pref == "solid") return GlassTier.SOLID
        if (saverSolid) return GlassTier.SOLID
        if (pref == "frosted") return if (sdk >= 31) GlassTier.FROSTED else GlassTier.SOLID
        val liquidOk = sdk >= 33 && renderEffectSupported
        return when {
            liquidOk -> GlassTier.LIQUID
            sdk >= 31 -> GlassTier.FROSTED
            else -> GlassTier.SOLID
        }
    }
}

private fun isPowerSave(context: Context): Boolean =
    runCatching { (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true }.getOrDefault(false)

@Composable
fun rememberGlassTier(): GlassTier {
    val context = LocalContext.current
    val settings = LocalSettings.current
    val pref = settings.str("glass.tier")
    val offOnSaver = settings.bool("glass.offOnBatterySaver")
    var saver by remember { mutableStateOf(isPowerSave(context)) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                saver = isPowerSave(context)
            }
        }
        runCatching {
            ContextCompat.registerReceiver(
                context, receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    val supported = remember { runCatching { isRenderEffectSupported() }.getOrDefault(false) }
    return remember(pref, offOnSaver, saver, supported) {
        GlassTiers.resolve(pref, Build.VERSION.SDK_INT, supported, saver, offOnSaver)
    }
}
