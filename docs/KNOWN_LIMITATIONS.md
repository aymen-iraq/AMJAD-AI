# Known Limitations

1. **No Official Alight Motion Public API:** AMJAD AI cannot directly inject or generate proprietary `.alight` project binaries without a documented official API. It prepares importable transparent PNG assets, color palettes, keyframe timings, and guided step-by-step instructions instead.
2. **Offline Background Removal:** Local cutout uses corner-color tolerance (effective for solid backgrounds). Complex portrait segmentation requires integrating an optional cloud model or ML Kit Subject Segmentation on-device.
3. **Local Video Tutorial Understanding:** Frame extraction and luminance-delta transition detection work offline. Full semantic step transcription from arbitrary tutorials requires configuring a multimodal cloud provider (Gemini or Backend Proxy).
4. **Gradle Wrapper Binary:** `gradle/wrapper/gradle-wrapper.jar` is not bundled because this environment has no internet access to download the official binary. The included `gradlew` falls back to a locally installed Gradle distribution; GitHub Actions provisions Gradle 8.10.2.
5. **Android OS Restrictions:** Some apps disable accessibility traversal or block screenshots via `FLAG_SECURE`; AMJAD AI respects these restrictions and never attempts to bypass them.


## Android MediaProjection foreground service
Screen capture is hosted by a dedicated foreground service using the mediaProjection foreground-service type. The user must approve each capture session through Android's system consent dialog. Android may stop capture when the user revokes consent or the device policy disallows it.

## API credential storage
Gemini keys are stored only when Android Keystore-backed encrypted preferences are available. The app does not fall back to plaintext storage. A client-side API key can still be extracted from a compromised or user-controlled device; a secure backend proxy is recommended for production distribution.
