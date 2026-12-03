package com.noteflow.app.features.graph.presentation

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import org.json.JSONArray

private val BgColor = Color(0xFF0F0F12)
private val ControlBg = Color(0xCC1C1B1F)
private val AccentColor = Color(0xFFCABEFF)

class GraphBridge(
    private val onNodeClick: (String) -> Unit,
    private val onPathRequest: (String, String) -> Unit
) {
    @JavascriptInterface
    fun onNodeClick(nodeId: String) { onNodeClick(nodeId) }

    @JavascriptInterface
    fun onPathRequest(from: String, to: String) { onPathRequest(from, to) }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GraphScreen(
    onBack: () -> Unit,
    onNoteClick: (Long) -> Unit = {},
    viewModel: GraphViewModel = hiltViewModel()
) {
    val graphJson by viewModel.graphJson.collectAsState()
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isLoaded by remember { mutableStateOf(false) }
    var pathMode by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun runJs(script: String) {
        webViewRef?.evaluateJavascript(script, null)
    }

    LaunchedEffect(graphJson, isLoaded) {
        if (isLoaded && graphJson.isNotEmpty()) {
            val escaped = graphJson
                .replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\n", "")
                .replace("\r", "")
            webViewRef?.evaluateJavascript("loadData('$escaped')", null)
            if (pathMode) runJs("setPathMode(true)")
        }
    }

    Scaffold(
        containerColor = BgColor,
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).background(BgColor)) {

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        setBackgroundColor(0xFF0F0F12.toInt())
                        addJavascriptInterface(
                            GraphBridge(
                                onNodeClick = { nodeId ->
                                    if (nodeId.startsWith("note_")) {
                                        nodeId.removePrefix("note_").toLongOrNull()
                                            ?.let { onNoteClick(it) }
                                    }
                                    viewModel.setFocusedNode(nodeId)
                                },
                                onPathRequest = { from, to ->
                                    val path = viewModel.pathBetween(from, to)
                                    if (path.isEmpty()) {
                                        runJs("clearPath()")
                                        scope.launch {
                                            snackbar.showSnackbar("مفيش مسار بين النقطتين")
                                        }
                                    } else {
                                        val ids = JSONArray(path).toString()
                                        val escaped = ids.replace("'", "\\'")
                                        runJs("highlightPath('$escaped')")
                                    }
                                }
                            ),
                            "Android"
                        )
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView, url: String) {
                                isLoaded = true
                            }
                        }
                        loadUrl("file:///android_asset/graph.html")
                        webViewRef = this
                    }
                }
            )

            // شريط علوي: رجوع + وضع المسار + اظهر الكل
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 12.dp, start = 8.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ControlBg)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                }
                IconButton(onClick = {
                    pathMode = !pathMode
                    runJs("setPathMode($pathMode)")
                }) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = "أقصر مسار",
                        tint = if (pathMode) AccentColor else Color.White
                    )
                }
                IconButton(onClick = { runJs("fit()") }) {
                    Icon(Icons.Default.Fullscreen, contentDescription = "اظهر الكل", tint = Color.White)
                }
            }

            // أزرار الزووم
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 28.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ControlBg),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(onClick = { runJs("zoomBy(1.25)") }) {
                    Icon(Icons.Default.Add, contentDescription = "زووم", tint = Color.White)
                }
                IconButton(onClick = { runJs("zoomBy(0.8)") }) {
                    Icon(Icons.Default.Remove, contentDescription = "تصغير", tint = Color.White)
                }
            }
        }
    }
}
