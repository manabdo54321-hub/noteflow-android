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
import java.io.ByteArrayOutputStream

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
                // تحصين المعاينة: مفيش شبكة خالص، ومفيش وصول لملفات من جوه الصفحة.
                // الصفحة نفسها محتاجة allowFileAccess عشان تفتح assets.
                settings.blockNetworkLoads = true
                settings.allowFileAccess = true
                settings.allowContentAccess = false
                settings.allowFileAccessFromFileURLs = false
                settings.allowUniversalAccessFromFileURLs = false
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                isVerticalScrollBarEnabled = true
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        pageReady = true
                    }

                    /**
                     * مفيش تنقّل جوه المعاينة. أي رابط خارجي بيتفتح بره التطبيق، وأي scheme تاني
                     * (javascript:, intent:, file:, content:) بيتبلوك من غير ما نعمل حاجة.
                     */
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val url = request?.url ?: return true
                        val scheme = url.scheme.orEmpty().lowercase()
                        if (scheme == "http" || scheme == "https") {
                            runCatching {
                                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, url)
                                intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                view?.context?.startActivity(intent)
                            }
                        }
                        return true
                    }

                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val url = request?.url?.toString().orEmpty()
                        val lib = libraryName(url)
                        if (lib != null) {
                            val bytes = loadChunks(view?.context?.assets, lib)
                            return WebResourceResponse(
                                "application/javascript", "utf-8", ByteArrayInputStream(bytes)
                            )
                        }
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

private const val LIB_HOST = "https://nf.local/"

/** مكتبتين محلية بس: mermaid وkatex. أي رابط تاني مقفول. */
internal fun libraryName(url: String): String? {
    if (!url.startsWith(LIB_HOST)) return null
    return when (url.removePrefix(LIB_HOST)) {
        "mermaid.js" -> "mermaid"
        "katex.js" -> "katex"
        else -> null
    }
}

/** بيجمّع أجزاء `assets/markdown/js/<name>.NN.txt` بالترتيب، وبيشيل سطر النهاية اللي المحرر بيزوّده. */
internal fun loadChunks(assets: android.content.res.AssetManager?, name: String): ByteArray {
    if (assets == null) return ByteArray(0)
    val parts = assets.list("markdown/js").orEmpty()
        .filter { it.startsWith("$name.") && it.endsWith(".txt") }
        .sorted()
    val out = ByteArrayOutputStream()
    for (part in parts) {
        val bytes = assets.open("markdown/js/$part").use { it.readBytes() }
        val end = if (bytes.isNotEmpty() && bytes.last() == '\n'.code.toByte()) bytes.size - 1 else bytes.size
        out.write(bytes, 0, end)
    }
    return out.toByteArray()
}

