# AMJAD AI — Repair Report

## Repairs made
- Added a dedicated Android MediaProjection foreground service and routed screen-capture startup through it.
- Added the required mediaProjection foreground-service manifest declaration and permission.
- Corrected AccessibilityService export configuration while retaining `BIND_ACCESSIBILITY_SERVICE` protection.
- Corrected Retrofit Kotlin Serialization converter coordinates to the Jake Wharton converter artifact.
- Removed HTTP request logging so Gemini API query credentials are not written to log output.
- Removed plaintext credential fallback; API keys are stored only when encrypted preferences are available.
- Added microphone permission checks before speech recognition.
- Synchronized the dashboard activation state with the actual floating service state and made the overlay Stop action invoke the full emergency shutdown.
- Connected basic chat/voice commands to real device actions: opening Alight Motion, reading accessible UI text when Accessibility is enabled, and stopping voice listening/speech.
- Corrected the GitHub Actions workflow to build from the repository root and upload the correct APK output path.
- Updated Unix and Windows Gradle launchers to fall back to an installed Gradle distribution if the wrapper JAR is absent.
- Updated the default Gemini model name to `gemini-2.5-flash`.

## Validation performed here
- ZIP archive integrity check.
- XML resource and manifest parsing.
- Gradle version-catalog TOML parsing and version-reference validation.
- Gradle module inclusion/build-file presence check.
- Shell syntax check for `gradlew`.
- GitHub Actions workflow YAML parse check.

## Not verified here
This environment has no Android SDK, no installed Gradle distribution, and no network access. Therefore Kotlin/Gradle compilation, unit-test execution, APK assembly, and physical-device runtime behavior have **not** been verified. Run the included GitHub Actions workflow and inspect its result before installing an APK.

## Remaining functional limits
- Local AI is rule-based, not a full offline large language model.
- Gemini requests currently process text prompts; screenshot/video multimodal reasoning is not yet wired end-to-end.
- Tutorial analysis samples frames and detects luminance changes; it does not yet transcribe narration or semantically understand all editing steps.
- Multi-step task plans are saved as pending plans; a general autonomous task executor is not implemented.
- Alight Motion support is guided workflow and asset preparation; there is no documented public API for writing native Alight Motion project files.
- The floating overlay is a quick-access orb with open/stop controls, not yet a full floating chat-and-voice panel.
- Some apps hide accessibility content or block capture using Android secure-window flags. Those restrictions are respected.
