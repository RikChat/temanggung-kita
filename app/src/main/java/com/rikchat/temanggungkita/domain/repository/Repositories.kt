package com.rikchat.temanggungkita.domain.repository

import com.rikchat.temanggungkita.data.local.*
import com.rikchat.temanggungkita.domain.model.AppResult
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak repository. Implementasi saat ini: Room offline-first.
 * Saat project Supabase tersedia, buat SupabaseCommunityRepository dengan kontrak yang sama
 * (Auth OTP/Email, PostgREST + Realtime, Storage foto, RLS di supabase/schema.sql),
 * Room tetap menjadi cache + antrean offline (syncState=pending di-push saat online).
 */
interface CommunityRepository {
    fun posts(): Flow<List<PostEntity>>
    fun comments(): Flow<List<CommentEntity>>
    fun facilities(): Flow<List<FacilityEntity>>
    fun notifications(): Flow<List<NotificationEntity>>
    fun profile(): Flow<ProfileEntity?>
    fun pendingCount(): Flow<Int>
    suspend fun seedIfEmpty()
    suspend fun createPost(post: PostEntity): AppResult<String>
    suspend fun createFacility(facility: FacilityEntity): AppResult<String>
    suspend fun addComment(comment: CommentEntity): AppResult<String>
    suspend fun confirm(post: PostEntity, userId: String, stillHappening: Boolean): AppResult<Unit>
    suspend fun report(postId: String, userId: String, reason: String): AppResult<Unit>
    suspend fun verifyFacility(facilityId: String, userId: String, stillValid: Boolean)
    suspend fun toggleBookmark(post: PostEntity)
    suspend fun upvote(commentId: String)
    suspend fun moderate(postId: String, moderation: String, pinned: Boolean)
    suspend fun saveProfile(profile: ProfileEntity)
    suspend fun markNotificationsRead()
    suspend fun notify(title: String, body: String, kind: String = "info")
    suspend fun deleteAccountData(authorId: String)
}
