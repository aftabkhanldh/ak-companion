# AK — Personal AI Companion & Task Execution System (Phase 1)

Dual-target architecture housing a native **Android (Kotlin + Jetpack Compose + Material 3)** application alongside an instant zero-build **Vercel Live Preview** web twin.

## Architecture

```text
ak-companion/
├── index.html                        # Vercel static entry (interactive web twin)
├── vercel.json                       # Zero-build static deploy config
├── .vercelignore                     # Excludes Gradle/Android files from Vercel
├── .github/workflows/build-apk.yml   # Automated Debug APK build & artifact upload
├── web-preview/
│   ├── assets/favicon.svg            # Custom geometric AK Bat monogram
│   ├── css/                          # Noir design system + 8-environment tokens
│   └── js/                           # 60fps canvas BG, 7 avatars, AI, Vault CRUD, Tasks
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
└── app/                              # Native Android Jetpack Compose project
    ├── build.gradle.kts
    └── src/main/java/com/aftabkhan/akcompanion/
        ├── AkApplication.kt
        ├── MainActivity.kt
        ├── core/
        │   ├── model/                # Domain models + verified ArchitectProfile
        │   ├── data/                 # Room DB (Supabase-ready schema), DataStore, EncryptedSharedPreferences
        │   ├── ai/                   # GeminiClient, AkPersonaEngine, CommandParser
        │   ├── voice/                # SpeechRecognizer (en-IN/hi-IN) & TextToSpeech
        │   └── tasks/                # 8 real Android intents/hardware APIs + FocusTimer
        └── ui/
            ├── theme/                # 8 environment palettes & glass modifiers
            ├── components/           # AkBatLogo, AnimatedBackgroundCanvas, MorphAvatarCanvas, BottomDock
            ├── state/                # AkViewModel
            └── screens/              # Boot, HUD, Studio, Command Core, Memory Vault, Architect Dossier
```

## Security

- Zero API keys, tokens, or secrets are hardcoded anywhere in the repo.
- Android stores user-entered Gemini API keys using `EncryptedSharedPreferences` backed by Android Keystore.
- Web preview stores optional Gemini keys strictly in browser `localStorage`.
- `.gitignore` excludes `local.properties`, keystores, and `.env*` files.

## Vercel Live Preview

Import this repository into Vercel with default settings (`vercel.json` sets `"framework": null`, `"buildCommand": ""`, and `"outputDirectory": "."`). Gradle files are excluded via `.vercelignore`.

## Android Debug APK

Every push to `main` triggers `.github/workflows/build-apk.yml` and uploads the `ak-companion-debug-apk` artifact under **Actions -> Build Android Debug APK -> Artifacts**.

## Architect

- **Aftab Khan (`AK`)** — Full-Stack Web & App Builder • Data Analyst • Systems Architect • Concept-to-Reality Designer
- Motto: `MY LIFE — MY RULE`
- Builds: [The Aftab Archive](https://the-aftab-archive.vercel.app) • Orbit-AI • [Aftab Art Blog](https://aftab.art.blog)
