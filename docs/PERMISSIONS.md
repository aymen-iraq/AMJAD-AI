# Permissions Setup Guide

| Permission | Type | Why It Is Needed | When Requested |
|---|---|---|---|
| `SYSTEM_ALERT_WINDOW` | Special Access | Renders the draggable AMJAD AI floating orb above compatible apps | Only when activating the floating assistant |
| `BIND_ACCESSIBILITY_SERVICE` | Special Access | Reads permitted UI elements and performs authorized actions | User enables manually in Android Accessibility Settings |
| `FOREGROUND_SERVICE_MEDIA_PROJECTION` + `MediaProjection` | Foreground service + system consent | Captures screen content for AI Vision with a persistent status notification | Only after user taps Authorize Screen Capture and approves Android's dialog |
| `RECORD_AUDIO` | Runtime | Speech-to-text voice commands | Only when using Voice Assistant |
| `CAMERA` | Runtime | Optional visual capture | Only when requested |
| `POST_NOTIFICATIONS` | Runtime (API 33+) | Shows visible foreground status indicators | On activation |
| `READ_MEDIA_IMAGES` / `VIDEO` | Runtime (API 33+) | Imports selected media into Image Studio & Tutorial Analyzer | Only when importing |

**Privacy Protections:**
- `PrivacyGuard` blocks banking, wallet, authenticator, and password-manager packages.
- `AmjadAccessibilityService` skips `isPassword` fields and sensitive input hints (password, OTP, CVV, PIN, كلمة المرور, رمز التحقق).
- An immediate **Emergency Stop** button stops the floating overlay, releases the `MediaProjection` foreground service, and shuts down TTS/STT.
- On Android 10 and later, screen capture runs through a dedicated `mediaProjection` foreground service; the user must approve each capture session.
