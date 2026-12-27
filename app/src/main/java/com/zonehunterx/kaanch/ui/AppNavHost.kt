package com.zonehunterx.kaanch.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.zonehunterx.kaanch.data.prefs.Settings
import com.zonehunterx.kaanch.ui.component.Dock
import com.zonehunterx.kaanch.ui.component.MiniPlayer
import com.zonehunterx.kaanch.ui.component.dockTabs
import kotlinx.coroutines.flow.first

private val dockRoutes = setOf("home", "songs", "folders", "library")

/**
 * Single navigation graph with the bottom dock and mini player shown on the four top-level
 * tabs. Starts on onboarding until it is finished (or a folder scan is configured).
 */
@Composable
fun AppNavHost(vm: MusicViewModel, hasAudio: Boolean, initialRoute: String? = null, onInitialRouteConsumed: () -> Unit = {}) {
    val context = LocalContext.current
    var ready by remember { mutableStateOf(false) }
    var startSettings by remember { mutableStateOf<Settings?>(null) }
    LaunchedEffect(Unit) {
        val raw = runCatching { vm.container.settingsStore.raw.first() }.getOrDefault(emptyMap())
        startSettings = Settings(raw)
        ready = true
    }

    LaunchedEffect(Unit) {
        vm.messages.collect { res ->
            runCatching { Toast.makeText(context, context.getString(res), Toast.LENGTH_SHORT).show() }
        }
    }

    val boot = startSettings
    if (!ready || boot == null) return

    val navController = rememberNavController()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val songMap by vm.songMap.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route

    LaunchedEffect(route) { vm.clearSelection() }

    val nav = AppNav(vm = vm, controller = navController)
    val go: (String) -> Unit = { target -> nav.go(target) }
    val startDestination = if (boot.bool("ui.onboardingDone") && (hasAudio || boot.str("scan.mode") == "folders")) "home" else "onboarding"

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            if (route in dockRoutes) {
                val current = player.currentKey?.let { songMap[it] }
                Column {
                    if (current != null) {
                        val progress = if (player.durationMs > 0L) (player.positionMs.toFloat() / player.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                        MiniPlayer(
                            song = current,
                            isPlaying = player.isPlaying,
                            progress = progress,
                            swipeMode = settings.str("gesture.miniSwipe"),
                            useGlass = settings.bool("glass.apply.miniPlayer"),
                            onOpen = { go("now_playing") },
                            onToggle = { vm.playerConnection.playPause() },
                            onNext = { vm.playerConnection.skipNext() },
                            onPrevious = { vm.playerConnection.skipPrevious() }
                        )
                    }
                    Dock(
                        tabs = dockTabs(settings.list("nav.tabs")),
                        selectedRoute = route,
                        onSelect = { target ->
                            runCatching {
                                navController.navigate(target) {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        useGlass = settings.bool("glass.apply.dock")
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            NavHost(navController = navController, startDestination = startDestination) {
                appDestinations(nav)
            }
            LaunchedEffect(Unit) {
                vm.routeEvents.collect { target -> runCatching { navController.navigate(target) { launchSingleTop = true } } }
            }
            LaunchedEffect(initialRoute) {
                if (!initialRoute.isNullOrBlank()) {
                    runCatching { navController.navigate(initialRoute) { launchSingleTop = true } }
                    onInitialRouteConsumed()
                }
            }
        }
    }
}
