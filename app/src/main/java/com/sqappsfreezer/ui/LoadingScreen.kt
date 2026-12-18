package com.sqappsfreezer.ui

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Full-screen cold-start loader. Renders the BVC "sqaf.html" animation bundled
 * in assets for ~3s (timing handled by the caller). Shown only on the very
 * first launch and once after a device reboot — never on a warm resume.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LoadingScreen(modifier: Modifier = Modifier) {
    val webView = remember { mutableStateOf<WebView?>(null) }
    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(AndroidColor.TRANSPARENT)
                setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                // sqaf.html is pure CSS animation — no JS, no file-URL access
                // beyond the bundled asset itself.
                settings.javaScriptEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.cacheMode = WebSettings.LOAD_NO_CACHE
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                overScrollMode = android.view.View.OVER_SCROLL_NEVER
                loadUrl("file:///android_asset/sqaf.html")
                webView.value = this
            }
        }
    )
    DisposableEffect(Unit) {
        onDispose {
            webView.value?.let { w ->
                try { w.pauseTimers() } catch (ignored: Exception) {}
                try { w.loadUrl("about:blank") } catch (ignored: Exception) {}
                try { w.destroy() } catch (ignored: Exception) {}
            }
            webView.value = null
        }
    }
}
