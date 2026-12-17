package com.maximasoft.shotkeeper.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maximasoft.shotkeeper.R
import com.maximasoft.shotkeeper.data.ShotEntity
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

private val KeepGreen = Color(0xFF2E9E5B)
private val DeleteRed = Color(0xFFD64545)
private val LaterAmber = Color(0xFFE0A100)

/**
 * Tinder-style cleanup: right = keep, left = delete (goes to the delete basket, one system
 * dialog later for the whole batch), up = delete in 7 days. Buttons do the same for accessibility.
 */
@Composable
fun CleanupScreen(vm: MainViewModel, onOpen: (ShotEntity) -> Unit) {
    val queue by vm.cleanupQueue.collectAsStateWithLifecycle()
    val left by vm.cleanupCount.collectAsStateWithLifecycle()
    val canUndo by vm.canUndo.collectAsStateWithLifecycle()
    var command by remember { mutableStateOf<SwipeAction?>(null) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text(
            stringResource(R.string.cleanup_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
        if (left > 0) {
            Text(
                stringResource(R.string.cleanup_left, left),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (queue.isEmpty()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.DoneAll, null, Modifier.size(64.dp), tint = KeepGreen)
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.cleanup_done), style = MaterialTheme.typography.titleLarge)
                }
            } else {
                // Card under the top one, slightly smaller: makes the deck feel physical.
                queue.getOrNull(1)?.let { next ->
                    ShotCard(next, Modifier.fillMaxSize().padding(16.dp).graphicsLayer { scaleX = 0.94f; scaleY = 0.94f })
                }
                val top = queue.first()
                androidx.compose.runtime.key(top.mediaId) {
                    SwipeCard(
                        shot = top,
                        command = command,
                        onCommandDone = { command = null },
                        onDecide = { vm.decide(top, it) },
                        onTap = { onOpen(top) },
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val enabled = queue.isNotEmpty() && command == null
            IconButton(onClick = vm::undo, enabled = canUndo) {
                Icon(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.action_undo))
            }
            RoundAction(Icons.Default.Close, R.string.action_delete, DeleteRed, enabled) { command = SwipeAction.DELETE }
            RoundAction(Icons.Default.Schedule, R.string.action_later, LaterAmber, enabled) { command = SwipeAction.LATER }
            RoundAction(Icons.Default.Check, R.string.action_keep, KeepGreen, enabled) { command = SwipeAction.KEEP }
        }
    }
}

@Composable
private fun RoundAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: Int,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledIconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.size(60.dp),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = color, contentColor = Color.White),
        ) { Icon(icon, null, Modifier.size(30.dp)) }
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun SwipeCard(
    shot: ShotEntity,
    command: SwipeAction?,
    onCommandDone: () -> Unit,
    onDecide: (SwipeAction) -> Unit,
    onTap: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(16.dp)) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val offset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
        val scope = rememberCoroutineScope()
        var decided by remember { mutableStateOf(false) }

        suspend fun fly(action: SwipeAction) {
            if (decided) return
            decided = true
            val target = when (action) {
                SwipeAction.KEEP -> Offset(w * 1.6f, offset.value.y)
                SwipeAction.DELETE -> Offset(-w * 1.6f, offset.value.y)
                SwipeAction.LATER -> Offset(offset.value.x, -h * 1.4f)
            }
            offset.animateTo(target, tween(230))
            onDecide(action) // the row leaves the queue, the next card takes this place
        }

        LaunchedEffect(command) {
            val c = command ?: return@LaunchedEffect
            fly(c)
            onCommandDone()
        }

        val o = offset.value
        val keepAlpha = (o.x / (w * 0.28f)).coerceIn(0f, 1f)
        val deleteAlpha = (-o.x / (w * 0.28f)).coerceIn(0f, 1f)
        val laterAlpha = (-o.y / (h * 0.2f)).coerceIn(0f, 1f)

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = o.x
                    translationY = o.y
                    rotationZ = (o.x / w) * 12f
                }
                .pointerInput(shot.mediaId) {
                    detectDragGestures(
                        onDrag = { change, amount ->
                            change.consume()
                            scope.launch { offset.snapTo(offset.value + amount) }
                        },
                        onDragEnd = {
                            scope.launch {
                                val v = offset.value
                                when {
                                    v.x > w * 0.28f -> fly(SwipeAction.KEEP)
                                    v.x < -w * 0.28f -> fly(SwipeAction.DELETE)
                                    v.y < -h * 0.2f -> fly(SwipeAction.LATER)
                                    else -> offset.animateTo(Offset.Zero, spring())
                                }
                            }
                        },
                        onDragCancel = { scope.launch { offset.animateTo(Offset.Zero, spring()) } },
                    )
                },
        ) {
            ShotCard(shot, Modifier.fillMaxSize().clickable(onClick = onTap))
            Stamp(R.string.action_keep, KeepGreen, keepAlpha, -12f, Modifier.align(Alignment.TopStart))
            Stamp(R.string.action_delete, DeleteRed, deleteAlpha, 12f, Modifier.align(Alignment.TopEnd))
            Stamp(R.string.action_later, LaterAmber, laterAlpha, 0f, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun Stamp(label: Int, color: Color, alpha: Float, angle: Float, modifier: Modifier) {
    if (alpha <= 0f) return
    Text(
        stringResource(label).uppercase(),
        color = color,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Black,
        modifier = modifier
            .padding(28.dp)
            .graphicsLayer { this.alpha = alpha }
            .rotate(angle)
            .background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

@Composable
private fun ShotCard(shot: ShotEntity, modifier: Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.fillMaxSize()) {
            Thumb(
                shot.uri,
                Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                sizePx = 1080,
                contentScale = ContentScale.Fit,
            )
            Column(Modifier.padding(12.dp)) {
                Text(
                    stringResource(categoryLabel(shot.category)) + " · " +
                        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(shot.dateTaken)),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                val firstLine = shot.ocrText?.lineSequence()?.firstOrNull { it.isNotBlank() }
                if (firstLine != null) {
                    Text(firstLine, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
