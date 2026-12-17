package com.noteflow.app.features.notes.presentation.screens

import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.noteflow.app.features.notes.presentation.templates.escapeForJsString

/** أي أمر بيبدأ بالبادئة دي معناه «استبدل نص المحرر كله» بدل أمر تنسيق. */
const val REPLACE_COMMAND_PREFIX = "replace:"

private const val EDITOR_TAG = "NF_EDITOR"

/**
 * جسر المحرر.
 *
 * مهم: الـ WebView بينادي الدالة دي على ثريد الجسر (مش الـ UI thread).
 * الكتابة في حالة Compose من ثريد تاني كانت سبب كراش متقطع،
 * فبنمرر النص للـ main thread الأول.
 */
class NoteFlowBridge(
    private val onContentChanged: (String) -> Unit,
    private val onReady: () -> Unit = {}
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onContentChanged(text: String) {
        mainHandler.post { onContentChanged(text) }
    }

    /** بينده من جوه الصفحة بعد ما المحرر يتهيّأ فعلاً (مش بعد تحميل الصفحة بس). */
    @JavascriptInterface
    fun onEditorReady() {
        mainHandler.post { onReady() }
    }
}

/**
 * أوامر التنسيق اللي مش من الباندل (حجم الخط والمحاذاة) بتتحول لنداء JS آمن.
 * بترجع null لو الأمر مش واحد منهم، وساعتها بيتنفّذ بالأوامر القديمة.
 */
internal fun editorJsFor(cmd: String): String? = when {
    cmd.startsWith(FONT_SIZE_PREFIX) ->
        cmd.removePrefix(FONT_SIZE_PREFIX)
            // أرقام إنجليزي بس: toIntOrNull بتقبل أرقام عربية (٢٠) وده مش مسموح هنا
            .takeIf { FONT_SIZE_VALUE.matches(it) }
            ?.toInt()
            ?.takeIf { it in MIN_FONT_PX..MAX_FONT_PX }
            ?.let { "nfSetFontSize($it)" }
    cmd.startsWith(ALIGN_PREFIX) ->
        cmd.removePrefix(ALIGN_PREFIX)
            .takeIf { it == "left" || it == "center" || it == "right" || it == "justify" }
            ?.let { "nfSetAlign('$it')" }
    else -> null
}

/** بادئات الأوامر الجديدة اللي شريط الأدوات بيبعتها للمحرر. */
const val FONT_SIZE_PREFIX = "fontsize:"
const val ALIGN_PREFIX = "align:"

/** قيمة الحجم لازم تكون رقم إنجليزي من خانتين على الأكثر (٢٠ العربية مرفوضة). */
private val FONT_SIZE_VALUE = Regex("[0-9]{1,2}")

/** نفس حدود المحول: أقل وأكبر حجم خط مقبول. */
private const val MIN_FONT_PX = 10
private const val MAX_FONT_PX = 48

@Composable
fun NoteEditorWebView(
    content: String,
    onContentChange: (String) -> Unit,
    onWebViewReady: ((String) -> Unit) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isReady by remember { mutableStateOf(false) }
    // آخر نص اتبعت للمحرر، عشان ما نعيدوش في كل recomposition.
    var sentContent by remember { mutableStateOf<String?>(null) }
    // المحرر بيبعت onContentChanged بنص فاضي أول ما يتهيّأ، وده كان بيمسح نص الملاحظة
    // قبل ما نصله. فبنستقبل أي تغيير من المحرر بعد ما نكون بعتنا النص الأصلي مرة واحدة بس.
    var hasPushedContent by remember { mutableStateOf(false) }
    var changeCount by remember { mutableStateOf(0) }
    val commandExecutor: (String) -> Unit = { cmd ->
        val js = editorJsFor(cmd)
        if (js != null) {
            webViewRef?.evaluateJavascript(js, null)
        } else if (cmd.startsWith(REPLACE_COMMAND_PREFIX)) {
            val text = cmd.removePrefix(REPLACE_COMMAND_PREFIX)
            webViewRef?.evaluateJavascript("setContent('${escapeForJsString(text)}')", null)
        } else {
            webViewRef?.evaluateJavascript("executeCommand('$cmd')", null)
        }
    }

    LaunchedEffect(isReady) {
        if (isReady) onWebViewReady(commandExecutor)
    }

    // المحرر هو مصدر الحقيقة بعد ما يفتح: بنبعت النص لما الصفحة تجهز، ولما المحرر يبعت
    // إشارة إنه جاهز (شبكة أمان لو التحميل سبق تهيئة CodeMirror)، ولو النص اتغيّر من برّه (قوالب مثلاً).
    LaunchedEffect(content, isReady) {
        if (isReady && sentContent != content) {
            sentContent = content
            hasPushedContent = true
            Log.i(EDITOR_TAG, "pushContent len=${content.length}")
            webViewRef?.evaluateJavascript("setContent('${escapeForJsString(content)}')", null)
        }
    }

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                // من غير السطور دي الصفحة بتفتح بيضاء: targetSdk 34 بيمنع الوصول
                // لملفات الـassets والملفات اللي جوه الصفحة افتراضيًا، فـ editor.html
                // وcm6.bundle.js ما بيوصلوش للـWebView خالص.
                settings.allowFileAccess = true
                settings.allowFileAccessFromFileURLs = true
                settings.allowContentAccess = false
                // المحرر أوفلاين بالكامل: مفيش أي تحميل من الشبكة.
                settings.blockNetworkLoads = true
                addJavascriptInterface(
                    NoteFlowBridge(
                        onContentChanged = { text ->
                            changeCount += 1
                            Log.i(EDITOR_TAG, "onContentChanged #$changeCount len=${text.length} pushed=$hasPushedContent")
                            // قبل ما نبعت النص الأصلي للمحرر، أي رسالة منه بتبقى نص فاضي
                            // ولو قبلناها بنمسح نص الملاحظة.
                            if (hasPushedContent) {
                                // اللي جاي من المحرر نفسه مش محتاج يتبعت له تاني (وإلا الكيرسور بيقفز).
                                sentContent = text
                                onContentChange(text)
                            }
                        },
                        onReady = {
                            Log.i(EDITOR_TAG, "onEditorReady")
                            isReady = true
                        }
                    ),
                    "NoteFlowBridge"
                )
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                        Log.e(
                            EDITOR_TAG,
                            "console ${msg.messageLevel()} ${msg.message()} @${msg.sourceId()}:${msg.lineNumber()}"
                        )
                        return true
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        Log.i(EDITOR_TAG, "onPageFinished $url size=${view?.width}x${view?.height}")
                        // إشارة إضافية: المحرر الجديد بيحفظ النص في طابور لو لسه ما اتهيّأش،
                        // فالتحميل يكفي، وإشارة onEditorReady بتيجي كتأكيد بعد التهيئة الفعلية.
                        isReady = true
                        view?.evaluateJavascript("focusEditor()", null)
                        logDomDiagnostics(view)
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        Log.e(
                            EDITOR_TAG,
                            "loadError code=${error?.errorCode} desc=${error?.description} url=${request?.url}"
                        )
                    }

                    /** المحرر مش بيعمل تنقّل لأي مكان: أي محاولة بتتبلوك. */
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean = true

                    override fun onRenderProcessGone(
                        view: WebView?,
                        detail: RenderProcessGoneDetail?
                    ): Boolean {
                        Log.e(EDITOR_TAG, "renderProcessGone didCrash=${detail?.didCrash()}")
                        return true
                    }
                }
                loadUrl("file:///android_asset/editor.html")
                webViewRef = this
            }
        },
        modifier = modifier
    )
}

/**
 * تشخيص: بعد التحميل بثواني بنسأل الصفحة نفسها عن حالتها (الخلفية، وجود محرر
 * CodeMirror، مقاس نافذة الـWebView، أول جزء من النص) ونسجّل النتيجة في اللوج.
 */
private fun logDomDiagnostics(view: WebView?) {
    val target = view ?: return
    Handler(Looper.getMainLooper()).postDelayed({
        Log.i(EDITOR_TAG, "viewSize=${target.width}x${target.height}")
        target.evaluateJavascript(
            "(function(){var c=document.querySelector('.cm-editor');" +
                "var t=document.querySelector('.cm-content');" +
                "return JSON.stringify({bg:getComputedStyle(document.body).backgroundColor," +
                "cm:!!c,h:window.innerHeight,w:window.innerWidth," +
                "len:document.body.innerHTML.length," +
                "txt:t?t.innerText.slice(0,40):''});})()"
        ) { result -> Log.i(EDITOR_TAG, "dom $result") }
    }, 3000)
}

