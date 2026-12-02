package com.music.bitchord.widget

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * What the home-screen widgets show, as the listener set it in Settings > Widget.
 *
 * Kept in the widgets' own preferences file and read from there on every draw,
 * because a widget is drawn by a receiver that may be the first thing in a fresh
 * process; the flows are for the Settings page only.
 */
object WidgetSettings {

    enum class TextPosition { BOTTOM, TOP }

    enum class TextAlign { LEFT, CENTER, RIGHT }

    /** One reading of every setting, for a draw. */
    data class Values(
        val showControls: Boolean = true,
        val showSongName: Boolean = true,
        val showArtist: Boolean = true,
        val textPosition: TextPosition = TextPosition.BOTTOM,
        val textAlign: TextAlign = TextAlign.LEFT,
        /** The 2×2 widget shows the app's icon while the app is closed. */
        val iconWhenClosed: Boolean = false,
        /** The widgets show the app's icon while the song is paused. */
        val iconWhenPaused: Boolean = false,
    )

    val showControls = MutableStateFlow(true)
    val showSongName = MutableStateFlow(true)
    val showArtist = MutableStateFlow(true)
    val textPosition = MutableStateFlow(TextPosition.BOTTOM)
    val textAlign = MutableStateFlow(TextAlign.LEFT)
    val iconWhenClosed = MutableStateFlow(false)
    val iconWhenPaused = MutableStateFlow(false)

    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        val now = read(context)
        showControls.value = now.showControls
        showSongName.value = now.showSongName
        showArtist.value = now.showArtist
        textPosition.value = now.textPosition
        textAlign.value = now.textAlign
        iconWhenClosed.value = now.iconWhenClosed
        iconWhenPaused.value = now.iconWhenPaused
    }

    fun read(context: Context): Values {
        val p = prefs(context)
        return Values(
            showControls = p.getBoolean(KEY_CONTROLS, true),
            showSongName = p.getBoolean(KEY_SONG_NAME, true),
            showArtist = p.getBoolean(KEY_ARTIST, true),
            textPosition = TextPosition.entries.firstOrNull { it.name == p.getString(KEY_POSITION, null) }
                ?: TextPosition.BOTTOM,
            textAlign = TextAlign.entries.firstOrNull { it.name == p.getString(KEY_ALIGN, null) }
                ?: TextAlign.LEFT,
            iconWhenClosed = p.getBoolean(KEY_ICON, false),
            iconWhenPaused = p.getBoolean(KEY_ICON_PAUSED, false),
        )
    }

    fun setShowControls(value: Boolean) = change { it.putBoolean(KEY_CONTROLS, value) }.also { showControls.value = value }
    fun setShowSongName(value: Boolean) = change { it.putBoolean(KEY_SONG_NAME, value) }.also { showSongName.value = value }
    fun setShowArtist(value: Boolean) = change { it.putBoolean(KEY_ARTIST, value) }.also { showArtist.value = value }
    fun setTextPosition(value: TextPosition) = change { it.putString(KEY_POSITION, value.name) }.also { textPosition.value = value }
    fun setTextAlign(value: TextAlign) = change { it.putString(KEY_ALIGN, value.name) }.also { textAlign.value = value }
    fun setIconWhenClosed(value: Boolean) = change { it.putBoolean(KEY_ICON, value) }.also { iconWhenClosed.value = value }
    fun setIconWhenPaused(value: Boolean) = change { it.putBoolean(KEY_ICON_PAUSED, value) }.also { iconWhenPaused.value = value }

    /** Writes, then redraws every placed widget so the change shows at once. */
    private fun change(edit: (android.content.SharedPreferences.Editor) -> Unit) {
        val context = appContext ?: return
        prefs(context).edit().also(edit).apply()
        MediaWidget.refresh(context)
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences("bitchord_widget", Context.MODE_PRIVATE)

    private const val KEY_CONTROLS = "setting_controls"
    private const val KEY_SONG_NAME = "setting_song_name"
    private const val KEY_ARTIST = "setting_artist"
    private const val KEY_POSITION = "setting_text_position"
    private const val KEY_ALIGN = "setting_text_align"
    private const val KEY_ICON = "setting_icon_when_closed"
    private const val KEY_ICON_PAUSED = "setting_icon_when_paused"
}
