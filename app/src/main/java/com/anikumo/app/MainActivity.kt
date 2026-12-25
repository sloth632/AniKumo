package com.anikumo.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

class MainActivity : ComponentActivity() {
    private var token by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        token = getSharedPreferences("anikumo", MODE_PRIVATE).getString("token", null)
        handleIntent(intent)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                AnikumoApp(token = token, onLogout = { logout() })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val fragment = intent?.data?.fragment ?: return
        val value = fragment.split("&")
            .firstOrNull { it.startsWith("access_token=") }
            ?.removePrefix("access_token=")
            ?: return
        getSharedPreferences("anikumo", MODE_PRIVATE).edit().putString("token", value).apply()
        token = value
    }

    private fun logout() {
        getSharedPreferences("anikumo", MODE_PRIVATE).edit().remove("token").apply()
        token = null
    }
}

@Composable
fun AnikumoApp(token: String?, onLogout: () -> Unit) {
    val tabs = listOf<Pair<String, ImageVector>>(
        "AniList" to Icons.Filled.Home,
        "Library" to Icons.Filled.PlayArrow,
        "More" to Icons.Filled.MoreHoriz
    )
    var selected by remember { mutableIntStateOf(0) }
    var openId by remember { mutableStateOf<Int?>(null) }
    var libraryRevision by remember { mutableIntStateOf(0) }

    val closeDetails = {
        openId = null
        libraryRevision++
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = {
                            selected = index
                            if (openId != null) closeDetails()
                        },
                        icon = { Icon(tab.second, contentDescription = tab.first) },
                        label = { Text(tab.first) }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (selected) {
                0 -> DiscoverScreen(onOpen = { openId = it })
                1 -> key(libraryRevision) {
                    LibraryScreen(token = token, onLogout = onLogout, onOpen = { openId = it })
                }
                else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(tabs[selected].first)
                }
            }
            openId?.let { id ->
                BackHandler { closeDetails() }
                DetailsScreen(id = id, token = token, onBack = closeDetails)
            }
        }
    }
}
