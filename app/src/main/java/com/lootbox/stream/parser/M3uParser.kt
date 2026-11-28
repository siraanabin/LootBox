package com.lootbox.stream.parser

import java.security.MessageDigest
import java.util.Locale

data class M3uItem(
    val name: String,
    val streamUrl: String,
    val logo: String?,
    val group: String?,
    val tvgId: String?
)

object M3uParser {
    fun parse(content: String): List<M3uItem> {
        val result = mutableListOf<M3uItem>()
        var name: String? = null
        var logo: String? = null
        var group: String? = null
        var tvgId: String? = null

        content.removePrefix("\uFEFF").lineSequence().map(String::trim).forEach { line ->
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val comma = line.indexOf(',')
                    name = if (comma >= 0) line.substring(comma + 1).trim()
                        .ifBlank { "Unknown channel" } else "Unknown channel"
                    logo = attribute(line, "tvg-logo")
                    group = attribute(line, "group-title")
                    tvgId = attribute(line, "tvg-id")
                }
                line.isNotBlank() && !line.startsWith("#") -> {
                    val title = name
                    if (title != null) {
                        result += M3uItem(title, line, logo, group, tvgId)
                    }
                    name = null
                    logo = null
                    group = null
                    tvgId = null
                }
            }
        }
        return result
    }

    fun uniqueKey(sourceId: Long, item: M3uItem): String {
        val identity = item.tvgId?.takeIf { it.isNotBlank() }
            ?.let { "tvg:${it.trim().lowercase(Locale.ROOT)}" }
            ?: "fallback:${item.name.trim().lowercase(Locale.ROOT)}|${item.streamUrl.trim()}"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(identity.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return "$sourceId:$digest"
    }

    private fun attribute(line: String, key: String): String? {
        val regex = Regex("""(?:^|\\s)$key="([^"]*)"""", RegexOption.IGNORE_CASE)
        return regex.find(line)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
    }
}
