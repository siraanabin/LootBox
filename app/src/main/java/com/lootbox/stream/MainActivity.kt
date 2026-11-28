package com.lootbox.stream

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.room.Room
import androidx.room.withTransaction
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.lootbox.stream.data.AppDatabase
import com.lootbox.stream.data.Channel
import com.lootbox.stream.data.Blocklist
import com.lootbox.stream.data.M3uPlaylistRepository
import com.lootbox.stream.data.Source
import com.lootbox.stream.data.XtreamPlaylistRepository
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
    val context = LocalContext.current
    val sources by database.sourceDao().observeAll().collectAsState(initial = emptyList())
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    val allChannels by database.channelDao().observeVisibleChannels().collectAsState(initial = emptyList())
    val categories by database.categoryDao().observeVisibleCategories().collectAsState(initial = emptyList())
    var channelSearch by remember { mutableStateOf("") }
    val channels = allChannels.filter { (selectedCategoryId == null || it.categoryId == selectedCategoryId) && (channelSearch.isBlank() || (it.customName ?: it.name).contains(channelSearch, ignoreCase = true)) }
    val favorites by database.channelDao().observeVisibleFavorites().collectAsState(initial = emptyList())
    val hiddenChannels by database.channelDao().observeHiddenChannels().collectAsState(initial = emptyList())
    val hiddenCategories by database.categoryDao().observeHiddenCategories().collectAsState(initial = emptyList())
    val blocklistItems by database.blocklistDao().observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val repository = remember(database) { M3uPlaylistRepository(database) }
    val xtreamRepository = remember(database) { XtreamPlaylistRepository(database) }
    val exoPlayer = remember(context) { ExoPlayer.Builder(context).build() }
    var selectedChannel by remember { mutableStateOf<Channel?>(null) }
    var sourceType by remember { mutableStateOf("M3U") }
    var managementMode by remember { mutableStateOf(false) }
    var xtreamUsername by remember { mutableStateOf("") }
    var xtreamPassword by remember { mutableStateOf("") }
    var playlistName by remember { mutableStateOf("") }
    var playlistUrl by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Add an M3U playlist to get started.") }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }
    LaunchedEffect(selectedChannel?.id) {
        selectedChannel?.let { channel ->
            exoPlayer.setMediaItem(MediaItem.fromUri(channel.streamUrl))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("LootBox", style = MaterialTheme.typography.headlineLarge)
                Text("Your IPTV player", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { sourceType = "M3U" }) { Text(if (sourceType == "M3U") "✓ M3U" else "M3U") }
                    TextButton(onClick = { sourceType = "XTREAM" }) { Text(if (sourceType == "XTREAM") "✓ Xtream" else "Xtream Codes") }
                }

                if (selectedChannel != null) {
                    Text("Now playing", style = MaterialTheme.typography.titleLarge)
                    Text(selectedChannel!!.name, style = MaterialTheme.typography.titleMedium)
                    AndroidView(
                        factory = { viewContext ->
                            PlayerView(viewContext).apply {
                                player = exoPlayer
                                useController = true
                            }
                        },
                        update = { it.player = exoPlayer },
                        modifier = Modifier.fillMaxWidth().height(230.dp)
                    )
                    TextButton(onClick = {
                        exoPlayer.pause()
                        selectedChannel = null
                    }) { Text("Close player") }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(if (sourceType == "M3U") "Add M3U playlist" else "Add Xtream Codes account", style = MaterialTheme.typography.titleLarge)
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
                            label = { Text(if (sourceType == "M3U") "M3U URL" else "Server URL (e.g. https://example.com)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        if (sourceType == "XTREAM") {
                            OutlinedTextField(value = xtreamUsername, onValueChange = { xtreamUsername = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = xtreamPassword, onValueChange = { xtreamPassword = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation())
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    busy = true
                                    message = "Importing playlist…"
                                    try {
                                        val sourceId = database.sourceDao().insert(
                                            Source(
                                                name = playlistName.trim().ifBlank { "My playlist" },
                                                type = sourceType,
                                                url = playlistUrl.trim(),
                                                username = xtreamUsername.trim().takeIf { sourceType == "XTREAM" },
                                                password = xtreamPassword.takeIf { sourceType == "XTREAM" }
                                            )
                                        )
                                        message = if (sourceType == "M3U") {
                                            val result = repository.refresh(sourceId)
                                            "Imported ${result.imported} channels and ${result.categories} categories."
                                        } else {
                                            val result = xtreamRepository.refresh(sourceId)
                                            "Imported ${result.added + result.updated} channels and ${result.categories} categories."
                                        }
                                        playlistName = ""
                                        playlistUrl = ""
                                        xtreamUsername = ""
                                        xtreamPassword = ""
                                    } catch (error: Exception) {
                                        message = error.message ?: "Could not import this playlist."
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            enabled = !busy && playlistUrl.trim().startsWith("http", ignoreCase = true) && (sourceType == "M3U" || (xtreamUsername.isNotBlank() && xtreamPassword.isNotBlank())),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (busy) "Please wait…" else if (sourceType == "M3U") "Import M3U playlist" else "Connect Xtream account")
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
                                                    message = if (source.type.equals("M3U", true)) {
                                                        val result = repository.refresh(source.id)
                                                        "Updated ${result.updated}; added ${result.added} new channels."
                                                    } else {
                                                        val result = xtreamRepository.refresh(source.id)
                                                        "Updated ${result.updated}; added ${result.added} new channels."
                                                    }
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

                TextButton(onClick = { managementMode = !managementMode }) { Text(if (managementMode) "Back to Player" else "Hidden & Blocklist") }
                if (managementMode) {
                    Text("Hidden channels", style = MaterialTheme.typography.titleLarge)
                    if (hiddenChannels.isEmpty()) Text("No hidden channels.")
                    hiddenChannels.forEach { hidden ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(hidden.customName ?: hidden.name, modifier = Modifier.weight(1f))
                            TextButton(onClick = { scope.launch { database.channelDao().setHidden(hidden.id, false) } }) { Text("Unhide") }
                        }
                    }
                    Text("Hidden categories", style = MaterialTheme.typography.titleLarge)
                    if (hiddenCategories.isEmpty()) Text("No hidden categories.")
                    hiddenCategories.forEach { hidden ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(hidden.customName ?: hidden.name, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                scope.launch {
                                    database.categoryDao().setHidden(hidden.id, false)
                                    database.categoryDao().setChannelsHidden(hidden.id, false)
                                }
                            }) { Text("Unhide") }
                        }
                    }
                    Text("Blocklist", style = MaterialTheme.typography.titleLarge)
                    if (blocklistItems.isEmpty()) Text("Blocklist is empty.")
                    blocklistItems.forEach { blocked ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Blocked ${blocked.type.lowercase()} · source ${blocked.sourceId}", modifier = Modifier.weight(1f))
                            TextButton(onClick = { scope.launch { database.blocklistDao().restore(blocked.id) } }) { Text("Restore") }
                        }
                    }
                } else {
                Text("Categories", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { selectedCategoryId = null }) { Text(if (selectedCategoryId == null) "✓ All" else "All") }
                    categories.forEach { category ->
                        Column {
                            TextButton(onClick = { selectedCategoryId = category.id }) {
                                Text(if (selectedCategoryId == category.id) "✓ ${category.customName ?: category.name}" else (category.customName ?: category.name))
                            }
                            TextButton(onClick = {
                                scope.launch {
                                    database.categoryDao().setHidden(category.id, true)
                                    database.categoryDao().setChannelsHidden(category.id, true)
                                    if (selectedCategoryId == category.id) selectedCategoryId = null
                                }
                            }) { Text("Hide") }
                        }
                    }
                }
                Text("Favorites (${favorites.size})", style = MaterialTheme.typography.titleMedium)
                favorites.take(5).forEach { favorite ->
                    TextButton(onClick = { selectedChannel = favorite }) { Text(favorite.customName ?: favorite.name) }
                }
                Text("Channels (${channels.size})", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = channelSearch, onValueChange = { channelSearch = it }, label = { Text("Search channels") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                if (channels.isEmpty()) {
                    Text("Import a playlist to see channels here.")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height(360.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(channels, key = { it.id }) { channel ->
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selectedChannel = channel
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(channel.customName ?: channel.name, style = MaterialTheme.typography.titleSmall)
                                    }
                                    Column {
                                        TextButton(onClick = { scope.launch { database.channelDao().setFavorite(channel.id, !channel.isFavorite) } }) { Text(if (channel.isFavorite) "★" else "☆") }
                                        TextButton(onClick = { scope.launch { database.channelDao().setHidden(channel.id, true) } }) { Text("Hide") }
                                        TextButton(onClick = { scope.launch { database.channelDao().deleteById(channel.id) } }) { Text("Delete") }
                                        TextButton(onClick = {
                                            scope.launch {
                                                database.blocklistDao().insert(Blocklist(sourceId = channel.sourceId, uniqueKey = channel.uniqueKey, type = "CHANNEL"))
                                                database.channelDao().deleteById(channel.id)
                                            }
                                        }) { Text("Block") }
                                    }
                                }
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
