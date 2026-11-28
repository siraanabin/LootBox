# LootBox — Streaming Player

A Kotlin + Jetpack Compose IPTV player focused only on streaming.

## Stack
- Kotlin, Jetpack Compose, Material 3
- Room / SQLite local storage
- Media3 ExoPlayer
- M3U and Xtream Codes live playlist support

## Implemented
- Add M3U playlists by URL
- Connect Xtream Codes with server URL, username and password
- Import live channels and categories from both source types
- Parse channel name, logo, group and EPG ID
- Save playlists, categories and channels locally
- Refresh using stable source-scoped channel identities
- Preserve favorites, hidden state, custom names and ordering during refresh
- Respect channel blocklist entries during import
- Browse categories and favorites
- Search channels
- Play streams with Media3 ExoPlayer
- Hide channels and categories
- Delete channels locally (they may return on next refresh)
- Block channels to prevent future imports
- Restore hidden channels/categories and remove entries from Blocklist
- Remove a playlist with its locally stored channels, categories and blocklist

Channels missing from a refreshed playlist are marked as missing rather than immediately deleted.

## Build
A GitHub Actions workflow runs `:app:assembleDebug` on pushes and pull requests. See the repository's **Actions** tab for the current build result.

## Planned
- Recent channels and watch history
- Rename and reorder channels/categories
- JSON backup and restore
- Xtream account expiry/status details
- Player settings and real-device playback QA
