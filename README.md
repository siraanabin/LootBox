# LootBox — Streaming Player

A Kotlin + Jetpack Compose IPTV player focused only on streaming.

## Stack
- Kotlin, Jetpack Compose, Material 3
- Room / SQLite local playlist storage
- Media3 ExoPlayer
- M3U and Xtream Codes live playlist import

## Implemented
- Add M3U playlist by URL
- Connect Xtream Codes with server URL, username and password
- Import live channels and categories from both source types
- Parse channel name, logo, group and EPG ID
- Save playlists, categories and channels in Room
- Refresh playlists using stable channel identities
- Preserve channel favorites, hidden state, custom name and order during refresh
- Respect channel blocklist entries during import
- Browse categories and favorites
- Search channels
- Play streams with Media3 ExoPlayer
- Hide a channel, delete it locally, or block it from future imports
- Hide a category and its channels
- Remove a playlist with all its local channel/category/blocklist data

Channels missing from a refreshed playlist are marked as missing rather than being immediately deleted. A normal local delete allows the channel to return on a later refresh; Block prevents it from being imported again.

## Build verification
A GitHub Actions workflow now runs `:app:assembleDebug` on pushes and pull requests. The app has not yet been confirmed to build successfully; check the Actions tab for the latest result.

## Next
- Hidden and Blocklist management / restore screens
- Xtream account status and expiry display
- Recent channels, custom channel/category names and ordering
- Backup/restore and player settings
- Playback testing on a real Android device
