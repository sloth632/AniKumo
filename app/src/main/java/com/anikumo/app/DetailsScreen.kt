package com.anikumo.app

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DetailsScreen(id: Int, token: String?, onBack: () -> Unit) {
    var details by remember(id) { mutableStateOf<Details?>(null) }
    var error by remember(id) { mutableStateOf<String?>(null) }
    var showTrailer by remember(id) { mutableStateOf(false) }
    var expanded by remember(id) { mutableStateOf(false) }
    var showStatusDialog by remember(id) { mutableStateOf(false) }
    var isSaving by remember(id) { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun open(url: String) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    LaunchedEffect(id, token) {
        try {
            details = withContext(Dispatchers.IO) { DetailsApi.fetch(id, token) }
        } catch (e: Exception) {
            error = e.message ?: "Unknown error"
        }
    }

    Surface(Modifier.fillMaxSize()) {
        val d = details
        if (d == null) {
            Box(Modifier.fillMaxSize()) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    error?.let { "Failed to load: $it" } ?: "Loading...",
                    modifier = Modifier.align(Alignment.Center).padding(16.dp)
                )
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                item {
                    Box(Modifier.fillMaxWidth().height(240.dp)) {
                        AsyncImage(
                            model = d.banner ?: d.cover,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().alpha(0.3f)
                        )
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Row(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                            AsyncImage(
                                model = d.cover,
                                contentDescription = d.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(110.dp, 160.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(Modifier.padding(start = 16.dp)) {
                                Text(
                                    d.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(d.studio)
                                Text(d.status)
                                if (d.episodes > 0) Text("${d.episodes} episodes")
                            }
                        }
                    }
                }

                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(onClick = {
                            if (token != null) showStatusDialog = true else open(d.siteUrl)
                        }) {
                            val label = when (d.listStatus) {
                                "CURRENT" -> "Watching"
                                "PLANNING" -> "Planning"
                                "COMPLETED" -> "Completed"
                                "PAUSED" -> "Paused"
                                "DROPPED" -> "Dropped"
                                "REPEATING" -> "Rewatching"
                                else -> null
                            }
                            val total = if (d.episodes > 0) d.episodes.toString() else "?"
                            Text(if (label == null) "Add to List" else "$label · ${d.progress}/$total")
                        }
                        TextButton(
                            onClick = { showTrailer = !showTrailer },
                            enabled = d.trailerUrl != null
                        ) {
                            Icon(painterResource(R.drawable.ic_trailer), contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Trailer")
                        }
                    }
                }

                val trailerUrl = d.trailerUrl
                if (showTrailer && trailerUrl != null) {
                    item {
                        Card(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(
                                "Trailer",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                            Box(
                                Modifier
                                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { open(trailerUrl) },
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = d.trailerThumb,
                                    contentDescription = "Play trailer",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(shape = RoundedCornerShape(50)) {
                                    Icon(
                                        Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.padding(12.dp).size(32.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        if (d.score > 0) Text("★ ${d.score / 10.0} / 10")
                        Text(
                            d.description,
                            maxLines = if (expanded) Int.MAX_VALUE else 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .clickable { expanded = !expanded }
                        )
                    }
                }

                item {
                    LazyRow(
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(d.genres) { genre ->
                            SuggestionChip(onClick = {}, label = { Text(genre) })
                        }
                    }
                }
            }

            if (showStatusDialog && token != null) {
                StatusProgressDialog(
                    currentStatus = d.listStatus,
                    currentProgress = d.progress,
                    totalEpisodes = d.episodes,
                    isSaving = isSaving,
                    onDismiss = { showStatusDialog = false },
                    onSave = { newStatus, newProgress ->
                        scope.launch {
                            isSaving = true
                            try {
                                val (savedStatus, savedProgress) = withContext(Dispatchers.IO) {
                                    DetailsApi.saveEntry(id, token, newStatus, newProgress)
                                }
                                details = d.copy(listStatus = savedStatus, progress = savedProgress)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
                            } finally {
                                isSaving = false
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun StatusProgressDialog(
    currentStatus: String?,
    currentProgress: Int,
    totalEpisodes: Int,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String?, Int) -> Unit
) {
    val statuses = listOf(
        "CURRENT" to "Watching",
        "PLANNING" to "Planning",
        "COMPLETED" to "Completed",
        "PAUSED" to "Paused",
        "DROPPED" to "Dropped",
        "REPEATING" to "Rewatching"
    )
    var selectedStatus by remember(currentStatus) { mutableStateOf(currentStatus) }
    var progress by remember(currentProgress) { mutableIntStateOf(currentProgress) }
    val totalText = if (totalEpisodes > 0) totalEpisodes.toString() else "?"
    val accent = Color(0xFF2B7A8B)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0B1416),
        title = {
            Text(
                "Status",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                statuses.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { (key, label) ->
                            val isSelected = selectedStatus == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSelected) accent else Color.Transparent)
                                    .clickable(enabled = !isSaving) {
                                        selectedStatus = key
                                        onSave(key, progress)
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    color = if (isSelected) Color.White else Color(0xFFB8C7CA),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Progress",
                        color = Color(0xFFB8C7CA),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF1A2528))
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                progress.toString(),
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "/ $totalText",
                                color = Color(0xFFB8C7CA),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        IconButton(
                            onClick = {
                                val next = if (totalEpisodes > 0) {
                                    (progress + 1).coerceAtMost(totalEpisodes)
                                } else {
                                    progress + 1
                                }
                                progress = next
                                onSave(selectedStatus ?: "CURRENT", next)
                            },
                            enabled = !isSaving,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(accent)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "+1 Episode", tint = Color.White)
                        }

                        IconButton(
                            onClick = {
                                val next = if (totalEpisodes > 0) totalEpisodes else progress + 1
                                val newStatus = if (totalEpisodes > 0) "COMPLETED" else (selectedStatus ?: "CURRENT")
                                progress = next
                                selectedStatus = newStatus
                                onSave(newStatus, next)
                            },
                            enabled = !isSaving,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(accent)
                        ) {
                            Icon(Icons.Filled.SkipNext, contentDescription = "Finish", tint = Color.White)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isSaving) "Saving..." else "Done", color = accent)
            }
        }
    )
}
