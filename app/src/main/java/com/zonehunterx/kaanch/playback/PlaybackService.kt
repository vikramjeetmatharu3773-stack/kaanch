package com.zonehunterx.kaanch.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibrarySession
import androidx.media3.session.MediaSession
import com.zonehunterx.kaanch.MainActivity
import com.zonehunterx.kaanch.MusicApp
import com.zonehunterx.kaanch.core.AppContainer
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.prefs.Settings
import com.zonehunterx.kaanch.data.repo.LibraryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Single owner of ExoPlayer and the Media3 session: background playback, audio focus, queue
 * restore, settings, effects, commands and service lifecycle. Playback tracking lives in
 * PlaybackTicker.kt.
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaLibraryService() {
    lateinit var container: AppContainer
        private set
    val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var exo: ExoPlayer
        private set
    private lateinit var renderersFactory: DefaultRenderersFactory
    private lateinit var fadingPlayer: FadingPlayer
    lateinit var session: MediaLibrarySession
        private set
    lateinit var libraryTree: LibraryTree
        private set
    internal var lastSearchResults: List<MediaItem> = emptyList()

    internal val channelProcessor = ChannelProcessor()
    private var audioEffects: AudioEffects? = null
    private lateinit var usb: UsbBitPerfect
    internal lateinit var libraryRepository: LibraryRepository
    private lateinit var queueStore: QueueStore
    private lateinit var outputProfiles: OutputProfiles
    internal lateinit var sleepTimer: SleepTimer
    internal lateinit var crossfader: Crossfader

    internal var settings: Settings = Settings()
    private var audioSessionId: Int = 0
    private var usbRequested = false
    private var restored = false

    internal var failureStreak = 0
    internal var errorText: String? = null
    internal var abState = AbRepeatState()
    private var sleepFadeOverrideMs = 0L
    internal var statsKey: String? = null
    internal var statsAccumMs = 0L
    internal var statsLastPosMs = 0L
    internal var statsRecorded = false
    internal var lastResumeSaveMs = 0L
    private val playerListener = createPlayerListener()

    override fun onCreate() {
        super.onCreate()
        container = (application as MusicApp).container
        libraryRepository = container.libraryRepository
        libraryTree = LibraryTree(container.db)
        queueStore = container.queueStore
        outputProfiles = container.outputProfiles

        renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioOutputPlaybackParams: Boolean
            ): AudioSink = DefaultAudioSink.Builder(context)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
                .setAudioProcessors(arrayOf(channelProcessor))
                .build()
        }

        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioSessionId = runCatching { audioManager?.generateAudioSessionId() ?: 0 }.getOrDefault(0)
        if (audioSessionId <= 0) audioSessionId = 2026

        val attributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        exo = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(attributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        runCatching { exo.setAudioSessionId(audioSessionId) }
            .onFailure { CrashLog.log("PlaybackService", "setAudioSessionId failed", it) }
        audioEffects = AudioEffects(audioSessionId)
        usb = UsbBitPerfect(this)
        fadingPlayer = FadingPlayer(exo, serviceScope) { settings.float("play.fadeMs").toLong() }
        sleepTimer = SleepTimer(
            scope = serviceScope,
            currentVolume = { exo.volume },
            setVolume = { exo.volume = it },
            onExpire = { exo.pause() },
            fadeMs = { if (sleepFadeOverrideMs > 0L) sleepFadeOverrideMs else settings.float("play.fadeMs").toLong() }
        )
        crossfader = Crossfader(this, exo, renderersFactory, serviceScope)

        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        session = MediaLibrarySession.Builder(this, fadingPlayer, PlaybackSessionCallback(this))
            .setSessionActivity(openApp)
            .build()

        exo.addListener(playerListener)
        serviceScope.launch {
            container.settingsStore.settings.collect { raw ->
                val effective = runCatching { outputProfiles.effective(raw) }.getOrDefault(raw)
                applySettings(effective)
            }
        }
        startTicker()
        restoreIfNeeded()
    }

    private fun applySettings(s: Settings) {
        settings = s
        channelProcessor.balance = s.float("audio.balance").coerceIn(-1f, 1f)
        channelProcessor.mono = s.bool("audio.mono")
        exo.skipSilenceEnabled = s.bool("audio.skipSilence")
        exo.playbackParameters = PlaybackParameters(
            s.float("audio.speed").coerceIn(0.25f, 3f),
            s.float("audio.pitch").coerceIn(0.5f, 2f)
        )
        runCatching { audioEffects?.apply(s) }.onFailure { CrashLog.log("PlaybackService", "Effects", it) }
        val usbWanted = s.bool("audio.usbBitPerfect")
        if (usbWanted != usbRequested) {
            usbRequested = usbWanted
            runCatching { usb.setEnabled(usbWanted) }.onFailure { CrashLog.log("PlaybackService", "USB", it) }
        }
        refreshGainForCurrent()
    }

    /** Resolves a controller MediaItem (by song key) to a playable content URI with metadata. */
    internal suspend fun resolveMediaItem(item: MediaItem): MediaItem {
        val key = item.mediaId
        if (key.isNotBlank()) {
            val song = runCatching { libraryRepository.songDao.findByKey(key) }.getOrNull()
            if (song != null) return withContext(Dispatchers.Main.immediate) { songToMediaItem(song) }
        }
        return item
    }

    internal fun songToMediaItem(song: SongEntity): MediaItem {
        val artUri = if (song.albumId > 0) Uri.parse("content://media/external/audio/albumart/${song.albumId}") else null
        val metadata = MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .setAlbumArtist(song.albumArtist)
            .setGenre(song.genre)
            .setComposer(song.composer.takeIf { it.isNotBlank() })
            .setTrackNumber(song.track.takeIf { it > 0 })
            .setDiscNumber(song.disc.takeIf { it > 0 })
            .setYear(song.year.takeIf { it > 0 })
            .setArtworkUri(artUri)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .build()
        return MediaItem.Builder()
            .setMediaId(song.key)
            .setUri(song.uri)
            .setMimeType(song.mime.takeIf { it.isNotBlank() })
            .setMediaMetadata(metadata)
            .build()
    }

    private fun restoreIfNeeded() {
        if (restored) return
        restored = true
        serviceScope.launch {
            val s = runCatching { container.settingsStore.current() }.getOrNull() ?: return@launch
            if (!s.bool("play.restoreQueue") || exo.mediaItemCount > 0) return@launch
            runCatching {
                val snap = withContext(AppDispatchers.io) { queueStore.loadSnapshot() }
                if (snap.keys.isEmpty()) return@runCatching
                val windowStart = if (snap.index >= PlayerConstants.WINDOW) snap.index else 0
                val keys = snap.keys.drop(windowStart).take(PlayerConstants.WINDOW)
                val songs = withContext(AppDispatchers.io) {
                    libraryRepository.songDao.findByKeys(keys).associateBy { it.key }
                }
                val valid = keys.filter { songs[it]?.present == true }
                if (valid.isEmpty()) return@runCatching
                val items = valid.map { songToMediaItem(songs.getValue(it)) }
                val index = (snap.index - windowStart).coerceIn(0, items.size - 1)
                exo.setMediaItems(items, index, snap.positionMs.coerceAtLeast(0L))
                exo.repeatMode = snap.repeat.coerceIn(0, 2)
                exo.prepare()
            }.onFailure { CrashLog.log("PlaybackService", "Queue restore failed", it) }
        }
    }

    // ---- Commands from the UI ----

    internal fun applySleepCommand(args: Bundle) {
        val mode = args.getString(PlaybackCommands.ARG_MODE) ?: "off"
        val minutes = args.getInt(PlaybackCommands.ARG_MINUTES, 0)
        val fade = args.getLong(PlaybackCommands.ARG_FADE, 0L).coerceIn(0L, 10_000L)
        sleepFadeOverrideMs = fade
        when (mode) {
            "minutes" -> if (minutes > 0) sleepTimer.startMinutes(minutes) else { sleepTimer.cancel(); sleepFadeOverrideMs = 0L }
            "end_song" -> sleepTimer.startEndOfSong()
            "end_queue" -> sleepTimer.startEndOfQueue()
            else -> { sleepTimer.cancel(); sleepFadeOverrideMs = 0L }
        }
    }

    internal fun applyAbCommand(args: Bundle) {
        val a = args.getLong(PlaybackCommands.ARG_A, -1L).takeIf { it >= 0L }
        val b = args.getLong(PlaybackCommands.ARG_B, -1L).takeIf { it >= 0L }
        val enabled = args.getBoolean(PlaybackCommands.ARG_ENABLED, false)
        abState = AbRepeatState(aMs = a, bMs = b, enabled = enabled && a != null && b != null && b > a)
    }

    internal fun stateExtras(): Bundle = Bundle().apply {
        val sleep = sleepTimer.state.value
        putString("sleepMode", when (sleep.mode) {
            SleepMode.MINUTES -> "minutes"
            SleepMode.END_OF_SONG -> "end_song"
            SleepMode.END_OF_QUEUE -> "end_queue"
            SleepMode.OFF -> "off"
        })
        putLong("sleepRemaining", sleep.remainingMs)
        putLong("abA", abState.aMs ?: -1L)
        putLong("abB", abState.bMs ?: -1L)
        putBoolean("abEnabled", abState.enabled)
        putString("error", errorText)
    }

    internal fun togglePlayPause() {
        if (exo.isPlaying || exo.playWhenReady) exo.pause() else { exo.prepare(); exo.play() }
    }

    internal fun skipNext() {
        runCatching { exo.seekToNextMediaItem() }
    }

    internal fun skipPrevious() {
        runCatching { exo.seekToPreviousMediaItem() }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (settings.bool("play.stopOnAppSwipe")) {
            runCatching {
                exo.pause()
                exo.stop()
            }
            stopSelf()
        } else {
            super.onTaskRemoved(rootIntent)
        }
    }

    override fun onDestroy() {
        runCatching { publishWidgetStopped(container.appScope) }; serviceScope.cancel()
        runCatching { exo.removeListener(playerListener) }
        runCatching { session.release() }
        runCatching { exo.release() }
        runCatching { audioEffects?.release() }
        runCatching { usb.setEnabled(false) }
        runCatching { crossfader.release() }
        super.onDestroy()
    }
}
