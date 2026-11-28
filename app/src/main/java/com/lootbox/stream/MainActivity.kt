package com.lootbox.stream

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.room.Room
import androidx.room.withTransaction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lootbox.stream.data.AppDatabase
import com.lootbox.stream.data.M3uPlaylistRepository
import com.lootbox.stream.data.Source
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var database: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        database = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "lootbox.db"
        ).build()
        setContent { LootBoxApp(database) }
    }
}

@Composable
private fun LootBoxApp(database: AppDatabase) {
    val sources by database.sourceDao().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val repository = remember(database) { M3uPlaylistRepository(database) }
    var playlistName by remember { mutableStateOf("") }
    var playlistUrl by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Add an M3U playlist to get started.") }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("LootBox", style = MaterialTheme.typography.headlineLarge)
                Text("Your IPTV player", style = MaterialTheme.typography.titleMedium)
                Text("M3U playlists · Live channels · Favorites")

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Add playlist", style = MaterialTheme.typography.titleLarge)
                        OutlinedTextField(
                            value = playlistName,
                            onValueChange = { playlistName = it },
                            label = { Text("Playlist name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = playlistUrl,
                            onValueChange = { playlistUrl = it },
                            label = { Text("M3U URL") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    busy = true
                                    message = "Importing playlist…"
                                    try {
                                        val sourceId = database.sourceDao().insert(
                                            Source(
                                                name = playlistName.trim().ifBlank { "My playlist" },
                                                type = "M3U",
                                                url = playlistUrl.trim()
                                            )
                                        )
                                        val result = repository.refresh(sourceId)
                                        message = "Imported ${result.imported} channels and ${result.categories} categories."
                                        playlistName = ""
                                        playlistUrl = ""
                                    } catch (error: Exception) {
                                        message = error.message ?: "Could not import this playlist."
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            enabled = !busy && playlistUrl.trim().startsWith("http", ignoreCase = true),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (busy) "Please wait…" else "Import M3U playlist")
                        }
                        Text(message, style = MaterialTheme.typography.bodySmall)
                    }
                }

                Text("Your playlists", style = MaterialTheme.typography.titleLarge)
                if (sources.isEmpty()) {
                    Text("No playlists added yet.")
                } else {
                    sources.forEach { source ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(source.name, style = MaterialTheme.typography.titleMedium)
                                Text(source.url, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    if (source.lastUpdated == null) "Not refreshed yet" else "Last refreshed: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(source.lastUpdated))}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        enabled = !busy,
                                        onClick = {
                                            scope.launch {
                                                busy = true
                                                message = "Refreshing ${source.name}…"
                                                try {
                                                    val result = repository.refresh(source.id)
                                                    message = "Updated ${result.updated}; added ${result.added} new channels."
                                                } catch (error: Exception) {
                                                    message = error.message ?: "Refresh failed."
                                                } finally {
                                                    busy = false
                                                }
                                            }
                                        }
                                    ) { Text("Refresh") }
                                    TextButton(
                                        enabled = !busy,
                                        onClick = {
                                            scope.launch {
                                                database.withTransaction {
                                                    database.channelDao().deleteForSource(source.id)
                                                    database.categoryDao().deleteForSource(source.id)
                                                    database.blocklistDao().deleteForSource(source.id)
                                                    database.sourceDao().delete(source.id)
                                                }
                                                message = "Playlist and its local data removed."
                                            }
                                        }
                                    ) { Text("Remove") }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
