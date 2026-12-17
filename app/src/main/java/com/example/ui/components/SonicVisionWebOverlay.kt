package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.view.View
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat

/** Transparent SonicVision renderer. Android owns playback and FFT capture. */
@Composable
fun SonicVisionWebOverlay(
    frequencyData: FloatArray,
    sensitivity: Float,
    opacity: Float,
    glow: Boolean,
    barCount: Int,
    microphoneEnabled: Boolean = false,
    audioPlaying: Boolean = false,
    modifier: Modifier = Modifier
) {
    val webViewState = remember { mutableStateOf<WebView?>(null) }
    val pageReady = remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            webViewState.value?.apply {
                evaluateJavascript("document.querySelector('[data-source=sim]')?.click();", null)
                stopLoading()
                loadUrl("about:blank")
                removeAllViews()
                destroy()
            }
            webViewState.value = null
            pageReady.value = false
        }
    }

    LaunchedEffect(microphoneEnabled, pageReady.value) {
        val webView = webViewState.value
        if (pageReady.value && webView != null) {
            val command = if (microphoneEnabled) {
                "document.querySelector('[data-source=mic]')?.click();"
            } else {
                "if (window.__nativeMicWasOn) { document.querySelector('[data-source=sim]')?.click(); }"
            }
            webView.evaluateJavascript(command, null)
            webView.evaluateJavascript("window.__nativeMicWasOn = " + microphoneEnabled.toString() + ";", null)
        }
    }
    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(AndroidColor.TRANSPARENT)
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = true
                settings.mediaPlaybackRequiresUserGesture = false
                webChromeClient = object : WebChromeClient() {
                    override fun onPermissionRequest(request: PermissionRequest) {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasMic && request.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)) {
                            request.grant(request.resources)
                        } else {
                            request.deny()
                        }
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String?) {
                        pageReady.value = true
                        view.pushNativeData(frequencyData, sensitivity, opacity, glow, barCount, microphoneEnabled, audioPlaying)
                    }
                }
                webViewState.value = this
                loadUrl("file:///android_asset/sonicvision-overlay.html")
            }
        },
        update = { webView ->
            if (pageReady.value) {
                webView.pushNativeData(frequencyData, sensitivity, opacity, glow, barCount, microphoneEnabled, audioPlaying)
            }
        }
    )
}

private fun WebView.pushNativeData(
    frequencyData: FloatArray,
    sensitivity: Float,
    opacity: Float,
    glow: Boolean,
    barCount: Int,
    microphoneEnabled: Boolean,
    audioPlaying: Boolean
) {
    val bands = frequencyData.joinToString(prefix = "[", postfix = "]") {
        it.coerceIn(0f, 1f).toString()
    }
    if (!microphoneEnabled) evaluateJavascript("window.setNativeSpectrum && window.setNativeSpectrum($bands, $audioPlaying);", null)
    evaluateJavascript(
        "window.setNativeSettings && window.setNativeSettings($sensitivity, $opacity, ${if (glow) 1 else 0}, $barCount);",
        null
    )
}
