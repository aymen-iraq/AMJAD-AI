package com.amjad.ai.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val role: String, // "user" | "assistant" | "system"
    val content: String,
    val provider: String,
    val createdAtMillis: Long
)

@Entity(tableName = "agent_tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val command: String,
    val summary: String,
    val status: String,
    val targetAppPackage: String?,
    val stepsJson: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "tutorials")
data class TutorialEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceUri: String,
    val durationMs: Long,
    val frameCount: Int,
    val transitionCount: Int,
    val transcriptSummary: String,
    val overallConfidence: String,
    val stepsJson: String,
    val createdAtMillis: Long
)

@Entity(tableName = "image_assets")
data class ImageAssetEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val fileUri: String,
    val width: Int,
    val height: Int,
    val hasTransparency: Boolean,
    val projectName: String,
    val createdAtMillis: Long
)
