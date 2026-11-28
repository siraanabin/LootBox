package com.lootbox.stream.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity
data class Source(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val url: String,
    val username: String? = null,
    val password: String? = null,
    val userAgent: String? = null,
    val referer: String? = null,
    val isBdix: Boolean = false,
    val isEnabled: Boolean = true,
    val lastUpdated: Long? = null,
    val expiryDate: Long? = null,
    val refreshIntervalHours: Int = 24,
    val customOrder: Int = 0
)

@Entity(indices = [Index("sourceId")])
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceId: Long,
    val name: String,
    val isHidden: Boolean = false,
    val isDeleted: Boolean = false,
    val customOrder: Int = 0,
    val customName: String? = null,
    val isMissing: Boolean = false
)

@Entity(indices = [Index("sourceId"), Index(value = ["uniqueKey"], unique = true), Index("categoryId")])
data class Channel(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceId: Long,
    val categoryId: Long?,
    val name: String,
    val logo: String? = null,
    val streamUrl: String,
    val epgId: String? = null,
    val isHidden: Boolean = false,
    val isDeleted: Boolean = false,
    val isFavorite: Boolean = false,
    val customOrder: Int = 0,
    val customName: String? = null,
    val lastWatched: Long? = null,
    val uniqueKey: String,
    val isMissing: Boolean = false,
    val backupUrlsJson: String? = null,
    val customLogo: String? = null
)

@Entity(indices = [Index(value = ["sourceId", "uniqueKey", "type"], unique = true)])
data class Blocklist(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceId: Long,
    val uniqueKey: String,
    val type: String
)
