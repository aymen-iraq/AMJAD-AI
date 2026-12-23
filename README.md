# AMJAD AI — Cross-App Android AI Agent

AMJAD AI is a modular, production-oriented Android Studio project built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Hilt**, **Room**, **DataStore**, **Media3**, **Android AccessibilityService**, **MediaProjection**, **SpeechRecognizer**, and **TextToSpeech**.

## Architecture (19 Modules)
- `:app` — Entry point, Hilt application, navigation host (12 screens), service coordinator.
- `:core:common` — Core state models (`AssistantState`, `AppLanguage`, `AgentTask`, `PrivacyGuard`).
- `:core:design` — Deep black / neon purple Liquid Glass theme & reusable Compose components.
- `:core:database` — Room database (`chat_messages`, `agent_tasks`, `tutorials`, `image_assets`) + DataStore preferences.
- `:core:network` — Retrofit + OkHttp + Kotlinx Serialization + Android Keystore `SecureKeyStore`.
- `:core:permissions` — Runtime & special-access permission manager (Overlay, Accessibility, Mic, Camera, Notifications, Media).
- `:core:accessibility` — `AmjadAccessibilityService` + `CrossAppController` with privacy blocking; chat commands can open Alight Motion and summarize accessible UI text when the service is enabled.
- `:core:vision` — `ScreenCaptureManager` using `MediaProjection` + local frame analysis.
- `:core:voice` — Bilingual Arabic (`ar-IQ`) & English (`en-US`) STT/TTS + `VoiceCommandParser`.
- `:core:ai` — Modular `AiProvider` (`LocalAiProvider`, `GeminiAiProvider`, `BackendProxyAiProvider`), `TaskPlanner`, and `AlightMotionWorkflowEngine`.
- `:core:media` — `VideoTutorialProcessor` (frame & transition extraction) + `ImageProcessor` (crop, solid-BG cutout, PNG export to `Pictures/AMJAD_AI`).
- `:feature:home` — Animated Splash Screen + Main AI Dashboard.
- `:feature:chat` — AI Chat Screen + Voice Assistant Screen.
- `:feature:floating` — `FloatingAssistantService` (`TYPE_APPLICATION_OVERLAY` draggable orb).
- `:feature:control` — Control Center + Task History.
- `:feature:vision` — AI Vision & Screen Capture authorization screen.
- `:feature:tutorials` — Video Tutorial Analyzer screen.
- `:feature:image-studio` — Image Studio workspace.
- `:feature:settings` — Permissions Manager, API Configuration, Language (Arabic RTL / English LTR) & Appearance.

## Build Instructions
1. Extract the ZIP contents into the repository root, then open that project folder in **Android Studio Ladybug or newer** (JDK 17 required).
2. The official Gradle wrapper JAR is not included. The provided `gradlew` uses an installed Gradle distribution as a fallback. GitHub Actions provisions Gradle 8.10.2 automatically; local builds require an installed Gradle 8.10.2 distribution or a generated official wrapper.
3. Build & run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ./gradlew :app:assembleDebug
   ```
4. The debug APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

## GitHub Actions CI
The workflow is at `.github/workflows/android-ci.yml`. Extract the ZIP contents (including the hidden `.github` directory) into the repository root and push to `main`/`develop`, or run the workflow manually from the Actions tab. It installs JDK 17, Android SDK 35, and Gradle 8.10.2, runs unit tests, builds the debug APK, and uploads the APK artifact.

## Additional Docs
- [Permissions Setup](docs/PERMISSIONS.md)
- [API Configuration & Security](docs/API_CONFIGURATION.md)
- [Implementation Report](docs/IMPLEMENTATION_REPORT.md)
- [Known Limitations](docs/KNOWN_LIMITATIONS.md)
