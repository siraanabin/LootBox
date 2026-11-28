package com.lootbox.stream.data

import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class XtreamRefreshResult(
    val added: Int,
    val updated: Int,
    val categories: Int
)

class XtreamPlaylistRepository(private val database: AppDatabase) {
    suspend fun refresh(sourceId: Long): XtreamRefreshResult = withContext(Dispatchers.IO) {
        val source = database.sourceDao().getById(sourceId)
            ?: throw IllegalArgumentException("Playlist source not found")
        require(source.type.equals("XTREAM", true)) { "This source is not an Xtream account" }
        val username = source.username?.takeIf(String::isNotBlank)
            ?: throw IllegalArgumentException("Xtream username is missing")
        val password = source.password?.takeIf(String::isNotBlank)
            ?: throw IllegalArgumentException("Xtream password is missing")
        val base = source.url.trimEnd('/')

        val categoryJson = request(base, username, password, "get_live_categories") as? JSONArray
            ?: throw IOException("Xtream server returned invalid categories")
        val streamJson = request(base, username, password, "get_live_streams") as? JSONArray
            ?: throw IOException("Xtream server returned invalid live channels")
        if (streamJson.length() == 0) throw IOException("No live channels found")

        val categoryNames = mutableMapOf<String, String>()
        for (i in 0 until categoryJson.length()) {
            val item = categoryJson.optJSONObject(i) ?: continue
            val id = item.optString("category_id")
            val name = item.optString("category_name").ifBlank { "Uncategorized" }
            if (id.isNotBlank()) categoryNames[id] = name
        }

        val categories = database.categoryDao()
        val channels = database.channelDao()
        val blocklist = database.blocklistDao().getForSource(sourceId)
            .filter { it.type.equals("CHANNEL", true) }.map { it.uniqueKey }.toHashSet()
        val categoryIds = mutableMapOf<String, Long>()
        var added = 0
        var updated = 0

        database.withTransaction {
            categories.markAllMissing(sourceId)
            channels.markAllMissing(sourceId)

            categoryNames.values.distinct().forEach { name ->
                val old = categories.findByName(sourceId, name)
                categoryIds[name] = if (old != null) {
                    categories.update(old.copy(isMissing = false, isDeleted = false))
                    old.id
                } else categories.insert(Category(sourceId = sourceId, name = name))
            }

            for (i in 0 until streamJson.length()) {
                val item = streamJson.optJSONObject(i) ?: continue
                val streamId = item.optString("stream_id")
                if (streamId.isBlank()) continue
                val name = item.optString("name").ifBlank { "Channel $streamId" }
                val tvgId = item.optString("epg_channel_id").takeIf(String::isNotBlank)
                val keyIdentity = tvgId?.let { "tvg:${it.lowercase()}" } ?: "stream:$streamId"
                val key = "$sourceId:xtream:$keyIdentity"
                if (key in blocklist) continue

                val groupName = categoryNames[item.optString("category_id")] ?: "Uncategorized"
                val categoryId = categoryIds[groupName] ?: categories.insert(
                    Category(sourceId = sourceId, name = groupName)
                ).also { categoryIds[groupName] = it }
                val streamUrl = "$base/live/${Uri.encode(username)}/${Uri.encode(password)}/$streamId.ts"
                val old = channels.findByUniqueKey(key)
                if (old == null) {
                    channels.insert(
                        Channel(
                            sourceId = sourceId,
                            categoryId = categoryId,
                            name = name,
                            logo = item.optString("stream_icon").takeIf(String::isNotBlank),
                            streamUrl = streamUrl,
                            epgId = tvgId,
                            uniqueKey = key
                        )
                    )
                    added++
                } else {
                    channels.update(
                        old.copy(
                            categoryId = categoryId,
                            name = name,
                            logo = item.optString("stream_icon").takeIf(String::isNotBlank) ?: old.logo,
                            streamUrl = streamUrl,
                            epgId = tvgId ?: old.epgId,
                            isMissing = false,
                            isDeleted = false
                        )
                    )
                    updated++
                }
            }
            database.sourceDao().update(source.copy(lastUpdated = System.currentTimeMillis()))
        }
        XtreamRefreshResult(added, updated, categoryIds.size)
    }

    private fun request(base: String, username: String, password: String, action: String): Any {
        val uri = Uri.parse("$base/player_api.php").buildUpon()
            .appendQueryParameter("username", username)
            .appendQueryParameter("password", password)
            .appendQueryParameter("action", action)
            .build()
        val connection = (URL(uri.toString()).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IOException("Xtream server returned HTTP ${connection.responseCode}")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return if (body.trimStart().startsWith("[")) JSONArray(body) else JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}
