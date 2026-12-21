package com.rikchat.temanggungkita.data.local

import androidx.room.*

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey val id: String,
    val title: String, val body: String, val category: String, val district: String,
    val status: String, val authorName: String, val authorId: String,
    val createdAt: Long, val lat: Double, val lng: Double,
    val photoUris: String = "", val tags: String = "",
    val confirmStill: Int = 0, val confirmDone: Int = 0,
    val bookmarked: Boolean = false, val pinned: Boolean = false,
    val moderation: String = "approved", // pending|approved|rejected|hidden
    val reportCount: Int = 0, val isSample: Boolean = false,
    val syncState: String = "synced" // synced|pending (offline queue)
)

@Entity(tableName = "comments")
data class CommentEntity(
    @PrimaryKey val id: String, val postId: String, val parentId: String?,
    val authorName: String, val authorId: String, val body: String,
    val createdAt: Long, val upvotes: Int = 0, val level: Int = 0,
    val syncState: String = "synced"
)

@Entity(tableName = "facilities")
data class FacilityEntity(
    @PrimaryKey val id: String, val name: String, val type: String, val district: String,
    val addressHint: String, val openHours: String, val accessibilityTags: String,
    val lat: Double, val lng: Double, val verifiedCount: Int = 0,
    val isSample: Boolean = false, val syncState: String = "synced"
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String, val title: String, val body: String,
    val createdAt: Long, val isRead: Boolean = false, val kind: String = "info"
)

@Entity(tableName = "confirmations", primaryKeys = ["postId", "userId"])
data class ConfirmationEntity(val postId: String, val userId: String, val kind: String, val createdAt: Long)

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey val id: String, val postId: String, val reporterId: String,
    val reason: String, val createdAt: Long
)

@Entity(tableName = "facility_verifications", primaryKeys = ["facilityId", "userId"])
data class FacilityVerificationEntity(val facilityId: String, val userId: String, val stillValid: Boolean, val createdAt: Long)

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1, val name: String = "Warga Temanggung",
    val email: String = "", val favoriteDistricts: String = "Temanggung,Parakan",
    val reputation: Int = 120, val dataSaver: Boolean = false,
    val darkTheme: Boolean? = null, val ethicsAccepted: Boolean = false,
    val suspended: Boolean = false, val createdAt: Long = System.currentTimeMillis()
)
