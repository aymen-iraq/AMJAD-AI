package com.amjad.ai.feature.vision

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.amjad.ai.core.common.AppLanguage
import com.amjad.ai.core.design.AmjadColors
import com.amjad.ai.core.design.GlassCard
import com.amjad.ai.core.design.LiquidGlassBackground
import com.amjad.ai.core.design.StatusPill
import com.amjad.ai.core.vision.ScreenCaptureManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class VisionViewModel @Inject constructor(
    val captureManager: ScreenCaptureManager
) : ViewModel()

@Composable
fun VisionScreen(language: AppLanguage, viewModel: VisionViewModel = hiltViewModel()) {
    val isAr = language == AppLanguage.ARABIC
    val isCapturing by viewModel.captureManager.isCapturing.collectAsState()
    val summary by viewModel.captureManager.latestSummary.collectAsState()
    var message by remember { mutableStateOf("") }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val started = viewModel.captureManager.requestProjection(result.resultCode, result.data!!)
            message = if (started) "Capture startup requested. Wait for the active indicator." else "Could not request screen capture."
        } else {
            message = "Screen capture permission denied."
        }
    }

    LiquidGlassBackground {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = if (isAr) "الرؤية وتحليل الشاشة" else "AI Vision & Screen Capture", style = MaterialTheme.typography.headlineMedium)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                StatusPill(
                    label = if (isCapturing) (if (isAr) "جاري الالتقاط بمؤشر ظاهر" else "CAPTURING (Visible Indicator)")
                    else (if (isAr) "متوقف" else "IDLE"),
                    color = if (isCapturing) AmjadColors.CyanAccent else AmjadColors.TextSecondary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (isAr) "لا يتم التقاط الشاشة إلا بعد موافقتك الصريحة عبر نظام أندرويد."
                    else "Screen capture runs only after explicit Android MediaProjection consent.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = {
                    if (isCapturing) {
                        viewModel.captureManager.stopProjection()
                        message = "Capture stopped and resources released."
                    } else {
                        launcher.launch(viewModel.captureManager.createCaptureIntent())
                    }
                }) {
                    Text(if (isCapturing) (if (isAr) "إيقاف الالتقاط" else "Stop Capture") else (if (isAr) "طلب إذن التقاط الشاشة" else "Authorize Screen Capture"))
                }
                if (isCapturing) {
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { viewModel.captureManager.grabLatestBitmap() }) {
                        Text(if (isAr) "تحليل الإطار الحالي" else "Analyze Latest Frame")
                    }
                }
                if (message.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(message, color = AmjadColors.SoftLilac, style = MaterialTheme.typography.bodyMedium)
                }
            }
            summary?.let { s ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(if (isAr) "ملخص التحليل المحلي" else "Local Frame Analysis", style = MaterialTheme.typography.titleMedium)
                    Text("Resolution: ${s.width}x${s.height}")
                    Text("Dominant Color: ${s.dominantHex}")
                    Text("Avg Brightness: ${(s.averageBrightness * 100).toInt()}%")
                }
            }
        }
    }
}
