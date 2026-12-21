package com.rikchat.temanggungkita.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Cache JSON mentah dari backend (feed/fasilitas) agar tetap terbaca saat offline. */
@Entity(tableName = "cache")
data class CacheEntity(
    @PrimaryKey val key: String,
    val json: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/** Antrean posting offline: payload createPost lengkap, terkirim saat online. */
@Entity(tableName = "queue_posts")
data class QueuePostEntity(
    @PrimaryKey val id: String,
    val payloadJson: String,
    val title: String,
    val createdAt: Long = System.currentTimeMillis()
)
