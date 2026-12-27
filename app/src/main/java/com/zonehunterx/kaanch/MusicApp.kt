package com.zonehunterx.kaanch

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.StrictMode
import com.zonehunterx.kaanch.core.AppContainer
import com.zonehunterx.kaanch.core.CrashLog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MusicApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        if ((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) installStrictMode()
        container = AppContainer(this)
        container.changeObserver.start()
        container.appScope.launch {
            // Warm the lyrics index once there is a library so instant search covers lyrics too.
            val songs = container.libraryRepository.songs.first { it.isNotEmpty() }
            if (songs.isNotEmpty()) container.searchRepository.warmLyricsIndex()
        }
    }

    private fun installStrictMode() {
        runCatching {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog()
                    .build()
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedClosableObjects()
                    .detectLeakedSqlLiteObjects()
                    .penaltyLog()
                    .build()
            )
        }
    }
}
