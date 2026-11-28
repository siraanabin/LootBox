package com.lootbox.stream.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SourceDao {
    @Query("SELECT * FROM Source ORDER BY customOrder, name") fun observeAll(): Flow<List<Source>>
    @Query("SELECT * FROM Source WHERE id = :id LIMIT 1") suspend fun getById(id: Long): Source?
    @Insert suspend fun insert(source: Source): Long
    @Update suspend fun update(source: Source)
    @Query("DELETE FROM Source WHERE id = :id") suspend fun delete(id: Long)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM Category WHERE sourceId = :sourceId ORDER BY customOrder, name") fun observeForSource(sourceId: Long): Flow<List<Category>>
    @Query("SELECT * FROM Category WHERE isHidden = 0 AND isDeleted = 0 AND isMissing = 0 ORDER BY customOrder, name") fun observeVisibleCategories(): Flow<List<Category>>
    @Query("SELECT * FROM Category WHERE isHidden = 1 ORDER BY name") fun observeHiddenCategories(): Flow<List<Category>>
    @Query("SELECT * FROM Category WHERE sourceId = :sourceId") suspend fun getForSource(sourceId: Long): List<Category>
    @Query("SELECT * FROM Category WHERE sourceId = :sourceId AND name = :name LIMIT 1") suspend fun findByName(sourceId: Long, name: String): Category?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAll(items: List<Category>)
    @Insert suspend fun insert(item: Category): Long
    @Update suspend fun update(item: Category)
    @Query("UPDATE Category SET isHidden = :hidden WHERE id = :id") suspend fun setHidden(id: Long, hidden: Boolean)
    @Query("UPDATE Channel SET isHidden = :hidden WHERE categoryId = :categoryId") suspend fun setChannelsHidden(categoryId: Long, hidden: Boolean)
    @Query("UPDATE Category SET isMissing = 1 WHERE sourceId = :sourceId") suspend fun markAllMissing(sourceId: Long)
    @Query("DELETE FROM Category WHERE sourceId = :sourceId AND isMissing = 1") suspend fun deleteMissing(sourceId: Long)
    @Query("DELETE FROM Category WHERE sourceId = :sourceId") suspend fun deleteForSource(sourceId: Long)
}

@Dao
interface ChannelDao {
    @Query("SELECT * FROM Channel WHERE sourceId = :sourceId ORDER BY customOrder, name") fun observeForSource(sourceId: Long): Flow<List<Channel>>
    @Query("SELECT * FROM Channel WHERE isFavorite = 1 AND isDeleted = 0 ORDER BY name") fun observeFavorites(): Flow<List<Channel>>
    @Query("SELECT * FROM Channel WHERE isHidden = 0 AND isDeleted = 0 AND isMissing = 0 ORDER BY name") fun observeVisibleChannels(): Flow<List<Channel>>
    @Query("SELECT * FROM Channel WHERE isHidden = 1 AND isDeleted = 0 ORDER BY name") fun observeHiddenChannels(): Flow<List<Channel>>
    @Query("SELECT * FROM Channel WHERE isHidden = 0 AND isDeleted = 0 AND isMissing = 0 AND categoryId = :categoryId ORDER BY name") fun observeVisibleByCategory(categoryId: Long): Flow<List<Channel>>
    @Query("SELECT * FROM Channel WHERE isFavorite = 1 AND isHidden = 0 AND isDeleted = 0 AND isMissing = 0 ORDER BY name") fun observeVisibleFavorites(): Flow<List<Channel>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(channel: Channel): Long
    @Update suspend fun update(channel: Channel)
    @Query("SELECT * FROM Channel WHERE uniqueKey = :key LIMIT 1") suspend fun findByUniqueKey(key: String): Channel?
    @Query("SELECT * FROM Channel WHERE sourceId = :sourceId") suspend fun getForSource(sourceId: Long): List<Channel>
    @Query("UPDATE Channel SET isMissing = 1 WHERE sourceId = :sourceId") suspend fun markAllMissing(sourceId: Long)
    @Query("DELETE FROM Channel WHERE sourceId = :sourceId AND isMissing = 1") suspend fun deleteMissing(sourceId: Long)
    @Query("DELETE FROM Channel WHERE sourceId = :sourceId") suspend fun deleteForSource(sourceId: Long)
    @Query("UPDATE Channel SET isHidden = :hidden WHERE id = :id") suspend fun setHidden(id: Long, hidden: Boolean)
    @Query("UPDATE Channel SET isFavorite = :favorite WHERE id = :id") suspend fun setFavorite(id: Long, favorite: Boolean)
    @Query("DELETE FROM Channel WHERE id = :id") suspend fun deleteById(id: Long)
}

@Dao
interface BlocklistDao {
    @Query("SELECT * FROM Blocklist WHERE sourceId = :sourceId") suspend fun getForSource(sourceId: Long): List<Blocklist>
    @Query("SELECT * FROM Blocklist ORDER BY sourceId, type") fun observeAll(): Flow<List<Blocklist>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(item: Blocklist)
    @Query("DELETE FROM Blocklist WHERE id = :id") suspend fun restore(id: Long)
    @Query("DELETE FROM Blocklist WHERE sourceId = :sourceId") suspend fun deleteForSource(sourceId: Long)
}
