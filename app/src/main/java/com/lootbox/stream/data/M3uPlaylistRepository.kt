package com.lootbox.stream.data

import androidx.room.withTransaction
import com.lootbox.stream.parser.M3uParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class PlaylistRefreshResult(
    val sourceId: Long,
    val imported: Int,
    val added: Int,
    val updated: Int,
    val categories: Int,
    val refreshedAt: Long
)

class M3uPlaylistRepository(
    private val database: AppDatabase
) {
    suspend fun refresh(sourceId: Long): PlaylistRefreshResult = withContext(Dispatchers.IO) {
        val source = database.sourceDao().getById(sourceId)
            ?: throw IllegalArgumentException("Playlist source not found")
        require(source.type.equals("M3U", ignoreCase = true)) {
            "This source is not an M3U playlist"
        }
        require(source.url.isNotBlank()) { "Playlist URL is empty" }

        val playlistText = download(source)
        val items = M3uParser.parse(playlistText)
        if (items.isEmpty()) throw IOException("No channels were found in this playlist")

        val channelDao = database.channelDao()
        val categoryDao = database.categoryDao()
        val blocklistedKeys = database.blocklistDao().getForSource(sourceId)
            .filter { it.type.equals("CHANNEL", ignoreCase = true) }
            .map { it.uniqueKey }
            .toHashSet()

        var added = 0
        var updated = 0
        val categoryIds = mutableMapOf<String, Long>()
        val groups = items.map { it.group?.trim()?.takeIf(String::isNotEmpty) ?: "Uncategorized" }
            .distinct()

        database.withTransaction {
            categoryDao.markAllMissing(sourceId)
            channelDao.markAllMissing(sourceId)

            groups.forEach { groupName ->
                val existing = categoryDao.findByName(sourceId, groupName)
                val id = if (existing != null) {
                    categoryDao.update(existing.copy(isMissing = false, isDeleted = false))
                    existing.id
                } else {
                    categoryDao.insert(Category(sourceId = sourceId, name = groupName))
                }
                categoryIds[groupName] = id
            }

            items.forEach { item ->
                val key = M3uParser.uniqueKey(sourceId, item)
                if (key in blocklistedKeys) return@forEach

                val groupName = item.group?.trim()?.takeIf(String::isNotEmpty) ?: "Uncategorized"
                val categoryId = categoryIds[groupName]
                val old = channelDao.findByUniqueKey(key)
                if (old == null) {
                    channelDao.insert(
                        Channel(
                            sourceId = sourceId,
                            categoryId = categoryId,
                            name = item.name,
                            logo = item.logo,
                            streamUrl = item.streamUrl,
                            epgId = item.tvgId,
                            uniqueKey = key
                        )
                    )
                    added++
                } else {
                    channelDao.update(
                        old.copy(
                            categoryId = categoryId,
                            name = item.name,
                            logo = item.logo ?: old.logo,
                            streamUrl = item.streamUrl,
                            epgId = item.tvgId ?: old.epgId,
                            isMissing = false,
                            isDeleted = false
                        )
                    )
                    updated++
                }
            }

            database.sourceDao().update(source.copy(lastUpdated = System.currentTimeMillis()))
        }

        PlaylistRefreshResult(
            sourceId = sourceId,
            imported = added + updated,
            added = added,
            updated = updated,
            categories = groups.size,
            refreshedAt = System.currentTimeMillis()
        )
    }

    private fun download(source: Source): String {
        val connection = (URL(source.url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.apple.mpegurl, audio/x-mpegurl, text/plain, */*")
            source.userAgent?.takeIf(String::isNotBlank)?.let {
                setRequestProperty("User-Agent", it)
            }
            source.referer?.takeIf(String::isNotBlank)?.let {
                setRequestProperty("Referer", it)
            }
        }

        try {
            val status = connection.responseCode
            if (status !in 200..299) throw IOException("Playlist server returned HTTP $status")
            val output = StringBuilder()
            BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                val buffer = CharArray(8192)
                var total = 0
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_PLAYLIST_CHARS) {
                        throw IOException("Playlist is too large to import safely")
                    }
                    output.append(buffer, 0, count)
                }
            }
            return output.toString()
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val MAX_PLAYLIST_CHARS = 30_000_000
    }
}
