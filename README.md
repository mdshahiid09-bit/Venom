# Venom — Android AI Assistant (`com.venom.shahid.app`)

Complete Kotlin + Jetpack Compose + Material 3 Android application built for GitHub Actions CI.

## Features
- **Home + Chat**: Venom Start/End control, OpenAI-compatible Chat (Gemini, Groq, OpenRouter, Custom), model fetcher, Vision photo analysis, Image Generation, and MediaStore Download Manager.
- **WhatsApp Contacts + Summaries**: NotificationListenerService auto-reply for Favourite contacts via `RemoteInput` with `[BotName]: ` prefix, adaptive relationship tone, OTP/PIN/password/payment fraud guard, per-contact Long-Term Memory, and dedicated AI Contact Summary screens.
- **Voice + Calls**: Real-time Gemini Live (`gemini-3.8-live`) BidiGenerateContent WebSocket voice with 30 HD voices (default `Aoede`), automatic fallback model/voice, foreground service, and announce-only incoming call TTS that pauses AI during active calls.
- **Profile + Settings**: Optional user profile (with under-12 warning and conditional Muslim religion context), Bot Identity setup, step-by-step first-run permission wizard, permission status dashboard, battery optimization shortcut, and Dark/Light/System theme switch.

## Build via GitHub Actions
Push to `main` or run `gh workflow run "Build Venom APK"` — signed release and debug APKs are uploaded to GitHub Actions Artifacts and GitHub Releases automatically.
