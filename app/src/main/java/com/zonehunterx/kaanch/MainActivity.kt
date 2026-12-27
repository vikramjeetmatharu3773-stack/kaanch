package com.zonehunterx.kaanch

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.core.AppLocale
import com.zonehunterx.kaanch.core.Permissions
import com.zonehunterx.kaanch.ui.AppNavHost
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.scanNow
import com.zonehunterx.kaanch.ui.theme.MusicTheme
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {
    private val vm: MusicViewModel by viewModels()
    private var pendingRoute by mutableStateOf<String?>(null)
    private var pendingExternal by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val context = LocalContext.current
            val settings by vm.settings.collectAsStateWithLifecycle()
            val palette by vm.artworkPalette.collectAsStateWithLifecycle()
            val recreateTick by vm.recreateTick.collectAsStateWithLifecycle()
            var hasAudio by remember { mutableStateOf(Permissions.hasAudio(context)) }
            var loaded by remember { mutableStateOf(false) }
            var scanned by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(recreateTick) {
                if (recreateTick > 0) runCatching { recreate() }
            }
            LaunchedEffect(Unit) {
                runCatching { vm.container.settingsStore.raw.first() }
                loaded = true
            }
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                hasAudio = Permissions.hasAudio(context)
            }
            LaunchedEffect(hasAudio, loaded, settings.bool("scan.onLaunch")) {
                if (loaded && hasAudio && !scanned && settings.bool("scan.onLaunch")) {
                    scanned = true
                    vm.scanNow()
                }
            }
            LaunchedEffect(hasAudio, loaded, pendingExternal) {
                val uri = pendingExternal ?: return@LaunchedEffect
                if (loaded && hasAudio) {
                    pendingExternal = null
                    vm.openExternal(uri)
                }
            }
            ShakeEffect(
                mode = settings.str("gesture.shake"),
                onNext = { vm.playerConnection.skipNext() },
                onPrevious = { vm.playerConnection.skipPrevious() }
            )
            MusicTheme(settings = settings, artwork = palette) {
                AppNavHost(
                    vm = vm,
                    hasAudio = hasAudio,
                    initialRoute = pendingRoute,
                    onInitialRouteConsumed = { pendingRoute = null }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        vm.connectPlayer()
    }

    override fun onStop() {
        vm.disconnectPlayer()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val i = intent ?: return
        when (i.action) {
            ACTION_OPEN_SEARCH -> { pendingRoute = "search"; return }
            ACTION_OPEN_NOW_PLAYING -> { pendingRoute = "now_playing"; return }
            ACTION_OPEN_DRIVING -> { pendingRoute = "driving"; return }
            ACTION_OPEN_SETTINGS -> { pendingRoute = "settings"; return }
        }
        val uri: Uri? = when (i.action) {
            Intent.ACTION_VIEW -> i.data
            Intent.ACTION_SEND -> streamFrom(i)
            Intent.ACTION_SEND_MULTIPLE -> streamsFrom(i).firstOrNull()
            else -> null
        }
        if (uri != null) pendingExternal = uri.toString()
    }

    @Suppress("DEPRECATION")
    private fun streamFrom(intent: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        else intent.getParcelableExtra(Intent.EXTRA_STREAM)

    @Suppress("DEPRECATION")
    private fun streamsFrom(intent: Intent): List<Uri> =
        if (Build.VERSION.SDK_INT >= 33) intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        else intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()

    companion object {
        const val ACTION_OPEN_SEARCH = "com.zonehunterx.kaanch.action.OPEN_SEARCH"
        const val ACTION_OPEN_NOW_PLAYING = "com.zonehunterx.kaanch.action.OPEN_NOW_PLAYING"
        const val ACTION_OPEN_DRIVING = "com.zonehunterx.kaanch.action.OPEN_DRIVING"
        const val ACTION_OPEN_SETTINGS = "com.zonehunterx.kaanch.action.OPEN_SETTINGS"
    }
}

/** Skips tracks when the phone is shaken (only while resumed and when gesture.shake is on). */
@Composable
private fun ShakeEffect(mode: String, onNext: () -> Unit, onPrevious: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestNext by rememberUpdatedState(onNext)
    val latestPrevious by rememberUpdatedState(onPrevious)
    DisposableEffect(mode, lifecycleOwner) {
        if (mode == "off") {
            onDispose { }
        } else {
            val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val sensor = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            if (manager == null || sensor == null) {
                onDispose { }
            } else {
                var lastShake = 0L
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        val x = event.values.getOrNull(0) ?: return
                        val y = event.values.getOrNull(1) ?: return
                        val z = event.values.getOrNull(2) ?: return
                        val g = kotlin.math.sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                        if (g > 2.6f) {
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastShake > 1000L) {
                                lastShake = now
                                if (mode == "next") latestNext() else latestPrevious()
                            }
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                var registered = false
                fun register() {
                    if (!registered) {
                        runCatching { registered = manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI) }
                    }
                }
                fun unregister() {
                    if (registered) {
                        runCatching { manager.unregisterListener(listener) }
                        registered = false
                    }
                }
                val observer = object : LifecycleEventObserver {
                    override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> register()
                            Lifecycle.Event.ON_PAUSE -> unregister()
                            else -> Unit
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) register()
                onDispose {
                    runCatching { lifecycleOwner.lifecycle.removeObserver(observer) }
                    unregister()
                }
            }
        }
    }
}
