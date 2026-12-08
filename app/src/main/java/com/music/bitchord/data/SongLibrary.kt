package com.music.bitchord.data

import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.SongMenu
import com.music.bitchord.data.settings.AppSettings

/**
 * One YouTube Music song in the account's library: the "Add to library" /
 * "Remove from library" row of a song menu, and "Add Likes to Library".
 *
 * YouTube has no call that answers "is this song in the library" by video id.
 * The answer, and the two feedback tokens that change it, come on the song's
 * own row in the watch queue ([SongMenu], read by
 * [YtMusicRepository.songMenu]). The menu asks as it opens; this file says
 * what the row shows and which token a tap sends.
 *
 * The rules are pure so the tests can hold them. Only [addAfterLike] goes to
 * the network.
 */
object SongLibrary {

    /** The menu's account lookup for one song: still out ([done] false), or its answer ([menu] null when it failed). */
    data class MenuLoad(val videoId: String, val menu: SongMenu?, val done: Boolean)

    /** What the library row of a song menu shows. */
    sealed interface Row {
        /** The lookup is still out: the row waits, greyed. */
        data object Loading : Row

        /** No library toggle for this song (a video, an episode, a failed lookup): no row. */
        data object Hidden : Row

        /** "Remove from library" when [inLibrary], else "Add to library". */
        data class Ready(val inLibrary: Boolean) : Row
    }

    /**
     * Whether a song menu offers the row at all: only a YouTube Music song,
     * with an account. Not a file on the device, and not a track from another
     * source (Spotify, Plex, Jellyfin, an addon), whose key is not a video id.
     */
    fun offeredFor(song: Song, signedIn: Boolean): Boolean =
        signedIn && song.localUri == null && song.hasYouTubeId()

    /** The row for [videoId], from the latest [load]. A load for another song counts as not yet started. */
    fun rowFor(load: MenuLoad?, videoId: String): Row {
        if (load == null || load.videoId != videoId || !load.done) return Row.Loading
        val menu = load.menu ?: return Row.Hidden
        return if (tokenToToggle(menu) == null) Row.Hidden else Row.Ready(menu.inLibrary)
    }

    /** The token a tap sends: the removal for a song in the library, else the add. Null when YouTube gave none. */
    fun tokenToToggle(menu: SongMenu): String? =
        if (menu.inLibrary) menu.removeFromLibraryToken else menu.addToLibraryToken

    /**
     * The menu as it is after a tap that YouTube took. The two tokens stay:
     * each one says one direction, so the other one is the way back.
     */
    fun toggled(menu: SongMenu): SongMenu = menu.copy(inLibrary = !menu.inLibrary)

    /**
     * The token "Add Likes to Library" sends after a like, or null for no
     * request: the setting is off, the song is in the library already, or
     * YouTube gave no add token. Only a like comes here. Removing a like never
     * removes a song from the library.
     */
    fun addTokenAfterLike(settingOn: Boolean, menu: SongMenu?): String? =
        menu?.takeIf { settingOn && !it.inLibrary }?.addToLibraryToken

    /**
     * Whether a fresh look at the song ([after]) confirms the change a tap
     * asked for ([wanted]). Null [after] (the look failed) confirms nothing
     * either way, so the change the reply accepted is kept.
     */
    fun confirmed(wanted: Boolean, after: SongMenu?): Boolean = after == null || after.inLibrary == wanted

    /**
     * Sends [menu]'s token for the other state, then reads the song again to
     * confirm it. Returns the song's state as YouTube now states it, or a
     * failure. YouTube answers 200 for a token it did not act on, so neither
     * an OK nor `isProcessed` alone is taken as the change having happened.
     */
    suspend fun change(videoId: String, menu: SongMenu, profile: String?): Result<SongMenu> {
        val wanted = !menu.inLibrary
        val token = tokenToToggle(menu) ?: return Result.failure(IllegalStateException("no token"))
        val direction = if (wanted) "add" else "remove"
        val sent = YtMusicRepository.setLibraryStatus(token)
        sent.exceptionOrNull()?.let {
            log("$direction $videoId as ${profile ?: "default profile"}: failed: ${it.message}")
            return Result.failure(it)
        }
        val after = YtMusicRepository.songMenu(videoId).getOrNull()
        log("$direction $videoId as ${profile ?: "default profile"}: processed; read back inLibrary=${after?.inLibrary}")
        return if (confirmed(wanted, after)) {
            Result.success(after ?: toggled(menu))
        } else {
            Result.failure(IllegalStateException("YouTube still says inLibrary=${after?.inLibrary}"))
        }
    }

    /**
     * After YouTube took a like of [videoId], saves the song to the library
     * too when "Add Likes to Library" is on. Returns the song's menu as it is
     * now (in the library), or null when nothing was sent or the add failed.
     */
    suspend fun addAfterLike(videoId: String, profile: String? = null): SongMenu? {
        if (!AppSettings.addLikesToLibrary.value) return null
        val menu = YtMusicRepository.songMenu(videoId).getOrNull()
        if (addTokenAfterLike(true, menu) == null || menu == null) {
            log("like $videoId: no add (inLibrary=${menu?.inLibrary}, add token=${menu?.addToLibraryToken != null})")
            return null
        }
        return change(videoId, menu, profile).getOrNull()?.takeIf { it.inLibrary }
    }

    /** One line in logcat (tag DialLibrary) for each library change: song, direction, profile, answer. No tokens. */
    fun log(message: String) {
        runCatching { android.util.Log.i("DialLibrary", message) }
    }
}
