package com.lootbox.stream.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [Source::class, Category::class, Channel::class, Blocklist::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sourceDao(): SourceDao
    abstract fun categoryDao(): CategoryDao
    abstract fun channelDao(): ChannelDao
    abstract fun blocklistDao(): BlocklistDao
}
