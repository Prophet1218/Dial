package com.music.bitchord

import com.music.bitchord.data.SongLibrary
import com.music.bitchord.data.SongLibrary.MenuLoad
import com.music.bitchord.data.SongLibrary.Row
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.SongMenu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongLibraryTest {

    private val id = "dQw4w9WgXcQ"
    private val saved = SongMenu(LikeStatus.LIKE, inLibrary = true, addToLibraryToken = "add", removeFromLibraryToken = "remove")
    private val notSaved = saved.copy(inLibrary = false)

    private fun song(videoId: String = id, localUri: String? = null) =
        Song(videoId = videoId, title = "t", artist = "a", thumbnailUrl = null, localUri = localUri)

    @Test
    fun rowWaitsUntilThisSongsLookupIsIn() {
        assertEquals(Row.Loading, SongLibrary.rowFor(null, id))
        assertEquals(Row.Loading, SongLibrary.rowFor(MenuLoad(id, null, done = false), id))
        // A finished lookup for the song whose menu was open before is not this one's answer.
        assertEquals(Row.Loading, SongLibrary.rowFor(MenuLoad("otherSong1", saved, done = true), id))
    }

    @Test
    fun rowSaysTheLibraryState() {
        assertEquals(Row.Ready(inLibrary = true), SongLibrary.rowFor(MenuLoad(id, saved, true), id))
        assertEquals(Row.Ready(inLibrary = false), SongLibrary.rowFor(MenuLoad(id, notSaved, true), id))
    }

    @Test
    fun rowIsHiddenWithoutAToggle() {
        assertEquals(Row.Hidden, SongLibrary.rowFor(MenuLoad(id, null, true), id))
        val noToggle = SongMenu(null, inLibrary = false, addToLibraryToken = null, removeFromLibraryToken = null)
        assertEquals(Row.Hidden, SongLibrary.rowFor(MenuLoad(id, noToggle, true), id))
    }

    @Test
    fun aTapSendsTheTokenForTheOtherState() {
        assertEquals("remove", SongLibrary.tokenToToggle(saved))
        assertEquals("add", SongLibrary.tokenToToggle(notSaved))
    }

    @Test
    fun toggledKeepsBothTokensSoTheNextTapGoesBack() {
        val after = SongLibrary.toggled(notSaved)
        assertTrue(after.inLibrary)
        assertEquals("remove", SongLibrary.tokenToToggle(after))
        assertEquals("add", SongLibrary.tokenToToggle(SongLibrary.toggled(after)))
    }

    @Test
    fun likeAddsOnlyWhenTheSettingIsOnAndTheSongIsNotSaved() {
        assertEquals("add", SongLibrary.addTokenAfterLike(settingOn = true, menu = notSaved))
        assertNull(SongLibrary.addTokenAfterLike(settingOn = false, menu = notSaved))
        assertNull(SongLibrary.addTokenAfterLike(settingOn = true, menu = saved))
        assertNull(SongLibrary.addTokenAfterLike(settingOn = true, menu = null))
    }

    @Test
    fun offeredOnlyForYouTubeMusicSongsWithAnAccount() {
        assertTrue(SongLibrary.offeredFor(song(), signedIn = true))
        assertFalse(SongLibrary.offeredFor(song(), signedIn = false))
        // A file on the device.
        assertFalse(SongLibrary.offeredFor(song(localUri = "content://media/1"), signedIn = true))
        // Tracks from other sources (Spotify, Plex, Jellyfin, addons) are keyed, not video ids.
        assertFalse(SongLibrary.offeredFor(song(videoId = "src:plex-1::12345"), signedIn = true))
        assertFalse(SongLibrary.offeredFor(song(videoId = "spotify:track:abc"), signedIn = true))
    }
}
