package com.zonehunterx.kaanch.core

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local-only crash log in files/crash.txt. Nothing is ever uploaded.
 */
object CrashLog {
    private const val FILE_NAME = "crash.txt"
    private const val MAX_BYTES = 512 * 1024
    private const val TAG = "Music"
    private lateinit var appContext: Context

    fun install(context: Context) {
        appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                append("Uncaught in ${thread.name}: ${Log.getStackTraceString(error)}")
            }
            previous?.uncaughtException(thread, error)
        }
    }

    @Synchronized
    fun append(message: String) {
        if (!::appContext.isInitialized) return
        runCatching {
            val file = File(appContext.filesDir, FILE_NAME)
            if (file.length() > MAX_BYTES) file.writeText("")
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            file.appendText("$stamp $message\n")
        }
    }

    fun log(tag: String, message: String, error: Throwable? = null) {
        Log.e(tag, message, error)
        append("$tag: $message${error?.let { " (${it.javaClass.simpleName}: ${it.message})" }.orEmpty()}")
    }

    fun read(): String {
        if (!::appContext.isInitialized) return ""
        return runCatching {
            File(appContext.filesDir, FILE_NAME).takeIf { it.exists() }?.readText().orEmpty()
        }.getOrDefault("")
    }

    fun clear() {
        if (!::appContext.isInitialized) return
        runCatching { File(appContext.filesDir, FILE_NAME).delete() }
    }

    /** Builds a share intent for the crash log; returns null when there is nothing to share. */
    fun shareIntent(context: Context): Intent? {
        val text = read().ifBlank { return null }
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val out = File(dir, "music-crash.txt")
        runCatching { out.writeText(text) }.getOrElse { return null }
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.files", out)
        }.getOrNull() ?: return null
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Music crash log")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
