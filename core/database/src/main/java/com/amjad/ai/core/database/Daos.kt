package com.amjad.ai.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY createdAtMillis ASC")
    fun observeAll(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM agent_tasks ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity)

    @Query("DELETE FROM agent_tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM agent_tasks")
    suspend fun clearAll()
}

@Dao
interface TutorialDao {
    @Query("SELECT * FROM tutorials ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<TutorialEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tutorial: TutorialEntity)

    @Query("DELETE FROM tutorials WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ImageAssetDao {
    @Query("SELECT * FROM image_assets ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<ImageAssetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(asset: ImageAssetEntity)

    @Query("DELETE FROM image_assets WHERE id = :id")
    suspend fun deleteById(id: String)
}
