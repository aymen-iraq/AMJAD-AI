package com.amjad.ai.core.permissions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class AmjadPermission(
    val titleEn: String,
    val titleAr: String,
    val descriptionEn: String,
    val descriptionAr: String,
    val runtimePermission: String? = null,
    val isSpecialAccess: Boolean = false
) {
    OVERLAY(
        "Floating Overlay", "النافذة العائمة",
        "Allows the AMJAD AI floating orb to appear above compatible apps.",
        "يسمح بظهور كرة أمجد AI العائمة فوق التطبيقات المتوافقة.",
        isSpecialAccess = true
    ),
    ACCESSIBILITY(
        "Accessibility Control", "التحكم عبر إمكانية الوصول",
        "Reads accessible UI elements and performs authorized actions.",
        "يقرأ عناصر الواجهة وينفذ الإجراءات المصرح بها فقط.",
        isSpecialAccess = true
    ),
    MICROPHONE(
        "Microphone", "الميكروفون",
        "Required only during active voice commands.",
        "يُستخدم فقط أثناء الأوامر الصوتية النشطة.",
        runtimePermission = Manifest.permission.RECORD_AUDIO
    ),
    CAMERA(
        "Camera", "الكاميرا",
        "Optional visual capture for Image Studio & AI Vision.",
        "التقاط بصري اختياري لاستوديو الصور والرؤية الذكية.",
        runtimePermission = Manifest.permission.CAMERA
    ),
    NOTIFICATIONS(
        "Notifications", "الإشعارات",
        "Shows visible status indicators when assistant or screen capture is active.",
        "يعرض مؤشرًا واضحًا عند تشغيل المساعد أو تحليل الشاشة.",
        runtimePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.POST_NOTIFICATIONS
        } else null
    ),
    MEDIA_IMAGES(
        "Photos Access", "الوصول إلى الصور",
        "Import selected images into Image Studio.",
        "استيراد الصور المختارة إلى استوديو الصور.",
        runtimePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else Manifest.permission.READ_EXTERNAL_STORAGE
    ),
    MEDIA_VIDEO(
        "Videos Access", "الوصول إلى الفيديو",
        "Import tutorial videos for frame and step analysis.",
        "استيراد فيديوهات الشرح لتحليل الإطارات والخطوات.",
        runtimePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else Manifest.permission.READ_EXTERNAL_STORAGE
    )
}

@Singleton
class PermissionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun isGranted(permission: AmjadPermission, accessibilityServiceId: String? = null): Boolean =
        when (permission) {
            AmjadPermission.OVERLAY -> Settings.canDrawOverlays(context)
            AmjadPermission.ACCESSIBILITY -> isAccessibilityEnabled(accessibilityServiceId)
            else -> {
                val perm = permission.runtimePermission ?: return true
                ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
            }
        }

    fun isAccessibilityEnabled(serviceId: String? = null): Boolean {
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        val expected = serviceId ?: "${context.packageName}/com.amjad.ai.core.accessibility.AmjadAccessibilityService"
        return enabledServices.contains(expected, ignoreCase = true)
    }

    fun createOverlaySettingsIntent(): Intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}")
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun createAccessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun createAppDetailsIntent(): Intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}")
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
