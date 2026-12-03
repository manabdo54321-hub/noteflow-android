package com.noteflow.app

/**
 * انتظار من غير الاعتماد على waitUntil بتاع Compose.
 * waitUntil بيستنى التطبيق يبقى idle، وشاشات فيها WebView (الجراف والمحرر)
 * ما بتوصلش للحالة دي، فالانتظار بيفضل يضرب timeout والنص موجود أصلًا.
 */
fun awaitTrue(timeoutMs: Long = 25_000, condition: () -> Boolean) {
    val deadline = System.currentTimeMillis() + timeoutMs
    while (System.currentTimeMillis() < deadline) {
        if (runCatching { condition() }.getOrDefault(false)) return
        Thread.sleep(250)
    }
    throw AssertionError("الشرط مش اتحقق في ${timeoutMs}ms")
}
