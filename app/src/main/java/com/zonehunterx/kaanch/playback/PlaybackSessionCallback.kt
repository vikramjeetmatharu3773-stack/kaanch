package com.zonehunterx.kaanch.playback

import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Session callbacks: media ID resolution, custom sleep/A-B/state commands and the library tree. */
@OptIn(UnstableApi::class)
class PlaybackSessionCallback(private val service: PlaybackService) : MediaLibraryService.MediaLibrarySession.Callback {

    override fun onConnectAsync(
        session: MediaSession,
        controller: MediaSession.ControllerInfo
    ): ListenableFuture<MediaSession.ConnectionResult> {
        val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
            .add(SessionCommand(PlaybackCommands.SLEEP, Bundle()))
            .add(SessionCommand(PlaybackCommands.AB_REPEAT, Bundle()))
            .add(SessionCommand(PlaybackCommands.GET_STATE, Bundle()))
            .build()
        val result = MediaSession.ConnectionResult.AcceptedResultBuilder(session, controller)
            .setAvailableSessionCommands(commands)
            .build()
        return Futures.immediateFuture(result)
    }

    override fun onAddMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>
    ): ListenableFuture<List<MediaItem>> {
        val future = SettableFuture.create<List<MediaItem>>()
        service.serviceScope.launch {
            val resolved = runCatching {
                withContext(AppDispatchers.io) { mediaItems.map { service.resolveMediaItem(it) } }
            }.onFailure { CrashLog.log("PlaybackSessionCallback", "Resolve media items failed", it) }
                .getOrDefault(mediaItems)
            future.set(resolved)
        }
        return future
    }

    override fun onCustomCommand(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle
    ): ListenableFuture<SessionResult> {
        val result = runCatching {
            when (customCommand.customAction) {
                PlaybackCommands.SLEEP -> {
                    service.applySleepCommand(args)
                    SessionResult(SessionResult.RESULT_SUCCESS)
                }
                PlaybackCommands.AB_REPEAT -> {
                    service.applyAbCommand(args)
                    SessionResult(SessionResult.RESULT_SUCCESS)
                }
                PlaybackCommands.GET_STATE -> SessionResult(SessionResult.RESULT_SUCCESS, service.stateExtras())
                else -> SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED)
            }
        }.onFailure { CrashLog.log("PlaybackSessionCallback", "Custom command failed", it) }
            .getOrDefault(SessionResult(SessionResult.RESULT_ERROR_UNKNOWN))
        return Futures.immediateFuture(result)
    }

    // ---- Library tree for Android Auto and other MediaBrowser clients ----

    private fun <T> libraryCall(block: suspend () -> LibraryResult<T>): ListenableFuture<LibraryResult<T>> {
        val future = SettableFuture.create<LibraryResult<T>>()
        service.serviceScope.launch {
            val result = runCatching {
                withContext(AppDispatchers.io) { block() }
            }.onFailure { CrashLog.log("PlaybackSessionCallback", "Library call failed", it) }
                .fold(
                    onSuccess = { it },
                    onFailure = { _ -> LibraryResult.ofError(LibraryResult.RESULT_ERROR_UNKNOWN) as LibraryResult<T> }
                )
            future.set(result)
        }
        return future
    }

    override fun onGetLibraryRoot(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: MediaLibraryService.LibraryParams?
    ): ListenableFuture<LibraryResult<MediaItem>> = libraryCall {
        LibraryResult.ofItem(service.libraryTree.rootItem(), params)
    }

    override fun onGetItem(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        mediaId: String
    ): ListenableFuture<LibraryResult<MediaItem>> = libraryCall {
        val item = service.libraryTree.item(mediaId)
        if (item == null) LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE)
        else LibraryResult.ofItem(item, null)
    }

    override fun onGetChildren(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        page: Int,
        pageSize: Int,
        params: MediaLibraryService.LibraryParams?
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = libraryCall {
        val all = service.libraryTree.children(parentId)
        val from = (page * pageSize).coerceAtLeast(0)
        val slice = if (from >= all.size) emptyList() else all.subList(from, (from + pageSize.coerceAtLeast(1)).coerceAtMost(all.size))
        LibraryResult.ofItemList(ImmutableList.copyOf(slice), params)
    }

    override fun onSearch(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        params: MediaLibraryService.LibraryParams?
    ): ListenableFuture<LibraryResult<Void>> = libraryCall {
        service.lastSearchResults = service.libraryTree.search(query)
        LibraryResult.ofVoid(params)
    }

    override fun onGetSearchResult(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        page: Int,
        pageSize: Int,
        params: MediaLibraryService.LibraryParams?
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = libraryCall {
        val all = service.lastSearchResults
        val from = (page * pageSize).coerceAtLeast(0)
        val slice = if (from >= all.size) emptyList() else all.subList(from, (from + pageSize.coerceAtLeast(1)).coerceAtMost(all.size))
        LibraryResult.ofItemList(ImmutableList.copyOf(slice), params)
    }

    override fun onSubscribe(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        params: MediaLibraryService.LibraryParams?
    ): ListenableFuture<LibraryResult<Void>> =
        Futures.immediateFuture(LibraryResult.ofError(SessionError.ERROR_NOT_SUPPORTED))

    override fun onUnsubscribe(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String
    ): ListenableFuture<LibraryResult<Void>> = libraryCall { LibraryResult.ofVoid() }
}
