package com.music.bitchord.data

import android.content.Context
import com.music.bitchord.R
import com.music.bitchord.data.innertube.Innertube
import com.music.bitchord.data.jellyfin.JellyfinLibrary
import com.music.bitchord.data.jellyfin.JellyfinStore
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.SongMenu
import com.music.bitchord.data.plex.PlexLibrary
import com.music.bitchord.data.plex.PlexStore
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.sources.TrackMatcher
import com.music.bitchord.data.spotify.SpotifyLibrary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Settings > Miscellaneous > "Sync likes to library", as the app runs it:
 * the real sources and library for [LikesToLibrary], in a scope of its own,
 * so a sync goes on when Settings closes. Its [state] is what the row shows.
 *
 * Safe to run again: a song the library has is skipped, and only adds are
 * sent. A second start while one runs does nothing.
 */
object LikesLibrarySync {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    private val _state = MutableStateFlow(LikesToLibrary.State())
    val state: StateFlow<LikesToLibrary.State> = _state.asStateFlow()

    /** Starts a sync. Does nothing while one runs. */
    fun start(context: Context) {
        if (job?.isActive == true) return
        val app = context.applicationContext
        _state.value = LikesToLibrary.State(running = true, step = LikesToLibrary.Step.READING)
        job = scope.launch {
            SongLibrary.log("sync likes: start")
            var end = _state.value
            try {
                end = LikesToLibrary.run(sources(), library, signedIn = Innertube.cookie != null) {
                    _state.value = it
                    end = it
                }
            } finally {
                // A cancel ends here too: its line says CANCELLED.
                SongLibrary.log(
                    "sync likes: ${end.end}; " +
                        end.counts.entries.joinToString { (source, c) ->
                            "$source added=${c.added} already=${c.already} notFound=${c.notFound} failed=${c.failed} readFailed=${c.readFailed}"
                        },
                )
            }
            val totals = end.totals
            val message = when (end.end) {
                LikesToLibrary.End.DONE -> app.getString(R.string.sync_likes_toast_done, totals.added)
                LikesToLibrary.End.TOO_MANY_ERRORS -> app.getString(R.string.sync_likes_too_many_errors)
                LikesToLibrary.End.NOT_SIGNED_IN -> app.getString(R.string.sync_likes_sign_in)
                else -> null
            }
            message?.let {
                com.music.bitchord.ui.components.DialToasts.show(it, error = end.end != LikesToLibrary.End.DONE)
            }
        }
    }

    /** Stops the sync after the request in flight. What it added stays. */
    fun cancel() {
        job?.cancel()
    }

    private val library = object : LikesToLibrary.Library {
        override suspend fun savedIds(): Set<String> =
            YtMusicRepository.wholeLibrarySongs().getOrNull().orEmpty().mapTo(HashSet()) { it.videoId }

        override suspend fun lookup(videoId: String): Result<SongMenu> = YtMusicRepository.songMenu(videoId)

        override suspend fun add(videoId: String, menu: SongMenu): Result<SongMenu> =
            SongLibrary.change(videoId, menu, profile = null)
    }

    private fun sources(): List<LikesToLibrary.Source> = listOf(
        LikesToLibrary.Source(
            id = LikeSource.YOUTUBE,
            connected = { true },
            read = {
                YtMusicRepository.allLikedSongs().getOrThrow()
                    .filter { it.hasYouTubeId() }
                    .map { LikesToLibrary.Liked(key = it.videoId, videoId = it.videoId) }
            },
        ),
        LikesToLibrary.Source(
            id = LikeSource.SPOTIFY,
            connected = { AppSettings.spotifySpdcToken.value.isNotBlank() && SpotifyLibrary.auth != null },
            read = {
                SpotifyLibrary.tracks(SpotifyLibrary.LIKED_ID).map {
                    LikesToLibrary.Liked(
                        key = it.id,
                        videoId = null,
                        title = it.title,
                        artist = it.artist,
                        album = it.album,
                        durationSec = it.durationMs.takeIf { ms -> ms > 0 }?.div(1000),
                    )
                }
            },
            match = ::matchOnYouTube,
        ),
        LikesToLibrary.Source(
            id = LikeSource.PLEX,
            connected = { PlexStore.choice.value != null },
            read = { PlexLibrary.likedSongs().map(::matched) },
        ),
        LikesToLibrary.Source(
            id = LikeSource.JELLYFIN,
            connected = { JellyfinStore.serverId != null },
            read = { JellyfinLibrary.likedSongs().map(::matched) },
        ),
    )

    /**
     * A Plex or Jellyfin song with the YouTube Music song its match scan (or
     * a pick by hand) tied it to; no video id when it has no match. A song
     * on the scan's no-match list has no link, so it is never added.
     */
    private fun matched(song: Song): LikesToLibrary.Liked = LikesToLibrary.Liked(
        key = LocalLinks.keyOf(song) ?: song.videoId,
        videoId = LocalLinks.linkFor(song)?.videoId,
    )

    /**
     * A Spotify song on YouTube Music: the same search and [TrackMatcher] as
     * the Spotify pages' own match ([com.music.bitchord.data.spotify.SpotifyImporter.matchTrack]),
     * without its "first hit" fallback: a song is added to the library only
     * when the matcher calls it the same song.
     */
    private suspend fun matchOnYouTube(liked: LikesToLibrary.Liked): Result<String?> {
        val query = listOf(liked.title, liked.artist).filter { it.isNotBlank() }.joinToString(" ")
        if (query.isBlank()) return Result.success(null)
        return YtMusicRepository.search(query, SearchFilter.SONGS).map { results ->
            val candidates = results.filterIsInstance<SearchResult.Track>().map { it.song }
            TrackMatcher.best(
                candidates,
                TrackMatcher.Target(
                    title = liked.title,
                    artist = liked.artist,
                    durationSec = liked.durationSec,
                    album = liked.album,
                ),
            )?.videoId
        }
    }
}
