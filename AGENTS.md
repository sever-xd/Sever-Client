# Sever Client contributor guide

## Product direction

Sever Crystal UI is the default Android visual system. Use a graphite base, restrained silver and ice-blue highlights, clear type contrast, and translucent surfaces with a fine rim. Keep decoration quiet behind conversation content.

## Architecture

- Telegram's Java Android client, MTProto implementation, storage, media, and account flows remain the source of truth.
- Reuse Telegram's `BaseFragment`, theme keys, `RecyclerView` adapters, image receivers, and notification updates. Do not copy Telegram data into presentation-only models.
- Put reusable Sever visuals in `TMessagesProj/src/main/java/org/telegram/ui/Components` and theme tokens in `org.telegram.ui.ActionBar`.
- Keep custom ornaments local unless a real Sever service is implemented. Label local-only effects as local and never imply ownership of Telegram Premium or NFT assets.
- Keep API credentials in Gradle properties, environment variables, or GitHub Actions Secrets. Never put credentials in source, resources, logs, or documentation.
- Preserve Telegram's licensing headers and notices when editing upstream files.

## UI and performance

- Prefer hardware accelerated gradients, paths, and cached drawables over per-frame bitmap effects.
- Respect Telegram's Lite Mode and reduced-motion behavior for blur, glints, and animation.
- Preserve touch targets, accessibility labels, keyboard behavior, RTL layouts, and real Telegram interaction callbacks.
- Test Android builds with `./gradlew --no-daemon --max-workers=2 :TMessagesProj_AppStandalone:assembleAfatDebug`.
