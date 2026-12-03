package com.music.bitchord.data.plex

import coil3.ImageLoader
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import com.music.bitchord.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import okio.Buffer
import okio.FileSystem
import java.io.IOException

/**
 * Covers off the Plex server: `plexart://<server>/<thumb path>` is fetched
 * from the server's picture scaler at the connection in use, with the token
 * in a header. The address Coil caches under has neither.
 */
object PlexArt {
    /** Big enough for the player's sleeve; rows scale it down. */
    private const val SIZE = 600

    /** The picture's bytes. Blocking. */
    fun bytes(url: String): ByteArray {
        val (server, thumb) = PlexConfig.parseArtUrl(url) ?: throw IOException("Not a Plex cover")
        if (server != PlexStore.serverId) throw IOException("A cover from another Plex server")
        val token = PlexStore.serverToken ?: throw IOException("Not signed in to Plex")
        val request = Request.Builder()
            .url(PlexLink.base() + PlexConfig.transcodePath(thumb, SIZE))
            .apply { PlexApi.streamHeaders(token).forEach { (k, v) -> header(k, v) } }
            .get()
            .build()
        return Http.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw PlexHttpException(response.code)
            response.body.bytes()
        }
    }

    /** For Coil, registered with the app's image loader. */
    class Fetcher private constructor(private val url: String) : coil3.fetch.Fetcher {
        override suspend fun fetch(): FetchResult {
            val bytes = withContext(Dispatchers.IO) { bytes(url) }
            return SourceFetchResult(
                source = ImageSource(Buffer().write(bytes), FileSystem.SYSTEM),
                mimeType = "image/jpeg",
                dataSource = coil3.decode.DataSource.NETWORK,
            )
        }

        class Factory : coil3.fetch.Fetcher.Factory<String> {
            override fun create(data: String, options: Options, imageLoader: ImageLoader): coil3.fetch.Fetcher? =
                if (PlexConfig.isArtUrl(data)) Fetcher(data) else null
        }
    }
}
