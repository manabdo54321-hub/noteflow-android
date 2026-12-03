package com.noteflow.app.features.notes.presentation.screens

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.noteflow.app.features.notes.presentation.templates.escapeForJsString

/** أي أمر بيبدأ بالبادئة دي معناه «استبدل نص المحرر كله» بدل أمر تنسيق. */
const val REPLACE_COMMAND_PREFIX = "replace:"

/**
 * جسر المحرر.
 *
 * مهم: الـ WebView بينادي الدالة دي على ثريد الجسر (مش الـ UI thread).
 * الكتابة في حالة Compose من ثريد تاني كانت سبب كراش متقطع،
 * فبنمرر النص للـ main thread الأول.
 */
class NoteFlowBridge(
    private val onContentChanged: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onContentChanged(text: String) {
        mainHandler.post { onContentChanged(text) }
    }
}

@Composable
fun NoteEditorWebView(
    content: String,
    onContentChange: (String) -> Unit,
    onWebViewReady: ((String) -> Unit) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isReady by remember { mutableStateOf(false) }
    val commandExecutor: (String) -> Unit = { cmd ->
        if (cmd.startsWith(REPLACE_COMMAND_PREFIX)) {
            val text = cmd.removePrefix(REPLACE_COMMAND_PREFIX)
            webViewRef?.evaluateJavascript("setContent('${escapeForJsString(text)}')", null)
        } else {
            webViewRef?.evaluateJavascript("executeCommand('$cmd')", null)
        }
    }

    LaunchedEffect(isReady) {
        if (isReady) {
            onWebViewReady(commandExecutor)
            if (content.isNotBlank()) {
                webViewRef?.evaluateJavascript("setContent('${escapeForJsString(content)}')", null)
            }
        }
    }

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                addJavascriptInterface(NoteFlowBridge(onContentChange), "NoteFlowBridge")
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        isReady = true
                        view?.evaluateJavascript("focusEditor()", null)
                    }
                }
                loadUrl("file:///android_asset/editor.html")
                webViewRef = this
            }
        },
        modifier = modifier
    )
}
