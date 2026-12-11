package com.org.debrebirhan.eventpulse.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "event_summaries")
data class EventSummaryEntity(
    @PrimaryKey val id: String,
    val title: String = "",
    val description: String = "",
    val date: String = "",
    val time: String = "",
    val location: String = "",
    val category: String = "",
    val imageUrl: String = "",
    val price: String = "0",
    val capacity: String = "0",
    val bookedCount: Int = 0,
    val status: String = "published",
    val lastSyncedAt: Long = System.currentTimeMillis()
)
