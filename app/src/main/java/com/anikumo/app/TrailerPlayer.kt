package com.anikumo.app

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TrailerPlayer(url: String, modifier: Modifier = Modifier) {
    val uri = Uri.parse(url)
    val embed = if (url.contains("youtube")) {
        "https://www.youtube.com/embed/${uri.getQueryParameter("v")}?playsinline=1&fs=0"
    } else {
        "https://www.dailymotion.com/embed/video/${uri.lastPathSegment}"
    }
    var web by remember { mutableStateOf<WebView?>(null) }
    val owner = LocalLifecycleOwner.current

    DisposableEffect(owner, web) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) web?.onPause()
            if (event == Lifecycle.Event.ON_RESUME) web?.onResume()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient = WebViewClient()
                webChromeClient = WebChromeClient()
                val html = """
                    <html><body style="margin:0;background:#000">
                    <iframe width="100%" height="100%" src="$embed" frameborder="0"
                        referrerpolicy="strict-origin-when-cross-origin"
                        allow="encrypted-media"></iframe>
                    </body></html>
                """.trimIndent()
                loadDataWithBaseURL("https://com.anikumo.app", html, "text/html", "utf-8", null)
                web = this
            }
        },
        onRelease = { it.destroy() }
    )
}
