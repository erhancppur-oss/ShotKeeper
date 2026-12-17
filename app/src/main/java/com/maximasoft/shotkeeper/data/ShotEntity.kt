package com.maximasoft.shotkeeper.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.FtsOptions
import androidx.room.Index
import androidx.room.PrimaryKey

enum class Category { FINANCE, CODES, NOTES, SHOPPING, OTHER, UNSORTED }

/**
 * NEW = no decision yet (cleanup queue), KEEP = forever, TIMED = expires at [ShotEntity.expireAt],
 * DELETE = in the delete basket. A row leaves the table only after Android confirmed the delete.
 */
enum class ShotStatus { NEW, KEEP, TIMED, DELETE }

object OcrState {
    const val PENDING = 0
    const val DONE = 1
    const val FAILED = 2
}

@Entity(
    tableName = "shots",
    indices = [
        Index("expire_at"),
        Index(value = ["status", "date_taken"]),
        Index(value = ["category", "date_taken"]),
        Index("ocr_state"),
    ],
)
data class ShotEntity(
    /** MediaStore _ID; also the rowid of [ShotFts]. */
    @PrimaryKey @ColumnInfo(name = "media_id") val mediaId: Long,
    @ColumnInfo(name = "uri") val uri: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "date_taken") val dateTaken: Long,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    /** Raw OCR text, for copying. */
    @ColumnInfo(name = "ocr_text") val ocrText: String? = null,
    /** Folded text the FTS index is built from (see TextNorm). */
    @ColumnInfo(name = "search_text") val searchText: String = "",
    @ColumnInfo(name = "category") val category: Category = Category.UNSORTED,
    @ColumnInfo(name = "status") val status: ShotStatus = ShotStatus.NEW,
    @ColumnInfo(name = "expire_at") val expireAt: Long? = null,
    @ColumnInfo(name = "ocr_state") val ocrState: Int = OcrState.PENDING,
    @ColumnInfo(name = "ocr_attempts") val ocrAttempts: Int = 0,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
)

/** External-content FTS4 table: the text is stored once, Room's triggers keep it in sync. */
@Fts4(contentEntity = ShotEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "shots_fts")
data class ShotFts(
    @ColumnInfo(name = "search_text") val searchText: String,
)

data class CategoryCount(
    @ColumnInfo(name = "category") val category: Category,
    @ColumnInfo(name = "count") val count: Int,
)
