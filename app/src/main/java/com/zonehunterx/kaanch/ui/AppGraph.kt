package com.zonehunterx.kaanch.ui

import android.net.Uri
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.ui.folders.FoldersScreen
import com.zonehunterx.kaanch.ui.home.HomeScreen
import com.zonehunterx.kaanch.ui.library.BrowseScreen
import com.zonehunterx.kaanch.ui.library.CollectionScreen
import com.zonehunterx.kaanch.ui.library.GroupScreen
import com.zonehunterx.kaanch.ui.library.LibraryScreen
import com.zonehunterx.kaanch.ui.library.PlaylistScreen
import com.zonehunterx.kaanch.ui.library.SmartEditorScreen
import com.zonehunterx.kaanch.ui.library.TagSongsScreen
import com.zonehunterx.kaanch.ui.onboarding.OnboardingScreen
import com.zonehunterx.kaanch.ui.player.DrivingModeScreen
import com.zonehunterx.kaanch.ui.player.EqScreen
import com.zonehunterx.kaanch.ui.player.LyricsEditorScreen
import com.zonehunterx.kaanch.ui.player.NowPlayingScreen
import com.zonehunterx.kaanch.ui.search.SearchScreen
import com.zonehunterx.kaanch.ui.settings.AboutScreen
import com.zonehunterx.kaanch.ui.settings.BackupScreen
import com.zonehunterx.kaanch.ui.settings.CrashLogScreen
import com.zonehunterx.kaanch.ui.settings.GestureSettingsScreen
import com.zonehunterx.kaanch.ui.settings.GlassLabScreen
import com.zonehunterx.kaanch.ui.settings.LayoutEditorScreen
import com.zonehunterx.kaanch.ui.settings.SettingsScreen
import com.zonehunterx.kaanch.ui.songs.SongsScreen
import com.zonehunterx.kaanch.ui.tools.DuplicatesScreen
import com.zonehunterx.kaanch.ui.tools.HealthScreen
import com.zonehunterx.kaanch.ui.tools.RecapShareScreen
import com.zonehunterx.kaanch.ui.tools.StatsScreen
import com.zonehunterx.kaanch.ui.tools.TagEditorScreen

/** Navigation callbacks and route builders shared by every destination. */
internal class AppNav(
    val vm: MusicViewModel,
    val controller: NavHostController
) {
    fun go(target: String) {
        runCatching { controller.navigate(target) { launchSingleTop = true } }
    }

    fun back() {
        runCatching { controller.popBackStack() }
    }

    fun openGroup(field: String, value: String) = go("group/$field/${Uri.encode(value)}")
    fun openTag(id: Long) = go("tag/$id")
    fun openPlaylist(id: Long) = go("playlist/$id")

    val editTags: (List<String>) -> Unit = { keys -> go("tag_editor/${encodeKeys(keys)}") }
    val editLyrics: (SongEntity) -> Unit = { song -> go("lyrics_editor/${Uri.encode(song.key)}") }
    val openAlbum: (String) -> Unit = { album -> openGroup("album", album) }
    val openArtist: (String) -> Unit = { artist -> openGroup("artist", artist) }

    fun finishOnboarding() {
        vm.setSetting("ui.onboardingDone", "true")
        runCatching { controller.navigate("home") { popUpTo("onboarding") { inclusive = true } } }
    }
}

/** The full destination table: top-level tabs, player, library, settings and tools. */
internal fun NavGraphBuilder.appDestinations(nav: AppNav) {
    val vm = nav.vm
    val back: () -> Unit = { nav.back() }
    val go: (String) -> Unit = { target -> nav.go(target) }
    composable("onboarding") {
        OnboardingScreen(vm, onDone = { nav.finishOnboarding() })
    }
    composable("home") {
        HomeScreen(
            vm = vm,
            onOpenSearch = { go("search") },
            onOpenSettings = { go("settings") },
            onOpenSongs = { go("songs") },
            onOpenLibrary = { go("library") },
            onOpenPlaylist = { id -> nav.openPlaylist(id) },
            onOpenGroup = { field, value -> nav.openGroup(field, value) },
            onOpenTag = { id -> nav.openTag(id) }
        )
    }
    composable("songs") {
        SongsScreen(
            vm = vm,
            onOpenSearch = { go("search") },
            onEditTags = nav.editTags,
            onEditLyrics = nav.editLyrics,
            onOpenAlbum = nav.openAlbum,
            onOpenArtist = nav.openArtist
        )
    }
    composable("folders") { FoldersScreen(vm = vm) }
    composable("library") {
        LibraryScreen(
            vm = vm,
            onOpenCollection = { kind -> go("collection/$kind") },
            onOpenBrowse = { field -> go("browse/$field") },
            onOpenPlaylist = { id -> nav.openPlaylist(id) },
            onOpenSmartEditor = { id -> go("smart_editor/$id") },
            onOpenTag = { id -> nav.openTag(id) },
            onOpenRoute = { target -> go(target) }
        )
    }
    composable("search") {
        SearchScreen(
            vm = vm,
            onBack = back,
            onOpenPlaylist = { id -> nav.openPlaylist(id) },
            onEditTags = nav.editTags,
            onEditLyrics = nav.editLyrics,
            onOpenAlbum = nav.openAlbum,
            onOpenArtist = nav.openArtist
        )
    }
    composable("now_playing") {
        NowPlayingScreen(vm = vm, onBack = back, onOpenRoute = { target -> go(target) })
    }
    composable(
        route = "settings?section={section}",
        arguments = listOf(navArgument("section") { type = NavType.StringType; nullable = true; defaultValue = null })
    ) { entry ->
        SettingsScreen(
            vm = vm,
            onBack = back,
            onOpenRoute = { target -> go(target) },
            scrollToSection = entry.arguments?.getString("section")
        )
    }
    composable("glass_lab") { GlassLabScreen(vm = vm, onBack = back) }
    composable("layout_editor") { LayoutEditorScreen(vm = vm, onBack = back) }
    composable("gestures") { GestureSettingsScreen(vm = vm, onBack = back) }
    composable("backup") { BackupScreen(vm = vm, onBack = back) }
    composable("about") { AboutScreen(vm = vm, onBack = back) }
    composable("crash_log") { CrashLogScreen(vm = vm, onBack = back) }
    composable("eq") { EqScreen(vm = vm, onBack = back) }
    composable("driving") { DrivingModeScreen(vm = vm, onBack = back) }
    composable("stats") { StatsScreen(vm = vm, onBack = back) }
    composable("recap") { RecapShareScreen(vm = vm, onBack = back) }
    composable("health") { HealthScreen(vm = vm, onBack = back) }
    composable("duplicates") { DuplicatesScreen(vm = vm, onBack = back) }
    composable("tag_editor") { TagEditorScreen(vm = vm, rawKeys = null, onBack = back) }
    composable(
        route = "tag_editor/{keys}",
        arguments = listOf(navArgument("keys") { type = NavType.StringType })
    ) { entry ->
        TagEditorScreen(vm = vm, rawKeys = entry.arguments?.getString("keys"), onBack = back)
    }
    composable(
        route = "lyrics_editor/{key}",
        arguments = listOf(navArgument("key") { type = NavType.StringType })
    ) { entry ->
        LyricsEditorScreen(vm = vm, key = entry.arguments?.getString("key").orEmpty(), onBack = back)
    }
    composable(
        route = "browse/{field}",
        arguments = listOf(navArgument("field") { type = NavType.StringType })
    ) { entry ->
        BrowseScreen(
            vm = vm,
            field = entry.arguments?.getString("field").orEmpty(),
            onOpenGroup = { field, value -> nav.openGroup(field, value) }
        )
    }
    composable(
        route = "group/{field}/{value}",
        arguments = listOf(navArgument("field") { type = NavType.StringType }, navArgument("value") { type = NavType.StringType })
    ) { entry ->
        GroupScreen(
            vm = vm,
            field = entry.arguments?.getString("field").orEmpty(),
            value = entry.arguments?.getString("value").orEmpty(),
            onBack = back,
            onEditTags = nav.editTags,
            onEditLyrics = nav.editLyrics,
            onOpenAlbum = nav.openAlbum,
            onOpenArtist = nav.openArtist
        )
    }
    composable(
        route = "collection/{kind}",
        arguments = listOf(navArgument("kind") { type = NavType.StringType })
    ) { entry ->
        CollectionScreen(
            vm = vm,
            kind = entry.arguments?.getString("kind").orEmpty(),
            onBack = back,
            onEditTags = nav.editTags,
            onEditLyrics = nav.editLyrics,
            onOpenAlbum = nav.openAlbum,
            onOpenArtist = nav.openArtist
        )
    }
    composable(
        route = "playlist/{id}",
        arguments = listOf(navArgument("id") { type = NavType.LongType })
    ) { entry ->
        PlaylistScreen(
            vm = vm,
            playlistId = entry.arguments?.getLong("id") ?: 0L,
            onBack = back,
            onOpenSmartEditor = { id -> go("smart_editor/$id") },
            onOpenPlaylist = { id -> nav.openPlaylist(id) },
            onEditTags = nav.editTags,
            onEditLyrics = nav.editLyrics,
            onOpenAlbum = nav.openAlbum,
            onOpenArtist = nav.openArtist
        )
    }
    composable(
        route = "smart_editor/{id}",
        arguments = listOf(navArgument("id") { type = NavType.LongType })
    ) { entry ->
        SmartEditorScreen(vm = vm, playlistId = entry.arguments?.getLong("id") ?: 0L, onBack = back)
    }
    composable(
        route = "tag/{id}",
        arguments = listOf(navArgument("id") { type = NavType.LongType })
    ) { entry ->
        TagSongsScreen(
            vm = vm,
            tagId = entry.arguments?.getLong("id") ?: 0L,
            onBack = back,
            onEditTags = nav.editTags,
            onEditLyrics = nav.editLyrics,
            onOpenAlbum = nav.openAlbum,
            onOpenArtist = nav.openArtist
        )
    }
}
