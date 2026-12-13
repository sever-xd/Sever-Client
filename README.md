# Sever Client

An independent Android Telegram client in development by Sever Development. Sever's customization service is separate from Telegram and must never receive Telegram session data.

## Repository layout

- `rust/sever-core/` — Grammers MTProto adapter and UniFFI boundary.
- `android/` — Kotlin, Jetpack Compose, Room schema foundation, and app UI.
- `worker/` — Cloudflare Worker for Sever-only appearance and role services.
- `supabase/migrations/` — Sever service schema and row-level access policies.
- `.github/workflows/` — CI and APK artifact assembly.
- `THIRD_PARTY_NOTICES.md` — direct dependency license notes.

## Architecture

```mermaid
flowchart LR
  UI[Compose UI] --> Repo[Android auth repository]
  Repo --> FFI[Generated UniFFI bindings]
  FFI --> Rust[Rust Tokio core / Grammers]
  Rust -->|MTProto| Telegram[Telegram]
  Rust -->|private local SQLite session| Device[Android no-backup storage]
  UI -->|Optional style sync| Worker[Cloudflare Worker]
  Worker -->|Supabase Auth + RLS| Supabase[Supabase profile store]
```

Studio sync uses a separate Sever email account. Android passes the email and password directly to Supabase Auth. The Supabase publishable key identifies the public client. The app keeps the access token in memory while the sync panel is open. The Worker at https://sever-customization-api.sever-xd.workers.dev verifies the token before saving colors, effect, speed, intensity, frame and badge visibility. Published styles are public. The Telegram account and local showcase are excluded.

## Glass interface (0.2.0 alpha)

The inbox uses Material 3, bundled Manrope fonts, translucent gradient surfaces and touch highlights. Tap the chat header for the profile. Search matches names and public Telegram usernames in loaded pages. Profile photos are requested from Telegram on demand, with up to three concurrent downloads and 48 decoded thumbnails cached in memory.

Telegram folders are read-only. Their rules are applied to the loaded dialogs. Use the extra pages button to include older chats. The category tabs and archive are local shortcuts. Muting rules use the dialog's explicit mute deadline. Account-wide notification defaults are not resolved. Refresh manually to update the list.

## Current state

The Android app includes phone, code and 2FA screens, a searchable list of loaded dialogs, manual refresh, paginated history, text sending and reactions. Tap a message to choose or remove a reaction. Attachments are represented by a label. Live Telegram behavior still needs device testing.

Open the studio before or after login for local display settings. The star has no effect on a Telegram subscription. Music preview uses a file chosen through Android's document picker. The optional spectrum uses the player's audio session and requires the Android audio recording permission. Audio selection lasts until the studio closes.

### Local development

1. Install Rust 1.85+ (edition 2024), Android SDK / NDK, JDK 21, and Gradle 8.9+.
2. Obtain your Telegram `api_id` and `api_hash` from Telegram's developer portal. Enter them on the device when launching a build without bundled keys. Runtime keys are held in memory. Optional Gradle properties `severTelegramApiId` and `severTelegramApiHash` embed the values in the APK, where they can be extracted.
3. Generate Kotlin bindings from the Rust library using `uniffi-bindgen` as described in `.github/workflows/android.yml`.
4. Run the cargo-ndk step from the workflow, then run `gradle -p android :app:testDebugUnitTest :app:assembleDebug` from the repository root.

The first build is an API compatibility check. The selected Grammers upstream currently reports archived status, so do not ship before reviewing its maintenance and security posture.

## Privacy

Telegram authorization is handled locally by Rust and the Grammers client. The app stores the session under its private `noBackupFilesDir`; the Worker API accepts Sever appearance data only. Login data is not part of any Worker request. The session backend is not yet encrypted with an Android Keystore key; secure encrypted session persistence is a release blocker.

Telegram's API ID/hash identify the client application and are not user session credentials, and may be entered locally at runtime. Never add phone numbers, codes, 2FA passwords, or session files to build config, logs, analytics, or support bundles.

The project is licensed under MIT. Grammers is separately licensed MIT OR Apache-2.0; preserve applicable upstream notices when distributing builds.

## Infrastructure configuration

Set `SUPABASE_URL` and `SUPABASE_ANON_KEY` as Cloudflare Worker variables and apply the SQL migration before deployment. The Worker verifies the caller through Supabase Auth and forwards appearance updates with that caller's JWT so Row Level Security applies. It never needs a Telegram credential or session. Cloudflare Workers Free and Supabase Free can support development within their quotas; no paid plan is required by this source tree, and provider limits may change. Deployment requires the operator's Cloudflare account credentials and is not run by CI.
