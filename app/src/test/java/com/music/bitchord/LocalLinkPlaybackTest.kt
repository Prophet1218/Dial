package com.music.bitchord

import com.music.bitchord.data.LocalLinks
import com.music.bitchord.data.model.Song
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A YouTube Music song that a file is matched to plays from the file, while the file is there. */
class LocalLinkPlaybackTest {
    private val file = Song(
        videoId = "content://media/external/audio/media/7",
        title = "Blue Monday",
        artist = "New Order",
        thumbnailUrl = null,
        localUri = "content://media/external/audio/media/7",
    )
    private val track = Song(
        videoId = "dQw4w9WgXcQ",
        title = "Blue Monday",
        artist = "New Order",
        thumbnailUrl = null,
        albumId = "MPREb_album",
        artistId = "UC_artist",
    )

    @After
    fun reset() {
        LocalLinks.unlink(file)
        LocalLinks.seen(emptySet())
    }

    @Test
    fun aMatchedSongPlaysFromTheFile() {
        LocalLinks.link(file, track)
        LocalLinks.seen(listOf(file.localUri!!))
        assertEquals(file.localUri, LocalLinks.fileFor("dQw4w9WgXcQ"))
        assertNull(LocalLinks.fileFor("9bZkp7q19f0"))
    }

    @Test
    fun aFileNoLongerOnTheDeviceIsNotPlayed() {
        LocalLinks.link(file, track)
        LocalLinks.seen(emptySet())
        assertNull(LocalLinks.fileFor("dQw4w9WgXcQ"))
    }

    @Test
    fun aLetGoMatchIsNotPlayed() {
        LocalLinks.link(file, track)
        LocalLinks.seen(listOf(file.localUri!!))
        LocalLinks.unlink(file)
        assertNull(LocalLinks.fileFor("dQw4w9WgXcQ"))
    }
}
