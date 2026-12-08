package com.music.bitchord.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.LikesLibrarySync
import com.music.bitchord.data.LikesToLibrary

/**
 * Miscellaneous's "Sync likes to library": asks once, then runs
 * [LikesLibrarySync]. The row shows the progress, a Cancel while it runs,
 * and the result per source when it ends. The sync goes on when Settings
 * closes; the row shows it again when Settings opens.
 */
@Composable
internal fun SyncLikesToLibraryRow(title: String) {
    val context = LocalContext.current
    val state by LikesLibrarySync.state.collectAsStateWithLifecycle()
    var confirming by rememberSaveable { mutableStateOf(false) }
    val shown = state.running || state.end != null
    SettingsRow(
        icon = Icons.Rounded.LibraryAdd,
        title = title,
        subtitle = stringResource(R.string.sync_likes_to_library_subtitle),
        subtitleContent = if (shown) {
            { SyncLikesStatus(state) }
        } else {
            null
        },
        trailing = if (state.running) {
            { TextButton(onClick = LikesLibrarySync::cancel) { Text(stringResource(R.string.cancel)) } }
        } else {
            null
        },
        onClick = { if (!state.running) confirming = true },
    )
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(title) },
            text = { Text(stringResource(R.string.sync_likes_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirming = false
                    LikesLibrarySync.start(context)
                }) { Text(stringResource(R.string.sync_likes_start)) }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun SyncLikesStatus(state: LikesToLibrary.State) {
    val lines = buildList {
        if (state.running) {
            val source = state.source?.label
            add(
                when {
                    state.step == LikesToLibrary.Step.WAITING -> stringResource(R.string.sync_likes_waiting)
                    source == null -> stringResource(R.string.sync_likes_reading_library)
                    state.step == LikesToLibrary.Step.CHECKING ->
                        stringResource(R.string.sync_likes_checking, source, state.done, state.total)
                    else -> stringResource(R.string.sync_likes_reading, source)
                },
            )
            val t = state.totals
            add(stringResource(R.string.sync_likes_totals, t.added, t.already, t.notFound, t.failed))
        } else {
            add(
                when (state.end) {
                    LikesToLibrary.End.CANCELLED -> stringResource(R.string.sync_likes_cancelled)
                    LikesToLibrary.End.TOO_MANY_ERRORS -> stringResource(R.string.sync_likes_too_many_errors)
                    LikesToLibrary.End.NOT_SIGNED_IN -> stringResource(R.string.sync_likes_sign_in)
                    else -> stringResource(R.string.sync_likes_done)
                },
            )
            state.counts.forEach { (source, c) ->
                add(
                    if (c.readFailed) {
                        stringResource(R.string.sync_likes_source_read_failed, source.label)
                    } else {
                        stringResource(R.string.sync_likes_source_result, source.label, c.added, c.already, c.notFound, c.failed)
                    },
                )
            }
        }
    }
    Column {
        lines.forEach { line ->
            Text(
                text = line,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
