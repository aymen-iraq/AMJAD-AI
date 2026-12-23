package com.amjad.ai.feature.tutorials

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amjad.ai.core.common.AppLanguage
import com.amjad.ai.core.database.TutorialDao
import com.amjad.ai.core.database.TutorialEntity
import com.amjad.ai.core.design.AmjadColors
import com.amjad.ai.core.design.GlassCard
import com.amjad.ai.core.design.LiquidGlassBackground
import com.amjad.ai.core.design.StatusPill
import com.amjad.ai.core.media.TutorialAnalysisResult
import com.amjad.ai.core.media.VideoTutorialProcessor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class TutorialsViewModel @Inject constructor(
    private val processor: VideoTutorialProcessor,
    private val tutorialDao: TutorialDao
) : ViewModel() {
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _result = MutableStateFlow<TutorialAnalysisResult?>(null)
    val result: StateFlow<TutorialAnalysisResult?> = _result.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun analyze(uri: Uri) {
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            runCatching { processor.analyzeVideo(uri) }
                .onSuccess { res ->
                    _result.value = res
                    tutorialDao.upsert(
                        TutorialEntity(
                            id = UUID.randomUUID().toString(),
                            title = uri.lastPathSegment ?: "Tutorial Video",
                            sourceUri = uri.toString(),
                            durationMs = res.durationMs,
                            frameCount = res.sampledFrames.size,
                            transitionCount = res.detectedTransitions,
                            transcriptSummary = "Local frame/transition extraction completed. Manual review recommended.",
                            overallConfidence = res.overallConfidence.name,
                            stepsJson = res.steps.joinToString("\n") { "${it.order}. ${it.title} (${it.confidence})" },
                            createdAtMillis = System.currentTimeMillis()
                        )
                    )
                }
                .onFailure { _error.value = it.message ?: "Failed to analyze video." }
            _loading.value = false
        }
    }
}

@Composable
fun TutorialsScreen(language: AppLanguage, viewModel: TutorialsViewModel = hiltViewModel()) {
    val isAr = language == AppLanguage.ARABIC
    val loading by viewModel.loading.collectAsState()
    val result by viewModel.result.collectAsState()
    val error by viewModel.error.collectAsState()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.analyze(it) }
    }

    LiquidGlassBackground {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = if (isAr) "محلل فيديوهات الشرح" else "Video Tutorial Analyzer", style = MaterialTheme.typography.headlineMedium)
            Button(onClick = { picker.launch(arrayOf("video/*")) }) {
                Text(if (isAr) "استيراد فيديو شرح محلي" else "Import Local Tutorial Video")
            }
            if (loading) CircularProgressIndicator()
            error?.let { Text(it, color = AmjadColors.DangerRed) }
            result?.let { res ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Duration: ${res.durationMs / 1000}s | Frames: ${res.sampledFrames.size} | Transitions: ${res.detectedTransitions}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    StatusPill("Confidence: ${res.overallConfidence.name}", AmjadColors.WarningAmber)
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(res.steps) { step ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${step.order}. ${step.title}", style = MaterialTheme.typography.titleMedium)
                            Text(step.description, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
