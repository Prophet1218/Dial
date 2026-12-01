package com.music.bitchord.data.canvas

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.exoplayer.hls.playlist.HlsMediaPlaylist
import androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist
import androidx.media3.exoplayer.hls.playlist.HlsPlaylistParser
import com.music.bitchord.data.TrackLog
import com.music.bitchord.data.model.Song
import com.music.bitchord.download.DownloadFolder
import java.io.File
import java.io.OutputStream

/**
 * What goes in a downloaded song's own folder beside its audio file, under
 * Music/Dial/Artist/Album/Song: its Canvas as a video file, its cover and its
 * lyrics. "Download canvases" asks for full file access to do it: the media
 * library Dial saves through takes only audio files in the Music folder.
 *
 * The Canvas is read back out of the saved copy the player uses offline (see
 * [CanvasDownloads]), so nothing is fetched twice: an Apple clip's HLS pieces
 * one after the other (its init segment, then each part) make one MP4.
 */
@OptIn(UnstableApi::class)
internal object SongFolderExtras {

    private const val TAG = "BitChord"

    /** Whether Dial may write video and other files in the Music folder. */
    fun allowed(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()

    /**
     * The song's folder on disk, from where its audio file was saved, or null
     * where that is not in shared storage (kept in the app) or can't be read.
     */
    fun folderOf(context: Context, savedUri: String?): File? {
        if (savedUri == null || DownloadFolder.isPrivate(context, savedUri)) return null
        val uri = Uri.parse(savedUri)
        if (uri.scheme == "file") return uri.path?.let { File(it).parentFile }
        val relative = DownloadFolder.relativePath(context, savedUri)
        @Suppress("DEPRECATION")
        return File(Environment.getExternalStorageDirectory(), relative)
    }

    /**
     * Writes the Canvas saved as [stored] into [folder] as `Canvas.mp4` (or
     * the music video's own container), through [read], the saved copy.
     */
    fun writeCanvas(context: Context, folder: File, stored: CanvasDownloads.Stored, read: DataSource.Factory) {
        runCatching {
            if (!folder.exists()) folder.mkdirs()
            val isHls = stored.musicVideoId == null && stored.url.substringBefore('?').lowercase().endsWith(".m3u8")
            val extension = if (isHls || stored.url.contains("mp4", ignoreCase = true)) "mp4" else "webm"
            val target = File(folder, "Canvas.$extension")
            val part = File(folder, ".Canvas.$extension.part")
            part.outputStream().use { sink ->
                if (isHls) copyHls(stored, read, sink) else copy(read, stored.musicVideoId?.let { "music-video:$it" }, stored.url, sink)
            }
            if (!part.renameTo(target)) error("could not finish ${target.name}")
            MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), null, null)
        }.onFailure { TrackLog.w(TAG, "couldn't put the Canvas in ${folder.path}: ${it.message}") }
    }

    /** Writes the cover as `Cover.jpg` and the lyrics as `Lyrics.lrc`, where there are any. */
    fun writeCoverAndLyrics(context: Context, folder: File, song: Song, cover: ByteArray?, lyrics: String?) {
        runCatching {
            if (!folder.exists()) folder.mkdirs()
            cover?.let { File(folder, "Cover.jpg").writeBytes(it) }
            lyrics?.takeIf { it.isNotBlank() }?.let { File(folder, "Lyrics.lrc").writeText(it) }
            val written = listOfNotNull(
                File(folder, "Cover.jpg").takeIf { cover != null }?.absolutePath,
            )
            if (written.isNotEmpty()) MediaScannerConnection.scanFile(context, written.toTypedArray(), null, null)
        }.onFailure { TrackLog.w(TAG, "couldn't put the cover or lyrics of '${song.title}' in ${folder.path}: ${it.message}") }
    }

    private fun copyHls(stored: CanvasDownloads.Stored, read: DataSource.Factory, sink: OutputStream) {
        val parser = HlsPlaylistParser()
        val top = parser.parse(Uri.parse(stored.url), readAll(read, null, stored.url).inputStream())
        val media = when (top) {
            is HlsMediaPlaylist -> top
            is HlsMultivariantPlaylist -> {
                val variant = top.variants[stored.variant ?: 0]
                parser.parse(variant.url, readAll(read, null, variant.url.toString()).inputStream()) as HlsMediaPlaylist
            }
            else -> error("not a playlist")
        }
        var lastInit: String? = null
        for (segment in media.segments) {
            segment.initializationSegment?.let { init ->
                val key = init.url + "@" + init.byteRangeOffset
                if (key != lastInit) {
                    copy(read, null, resolve(media.baseUri, init.url), sink, init.byteRangeOffset, init.byteRangeLength)
                    lastInit = key
                }
            }
            copy(read, null, resolve(media.baseUri, segment.url), sink, segment.byteRangeOffset, segment.byteRangeLength)
        }
    }

    private fun resolve(base: String, url: String): String = androidx.media3.common.util.UriUtil.resolve(base, url)

    private fun readAll(read: DataSource.Factory, key: String?, url: String): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        copy(read, key, url, out)
        return out.toByteArray()
    }

    private fun copy(
        read: DataSource.Factory,
        key: String?,
        url: String,
        sink: OutputStream,
        offset: Long = 0L,
        length: Long = androidx.media3.common.C.LENGTH_UNSET.toLong(),
    ) {
        val source = read.createDataSource()
        val spec = DataSpec.Builder()
            .setUri(url)
            .setPosition(offset)
            .setLength(length)
            .apply { if (key != null) setKey(key) }
            .build()
        try {
            source.open(spec)
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = source.read(buffer, 0, buffer.size)
                if (n == androidx.media3.common.C.RESULT_END_OF_INPUT) break
                sink.write(buffer, 0, n)
            }
        } finally {
            source.close()
        }
    }
}
