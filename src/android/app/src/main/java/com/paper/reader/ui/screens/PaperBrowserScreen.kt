package com.paper.reader.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.paper.reader.data.PaperSettings
import com.paper.reader.data.PaperTone
import com.paper.reader.ui.components.PaperIconButton
import com.paper.reader.ui.components.PaperSecondaryButton
import com.paper.reader.ui.components.PaperTextField
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PaperBrowserScreen(
    settings: PaperSettings,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    val focusManager = LocalFocusManager.current
    var addressInput by rememberSaveable { mutableStateOf("https://en.m.wikipedia.org/wiki/E_Ink") }
    var isLoading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val activeTone = if (settings.paperModeEnabled) settings.paperTone else PaperTone.CREAM

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onClose()
        }
    }

    fun navigateTo(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val target = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://duckduckgo.com/lite/?q=${android.net.Uri.encode(trimmed)}"
        }
        addressInput = target
        loadError = null
        webViewRef?.loadUrl(target)
        focusManager.clearFocus()
    }

    fun buildPaperCssJs(tone: PaperTone): String {
        val filterRule = when (tone) {
            PaperTone.CREAM -> "grayscale(100%) contrast(1.06) sepia(18%) brightness(0.97)"
            PaperTone.GREY -> "grayscale(100%) contrast(1.08) brightness(0.94)"
            PaperTone.NIGHT_INK -> "grayscale(100%) invert(90%) contrast(1.08)"
        }
        val bgHex = when (tone) {
            PaperTone.CREAM -> "#F4F0E6"
            PaperTone.GREY -> "#E5E2E1"
            PaperTone.NIGHT_INK -> "#1A1A1A"
        }
        return """
            (function() {
                var id = 'paper-os-style';
                var existing = document.getElementById(id);
                if (!existing) {
                    existing = document.createElement('style');
                    existing.id = id;
                    (document.head || document.documentElement).appendChild(existing);
                }
                existing.textContent = 'html { filter: $filterRule !important; background: $bgHex !important; } ' +
                    '* { transition: none !important; animation: none !important; }';
            })();
        """.trimIndent()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
            .imePadding()
    ) {
        // Minimal 1px Address Bar with 48dp targets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PaperIconButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                onClick = {
                    val wv = webViewRef
                    if (wv != null && wv.canGoBack()) wv.goBack() else onClose()
                }
            )
            PaperIconButton(
                icon = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = "Forward",
                onClick = {
                    val wv = webViewRef
                    if (wv != null && wv.canGoForward()) wv.goForward()
                }
            )

            PaperTextField(
                value = addressInput,
                onValueChange = { addressInput = it },
                placeholder = "Search or enter URL",
                imeAction = ImeAction.Go,
                onImeAction = { navigateTo(addressInput) },
                contentDescription = "Website address or search query",
                modifier = Modifier.weight(1f)
            )

            PaperIconButton(
                icon = Icons.Outlined.Refresh,
                contentDescription = "Reload page",
                onClick = {
                    loadError = null
                    webViewRef?.reload()
                }
            )

            PaperIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = "Close browser",
                onClick = onClose
            )
        }

        // Fixed 2dp loading indicator bar (never jumps layout)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (isLoading) colors.primary else colors.outlineVariant)
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        setBackgroundColor(android.graphics.Color.parseColor(
                            when (activeTone) {
                                PaperTone.CREAM -> "#F4F0E6"
                                PaperTone.GREY -> "#E5E2E1"
                                PaperTone.NIGHT_INK -> "#1A1A1A"
                            }
                        ))
                        getSettings().apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            loadWithOverviewMode = true
                            useWideViewPort = true
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isLoading = true
                                loadError = null
                                if (!url.isNullOrBlank()) addressInput = url
                            }

                            override fun onPageCommitVisible(view: WebView?, url: String?) {
                                view?.evaluateJavascript(buildPaperCssJs(activeTone), null)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                view?.evaluateJavascript(buildPaperCssJs(activeTone), null)
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    isLoading = false
                                    loadError = error?.description?.toString() ?: "Unable to load page offline."
                                }
                            }
                        }
                        loadUrl(addressInput)
                        webViewRef = this
                    }
                },
                update = { wv ->
                    wv.evaluateJavascript(buildPaperCssJs(activeTone), null)
                },
                modifier = Modifier.fillMaxSize()
            )

            if (loadError != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.surface)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.Start
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                            .background(colors.surfaceLowest)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(text = "Page unavailable", style = PaperType.headlineSm, color = colors.onSurface)
                        Text(
                            text = loadError ?: "Check your connection and try again.",
                            style = PaperType.bodyMd,
                            color = colors.onSurfaceVariant
                        )
                        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                        PaperSecondaryButton(
                            text = "Retry",
                            onClick = {
                                loadError = null
                                webViewRef?.reload()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
