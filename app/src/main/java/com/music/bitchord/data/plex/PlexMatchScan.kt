package com.music.bitchord.data.plex

import android.content.Context
import com.music.bitchord.data.LocalLinks
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.io.File

/**
 * The scan that matches every song in the Plex library to its song on
 * YouTube Music, started from the Plex section of Accounts.
 *
 * The match itself is the device files' ([LocalLinks.lookUp], held to
 * [com.music.bitchord.data.sources.TrackMatcher]'s standard), and a match is
 * kept in the same store, keyed by the song's `plex://` address. So a matched
 * Plex song gets what a matched file gets: lyrics, likes, Open artist and
 * Open album, radio and the rest, through its YouTube Music song.
 *
 * A song with no match, or whose nearest song has a part in doubt, goes on
 * the [unmatched] list, kept on disk, for the listener to pick by hand.
 * Resumable: a later scan skips songs already matched and songs already on
 * the list. One song at a time with a pause between, so YouTube Music is
 * not asked hundreds of times in a second.
 */
object PlexMatchScan {
    data class State(
        val running: Boolean = false,
        /** Songs looked up in this scan, and how many it has to look up. */
        val checked: Int = 0,
        val total: Int = 0,
        /** Songs this scan matched, and songs it found no match for. */
        val matched: Int = 0,
        val noMatch: Int = 0,
        /** A scan has ended in this run of the app. */
        val finished: Boolean = false,
        /** The scan stopped because YouTube Music did not answer. */
        val failed: Boolean = false,
        /** The scan could not read the Plex library. */
        val noLibrary: Boolean = false,
    )

    /** One song with no match, as the list shows it and a link needs it. */
    @Serializable
    data class Entry(
        val k: String,
        val id: String,
        val t: String,
        val a: String,
        val al: String? = null,
        val d: String? = null,
        val th: String? = null,
    ) {
        fun song(): Song = Song(
            videoId = id,
            title = t,
            artist = a,
            thumbnailUrl = th,
            durationText = d,
            albumName = al,
            localUri = k,
        )

        companion object {
            fun of(key: String, song: Song) = Entry(
                k = key,
                id = song.videoId,
                t = song.title,
                a = song.artist,
                al = song.albumName,
                d = song.durationText,
                th = song.thumbnailUrl,
            )
        }
    }

    private const val FILE = "unmatched.json"
    private const val PAUSE_MS = 250L
    private const val FAILURE_PAUSE_MS = 5_000L
    private const val FAILURES_TO_STOP = 5
    private const val SAVE_EVERY = 25

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var file: File? = null
    private val serializer = ListSerializer(Entry.serializer())

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val _unmatched = MutableStateFlow<List<Entry>>(emptyList())

    /** The songs with no match, in the order they were found. */
    val unmatched: StateFlow<List<Entry>> = _unmatched.asStateFlow()

    fun init(context: Context) {
        val f = File(File(context.filesDir, "plex"), FILE)
        file = f
        _unmatched.value = runCatching {
            if (f.exists()) PlexJson.json.decodeFromString(serializer, f.readText()) else emptyList()
        }.getOrDefault(emptyList())
            // Matched by hand since: no longer without one.
            .filter { LocalLinks.links.value[it.k] == null }
    }

    /** The songs a scan of [songs] looks up: no match yet, and not already on the list. */
    fun toCheck(songs: List<Song>, linked: Set<String>, listed: Set<String>): List<Song> =
        songs.filter { song ->
            val key = LocalLinks.keyOf(song)
            key != null && key !in linked && key !in listed
        }

    /** Starts a scan. Does nothing while one runs. */
    fun start() {
        if (job?.isActive == true) return
        _state.value = State(running = true)
        job = scope.launch {
            var failed = false
            var noLibrary = false
            try {
                val songs = runCatching { PlexLibrary.songs() }.getOrNull()
                if (songs.isNullOrEmpty()) {
                    noLibrary = true
                    return@launch
                }
                val listed = _unmatched.value.mapTo(HashSet()) { it.k }
                val files = toCheck(songs, LocalLinks.links.value.keys, listed)
                _state.value = State(running = true, total = files.size)
                var matched = 0
                var noMatch = 0
                var failuresInARow = 0
                var unsaved = 0
                for ((index, song) in files.withIndex()) {
                    val key = LocalLinks.keyOf(song) ?: continue
                    when (LocalLinks.lookUp(song)) {
                        is LocalLinks.Lookup.Matched -> {
                            matched++
                            failuresInARow = 0
                        }
                        is LocalLinks.Lookup.Unsure, LocalLinks.Lookup.None -> {
                            noMatch++
                            failuresInARow = 0
                            _unmatched.value = _unmatched.value + Entry.of(key, song)
                            if (++unsaved >= SAVE_EVERY) {
                                save()
                                unsaved = 0
                            }
                        }
                        LocalLinks.Lookup.Failed -> failuresInARow++
                    }
                    ensureActive()
                    _state.value = State(
                        running = true,
                        checked = index + 1,
                        total = files.size,
                        matched = matched,
                        noMatch = noMatch,
                    )
                    if (failuresInARow >= FAILURES_TO_STOP) {
                        failed = true
                        break
                    }
                    delay(if (failuresInARow > 0) FAILURE_PAUSE_MS else PAUSE_MS)
                }
            } finally {
                save()
                _state.value = _state.value.copy(
                    running = false,
                    finished = true,
                    failed = failed,
                    noLibrary = noLibrary,
                )
            }
        }
    }

    /** Takes every song off the list and scans them again. */
    fun retryUnmatched() {
        if (job?.isActive == true) return
        _unmatched.value = emptyList()
        save()
        start()
    }

    /** Stops the scan. What it matched and listed so far stays. */
    fun stop() {
        job?.cancel()
    }

    /** Off the list: matched by hand. */
    fun settled(key: String) {
        if (_unmatched.value.none { it.k == key }) return
        _unmatched.value = _unmatched.value.filterNot { it.k == key }
        save()
    }

    /** Forgets the list (signed out, or another server chosen). */
    fun forgetList() {
        _unmatched.value = emptyList()
        _state.value = State()
        runCatching { file?.delete() }
    }

    private fun save() {
        val f = file ?: return
        runCatching {
            f.parentFile?.mkdirs()
            val tmp = File(f.parentFile, "$FILE.tmp")
            tmp.writeText(PlexJson.json.encodeToString(serializer, _unmatched.value))
            tmp.renameTo(f)
        }
    }
}
