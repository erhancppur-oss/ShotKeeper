package com.maximasoft.shotkeeper.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.maximasoft.shotkeeper.R
import com.maximasoft.shotkeeper.data.ShotEntity
import com.maximasoft.shotkeeper.data.ShotStatus
import java.util.concurrent.TimeUnit

/** Full screen: image, recognized text (selectable), timer and delete. */
@Composable
fun ShotViewer(shot: ShotEntity, vm: MainViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.Default.Close, stringResource(R.string.close)) }
                    Text(stringResource(categoryLabel(shot.category)), style = MaterialTheme.typography.titleMedium)
                }
                Thumb(shot.uri, Modifier.weight(1f).fillMaxWidth(), sizePx = 1600, contentScale = ContentScale.Fit)
                Column(Modifier.padding(16.dp)) {
                    val text = shot.ocrText?.trim().orEmpty()
                    SelectionContainer {
                        Text(
                            text.ifEmpty { stringResource(R.string.no_text) },
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.heightIn(max = 120.dp).verticalScroll(rememberScrollState()),
                        )
                    }
                    Text(
                        stringResource(R.string.timer_title),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                    )
                    val daysLeft = shot.expireAt?.let {
                        ((it - System.currentTimeMillis()) / TimeUnit.DAYS.toMillis(1)).toInt() + 1
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1 to R.string.timer_1d, 7 to R.string.timer_7d, 30 to R.string.timer_30d)
                            .forEach { (days, label) ->
                                FilterChip(
                                    selected = false,
                                    onClick = { vm.setTimer(shot, days); onClose() },
                                    label = { Text(stringResource(label)) },
                                )
                            }
                        FilterChip(
                            selected = shot.status == ShotStatus.KEEP,
                            onClick = { vm.setTimer(shot, null); onClose() },
                            label = { Text(stringResource(R.string.timer_forever)) },
                        )
                    }
                    if (shot.status == ShotStatus.TIMED && daysLeft != null) {
                        Text(stringResource(R.string.expires_in, daysLeft.coerceAtLeast(0)), style = MaterialTheme.typography.bodySmall)
                    } else if (shot.status == ShotStatus.KEEP) {
                        Text(stringResource(R.string.kept_forever), style = MaterialTheme.typography.bodySmall)
                    }
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(enabled = text.isNotEmpty(), onClick = { copy(context, text) }) {
                            Icon(Icons.Default.ContentCopy, null)
                            Text(stringResource(R.string.copy_text), Modifier.padding(start = 6.dp))
                        }
                        OutlinedButton(onClick = { vm.markDelete(shot); onClose() }) {
                            Icon(Icons.Default.Delete, null)
                            Text(stringResource(R.string.action_delete), Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
        }
    }
}

private fun copy(context: Context, text: String) {
    val cm = context.getSystemService(ClipboardManager::class.java)
    cm.setPrimaryClip(ClipData.newPlainText("text", text))
    Toast.makeText(context, R.string.text_copied, Toast.LENGTH_SHORT).show()
}
