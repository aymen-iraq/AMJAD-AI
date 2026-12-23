package com.amjad.ai.feature.control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amjad.ai.core.accessibility.CrossAppController
import com.amjad.ai.core.common.AmjadConstants
import com.amjad.ai.core.common.AppLanguage
import com.amjad.ai.core.common.AppResult
import com.amjad.ai.core.database.TaskDao
import com.amjad.ai.core.database.TaskEntity
import com.amjad.ai.core.design.AmjadColors
import com.amjad.ai.core.design.GlassCard
import com.amjad.ai.core.design.LiquidGlassBackground
import com.amjad.ai.core.design.StatusPill
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ControlViewModel @Inject constructor(
    val controller: CrossAppController,
    private val taskDao: TaskDao
) : ViewModel() {
    val tasks: StateFlow<List<TaskEntity>> =
        taskDao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun deleteTask(id: String) {
        viewModelScope.launch { taskDao.deleteById(id) }
    }

    fun clearAll() {
        viewModelScope.launch { taskDao.clearAll() }
    }
}

@Composable
fun ControlCenterScreen(
    language: AppLanguage,
    onOpenHistory: () -> Unit,
    viewModel: ControlViewModel = hiltViewModel()
) {
    val isAr = language == AppLanguage.ARABIC
    var statusMessage by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    LiquidGlassBackground {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = if (isAr) "مركز التحكم عبر التطبيقات" else "Cross-App Control Center", style = MaterialTheme.typography.headlineMedium)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (viewModel.controller.isReady())
                        (if (isAr) "خدمة إمكانية الوصول متصلة وجاهزة." else "Accessibility Service is connected and ready.")
                    else
                        (if (isAr) "يرجى تفعيل خدمة إمكانية الوصول من شاشة الأذونات." else "Enable Accessibility Service in Permissions Manager."),
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val res = viewModel.controller.launchApp(AmjadConstants.ALIGHT_MOTION_PACKAGE)
                        statusMessage = when (res) {
                            is AppResult.Success -> res.data
                            is AppResult.Error -> res.message
                        }
                    }) {
                        Text(if (isAr) "فتح Alight Motion" else "Open Alight Motion")
                    }
                    Button(onClick = {
                        scope.launch {
                            val res = viewModel.controller.getCurrentSnapshot()
                            statusMessage = when (res) {
                                is AppResult.Success -> "Snapshot: ${res.data.packageName} (${res.data.nodes.size} elements)"
                                is AppResult.Error -> res.message
                            }
                        }
                    }) {
                        Text(if (isAr) "قراءة الشاشة" else "Read UI Tree")
                    }
                }
                if (statusMessage.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(statusMessage, color = AmjadColors.CyanAccent, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Button(onClick = onOpenHistory, modifier = Modifier.fillMaxWidth()) {
                Text(if (isAr) "فتح سجل المهام" else "Open Task History")
            }
        }
    }
}

@Composable
fun TaskHistoryScreen(language: AppLanguage, viewModel: ControlViewModel = hiltViewModel()) {
    val isAr = language == AppLanguage.ARABIC
    val tasks by viewModel.tasks.collectAsState()

    LiquidGlassBackground {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = if (isAr) "سجل المهام" else "Task History", style = MaterialTheme.typography.headlineMedium)
                if (tasks.isNotEmpty()) {
                    TextButton(onClick = { viewModel.clearAll() }) {
                        Text(if (isAr) "مسح الكل" else "Clear All", color = AmjadColors.DangerRed)
                    }
                }
            }
            if (tasks.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(if (isAr) "لا توجد مهام محفوظة بعد." else "No saved tasks yet.")
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(tasks, key = { it.id }) { task ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(task.command, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                StatusPill(task.status, AmjadColors.NeonPurple)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(task.stepsJson, style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = { viewModel.deleteTask(task.id) }) {
                                Text(if (isAr) "حذف" else "Delete", color = AmjadColors.DangerRed)
                            }
                        }
                    }
                }
            }
        }
    }
}
