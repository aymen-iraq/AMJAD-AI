package com.amjad.ai

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.amjad.ai.core.common.AssistantState
import com.amjad.ai.core.permissions.AmjadPermission
import com.amjad.ai.core.permissions.PermissionManager
import com.amjad.ai.core.vision.ScreenCaptureManager
import com.amjad.ai.core.voice.VoiceEngine
import com.amjad.ai.feature.floating.FloatingAssistantService
import com.amjad.ai.feature.floating.FloatingServiceState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServiceCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val permissionManager: PermissionManager,
    private val captureManager: ScreenCaptureManager,
    private val voiceEngine: VoiceEngine
) {
    private val _state = MutableStateFlow(AssistantState.OFF)
    val state: StateFlow<AssistantState> = _state.asStateFlow()
    private val serviceStateScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    init {
        FloatingServiceState.installStopHandler { emergencyStop() }
        serviceStateScope.launch {
            FloatingServiceState.running.collect { running ->
                if (!running && _state.value == AssistantState.ACTIVE) {
                    _state.value = AssistantState.OFF
                }
            }
        }
    }

    suspend fun toggle() {
        when (_state.value) {
            AssistantState.OFF -> activate()
            AssistantState.ACTIVE -> shutdown()
            AssistantState.ACTIVATING, AssistantState.SHUTTING_DOWN -> Unit
        }
    }

    suspend fun activate() {
        if (_state.value == AssistantState.ACTIVATING) return
        _state.value = AssistantState.ACTIVATING
        FloatingServiceState.clearError()

        if (!permissionManager.isGranted(AmjadPermission.OVERLAY)) {
            _state.value = AssistantState.OFF
            Toast.makeText(context, "Allow AMJAD AI to display over other apps, then tap Activate again.", Toast.LENGTH_LONG).show()
            context.startActivity(permissionManager.createOverlaySettingsIntent())
            return
        }

        val startError = runCatching {
            ContextCompat.startForegroundService(
                context,
                Intent(context, FloatingAssistantService::class.java)
            )
        }.exceptionOrNull()

        if (startError != null) {
            _state.value = AssistantState.OFF
            Toast.makeText(
                context,
                "AMJAD could not start: ${startError.message ?: startError.javaClass.simpleName}",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val started = kotlinx.coroutines.withTimeoutOrNull(6_000L) {
            while (!FloatingServiceState.running.value && FloatingServiceState.lastError.value == null) {
                delay(100)
            }
            FloatingServiceState.running.value
        } ?: false

        if (started) {
            _state.value = AssistantState.ACTIVE
        } else {
            _state.value = AssistantState.OFF
            val reason = FloatingServiceState.lastError.value
                ?: "Android did not confirm that the floating service started."
            Toast.makeText(context, "AMJAD activation failed: $reason", Toast.LENGTH_LONG).show()
        }
    }

    suspend fun shutdown() {
        _state.value = AssistantState.SHUTTING_DOWN
        stopAllResources()
        delay(350)
        _state.value = AssistantState.OFF
    }

    fun emergencyStop() {
        stopAllResources()
        _state.value = AssistantState.OFF
    }

    private fun stopAllResources() {
        context.stopService(Intent(context, FloatingAssistantService::class.java))
        captureManager.stopProjection()
        voiceEngine.releaseAll()
    }
}
