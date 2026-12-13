# Sever Client contributor guidance

## Product and privacy boundaries
- Sever is an independent Telegram client. Never imply affiliation with Telegram.
- Telegram authorization and MTProto traffic stay on device between the client and Telegram. Never send Telegram session files, auth keys, phone numbers, login codes, 2FA passwords, message bodies, or contacts to Sever services.
- Keep session storage in Android's private, non-backed-up app storage. Never log credentials, session material, or message content.
- Premium, collectibles, usernames, and gifts shown by Sever must be labeled as local visualizations unless Telegram confirms real ownership through an official API.
- Ghost mode must only use supported client behavior; do not claim to bypass read receipts, rate limits, privacy controls, or server-side deletion.
- Treat deleted/edited message history as optional local capture from the time the client observes updates. Do not claim it can recover events missed while offline or before installation.
- Sever roles and badges are server-verified. Client-provided role or badge claims are untrusted.

## Engineering
- Keep Rust MTProto and local persistence in `rust/` and Android presentation in `android/`.
- All UI state crossing the FFI must be small, typed, and free of Telegram secrets.
- Use bounded update queues, pagination, lazy UI lists, and lifecycle-aware collection. Avoid polling when updates or lifecycle callbacks are available.
- Do not commit credentials, local properties, keystores, Telegram sessions, or generated secrets. Use GitHub Actions secrets only for CI configuration.
- Keep upstream license notices and record third-party licenses before distribution.
- Add or update tests with each behavior change. Never mark roadmap items complete until implemented and verified on a supported build.

## Build checks
- Rust: `cargo fmt --check` and `cargo test --workspace`.
- Android: `gradle :app:assembleDebug` (or the repository wrapper when available).
- Worker: `cd worker && npm install && npm test` (the package test script runs the TypeScript check).
- Verify generated UniFFI bindings and all Android ABIs in CI before release.
