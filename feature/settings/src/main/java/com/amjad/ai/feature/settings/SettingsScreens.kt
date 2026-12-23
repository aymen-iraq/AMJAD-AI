package com.amjad.ai.feature.settings

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amjad.ai.core.common.AppLanguage
import com.amjad.ai.core.database.AppPreferences
import com.amjad.ai.core.design.AmjadColors
import com.amjad.ai.core.design.GlassCard
import com.amjad.ai.core.design.LiquidGlassBackground
import com.amjad.ai.core.design.StatusPill
import com.amjad.ai.core.network.SecureKeyStore
import com.amjad.ai.core.permissions.AmjadPermission
import com.amjad.ai.core.permissions.PermissionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    val permissionManager: PermissionManager,
    val preferences: AppPreferences,
    val keyStore: SecureKeyStore
) : ViewModel() {
    private val _apiSaveMessage = MutableStateFlow<String?>(null)
    val apiSaveMessage = _apiSaveMessage.asStateFlow()

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { preferences.setLanguage(lang) }
    }
    fun saveApiConfig(provider: String, model: String, proxyUrl: String, geminiKey: String) {
        viewModelScope.launch {
            _apiSaveMessage.value = null
            runCatching {
                if (provider == "gemini" && geminiKey.isBlank() && keyStore.getGeminiApiKey().isBlank()) {
                    error("Add a Gemini API key before selecting Gemini, or choose Local Engine.")
                }
                if (geminiKey.isNotBlank()) keyStore.setGeminiApiKey(geminiKey)
                preferences.setProvider(provider)
                preferences.setModelName(model.ifBlank { "gemini-2.5-flash" })
                preferences.setBackendProxyUrl(proxyUrl)
            }.onSuccess {
                _apiSaveMessage.value = "Configuration saved."
            }.onFailure {
                _apiSaveMessage.value = it.message ?: "Could not save configuration."
            }
        }
    }
}

@Composable
fun PermissionsManagerScreen(language: AppLanguage, viewModel: SettingsViewModel = hiltViewModel()) {
    val isAr = language == AppLanguage.ARABIC
    val context: Context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val runtimeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        refreshTick++
    }

    LiquidGlassBackground {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = if (isAr) "مدير الأذونات" else "Permissions Manager", style = MaterialTheme.typography.headlineMedium)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(AmjadPermission.entries) { perm ->
                    val granted = remember(refreshTick, perm) { viewModel.permissionManager.isGranted(perm) }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isAr) perm.titleAr else perm.titleEn, style = MaterialTheme.typography.titleMedium)
                            StatusPill(
                                label = if (granted) (if (isAr) "مفعل" else "GRANTED") else (if (isAr) "مطلوب" else "REQUIRED"),
                                color = if (granted) AmjadColors.SuccessGreen else AmjadColors.WarningAmber
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(if (isAr) perm.descriptionAr else perm.descriptionEn, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = {
                            when (perm) {
                                AmjadPermission.OVERLAY -> context.startActivity(viewModel.permissionManager.createOverlaySettingsIntent())
                                AmjadPermission.ACCESSIBILITY -> context.startActivity(viewModel.permissionManager.createAccessibilitySettingsIntent())
                                else -> perm.runtimePermission?.let { runtimeLauncher.launch(it) }
                            }
                        }) {
                            Text(if (isAr) "إدارة الإذن" else "Configure")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ApiConfigScreen(language: AppLanguage, viewModel: SettingsViewModel = hiltViewModel()) {
    val isAr = language == AppLanguage.ARABIC
    val currentProvider by viewModel.preferences.selectedProvider.collectAsState(initial = "local")
    val currentModel by viewModel.preferences.modelName.collectAsState(initial = "gemini-2.5-flash")
    val apiSaveMessage by viewModel.apiSaveMessage.collectAsState()
    val currentProxy by viewModel.preferences.backendProxyUrl.collectAsState(initial = "")

    var provider by remember(currentProvider) { mutableStateOf(currentProvider) }
    var model by remember(currentModel) { mutableStateOf(currentModel) }
    var proxyUrl by remember(currentProxy) { mutableStateOf(currentProxy) }
    var apiKey by remember { mutableStateOf("") }

    LiquidGlassBackground {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = if (isAr) "إعدادات API والنماذج" else "API & Model Configuration", style = MaterialTheme.typography.headlineMedium)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isAr) "تحذير أمني: لا تضع مفاتيح API داخل APK في بيئة الإنتاج. يُوصى باستخدام خادم وسيط (Backend Proxy)."
                    else "Security Notice: Client-side API keys inside mobile apps carry extraction risk. Use a secure Backend Proxy for production.",
                    color = AmjadColors.WarningAmber,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                listOf("local" to "Local Engine (Offline / No Key)", "gemini" to "Gemini API (User Key)", "proxy" to "Secure Backend Proxy").forEach { (id, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = provider == id, onClick = { provider = id })
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Optional Gemini API Key (Encrypted)") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = proxyUrl, onValueChange = { proxyUrl = it }, label = { Text("Backend Proxy URL") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                Button(onClick = {
                    viewModel.saveApiConfig(provider, model, proxyUrl, apiKey)
                }) {
                    Text(if (isAr) "حفظ الإعدادات" else "Save Configuration")
                }
                apiSaveMessage?.let { message ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = message,
                        color = if (message == "Configuration saved.") AmjadColors.SuccessGreen else AmjadColors.WarningAmber
                    )
                }
            }
        }
    }
}

@Composable
fun LanguageAndSettingsScreen(
    language: AppLanguage,
    onOpenApiConfig: () -> Unit,
    onOpenPermissions: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val isAr = language == AppLanguage.ARABIC
    val ttsEnabled by viewModel.preferences.ttsEnabled.collectAsState(initial = true)
    val confirmSensitive by viewModel.preferences.confirmSensitive.collectAsState(initial = true)
    val scope = rememberCoroutineScope()

    LiquidGlassBackground {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = if (isAr) "اللغة والمظهر والإعدادات" else "Language & Appearance", style = MaterialTheme.typography.headlineMedium)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(if (isAr) "لغة الواجهة (تبديل فوري)" else "Interface Language (Live Switch)", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
                    Button(onClick = { viewModel.setLanguage(AppLanguage.ENGLISH) }) { Text("English (LTR)") }
                    Button(onClick = { viewModel.setLanguage(AppLanguage.ARABIC) }) { Text("العربية (RTL)") }
                }
            }
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isAr) "القراءة الصوتية (TTS)" else "Text-to-Speech Replies")
                    Switch(checked = ttsEnabled, onCheckedChange = { scope.launch { viewModel.preferences.setTtsEnabled(it) } })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isAr) "تأكيد الإجراءات الحساسة" else "Confirm Sensitive Actions")
                    Switch(checked = confirmSensitive, onCheckedChange = { scope.launch { viewModel.preferences.setConfirmSensitive(it) } })
                }
            }
            Button(onClick = onOpenApiConfig, modifier = Modifier.fillMaxWidth()) {
                Text(if (isAr) "إعدادات API والنماذج" else "API & Model Configuration")
            }
            Button(onClick = onOpenPermissions, modifier = Modifier.fillMaxWidth()) {
                Text(if (isAr) "مدير الأذونات" else "Permissions Manager")
            }
        }
    }
}
