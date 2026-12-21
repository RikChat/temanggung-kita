package com.rikchat.temanggungkita.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CacheDao {
    @Query("SELECT * FROM cache WHERE key = :key")
    suspend fun get(key: String): CacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entity: CacheEntity)

    @Query("DELETE FROM cache")
    suspend fun clear()
}

@Dao
interface QueueDao {
    @Query("SELECT * FROM queue_posts ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<QueuePostEntity>>

    @Query("SELECT * FROM queue_posts ORDER BY createdAt ASC")
    suspend fun all(): List<QueuePostEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: QueuePostEntity)

    @Delete
    suspend fun delete(entity: QueuePostEntity)

    @Query("DELETE FROM queue_posts")
    suspend fun clear()
}

@Database(
    entities = [CacheEntity::class, QueuePostEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cacheDao(): CacheDao
    abstract fun queueDao(): QueueDao
}
