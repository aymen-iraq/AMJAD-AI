package com.amjad.ai.core.accessibility

import android.content.Context
import android.content.Intent
import com.amjad.ai.core.common.AppResult
import com.amjad.ai.core.common.PrivacyGuard
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CrossAppController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun isReady(): Boolean = AccessibilityStateHolder.instance != null

    fun launchApp(packageName: String): AppResult<String> {
        if (PrivacyGuard.isSensitivePackage(packageName)) {
            return AppResult.Error("Blocked for privacy: sensitive app package ($packageName)")
        }
        return runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return AppResult.Error("App not installed: $packageName")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            AppResult.Success("Launched $packageName")
        }.getOrElse { error ->
            AppResult.Error(error.message ?: "Could not launch $packageName", error)
        }
    }

    suspend fun clickAndVerify(label: String, delayMs: Long = 500L): AppResult<String> {
        val service = AccessibilityStateHolder.instance
            ?: return AppResult.Error("Accessibility Service is not enabled.")
        val before = service.captureScreenTree()
        if (before?.isBlockedSensitiveScreen == true) {
            return AppResult.Error("Blocked on sensitive screen for your privacy.")
        }
        val clicked = service.clickNodeByText(label)
        if (!clicked) {
            return AppResult.Error("Could not locate accessible element matching '$label'.")
        }
        delay(delayMs)
        val after = service.captureScreenTree()
        val changed = before?.packageName != after?.packageName || before?.nodes?.size != after?.nodes?.size
        return if (changed) {
            AppResult.Success("Verified UI change after clicking '$label'.")
        } else {
            AppResult.Error("Action dispatched for '$label', but UI change could not be verified automatically.")
        }
    }

    fun getCurrentSnapshot(): AppResult<ScreenSnapshot> {
        val service = AccessibilityStateHolder.instance
            ?: return AppResult.Error("Accessibility Service is not enabled.")
        val snapshot = service.captureScreenTree()
            ?: return AppResult.Error("Unable to read active window.")
        if (snapshot.isBlockedSensitiveScreen) {
            return AppResult.Error("Sensitive screen detected (${snapshot.packageName}); reading blocked.")
        }
        return AppResult.Success(snapshot)
    }
}
