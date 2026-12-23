package com.amjad.ai.feature.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ControlCamera
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.amjad.ai.core.common.AppLanguage
import com.amjad.ai.core.common.AssistantState
import com.amjad.ai.core.design.ActivationOrbButton
import com.amjad.ai.core.design.AmjadColors
import com.amjad.ai.core.design.EmergencyStopButton
import com.amjad.ai.core.design.GlassCard
import com.amjad.ai.core.design.LiquidGlassBackground
import com.amjad.ai.core.design.StatusPill
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var started by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (started) 1f else 0.72f,
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "splashScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(650),
        label = "splashAlpha"
    )
    LaunchedEffect(Unit) {
        started = true
        delay(1450)
        onFinished()
    }
    LiquidGlassBackground {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.scale(scale).alpha(alpha)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "AMJAD AI",
                    tint = AmjadColors.NeonPurple,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                Text(text = "AMJAD AI", style = MaterialTheme.typography.displaySmall, color = AmjadColors.TextPrimary)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Cross-App Android Intelligence",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmjadColors.SoftLilac
                )
            }
        }
    }
}

private data class QuickTile(
    val titleEn: String,
    val titleAr: String,
    val icon: ImageVector,
    val route: String
)

@Composable
fun DashboardScreen(
    language: AppLanguage,
    assistantState: AssistantState,
    accessibilityConnected: Boolean,
    screenCaptureActive: Boolean,
    onToggleAssistant: () -> Unit,
    onEmergencyStop: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val isAr = language == AppLanguage.ARABIC
    val stateLabel = when (assistantState) {
        AssistantState.OFF -> if (isAr) "متوقف — اضغط للتفعيل" else "OFF — Tap to Activate"
        AssistantState.ACTIVATING -> if (isAr) "جاري التفعيل..." else "ACTIVATING..."
        AssistantState.ACTIVE -> if (isAr) "نشط — العائم جاهز" else "ACTIVE — Floating Ready"
        AssistantState.SHUTTING_DOWN -> if (isAr) "جاري الإيقاف الآمن..." else "SHUTTING DOWN..."
    }
    val tiles = remember {
        listOf(
            QuickTile("AI Chat", "المحادثة", Icons.Rounded.Chat, "chat"),
            QuickTile("Voice Assistant", "الصوت", Icons.Rounded.Mic, "voice"),
            QuickTile("AI Vision", "الرؤية", Icons.Rounded.Visibility, "vision"),
            QuickTile("Tutorials", "تحليل الشرح", Icons.Rounded.PlayCircle, "tutorials"),
            QuickTile("Image Studio", "استوديو الصور", Icons.Rounded.Image, "image_studio"),
            QuickTile("Control Center", "مركز التحكم", Icons.Rounded.ControlCamera, "control"),
            QuickTile("Permissions", "الأذونات", Icons.Rounded.Security, "permissions"),
            QuickTile("Settings", "الإعدادات", Icons.Rounded.Settings, "settings")
        )
    }

    LiquidGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "AMJAD AI", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = if (isAr) "الوكيل الذكي عبر التطبيقات" else "Cross-App Agent Command Center",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                StatusPill(
                    label = assistantState.name,
                    color = when (assistantState) {
                        AssistantState.ACTIVE -> AmjadColors.SuccessGreen
                        AssistantState.ACTIVATING -> AmjadColors.WarningAmber
                        AssistantState.SHUTTING_DOWN -> AmjadColors.DangerRed
                        AssistantState.OFF -> AmjadColors.TextSecondary
                    }
                )
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ActivationOrbButton(
                        state = assistantState,
                        label = stateLabel,
                        onClick = onToggleAssistant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(
                            label = if (accessibilityConnected) (if (isAr) "إمكانية الوصول: مفعل" else "A11y: ON")
                            else (if (isAr) "إمكانية الوصول: مغلق" else "A11y: OFF"),
                            color = if (accessibilityConnected) AmjadColors.SuccessGreen else AmjadColors.TextSecondary
                        )
                        StatusPill(
                            label = if (screenCaptureActive) (if (isAr) "التقاط الشاشة: نشط" else "Capture: ON")
                            else (if (isAr) "التقاط الشاشة: متوقف" else "Capture: OFF"),
                            color = if (screenCaptureActive) AmjadColors.CyanAccent else AmjadColors.TextSecondary
                        )
                    }
                    EmergencyStopButton(
                        label = if (isAr) "إيقاف طوارئ فوري" else "EMERGENCY STOP",
                        onClick = onEmergencyStop
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(tiles) { tile ->
                    GlassCard(onClick = { onNavigate(tile.route) }) {
                        Icon(tile.icon, contentDescription = null, tint = AmjadColors.NeonPurple)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (isAr) tile.titleAr else tile.titleEn,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}
