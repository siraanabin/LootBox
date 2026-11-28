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
    @Insert suspend fun insert(source: Source): Long
    @Update suspend fun update(source: Source)
    @Query("DELETE FROM Source WHERE id = :id") suspend fun delete(id: Long)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM Category WHERE sourceId = :sourceId ORDER BY customOrder, name") fun observeForSource(sourceId: Long): Flow<List<Category>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAll(items: List<Category>)
    @Query("UPDATE Category SET isHidden = :hidden WHERE id = :id") suspend fun setHidden(id: Long, hidden: Boolean)
    @Query("UPDATE Category SET isHidden = :hidden WHERE id = :id") suspend fun updateHidden(id: Long, hidden: Boolean)
}

@Dao
interface ChannelDao {
    @Query("SELECT * FROM Channel WHERE sourceId = :sourceId ORDER BY customOrder, name") fun observeForSource(sourceId: Long): Flow<List<Channel>>
    @Query("SELECT * FROM Channel WHERE isFavorite = 1 AND isDeleted = 0 ORDER BY name") fun observeFavorites(): Flow<List<Channel>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(channel: Channel): Long
    @Update suspend fun update(channel: Channel)
    @Query("SELECT * FROM Channel WHERE uniqueKey = :key LIMIT 1") suspend fun findByUniqueKey(key: String): Channel?
    @Query("SELECT * FROM Channel WHERE sourceId = :sourceId") suspend fun getForSource(sourceId: Long): List<Channel>
    @Query("UPDATE Channel SET isHidden = :hidden WHERE id = :id") suspend fun setHidden(id: Long, hidden: Boolean)
    @Query("UPDATE Channel SET isFavorite = :favorite WHERE id = :id") suspend fun setFavorite(id: Long, favorite: Boolean)
}

@Dao
interface BlocklistDao {
    @Query("SELECT * FROM Blocklist WHERE sourceId = :sourceId") suspend fun getForSource(sourceId: Long): List<Blocklist>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(item: Blocklist)
    @Query("DELETE FROM Blocklist WHERE id = :id") suspend fun restore(id: Long)
}
