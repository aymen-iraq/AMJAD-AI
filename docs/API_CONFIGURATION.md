# API Configuration & Security

AMJAD AI works **offline with no API key** using `LocalAiProvider`.

## Providers
1. **Local Engine (`local`)**: Default offline rule-based engine for basic bilingual command parsing, limited device actions, task planning, and Alight Motion creative briefs. It is not a full offline large language model.
2. **Gemini API (`gemini`)**: Optional direct integration using a user-supplied key stored encrypted via `EncryptedSharedPreferences` (`AES256_GCM`).
3. **Backend Proxy (`proxy`)**: Recommended for production. Send requests to your own HTTPS server so API credentials never live inside the client APK.

## Security Warning
Never hardcode API keys in Kotlin source files, `BuildConfig`, or `strings.xml`. Client-side keys inside distributed APKs can be extracted via reverse engineering. Use a Backend Proxy with rate limiting and authentication for any public release.
