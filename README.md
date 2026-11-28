# LootBox — Streaming Player

A Kotlin + Jetpack Compose IPTV player focused only on streaming.

## Stack
- Kotlin, Jetpack Compose, Material 3
- Room / SQLite local playlist storage
- Media3 ExoPlayer
- M3U playlist import and refresh engine
- Xtream Codes and playback integration are planned next

## Implemented
- Add an M3U playlist by URL
- Download and parse EXTINF channel entries
- Read channel name, logo, group and EPG ID
- Save channels and categories in Room
- Refresh and reconcile channels by a stable source-scoped key
- Preserve existing channel favorites, hidden state, custom name and order during refresh
- Respect channel blocklist entries during import
- Remove a playlist together with its locally stored channels, categories and blocklist

Channels missing from a refreshed playlist are marked as missing rather than being immediately deleted.

## Build
Open the repository in Android Studio with JDK 17 and build the `:app` module.

> Build and device testing have not yet been run in this development session.
