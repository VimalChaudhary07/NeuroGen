package com.vimalchaudhary07.neurogenai.data.room.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.PrimaryKey

@Fts4
@Entity(tableName = "journal_entry_fts")
data class JournalEntryFts(
    @PrimaryKey
    @ColumnInfo(name = "rowid")
    val rowId: Int,
    val entryId: String,
    val content: String,
    val aiInsight: String,
)
