package com.maximasoft.shotkeeper.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import com.maximasoft.shotkeeper.App
import com.maximasoft.shotkeeper.data.Category
import com.maximasoft.shotkeeper.data.ShotEntity
import com.maximasoft.shotkeeper.ocr.TextNorm
import com.maximasoft.shotkeeper.work.Work
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SwipeAction { KEEP, DELETE, LATER }

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = App.of(app).repo
    private val dao = repo.dao

    private fun <T> kotlinx.coroutines.flow.Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    // ---- Library + FTS search ----
    private val _query = MutableStateFlow("")
    val query = _query.asStateFlow()
    private val _category = MutableStateFlow<Category?>(null)
    val category = _category.asStateFlow()

    fun setQuery(q: String) { _query.value = q }
    fun setCategory(c: Category?) { _category.value = c }

    val library: StateFlow<List<ShotEntity>> =
        combine(_query.debounce(120), _category) { q, c -> TextNorm.ftsQuery(q) to c }
            .flatMapLatest { (match, c) ->
                when {
                    match != null -> dao.search(match).map { list -> if (c == null) list else list.filter { it.category == c } }
                    c != null -> dao.observeCategory(c.name)
                    else -> dao.observeAll()
                }
            }
            .state(emptyList())

    val counts: StateFlow<Map<Category, Int>> =
        dao.categoryCounts().map { list -> list.associate { it.category to it.count } }.state(emptyMap())

    val pendingOcr: StateFlow<Int> = dao.pendingOcrCount().state(0)

    // ---- Swipe cleanup ----
    val cleanupQueue: StateFlow<List<ShotEntity>> = dao.cleanupQueue().state(emptyList())
    val cleanupCount: StateFlow<Int> = dao.cleanupCount().state(0)

    private val undoStack = ArrayDeque<List<ShotEntity>>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo = _canUndo.asStateFlow()

    fun decide(shot: ShotEntity, action: SwipeAction) {
        remember(listOf(shot))
        viewModelScope.launch {
            val ids = listOf(shot.mediaId)
            when (action) {
                SwipeAction.KEEP -> repo.setTimer(ids, null)
                SwipeAction.DELETE -> repo.markDelete(ids)
                SwipeAction.LATER -> repo.setTimer(ids, 7)
            }
        }
    }

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        _canUndo.value = undoStack.isNotEmpty()
        viewModelScope.launch { repo.restore(previous) }
    }

    private fun remember(shots: List<ShotEntity>) {
        undoStack.addLast(shots)
        if (undoStack.size > 50) undoStack.removeFirst()
        _canUndo.value = true
    }

    // ---- Delete basket ----
    private val now = MutableStateFlow(System.currentTimeMillis())
    fun refreshClock() { now.value = System.currentTimeMillis() }
    val bin: StateFlow<List<ShotEntity>> = now.flatMapLatest { dao.bin(it) }.state(emptyList())
    val binCount: StateFlow<Int> = now.flatMapLatest { dao.binCount(it) }.state(0)

    // ---- Single-shot actions ----
    fun setTimer(shot: ShotEntity, days: Int?) {
        remember(listOf(shot))
        viewModelScope.launch { repo.setTimer(listOf(shot.mediaId), days) }
    }

    fun markDelete(shot: ShotEntity) {
        remember(listOf(shot))
        viewModelScope.launch { repo.markDelete(listOf(shot.mediaId)) }
    }

    fun keep(shot: ShotEntity) = setTimer(shot, null)

    fun onDeleted(ids: List<Long>) {
        viewModelScope.launch { repo.onDeleted(ids) }
    }

    fun rescan() {
        viewModelScope.launch {
            repo.resetFailedOcr()
            Work.startIndex(getApplication(), ExistingWorkPolicy.REPLACE)
        }
    }
}
