package com.noteflow.app

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.test.swipeLeft

/**
 * أدوات التنقّل للاختبارات اللي بتعدّي على الدرج فعلًا (اختبارات الدرج نفسها).
 *
 * الشاشات العادية بتتفتح بالراوت مباشرة من [launchRule] — مش من هنا.
 */
internal fun ComposeTestRule.tagExists(tag: String): Boolean =
    onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

internal fun ComposeTestRule.descExists(desc: String): Boolean =
    onAllNodesWithContentDescription(desc).fetchSemanticsNodes().isNotEmpty()

/** بيطبع الشجرة الحقيقية وقت الفشل — عشان نعرف إيه اللي على الشاشة بدل التخمين. */
internal fun ComposeTestRule.dumpTree(label: String) {
    println("=== NOTEFLOW DUMP: $label ===")
    println("home_menu=${onAllNodesWithTag("home_menu").fetchSemanticsNodes().size} " +
        "menu_desc=${onAllNodesWithContentDescription("القائمة").fetchSemanticsNodes().size} " +
        "drawer_notes=${onAllNodesWithTag("drawer_الملاحظات").fetchSemanticsNodes().size}")
    runCatching { onRoot().printToLog("NOTEFLOW_DUMP") }
    println("=== END DUMP: $label ===")
}

internal fun ComposeTestRule.clickTag(tag: String): Boolean {
    val nodes = onAllNodesWithTag(tag)
    if (nodes.fetchSemanticsNodes().isEmpty()) return false
    runCatching { nodes[0].performScrollTo() }
    return runCatching { nodes[0].performClick() }.isSuccess
}

internal fun ComposeTestRule.clickDesc(desc: String): Boolean {
    val nodes = onAllNodesWithContentDescription(desc)
    if (nodes.fetchSemanticsNodes().isEmpty()) return false
    runCatching { nodes[0].performScrollTo() }
    return runCatching { nodes[0].performClick() }.isSuccess
}

/** سحب من الحافة اليمين للشمال — التطبيق RTL، فالدرج الشمال بيتفتح بالسحب ده. */
internal fun ComposeTestRule.swipeOpenLeftDrawer() {
    runCatching { onRoot().performTouchInput { swipeLeft(startX = right - 5f, endX = left + 150f) } }
}

/** يفتح الدرج بأكتر من طريق، وبيرجع true لو ظهر. لو فشل بيطبع الشجرة. */
internal fun ComposeTestRule.openDrawer(anchorTag: String = "drawer_الملاحظات"): Boolean {
    repeat(2) {
        if (clickTag("home_menu") || clickDesc("القائمة")) {
            if (runCatching { awaitTrue(6_000) { tagExists(anchorTag) } }.isSuccess) return true
        }
        swipeOpenLeftDrawer()
        if (runCatching { awaitTrue(6_000) { tagExists(anchorTag) } }.isSuccess) return true
    }
    dumpTree("openDrawer($anchorTag)")
    return tagExists(anchorTag)
}

/** ضغط بالـ semantics مباشرة (من غير لمس الشاشة): مش بيتأثر بحاجة فوق العنصر. */
internal fun ComposeTestRule.semanticClickDesc(desc: String): Boolean {
    val nodes = onAllNodesWithContentDescription(desc)
    if (nodes.fetchSemanticsNodes().isEmpty()) return false
    return runCatching { nodes[0].performSemanticsAction(SemanticsActions.OnClick) }.isSuccess
}

internal fun ComposeTestRule.semanticClickTag(tag: String): Boolean {
    val nodes = onAllNodesWithTag(tag)
    if (nodes.fetchSemanticsNodes().isEmpty()) return false
    return runCatching { nodes[0].performSemanticsAction(SemanticsActions.OnClick) }.isSuccess
}

/** زي awaitTrue، بس لو فشل بيطبع الشجرة الحقيقية في اللوج قبل ما يرمي الخطأ. */
internal fun ComposeTestRule.awaitOrDump(label: String, timeoutMs: Long = 25_000, condition: () -> Boolean) {
    try {
        awaitTrue(timeoutMs, condition)
    } catch (e: AssertionError) {
        dumpTree(label)
        throw e
    }
}
