package com.zonehunterx.kaanch.data.media

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import com.zonehunterx.kaanch.core.CrashLog

/** Watches MediaStore audio changes and reports them debounced (2 seconds). */
class ChangeObserver(private val context: Context, private val onChanged: () -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private var registered = false
    private val notifyRunnable = Runnable { onChanged() }

    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            schedule()
        }
    }

    private fun schedule() {
        handler.removeCallbacks(notifyRunnable)
        handler.postDelayed(notifyRunnable, DEBOUNCE_MS)
    }

    fun start() {
        if (registered) return
        runCatching {
            context.contentResolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer)
            registered = true
        }.onFailure { CrashLog.log("ChangeObserver", "register failed", it) }
    }

    fun stop() {
        handler.removeCallbacks(notifyRunnable)
        if (!registered) return
        runCatching { context.contentResolver.unregisterContentObserver(observer) }
        registered = false
    }

    private companion object {
        const val DEBOUNCE_MS = 2000L
    }
}
