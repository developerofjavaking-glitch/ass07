package raigen.audiovoicechanger.backgrod.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import raigen.audiovoicechanger.backgrod.ui.components.AnimatedNoInternetCard
import raigen.audiovoicechanger.backgrod.ui.theme.StudioColors

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPlayerScreen(
    url: String,
    desktopMode: Boolean,
    isOnline: Boolean,
    overlayRunning: Boolean,
    onLoadUrl: (String) -> Unit,
    onToggleDesktop: (Boolean) -> Unit,
    onToggleOverlay: () -> Unit,
    onRetryNetwork: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember(url) { mutableStateOf(url) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("web_player_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Web & YouTube Deck",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = if (isOnline) "Stream background audio or gaming tracks" else "Offline mode",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onToggleOverlay,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("web_overlay_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    Icons.Rounded.Layers,
                    contentDescription = "Floating overlay",
                    tint = if (overlayRunning) StudioColors.Green else StudioColors.Primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (overlayRunning) "Live" else "Overlay")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("web_url_input"),
                singleLine = true,
                placeholder = { Text("YouTube URL or search...") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onLoadUrl(query) }),
                trailingIcon = {
                    IconButton(onClick = { onLoadUrl(query) }) {
                        Icon(Icons.Rounded.Search, contentDescription = "Go")
                    }
                },
                shape = RoundedCornerShape(14.dp)
            )
            FilterChip(
                selected = desktopMode,
                onClick = { onToggleDesktop(!desktopMode) },
                label = { Text("Desktop") },
                leadingIcon = {
                    Icon(Icons.Rounded.DesktopWindows, contentDescription = null)
                },
                modifier = Modifier.testTag("desktop_mode_chip")
            )
        }

        AnimatedContent(
            targetState = isOnline,
            modifier = Modifier.weight(1f),
            label = "webOnlineState"
        ) { online ->
            if (!online) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedNoInternetCard(onRetry = onRetryNetwork)
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                webChromeClient = WebChromeClient()
                                webViewClient = WebViewClient()
                                loadUrl(url)
                            }
                        },
                        update = { wv ->
                            val ua = if (desktopMode) {
                                "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                            } else null
                            if (wv.settings.userAgentString != ua && ua != null) {
                                wv.settings.userAgentString = ua
                            }
                            if (wv.url != url) {
                                wv.loadUrl(url)
                            }
                        }
                    )
                }
            }
        }
    }
}
