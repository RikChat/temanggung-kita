package com.rikchat.temanggungkita.di

import android.content.Context
import androidx.room.Room
import com.rikchat.temanggungkita.data.local.AppDatabase
import com.rikchat.temanggungkita.data.repository.RoomCommunityRepository
import com.rikchat.temanggungkita.domain.repository.CommunityRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "temanggung-kita.db")
            .fallbackToDestructiveMigration()
            .build()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton
    abstract fun repository(impl: RoomCommunityRepository): CommunityRepository
}
