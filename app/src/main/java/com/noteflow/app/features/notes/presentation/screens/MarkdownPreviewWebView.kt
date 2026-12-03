package com.noteflow.app.features.notes.presentation.screens

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import com.noteflow.app.ui.components.MarkdownHtml
import org.json.JSONObject
import java.io.ByteArrayInputStream

/**
 * وضع المعاينة: يعرض الملاحظة بقالب HTML/CSS/JS جوه WebView.
 *
 * القالب في `assets/markdown/markdown.html` والتحويل بيتم في Kotlin (MarkdownHtml)،
 * كل حاجة محلية (مفيش شبكة): التحميل من الشبكة مقفول، وأي طلب خارجي بيرجع فاضي.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MarkdownPreviewWebView(
    content: String,
    modifier: Modifier = Modifier,
    onWikiClick: (String) -> Unit = {},
    onTagClick: (String) -> Unit = {}
) {
    val wikiCb by rememberUpdatedState(onWikiClick)
    val tagCb by rememberUpdatedState(onTagClick)
    var pageReady by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    AndroidView(
        modifier = modifier.testTag("md_preview"),
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(AndroidColor.parseColor("#131313"))
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.blockNetworkLoads = true
                settings.allowFileAccess = true
                settings.allowContentAccess = false
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                isVerticalScrollBarEnabled = true
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        pageReady = true
                    }

                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val url = request?.url?.toString().orEmpty()
                        return if (url.startsWith("http://") || url.startsWith("https://")) {
                            WebResourceResponse(
                                "text/plain", "utf-8", ByteArrayInputStream(ByteArray(0))
                            )
                        } else {
                            null
                        }
                    }
                }
                addJavascriptInterface(object {
                    @JavascriptInterface
                    fun openWiki(name: String) { post { wikiCb(name) } }

                    @JavascriptInterface
                    fun openTag(name: String) { post { tagCb(name) } }
                }, "NoteBridge")
                loadUrl("file:///android_asset/markdown/markdown.html")
                webView = this
            }
        },
        update = { view -> webView = view }
    )

    LaunchedEffect(pageReady, content) {
        if (pageReady) {
            val html = MarkdownHtml.toHtml(content)
            val quoted = JSONObject.quote(html)
            webView?.evaluateJavascript("window.renderHtml && window.renderHtml($quoted);", null)
        }
    }
}
