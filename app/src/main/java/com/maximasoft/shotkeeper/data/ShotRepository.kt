package com.maximasoft.shotkeeper.data

import android.content.Context
import android.net.Uri
import com.maximasoft.shotkeeper.Prefs
import com.maximasoft.shotkeeper.ocr.Categorizer
import com.maximasoft.shotkeeper.ocr.OcrEngine
import com.maximasoft.shotkeeper.ocr.OcrResult
import com.maximasoft.shotkeeper.ocr.TextNorm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class ShotRepository(
    private val context: Context,
    val dao: ShotDao,
    private val ocr: OcrEngine,
    private val prefs: Prefs,
) {
    /** Adds every screenshot MediaStore has and drops rows whose image is gone. Cheap: no OCR. */
    suspend fun syncAll() = withContext(Dispatchers.IO) {
        val media = ScreenshotSource.query(context)
        insert(media)
        val alive = media.mapTo(HashSet()) { it.id }
        dao.allIds().filterNot { it in alive }.chunked(500).forEach { dao.deleteIds(it) }
    }

    /** Screenshots added after the last one we saw (for the "how long to keep?" notification). */
    suspend fun syncNew(): List<ShotEntity> = withContext(Dispatchers.IO) {
        val since = prefs.lastSeenAddedSec
        val fresh = ScreenshotSource.query(context, since)
        if (fresh.isEmpty()) return@withContext emptyList()
        insert(fresh)
        prefs.lastSeenAddedSec = fresh.maxOf { it.dateAddedSec }
        dao.getMany(fresh.map { it.id })
    }

    private suspend fun insert(media: List<MediaShot>) {
        media.chunked(500).forEach { chunk ->
            dao.insertIgnore(chunk.map {
                ShotEntity(
                    mediaId = it.id,
                    uri = it.uri.toString(),
                    displayName = it.name,
                    dateTaken = it.dateTaken,
                    sizeBytes = it.size,
                    searchText = TextNorm.normalize(it.name),
                )
            })
        }
    }

    /** @return false when the OCR model is not ready yet (Play services still downloading it). */
    suspend fun ocrOne(shot: ShotEntity): Boolean {
        val now = System.currentTimeMillis()
        when (val r = ocr.read(Uri.parse(shot.uri))) {
            is OcrResult.Text -> dao.updateOcr(
                id = shot.mediaId,
                text = r.text,
                search = TextNorm.normalize(r.text + " " + shot.displayName),
                category = Categorizer.categorize(r.text).name,
                state = OcrState.DONE,
                attempts = shot.ocrAttempts + 1,
                now = now,
            )
            OcrResult.Unreadable -> {
                val attempts = shot.ocrAttempts + 1
                val failed = attempts >= 3
                dao.updateOcr(
                    id = shot.mediaId,
                    text = null,
                    search = shot.searchText,
                    category = (if (failed) Category.OTHER else shot.category).name,
                    state = if (failed) OcrState.FAILED else OcrState.PENDING,
                    attempts = attempts,
                    now = now,
                )
            }
            OcrResult.NotReady -> return false
        }
        return true
    }

    /** OCRs a batch of pending screenshots. @return how many are still pending, or -1 if the model is not ready. */
    suspend fun ocrPending(batch: Int = 25): Int {
        val pending = dao.pendingOcr(batch)
        for (shot in pending) if (!ocrOne(shot)) return -1
        return dao.pendingOcr(1).size
    }

    /** days == null → keep forever. */
    suspend fun setTimer(ids: List<Long>, days: Int?) {
        val now = System.currentTimeMillis()
        if (days == null) {
            dao.setStatus(ids, ShotStatus.KEEP.name, null, now)
        } else {
            dao.setStatus(ids, ShotStatus.TIMED.name, now + TimeUnit.DAYS.toMillis(days.toLong()), now)
        }
    }

    suspend fun markDelete(ids: List<Long>) =
        dao.setStatus(ids, ShotStatus.DELETE.name, null, System.currentTimeMillis())

    /** Undo: put rows back exactly as they were. */
    suspend fun restore(previous: List<ShotEntity>) {
        val now = System.currentTimeMillis()
        previous.forEach { dao.setStatus(listOf(it.mediaId), it.status.name, it.expireAt, now) }
    }

    /** Android confirmed the delete/trash request. */
    suspend fun onDeleted(ids: List<Long>) = ids.chunked(500).forEach { dao.deleteIds(it) }

    suspend fun resetFailedOcr() = dao.resetFailedOcr()
}
