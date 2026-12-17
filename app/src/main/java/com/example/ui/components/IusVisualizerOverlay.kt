package com.example.ui.components

import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.VisualizerStyle
import org.json.JSONObject

@Composable
fun IusVisualizerOverlay(
    audioUri: String?,
    isPlaying: Boolean,
    currentPosition: Int,
    style: VisualizerStyle,
    barCount: Int,
    sensitivity: Float,
    opacity: Float,
    glow: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pageReady by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            WebView(viewContext).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = true
                settings.mediaPlaybackRequiresUserGesture = false
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        pageReady = true
                    }
                }
                webView = this
                loadUrl("file:///android_asset/ius/index.html")
            }
        },
        update = { view -> if (webView !== view) webView = view }
    )

    LaunchedEffect(pageReady, audioUri) {
        if (pageReady) {
            webView?.evaluateJavascript(
                "window.videoLizerLoadAudioUri(${JSONObject.quote(audioUri.orEmpty())});",
                null
            )
        }
    }
    LaunchedEffect(pageReady, isPlaying) {
        if (pageReady) webView?.evaluateJavascript(
            if (isPlaying) "window.videoLizerPlay();" else "window.videoLizerPause();",
            null
        )
    }
    LaunchedEffect(pageReady, currentPosition) {
        if (pageReady) webView?.evaluateJavascript(
            "window.videoLizerSync(${currentPosition / 1000.0});",
            null
        )
    }
    LaunchedEffect(pageReady, style, barCount, sensitivity, opacity, glow) {
        if (pageReady) {
            val styleName = when (style) {
                VisualizerStyle.DOTS -> "dots"
                VisualizerStyle.CLASSIC_BARS -> "classic"
                VisualizerStyle.MIRROR_BARS -> "mirror"
                VisualizerStyle.NEON_TUBES -> "neon"
                VisualizerStyle.RADIAL_CIRCLE -> "circle"
                VisualizerStyle.ARC_BURST -> "arc"
                VisualizerStyle.RIBBON_WAVE -> "ribbon"
                VisualizerStyle.STACKED_BLOCKS -> "blocks"
            }
            webView?.evaluateJavascript(
                "window.videoLizerSetStyle(${JSONObject.quote(styleName)});" +
                    "window.videoLizerSetBars($barCount);" +
                    "window.videoLizerSetSensitivity($sensitivity);" +
                    "window.videoLizerSetOpacity($opacity);" +
                    "window.videoLizerSetGlow(${if (glow) 1 else 0});",
                null
            )
        }
    }
}
