# NexusAI Android Client

This native Android client connects to a user-owned NexusAI dashboard deployment. It does not require or contact a shared NexusAI service.

## Current Scope

- HTTPS instance onboarding and dashboard sign-in through `/api/auth/login`.
- Encrypted local storage for the instance URL, session cookie, appearance and text size.
- Session restoration when the app is reopened.
- Instance-driven update checks through `/api/mobile/bootstrap`, with a manual Check in Settings,
  and installation of the instance-published APK (no app store required).
- Bottom navigation for Chats, Archived and Settings; chat list with search, All/Unscoped/Project/Bridged
  scope, a project dropdown for Project, date grouping and archived chats.
- New chat with title, unscoped/project/bridged scope, primary and bridge project selection, default
  bot, memory and workspace tool access.
- Streamed replies over `/api/chat/stream` with live status, stop control and Markdown rendering
  (headings, lists, quotes, code blocks with copy, inline styles and links).
- Message actions: copy, regenerate, switch response variant, delete exchange and attachment preview.
- Attachments in the composer through the system picker, with per-file and total size limits.
- Chat settings for bot routing, memory, tool access, rename, copy reference, archive and delete.
- App settings for appearance (system/light/dark), text size, connected instance, version/build,
  advertised updates and sign-out.

Voice input, PM assignment, DAG/recap/review/apply, message-to-vault, the context-vault picker
and bridged multi-project chats are follow-up mobile milestones. They are not shown as disabled
controls; see `DESIGN.md`.

## Interface

The mobile UI is a native Compose rework documented in `android/DESIGN.md` ("Molded Console").
Fonts are bundled (Bitter, Karla, Space Mono) and design values live in
`app/src/main/java/org/nexusai/mobile/ui/theme`. The palette is sampled from the existing
dashboard; the shared light/dark tokens and their CSS mapping are in `docs/DESIGN_TOKENS.md`.

Debug builds include a debug-only network security config that trusts a local self-signed
certificate for emulator UI testing. The stub server and its private key are not in the
repository. Release builds keep the platform trust store only.

## Updating Without Reinstalling

The deployment workflow publishes the signed APK to the self-hosted instance's `/releases/nexusai.apk` endpoint and writes `data/mobile-release.json`. The dashboard exposes that manifest through `/api/mobile/bootstrap`; no release values need to be manually maintained in `.env`.

Increment `versionCode` in `android/app/build.gradle.kts` for each mobile release, commit it, and run the normal NexusAI deployment. The deployment script compares the version to the manifest, builds only when a newer version is needed, replaces the hosted APK, and updates the manifest. The app checks after launch/session restoration and after sign-in.

When an update is available, the app downloads it and opens Android's standard installer. Android replaces the existing NexusAI package in place only when the APK uses the same application ID and signing key, preserving the configured instance, appearance preference, and encrypted local session cookie. The app does not store the user's password. It validates the stored session at launch, so a server-expired or revoked session still requires sign-in. The user must approve installation; an ordinary Android app cannot silently replace itself.

Keep the APK endpoint on HTTPS and retain the same release signing key. A mismatched signature is rejected by Android rather than replacing the app.

## Self-Hosted Release Publishing

The release signing material is stored outside the repository. On a self-hosted instance, place it at `data/android-signing/` and configure the secret values in `data/android-signing/release-signing.env`. The deployment publisher mounts this directory read-only into its Android build container. No GitHub Actions runner is required.

## Build

Install Android SDK platform 36 and JDK 17. On Windows PowerShell:

```powershell
$env:ANDROID_HOME = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
.\gradlew.bat :app:assembleDebug
```

The resulting APK is `app/build/outputs/apk/debug/app-debug.apk`.

## Connection Security

The app accepts HTTPS instance URLs only. It stores the configured instance URL and dashboard session cookie using Android encrypted preferences. It never receives the control-plane token, provider credentials, or other server secrets.
