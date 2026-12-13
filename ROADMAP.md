# Sever Client roadmap

## Crystal UI foundation

- [x] Keep the official Telegram Android networking, chat data, and account flows.
- [x] Set Sever Crystal as the default theme and use the Sever mark in first-party surfaces.
- [x] Add reusable crystal surface primitives and restyle the conversation list and profile header.
- [x] Add an interactive local Sever Store for theme and profile decorations.
- [x] Use original vector illustrations for Store choices and honest music/badge previews.
- [x] Add cached crystal facets, glass treatment for phone entry, and locally applied profile effects.
- [x] Show the signed-in Telegram avatar in the Store preview and spring-morph between catalog selections.
- [x] Repaint the current profile when local decorations change in the Store.
- [x] Rotate the cached avatar-frame highlight on the signed-in profile and Store preview; disable it with reduced motion or on low-performance devices.
- [x] Add Android instrumentation checks for crystal surface bounds, press feedback, and nickname color contrast.
- [x] Reduce crystal reflection passes when liquid glass is disabled or the device performance class is low.
- [x] Animate the signed-in nickname with one cached shader on supported dark themes; use contrast-adjusted static colors elsewhere.
- [x] Restyle real Telegram dialog rows in the inbox, search, and folder lists.
- [ ] Finish the message screen, calls, remaining authorization steps, and settings surfaces.

## Sever services

- [x] Add the Supabase-JWT-gated customization API without sending Telegram sessions to Sever.
- [ ] Link a Sever account in the app before enabling cross-user appearance sync or server roles.
- [x] Keep badge assignments private and writable only by the trusted backend; clients cannot read, grant, edit, or delete assignments.
- [ ] Add opt-in profile music and user-to-user decoration sync.
- [ ] Keep Telegram session keys on device and document privacy settings.

## Delivery

- [x] GitHub Actions builds a standalone debug APK artifact.
- [x] Cache Gradle dependencies between GitHub Actions runs.
- [ ] Configure repository Actions Secrets for the registered Telegram API ID and hash.
- [ ] Run instrumentation tests successfully against the latest Crystal changes.
- [ ] Resolve the existing Android suite failures: 38 legacy MTProto round-trip fixtures and one SQLite migration fixture.
- [ ] Verify device installation, login, and frame-time behavior on representative devices.
