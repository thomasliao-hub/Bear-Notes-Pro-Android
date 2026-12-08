package com.bearnotes.pro.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey val id: String,
    val title: String,
    val preview: String,
    val documentJson: String,
    val markdownCache: String = "",
    val isPinned: Boolean = false,
    val isTrashed: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val revision: Long = 1,
    val deletedAt: Long? = null,
    val deviceId: String = "local"
)
