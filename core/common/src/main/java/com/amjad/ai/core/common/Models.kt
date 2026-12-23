package com.amjad.ai.core.common

import kotlinx.serialization.Serializable

enum class AssistantState {
    OFF,
    ACTIVATING,
    ACTIVE,
    SHUTTING_DOWN
}

enum class AppLanguage(val tag: String, val isRtl: Boolean) {
    ENGLISH("en", false),
    ARABIC("ar", true);

    companion object {
        fun fromTag(tag: String): AppLanguage =
            entries.firstOrNull { it.tag == tag } ?: ENGLISH
    }
}

enum class TaskStatus {
    PENDING,
    RUNNING,
    AWAITING_CONFIRMATION,
    PAUSED,
    SUCCEEDED,
    FAILED,
    CANCELLED,
    MANUAL_REQUIRED
}

enum class ConfidenceLevel {
    HIGH,
    MEDIUM,
    LOW
}

@Serializable
data class TaskStep(
    val id: String,
    val order: Int,
    val title: String,
    val description: String,
    val actionType: String,
    val targetPackage: String? = null,
    val requiresConfirmation: Boolean = false,
    val status: TaskStatus = TaskStatus.PENDING,
    val confidence: ConfidenceLevel = ConfidenceLevel.MEDIUM,
    val verificationNote: String? = null
)

@Serializable
data class AgentTask(
    val id: String,
    val command: String,
    val summary: String,
    val status: TaskStatus,
    val steps: List<TaskStep>,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val targetAppPackage: String? = null
)

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val message: String, val cause: Throwable? = null) : AppResult<Nothing>
}

object AmjadConstants {
    const val ALIGHT_MOTION_PACKAGE = "com.alightcreative.motion"
    const val EXPORT_FOLDER_NAME = "AMJAD_AI"
    const val NOTIFICATION_CHANNEL_ASSISTANT = "amjad_assistant_channel"
    const val NOTIFICATION_CHANNEL_CAPTURE = "amjad_capture_channel"
    const val NOTIFICATION_ID_FLOATING = 1001
    const val NOTIFICATION_ID_CAPTURE = 1002
}

object PrivacyGuard {
    private val blockedPackageKeywords = listOf(
        "bank", "wallet", "pay", "paypal", "stripe", "authenticator", "auth",
        "keypass", "keepass", "1password", "bitwarden", "lastpass", "settings.security"
    )

    fun isSensitivePackage(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        val lower = packageName.lowercase()
        return blockedPackageKeywords.any { lower.contains(it) }
    }

    fun isSensitiveInputHint(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val lower = text.lowercase()
        return listOf("password", "pin", "cvv", "otp", "verification code", "كلمة المرور", "رمز التحقق")
            .any { lower.contains(it) }
    }
}
