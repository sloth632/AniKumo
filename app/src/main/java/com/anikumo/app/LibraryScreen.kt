package com.anikumo.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val ANILIST_CLIENT_ID = "61490"

@Composable
fun LibraryScreen(token: String?, onLogout: () -> Unit, onOpen: (Int) -> Unit) {
    val context = LocalContext.current

    if (token == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Button(onClick = {
                val url = "https://anilist.co/api/v2/oauth/authorize?client_id=$ANILIST_CLIENT_ID&response_type=token"
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }) {
                Text("Connect with AniList")
            }
        }
        return
    }

    var lists by remember(token) { mutableStateOf<List<Pair<String, List<Media>>>>(emptyList()) }
    var error by remember(token) { mutableStateOf<String?>(null) }
    var tab by remember { mutableIntStateOf(0) }

    LaunchedEffect(token) {
        try {
            lists = withContext(Dispatchers.IO) { LibraryApi.fetchLibrary(token) }
        } catch (e: Exception) {
            error = e.message ?: "Unknown error"
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Library", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onLogout) { Text("Disconnect") }
        }

        if (error != null) {
            Text("Failed to load: $error", modifier = Modifier.padding(16.dp))
        } else if (lists.isEmpty()) {
            Text("Loading...", modifier = Modifier.padding(16.dp))
        } else {
            val current = tab.coerceIn(0, lists.size - 1)
            ScrollableTabRow(selectedTabIndex = current) {
                lists.forEachIndexed { i, entry ->
                    Tab(
                        selected = current == i,
                        onClick = { tab = i },
                        text = { Text("${entry.first} ${entry.second.size}") }
                    )
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(118.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(lists[current].second) { media ->
                    PosterCard(media) { onOpen(media.id) }
                }
            }
        }
    }
}
