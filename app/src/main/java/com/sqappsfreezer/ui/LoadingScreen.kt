package com.sqappsfreezer.ui

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.WebView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(AndroidColor.TRANSPARENT)
                setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                settings.allowFileAccess = true
                settings.cacheMode = android.webkit.WebSettings.LOAD_NO_CACHE
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                overScrollMode = android.view.View.OVER_SCROLL_NEVER
                loadUrl("file:///android_asset/sqaf.html")
            }
        }
    )
}
