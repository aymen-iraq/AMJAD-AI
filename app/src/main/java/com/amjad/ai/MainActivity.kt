package com.amjad.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.amjad.ai.core.accessibility.AccessibilityStateHolder
import com.amjad.ai.core.common.AppLanguage
import com.amjad.ai.core.database.AppPreferences
import com.amjad.ai.core.design.AmjadTheme
import com.amjad.ai.core.vision.ScreenCaptureManager
import com.amjad.ai.feature.chat.ChatScreen
import com.amjad.ai.feature.chat.VoiceAssistantScreen
import com.amjad.ai.feature.control.ControlCenterScreen
import com.amjad.ai.feature.control.TaskHistoryScreen
import com.amjad.ai.feature.home.DashboardScreen
import com.amjad.ai.feature.home.SplashScreen
import com.amjad.ai.feature.image_studio.ImageStudioScreen
import com.amjad.ai.feature.settings.ApiConfigScreen
import com.amjad.ai.feature.settings.LanguageAndSettingsScreen
import com.amjad.ai.feature.settings.PermissionsManagerScreen
import com.amjad.ai.feature.tutorials.TutorialsScreen
import com.amjad.ai.feature.vision.VisionScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var preferences: AppPreferences
    @Inject lateinit var coordinator: ServiceCoordinator
    @Inject lateinit var captureManager: ScreenCaptureManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val language by preferences.language.collectAsState(initial = AppLanguage.ENGLISH)
            val assistantState by coordinator.state.collectAsState()
            val accessibilityConnected by AccessibilityStateHolder.serviceConnected.collectAsState()
            val captureActive by captureManager.isCapturing.collectAsState()
            val scope = rememberCoroutineScope()
            val navController = rememberNavController()
            val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                AmjadTheme {
                    NavHost(navController = navController, startDestination = "splash") {
                        composable("splash") {
                            SplashScreen(onFinished = {
                                navController.navigate("dashboard") {
                                    popUpTo("splash") { inclusive = true }
                                }
                            })
                        }
                        composable("dashboard") {
                            DashboardScreen(
                                language = language,
                                assistantState = assistantState,
                                accessibilityConnected = accessibilityConnected,
                                screenCaptureActive = captureActive,
                                onToggleAssistant = { scope.launch { coordinator.toggle() } },
                                onEmergencyStop = { coordinator.emergencyStop() },
                                onNavigate = { route -> navController.navigate(route) }
                            )
                        }
                        composable("chat") { ChatScreen(language = language) }
                        composable("voice") { VoiceAssistantScreen(language = language) }
                        composable("vision") { VisionScreen(language = language) }
                        composable("tutorials") { TutorialsScreen(language = language) }
                        composable("image_studio") { ImageStudioScreen(language = language) }
                        composable("control") {
                            ControlCenterScreen(
                                language = language,
                                onOpenHistory = { navController.navigate("history") }
                            )
                        }
                        composable("history") { TaskHistoryScreen(language = language) }
                        composable("permissions") { PermissionsManagerScreen(language = language) }
                        composable("api_config") { ApiConfigScreen(language = language) }
                        composable("settings") {
                            LanguageAndSettingsScreen(
                                language = language,
                                onOpenApiConfig = { navController.navigate("api_config") },
                                onOpenPermissions = { navController.navigate("permissions") }
                            )
                        }
                    }
                }
            }
        }
    }
}
