package com.maximasoft.shotkeeper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maximasoft.shotkeeper.R
import com.maximasoft.shotkeeper.data.Category
import com.maximasoft.shotkeeper.data.ShotEntity
import com.maximasoft.shotkeeper.data.ShotStatus
import java.util.concurrent.TimeUnit
import kotlin.math.ceil

@Composable
fun LibraryScreen(vm: MainViewModel, limited: Boolean, onAllowAll: () -> Unit, onOpen: (ShotEntity) -> Unit) {
    val query by vm.query.collectAsStateWithLifecycle()
    val selected by vm.category.collectAsStateWithLifecycle()
    val shots by vm.library.collectAsStateWithLifecycle()
    val counts by vm.counts.collectAsStateWithLifecycle()
    val pending by vm.pendingOcr.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = vm::setQuery,
            singleLine = true,
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Default.Clear, stringResource(R.string.close)) }
                }
            },
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = selected == null,
                    onClick = { vm.setCategory(null) },
                    label = { Text(stringResource(R.string.cat_all)) },
                )
            }
            val shown = Category.entries.filter { (counts[it] ?: 0) > 0 || it != Category.UNSORTED }
            items(shown, key = { it.name }) { c ->
                FilterChip(
                    selected = selected == c,
                    onClick = { vm.setCategory(if (selected == c) null else c) },
                    label = { Text(stringResource(categoryLabel(c)) + "  " + (counts[c] ?: 0)) },
                )
            }
        }
        if (limited) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp, 8.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(12.dp))
                    .padding(12.dp, 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.limited_access), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onAllowAll) { Text(stringResource(R.string.allow_all)) }
            }
        }
        if (pending > 0) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp))
            Text(
                stringResource(R.string.indexing, pending),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        if (shots.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(if (query.isBlank()) R.string.empty_library else R.string.no_results),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(108.dp),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(shots, key = { it.mediaId }) { shot -> ShotTile(shot) { onOpen(shot) } }
            }
        }
    }
}

@Composable
fun ShotTile(shot: ShotEntity, overlay: @Composable (Modifier) -> Unit = {}, onClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(),
        modifier = Modifier.aspectRatio(0.56f).clickable(onClick = onClick),
    ) {
        Box(Modifier.fillMaxSize()) {
            Thumb(shot.uri, Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)))
            if (shot.status == ShotStatus.TIMED && shot.expireAt != null) {
                val days = ceil((shot.expireAt - System.currentTimeMillis()).coerceAtLeast(0) /
                    TimeUnit.DAYS.toMillis(1).toDouble()).toInt()
                Row(
                    Modifier.align(Alignment.BottomStart).padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Timer, null, Modifier.size(14.dp), tint = Color.White)
                    Text(stringResource(R.string.days_badge, days), color = Color.White, style = MaterialTheme.typography.labelSmall)
                }
            }
            overlay(Modifier.align(Alignment.TopEnd))
        }
    }
}
