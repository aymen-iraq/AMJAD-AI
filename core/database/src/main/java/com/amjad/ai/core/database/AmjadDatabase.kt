package com.amjad.ai.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Database(
    entities = [
        ChatMessageEntity::class,
        TaskEntity::class,
        TutorialEntity::class,
        ImageAssetEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AmjadDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun taskDao(): TaskDao
    abstract fun tutorialDao(): TutorialDao
    abstract fun imageAssetDao(): ImageAssetDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AmjadDatabase =
        Room.databaseBuilder(context, AmjadDatabase::class.java, "amjad_ai.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideChatDao(db: AmjadDatabase): ChatDao = db.chatDao()
    @Provides fun provideTaskDao(db: AmjadDatabase): TaskDao = db.taskDao()
    @Provides fun provideTutorialDao(db: AmjadDatabase): TutorialDao = db.tutorialDao()
    @Provides fun provideImageAssetDao(db: AmjadDatabase): ImageAssetDao = db.imageAssetDao()
}
