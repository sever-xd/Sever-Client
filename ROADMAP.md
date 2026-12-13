# Sever Client roadmap

This roadmap distinguishes implemented behavior from planned work. A feature moves to **Verified** only after its code and checks are present.

## Device verification queue

- Launch with no bundled credentials. Open Studio and check the saved gradient, avatar frame, local showcase and Premium label after reopening.
- Pick a local audio track. Check pause on backgrounding, playback after denying audio permission, and FFT after allowing it.
- Enter developer credentials locally. Verify login, 2FA, session restore and invalid code recovery with a test account.
- Check page boundaries across 40 dialogs and 40 messages, text delivery, reaction removal and channel read-only behavior.
- Confirm badge visibility for anonymous readers and owners in a Supabase staging database after both migrations.

## Phase 0 — foundation
- [x] Establish repository layout, privacy rules, and staged roadmap.
- [ ] Pin and build a reproducible Rust/Android toolchain in CI.
- [ ] Verify the Grammers release and its current maintenance/security status before production use.

## Phase 1 — account and local foundation
- [ ] Rust MTProto connection, phone-code login, and Telegram 2FA login.
- [ ] Persist Telegram's session only in private device storage; test logout and session deletion.
- [ ] Android onboarding, permission rationale, secure session storage, and login error states.
- [ ] SQLite schema and migration strategy for local chats, messages, media metadata, and optional observed edit/delete history.

## Phase 2 — messaging
- [ ] Sync dialogs and bounded message history with pagination.
- [ ] Send and receive text, media, reactions, groups, and channels.
- [ ] Background update strategy with battery and lifecycle limits.
- [ ] Accessibility, large font, reduced motion, and 60–120 Hz animation profiling.

## Phase 3 — Sever customization
- [ ] Cloudflare Worker API with Supabase Auth-backed identity and server-verified roles.
- [ ] Sever Visuals catalog and cross-user appearance sync.
- [ ] Sever Badges: User, Developer, Founder, Beta; hide-own-badge setting.
- [ ] Local-only Premium / gifts / usernames with explicit ownership labels.
- [ ] Sever Nicknames styles with safe bounds on animation intensity and frame cost.

## Phase 4 — profiles and administration
- [ ] Sever Music profile banner, playback controls, and FFT visualization.
- [ ] Admin APIs and dashboard for users, roles, badges, catalogs, updates, and usage statistics.
- [ ] Audit logs, abuse controls, data retention, and deletion/export flows.

## Phase 5 — release
- [ ] Reproducible signed APK workflow with signing material provided only by repository secrets.
- [ ] License inventory, Telegram API policy review, security review, and battery/RAM benchmarks.
- [ ] Release artifacts and changelog; no feature is advertised before its verification.

## Known compatibility risk

The upstream `Lonami/grammers` repository reports archived status in GitHub metadata (checked 2026-12-12), while its default branch contains Grammers 0.8.1 and recent 2026 commits. The initial Rust integration should be treated as an API compatibility spike until CI compiles it. Reassess maintenance and security before shipping an account client.
