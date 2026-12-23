package com.amjad.ai.core.ai

import com.amjad.ai.core.common.AmjadConstants
import com.amjad.ai.core.common.AppLanguage
import com.amjad.ai.core.common.AppResult
import com.amjad.ai.core.common.ConfidenceLevel
import com.amjad.ai.core.common.TaskStep
import com.amjad.ai.core.database.AppPreferences
import com.amjad.ai.core.network.BackendProxyApiService
import com.amjad.ai.core.network.GeminiApiService
import com.amjad.ai.core.network.GeminiContent
import com.amjad.ai.core.network.GeminiGenerateRequest
import com.amjad.ai.core.network.GeminiPart
import com.amjad.ai.core.network.ProxyChatRequest
import com.amjad.ai.core.network.SecureKeyStore
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class AiReply(
    val text: String,
    val providerUsed: String,
    val plannedSteps: List<TaskStep> = emptyList()
)

interface AiProvider {
    val id: String
    suspend fun respond(prompt: String, language: AppLanguage): AppResult<AiReply>
}

@Singleton
class LocalAiProvider @Inject constructor(
    private val planner: TaskPlanner,
    private val alightWorkflow: AlightMotionWorkflowEngine
) : AiProvider {
    override val id: String = "local"

    override suspend fun respond(prompt: String, language: AppLanguage): AppResult<AiReply> {
        val isAr = language == AppLanguage.ARABIC
        val lower = prompt.lowercase()
        val isAlight = lower.contains("alight") || lower.contains("intro") || lower.contains("مقدمة") ||
            lower.contains("ألايت") || lower.contains("الايت") || lower.contains("مونتاج")

        val replyText = if (isAlight) {
            val plan = alightWorkflow.buildPlan(prompt, language)
            if (isAr) {
                "تم تجهيز خطة عمل إبداعية لتطبيق Alight Motion (مساعد محلي — بدون API):\n" +
                    plan.summary + "\nملاحظة: لا يدعم Alight Motion واجهة برمجية رسمية لإنشاء المشاريع مباشرة، لذا أجهز لك الأصول وخطوات التنفيذ الموثقة."
            } else {
                "Prepared a creative workflow for Alight Motion (Local Engine — no API key required):\n" +
                    plan.summary + "\nNote: Alight Motion has no official public API for direct project generation, so AMJAD AI prepares importable PNG assets and verified step-by-step guidance."
            }
        } else {
            if (isAr) {
                "أنا أمجد AI (الوضع المحلي). استلمت طلبك: \"$prompt\".\nيمكنني فتح التطبيقات المتوافقة، تحليل عناصر الشاشة المسموح بها، تجهيز خطوات فيديوهات الشرح، أو قص وتصدير الصور. لتفعيل الردود السحابية المتقدمة أضف مفتاح Gemini أو رابط Proxy في إعدادات API."
            } else {
                "AMJAD AI (Local Mode) received: \"$prompt\".\nI can launch compatible apps, inspect permitted UI trees, extract tutorial frames, or process images locally. For advanced cloud reasoning, configure Gemini or a secure Backend Proxy in API Settings."
            }
        }

        return AppResult.Success(
            AiReply(
                text = replyText,
                providerUsed = "local",
                plannedSteps = planner.planCommand(prompt, language)
            )
        )
    }
}

@Singleton
class GeminiAiProvider @Inject constructor(
    private val api: GeminiApiService,
    private val keyStore: SecureKeyStore,
    private val preferences: AppPreferences,
    private val planner: TaskPlanner
) : AiProvider {
    override val id: String = "gemini"

    override suspend fun respond(prompt: String, language: AppLanguage): AppResult<AiReply> {
        val key = keyStore.getGeminiApiKey()
        if (key.isBlank()) {
            return AppResult.Error("Gemini API key is not configured. Add it in API Settings or switch to Local Mode.")
        }
        val model = preferences.modelName.first().ifBlank { "gemini-2.5-flash" }
        val systemText = if (language == AppLanguage.ARABIC) {
            "أنت AMJAD AI، مساعد أندرويد عملي وآمن. أجب بالعربية بوضوح ولا تدّعِ تنفيذ أي إجراء دون التحقق منه."
        } else {
            "You are AMJAD AI, a practical and privacy-first Android assistant. Never claim an action succeeded without verification."
        }
        return runCatching {
            val res = api.generateContent(
                model = model,
                apiKey = key,
                request = GeminiGenerateRequest(
                    systemInstruction = GeminiContent(role = "system", parts = listOf(GeminiPart(text = systemText))),
                    contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(text = prompt))))
                )
            )
            val text = res.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: throw IllegalStateException("Empty Gemini response.")
            AiReply(
                text = text,
                providerUsed = "gemini:$model",
                plannedSteps = planner.planCommand(prompt, language)
            )
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = { AppResult.Error(it.message ?: "Gemini request failed", it) }
        )
    }
}

@Singleton
class BackendProxyAiProvider @Inject constructor(
    private val api: BackendProxyApiService,
    private val preferences: AppPreferences,
    private val planner: TaskPlanner
) : AiProvider {
    override val id: String = "proxy"

    override suspend fun respond(prompt: String, language: AppLanguage): AppResult<AiReply> {
        val url = preferences.backendProxyUrl.first()
        if (url.isBlank()) {
            return AppResult.Error("Backend Proxy URL is empty. Configure it in API Settings.")
        }
        val model = preferences.modelName.first()
        return runCatching {
            val res = api.chat(
                fullUrl = url,
                request = ProxyChatRequest(model = model, message = prompt, language = language.tag)
            )
            AiReply(
                text = res.reply,
                providerUsed = res.provider,
                plannedSteps = planner.planCommand(prompt, language)
            )
        }.fold(
            onSuccess = { AppResult.Success(it) },
            onFailure = { AppResult.Error(it.message ?: "Backend proxy request failed", it) }
        )
    }
}

@Singleton
class AiOrchestrator @Inject constructor(
    private val preferences: AppPreferences,
    private val local: LocalAiProvider,
    private val gemini: GeminiAiProvider,
    private val proxy: BackendProxyAiProvider
) {
    suspend fun send(prompt: String, language: AppLanguage): AppResult<AiReply> {
        val selected = preferences.selectedProvider.first()
        val primary = when (selected) {
            "gemini" -> gemini
            "proxy" -> proxy
            else -> local
        }
        val result = primary.respond(prompt, language)
        // Graceful fallback to local engine only if cloud fails? Return explicit error so UI never misleads.
        return result
    }
}

@Singleton
class TaskPlanner @Inject constructor() {
    fun planCommand(command: String, language: AppLanguage): List<TaskStep> {
        val isAr = language == AppLanguage.ARABIC
        val lower = command.lowercase()
        return if (lower.contains("alight") || lower.contains("intro") || lower.contains("مقدمة")) {
            listOf(
                TaskStep(UUID.randomUUID().toString(), 1,
                    if (isAr) "تحليل الفكرة والستايل" else "Analyze Creative Brief",
                    if (isAr) "تحديد الألوان، الإيقاع، ومدة الانترو." else "Define palette, pacing, and intro duration.",
                    "PLAN", confidence = ConfidenceLevel.HIGH),
                TaskStep(UUID.randomUUID().toString(), 2,
                    if (isAr) "تجهيز الأصول الشفافة" else "Prepare PNG Assets",
                    if (isAr) "تصدير الصور والأيقونات إلى مجلد AMJAD_AI." else "Export resized/transparent assets to AMJAD_AI folder.",
                    "PREPARE_ASSETS", confidence = ConfidenceLevel.HIGH),
                TaskStep(UUID.randomUUID().toString(), 3,
                    if (isAr) "فتح Alight Motion" else "Launch Alight Motion",
                    if (isAr) "تشغيل التطبيق والتحقق من واجهة المشاريع." else "Open target app and verify active window.",
                    "OPEN_APP", targetPackage = AmjadConstants.ALIGHT_MOTION_PACKAGE, confidence = ConfidenceLevel.HIGH),
                TaskStep(UUID.randomUUID().toString(), 4,
                    if (isAr) "تنفيذ الإدخال وتوجيه المستخدم" else "Guided Layer Setup",
                    if (isAr) "إضافة الطبقات ومفاتيح الحركة يدويًا أو عبر العناصر المتاحة." else "Guide keyframe and blending setup (manual confirmation if UI ambiguous).",
                    "GUIDED_EDIT", targetPackage = AmjadConstants.ALIGHT_MOTION_PACKAGE,
                    requiresConfirmation = true, confidence = ConfidenceLevel.MEDIUM)
            )
        } else {
            listOf(
                TaskStep(UUID.randomUUID().toString(), 1,
                    if (isAr) "فهم الأمر" else "Interpret Command",
                    command, "INTERPRET", confidence = ConfidenceLevel.HIGH),
                TaskStep(UUID.randomUUID().toString(), 2,
                    if (isAr) "التحقق من الأذونات المطلوبة" else "Verify Required Permissions",
                    if (isAr) "التأكد من تفعيل إمكانية الوصول أو التقاط الشاشة عند الحاجة." else "Check Accessibility or MediaProjection state before acting.",
                    "CHECK_PERMISSIONS", confidence = ConfidenceLevel.HIGH)
            )
        }
    }
}

data class AlightMotionPlan(
    val title: String,
    val paletteHex: List<String>,
    val aspectRatio: String,
    val fps: Int,
    val durationSec: Int,
    val summary: String,
    val steps: List<String>
)

@Singleton
class AlightMotionWorkflowEngine @Inject constructor() {
    fun buildPlan(brief: String, language: AppLanguage): AlightMotionPlan {
        val isAr = language == AppLanguage.ARABIC
        val palette = listOf("#06040A", "#2E1065", "#7C3AED", "#A855F7", "#F5F3FF")
        val steps = if (isAr) listOf(
            "أنشئ مشروعًا جديدًا بدقة 1080×1920 أو 1920×1080، 60 إطارًا/ثانية، خلفية سوداء #06040A.",
            "استورد الصور المجهزة من مجلد Pictures/AMJAD_AI.",
            "أضف تأثير Vignette وتدرج لوني بنفسجي نيون (#A855F7 → #2E1065).",
            "طبّق انتقال Zoom In مع منحنى حركة Smooth Ease Out بين كل مشهد.",
            "أضف نص العنوان مع Glow بنفسجي وFade/Scale keyframes على 0.0s و 0.8s.",
            "عاين الإيقاع وصدّر الفيديو بجودة 1080p و60fps."
        ) else listOf(
            "Create a new project at 1080x1920 or 1920x1080, 60 fps, background #06040A.",
            "Import prepared assets from Pictures/AMJAD_AI.",
            "Add a Vignette and neon purple gradient overlay (#A855F7 to #2E1065).",
            "Apply Zoom-In transitions with Smooth Ease Out bezier curves.",
            "Add title text with outer Glow and Fade/Scale keyframes at 0.0s and 0.8s.",
            "Preview timing and export at 1080p 60fps."
        )
        return AlightMotionPlan(
            title = if (isAr) "انترو سينمائي بنفسجي" else "Purple Cinematic Intro",
            paletteHex = palette,
            aspectRatio = "16:9 / 9:16",
            fps = 60,
            durationSec = 10,
            summary = steps.joinToString("\n• ", prefix = "• "),
            steps = steps
        )
    }
}
