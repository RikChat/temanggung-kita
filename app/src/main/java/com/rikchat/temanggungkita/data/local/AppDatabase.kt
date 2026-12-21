package com.rikchat.temanggungkita.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PostDao {
    @Query("SELECT * FROM posts WHERE moderation != 'rejected' ORDER BY pinned DESC, createdAt DESC")
    fun observeAll(): Flow<List<PostEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(post: PostEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(posts: List<PostEntity>)
    @Query("SELECT COUNT(*) FROM posts") suspend fun count(): Int
    @Query("UPDATE posts SET bookmarked = :value WHERE id = :id") suspend fun setBookmark(id: String, value: Boolean)
    @Query("UPDATE posts SET confirmStill = confirmStill + :dStill, confirmDone = confirmDone + :dDone, status = :status WHERE id = :id")
    suspend fun applyConfirmation(id: String, dStill: Int, dDone: Int, status: String)
    @Query("UPDATE posts SET reportCount = reportCount + 1, moderation = CASE WHEN reportCount + 1 >= 3 THEN 'hidden' ELSE moderation END WHERE id = :id")
    suspend fun addReport(id: String)
    @Query("UPDATE posts SET moderation = :moderation, pinned = :pinned WHERE id = :id")
    suspend fun moderate(id: String, moderation: String, pinned: Boolean)
    @Query("DELETE FROM posts WHERE authorId = :authorId") suspend fun deleteByAuthor(authorId: String)
}

@Dao
interface CommentDao {
    @Query("SELECT * FROM comments ORDER BY createdAt ASC") fun observeAll(): Flow<List<CommentEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(comment: CommentEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(comments: List<CommentEntity>)
    @Query("UPDATE comments SET upvotes = upvotes + 1 WHERE id = :id") suspend fun upvote(id: String)
}

@Dao
interface FacilityDao {
    @Query("SELECT * FROM facilities ORDER BY district, name") fun observeAll(): Flow<List<FacilityEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(facility: FacilityEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(facilities: List<FacilityEntity>)
    @Query("UPDATE facilities SET verifiedCount = verifiedCount + :delta WHERE id = :id") suspend fun addVerification(id: String, delta: Int)
}

@Dao
interface MiscDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC") fun observeNotifications(): Flow<List<NotificationEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertNotification(n: NotificationEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertNotifications(list: List<NotificationEntity>)
    @Query("UPDATE notifications SET isRead = 1") suspend fun markAllRead()
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertConfirmation(c: ConfirmationEntity)
    @Query("SELECT * FROM confirmations WHERE postId = :postId AND userId = :userId") suspend fun confirmation(postId: String, userId: String): ConfirmationEntity?
    @Insert suspend fun insertReport(r: ReportEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertFacilityVerification(v: FacilityVerificationEntity)
    @Query("SELECT * FROM profile WHERE id = 1") fun observeProfile(): Flow<ProfileEntity?>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertProfile(p: ProfileEntity)
    @Query("SELECT COUNT(*) FROM posts WHERE syncState = 'pending'") fun observePendingCount(): Flow<Int>
    @Query("SELECT COUNT(*) FROM posts WHERE authorId = :authorId AND createdAt > :since") suspend fun recentPostCount(authorId: String, since: Long): Int
    @Query("SELECT COUNT(*) FROM comments WHERE authorId = :authorId AND createdAt > :since") suspend fun recentCommentCount(authorId: String, since: Long): Int
}

@Database(
    entities = [PostEntity::class, CommentEntity::class, FacilityEntity::class, NotificationEntity::class,
        ConfirmationEntity::class, ReportEntity::class, FacilityVerificationEntity::class, ProfileEntity::class],
    version = 1, exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun postDao(): PostDao
    abstract fun commentDao(): CommentDao
    abstract fun facilityDao(): FacilityDao
    abstract fun miscDao(): MiscDao
}
