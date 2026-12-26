package com.example.ui.player

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.core.util.ResolvedTrailer
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VoidBackground
import com.example.ui.theme.findActivity

private val allowedYouTubeHosts = setOf(
    "youtube.com",
    "www.youtube.com",
    "m.youtube.com",
    "youtube-nocookie.com",
    "www.youtube-nocookie.com",
    "youtu.be",
    "music.youtube.com",
)

private fun isAllowedTrailerUri(uri: Uri?): Boolean {
    if (uri == null) return false
    val scheme = uri.scheme?.lowercase() ?: return false
    if (scheme != "https") return false
    val host = uri.host?.lowercase() ?: return false
    return host in allowedYouTubeHosts ||
        host.endsWith(".youtube.com") ||
        host.endsWith(".youtube-nocookie.com") ||
        host.endsWith(".googlevideo.com") ||
        host.endsWith(".ytimg.com") ||
        host.endsWith(".googleusercontent.com")
}

private fun sanitizeVideoId(raw: String): String {
    return raw.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(11)
}

/**
 * Builds an embed HTML page with explicit strict-origin referrer policy and
 * matching origin/widget_referrer parameters to prevent YouTube error 152-4.
 */
private fun buildEmbedHtml(videoId: String, appOrigin: String): String {
    val safeId = sanitizeVideoId(videoId)
    val encodedOrigin = Uri.encode(appOrigin)
    val embedUrl = "https://www.youtube.com/embed/$safeId" +
        "?autoplay=1&rel=0&playsinline=1&modestbranding=1&fs=1" +
        "&origin=$encodedOrigin&widget_referrer=$encodedOrigin"
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
          <meta name="referrer" content="strict-origin-when-cross-origin"/>
          <style>
            html, body {
              margin: 0;
              padding: 0;
              width: 100%;
              height: 100%;
              background-color: #000000;
              overflow: hidden;
            }
            iframe {
              position: absolute;
              top: 0;
              left: 0;
              width: 100%;
              height: 100%;
              border: 0;
            }
          </style>
        </head>
        <body>
          <iframe
            src="$embedUrl"
            title="Trailer"
            referrerpolicy="strict-origin-when-cross-origin"
            allow="autoplay; encrypted-media; picture-in-picture; fullscreen"
            allowfullscreen>
          </iframe>
        </body>
        </html>
    """.trimIndent()
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TrailerWebPlayerScreen(
    title: String,
    trailer: ResolvedTrailer,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val appOrigin = remember(context) { "https://${context.packageName}" }
    val refererHeaders = remember(appOrigin) {
        mapOf(
            "Referer" to "$appOrigin/",
            "Referrer-Policy" to "strict-origin-when-cross-origin",
        )
    }

    var isLoading by remember { mutableStateOf(true) }
    var useWatchPage by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    PlayerLandscapeFullscreenEffect(activity)

    fun loadTrailerContent(wv: WebView, watchMode: Boolean = useWatchPage) {
        isLoading = true
        when (trailer) {
            is ResolvedTrailer.YouTubeVideo -> {
                val safeId = sanitizeVideoId(trailer.videoId)
                if (watchMode) {
                    // In-app YouTube mobile watch page fallback: plays even when iframe embedding is disabled (error 152-4 / 150)
                    wv.loadUrl("https://m.youtube.com/watch?v=$safeId", refererHeaders)
                } else {
                    wv.loadDataWithBaseURL(
                        "$appOrigin/",
                        buildEmbedHtml(safeId, appOrigin),
                        "text/html",
                        "UTF-8",
                        null,
                    )
                }
            }
            is ResolvedTrailer.YouTubeSearch -> {
                val mobileSearchUrl = trailer.searchUrl.replace("https://www.youtube.com/", "https://m.youtube.com/")
                wv.loadUrl(mobileSearchUrl, refererHeaders)
            }
            is ResolvedTrailer.DirectVideo -> {
                wv.loadUrl(trailer.url)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                loadUrl("about:blank")
                destroy()
            }
            webViewRef = null
        }
    }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack() && (trailer is ResolvedTrailer.YouTubeSearch || useWatchPage)) {
            wv.goBack()
        } else {
            onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBackground),
    ) {
        // Compact dark header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PureBlack)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlayerGlassIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.player_back),
                onClick = onBack,
                modifier = Modifier.testTag("trailer_back_button"),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PlayerBadgePill(
                        text = stringResource(R.string.label_trailer),
                        accent = true,
                    )
                }
            }
            if (trailer is ResolvedTrailer.YouTubeVideo) {
                PlayerControlChip(
                    icon = if (useWatchPage) Icons.Rounded.PlayCircle else Icons.Rounded.Language,
                    label = stringResource(if (useWatchPage) R.string.trailer_embed_mode else R.string.trailer_web_mode),
                    highlighted = useWatchPage,
                    onClick = {
                        val nextMode = !useWatchPage
                        useWatchPage = nextMode
                        webViewRef?.let { loadTrailerContent(it, nextMode) }
                    },
                    modifier = Modifier.testTag("trailer_mode_toggle_button"),
                )
            }
            PlayerGlassIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.trailer_reload),
                onClick = { webViewRef?.let { loadTrailerContent(it, useWatchPage) } },
                modifier = Modifier.testTag("trailer_reload_button"),
            )
        }

        // Embedded trailer surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PureBlack),
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        setBackgroundColor(android.graphics.Color.BLACK)
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            allowFileAccess = false
                            allowContentAccess = false
                            setSupportMultipleWindows(false)
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            // Strip "; wv" marker so YouTube does not reject playback inside embedded WebView (error 152-4)
                            userAgentString = userAgentString
                                .replace("; wv)", ")")
                                .replace("; wv ", " ")
                        }
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isLoading = true
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): Boolean {
                                val uri = request?.url ?: return true
                                // Keep trusted YouTube navigation strictly inside the app WebView and block external intents
                                return !isAllowedTrailerUri(uri)
                            }
                        }
                        webViewRef = this
                        loadTrailerContent(this, useWatchPage)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("trailer_webview"),
            )

            if (isLoading) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(
                        color = ElectricPurple,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(40.dp),
                    )
                    Text(
                        text = stringResource(R.string.trailer_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite,
                    )
                }
            }
        }
    }
}
