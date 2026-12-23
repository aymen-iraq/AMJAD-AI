package com.amjad.ai.feature.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amjad.ai.core.ai.AiOrchestrator
import com.amjad.ai.core.accessibility.CrossAppController
import com.amjad.ai.core.common.AppLanguage
import com.amjad.ai.core.common.AppResult
import com.amjad.ai.core.database.AppPreferences
import com.amjad.ai.core.database.ChatDao
import com.amjad.ai.core.database.ChatMessageEntity
import com.amjad.ai.core.database.TaskDao
import com.amjad.ai.core.database.TaskEntity
import com.amjad.ai.core.design.AmjadColors
import com.amjad.ai.core.design.GlassCard
import com.amjad.ai.core.design.LiquidGlassBackground
import com.amjad.ai.core.voice.VoiceEngine
import com.amjad.ai.core.voice.VoiceCommandParser
import com.amjad.ai.core.voice.VoiceIntent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatDao: ChatDao,
    private val taskDao: TaskDao,
    private val orchestrator: AiOrchestrator,
    private val preferences: AppPreferences,
    private val crossAppController: CrossAppController,
    val voiceEngine: VoiceEngine
) : ViewModel() {
    val messages: StateFlow<List<ChatMessageEntity>> =
        chatDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun send(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _busy.value = true
            _error.value = null
            try {
            val now = System.currentTimeMillis()
            chatDao.insert(ChatMessageEntity(UUID.randomUUID().toString(), "user", clean, "user", now))
            val lang = preferences.language.first()
            val directReply = when (val parsed = VoiceCommandParser.parse(clean)) {
                is VoiceIntent.OpenApp -> crossAppController.launchApp(parsed.packageName).let { result ->
                    when (result) {
                        is AppResult.Success -> if (lang == AppLanguage.ARABIC) "تم فتح ${parsed.appLabel}." else "Opened ${parsed.appLabel}."
                        is AppResult.Error -> result.message
                    }
                }
                VoiceIntent.AnalyzeScreen -> when (val snapshot = crossAppController.getCurrentSnapshot()) {
                    is AppResult.Success -> {
                        val labels = snapshot.data.nodes.mapNotNull { it.text.ifBlank { it.contentDescription }.takeIf(String::isNotBlank) }.distinct().take(18)
                        if (lang == AppLanguage.ARABIC) {
                            "التطبيق الحالي: ${snapshot.data.packageName}\nالعناصر المقروءة: ${labels.joinToString("، ").ifBlank { "لا توجد عناصر نصية متاحة" }}"
                        } else {
                            "Current app: ${snapshot.data.packageName}\nReadable UI elements: ${labels.joinToString(", ").ifBlank { "No readable text elements" }}"
                        }
                    }
                    is AppResult.Error -> snapshot.message
                }
                VoiceIntent.StopTask -> {
                    voiceEngine.stopListening()
                    voiceEngine.stopSpeaking()
                    if (lang == AppLanguage.ARABIC) "تم إيقاف الاستماع والرد الصوتي." else "Voice listening and speech stopped."
                }
                is VoiceIntent.CreativeBrief, is VoiceIntent.GeneralPrompt -> null
            }

            if (directReply != null) {
                chatDao.insert(
                    ChatMessageEntity(UUID.randomUUID().toString(), "assistant", directReply, "device-action", System.currentTimeMillis())
                )
                if (preferences.ttsEnabled.first()) voiceEngine.speak(directReply.take(280), lang)
            } else {
                when (val res = orchestrator.send(clean, lang)) {
                    is AppResult.Success -> {
                        val reply = res.data
                        chatDao.insert(
                            ChatMessageEntity(UUID.randomUUID().toString(), "assistant", reply.text, reply.providerUsed, System.currentTimeMillis())
                        )
                        if (reply.plannedSteps.isNotEmpty()) {
                            taskDao.upsert(
                                TaskEntity(
                                    id = UUID.randomUUID().toString(),
                                    command = clean,
                                    summary = reply.plannedSteps.joinToString(" -> ") { it.title },
                                    status = "PENDING",
                                    targetAppPackage = reply.plannedSteps.firstNotNullOfOrNull { it.targetPackage },
                                    stepsJson = reply.plannedSteps.joinToString("\n") { "${it.order}. ${it.title}: ${it.description}" },
                                    createdAtMillis = now,
                                    updatedAtMillis = System.currentTimeMillis()
                                )
                            )
                        }
                        if (preferences.ttsEnabled.first()) voiceEngine.speak(reply.text.take(280), lang)
                    }
                    is AppResult.Error -> _error.value = res.message
                }
            }
            } catch (error: Exception) {
                _error.value = error.message ?: "The command could not be completed."
            } finally {
                _busy.value = false
            }
        }
    }
}

@Composable
fun ChatScreen(language: AppLanguage, viewModel: ChatViewModel = hiltViewModel()) {
    val isAr = language == AppLanguage.ARABIC
    val messages by viewModel.messages.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    var input by remember { mutableStateOf("") }

    LiquidGlassBackground {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = if (isAr) "محادثة أمجد AI" else "AMJAD AI Chat", style = MaterialTheme.typography.headlineMedium)
            error?.let {
                Text(text = it, color = AmjadColors.DangerRed, style = MaterialTheme.typography.bodyMedium)
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (msg.role == "user") (if (isAr) "أنت" else "You") else "AMJAD AI (${msg.provider})",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (msg.role == "user") AmjadColors.CyanAccent else AmjadColors.NeonPurple
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(text = msg.content, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(if (isAr) "اكتب أمرك هنا..." else "Type a command or Alight Motion brief...") },
                    singleLine = false,
                    maxLines = 3
                )
                IconButton(
                    onClick = {
                        val toSend = input
                        input = ""
                        viewModel.send(toSend)
                    },
                    enabled = !busy && input.isNotBlank()
                ) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = AmjadColors.NeonPurple)
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceAssistantScreen(language: AppLanguage, viewModel: ChatViewModel = hiltViewModel()) {
    val isAr = language == AppLanguage.ARABIC
    val voiceState by viewModel.voiceEngine.state.collectAsState()
    LiquidGlassBackground {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (isAr) "المساعد الصوتي" else "Voice Assistant",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(16.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = voiceState.partialText.ifBlank {
                        if (isAr) "اضغط للبدء وتحدث بالعربية أو الإنجليزية..." else "Tap Start and speak in Arabic or English..."
                    },
                    style = MaterialTheme.typography.bodyLarge
                )
                voiceState.error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = AmjadColors.DangerRed, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = {
                    if (voiceState.isListening) viewModel.voiceEngine.stopListening()
                    else viewModel.voiceEngine.startListening(language)
                }) {
                    Icon(if (voiceState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                    Text(if (voiceState.isListening) (if (isAr) "  إيقاف" else "  Stop") else (if (isAr) "  تحدث" else "  Listen"))
                }
                Button(
                    onClick = { viewModel.send(voiceState.finalText) },
                    enabled = voiceState.finalText.isNotBlank()
                ) {
                    Text(if (isAr) "تنفيذ الأمر" else "Execute")
                }
            }
        }
    }
}
