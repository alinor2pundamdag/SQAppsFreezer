package com.sqappsfreezer.ui

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.View
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

/**
 * Live "sqaf.html" (BVC neon) rendered by a WebView and used as the app
 * backdrop. The page loops forever (neonPulse / binary scroll / shimmer).
 *
 * It PAUSES whenever the app leaves the foreground and resumes on return, so
 * the animation never runs (or stacks CPU) while the user is outside the app.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BackgroundAnimation(modifier: Modifier = Modifier, opacity: Float = 0.92f) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val web = remember { mutableStateOf<WebView?>(null) }

    AndroidView(
        modifier = modifier.fillMaxSize().alpha(opacity),
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(AndroidColor.TRANSPARENT)
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                // sqaf.html is pure CSS animation — no JS, no file-URL access
                // beyond the bundled asset itself.
                settings.javaScriptEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.cacheMode = WebSettings.LOAD_NO_CACHE
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
                loadUrl("file:///android_asset/sqaf.html")
                web.value = this
            }
        }
    )

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val w = web.value ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> { w.onResume(); w.resumeTimers() }
                Lifecycle.Event.ON_PAUSE -> { w.onPause(); w.pauseTimers() }
                Lifecycle.Event.ON_STOP -> { w.onPause(); w.pauseTimers() }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            web.value?.let { w ->
                try { w.pauseTimers() } catch (ignored: Exception) {}
                try { w.loadUrl("about:blank") } catch (ignored: Exception) {}
                try { w.destroy() } catch (ignored: Exception) {}
            }
            web.value = null
        }
    }
}
