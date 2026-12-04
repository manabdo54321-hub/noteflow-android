package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** المهام: إكمال مهمة (بتنتقل لتاب المكتملة) وبعدها حذفها بتأكيد. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class TaskCompleteAndDeleteTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("tasks")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun taskCanBeCompletedThenDeleted() {
        hilt.inject()
        awaitTrue(25_000) { compose.tagExists("tasks_add") }

        val title = "مهمة ${System.currentTimeMillis() % 100000}"
        compose.clickTag("tasks_add")
        awaitTrue(15_000) {
            compose.onAllNodesWithText("اسم المهمة").fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithText("اسم المهمة").performTextInput(title)
        compose.onAllNodesWithText("حفظ")[0].performClick()
        awaitTrue(20_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }

        // الضغطة الأولى ممكن تضيع وقت الأنيميشن بعد الحفظ، فبنعيدها لحد ما المهمة تتكمّل فعلًا.
        // الدليل الوحيد على الإكمال: عنصر "إلغاء إكمال المهمة" ظاهر في تاب المكتملة.
        // الضغط على الإكمال بيتعاد بس طول ما العنصر لسه "إكمال" (لو قديم، التبديل بيدّي نفس النتيجة).
        var lastCompleteClick = 0L
        compose.awaitOrDump("task-complete", 30_000) {
            val now = System.currentTimeMillis()
            when {
                compose.descExists("إلغاء إكمال المهمة: $title") -> true
                // بنضغط الإكمال مرة، وبعدها نروح لتاب المكتملة (قايمة اليوم ممكن تفضل ظاهرة قديمة).
                compose.descExists("إكمال المهمة: $title") && now - lastCompleteClick > 6_000 -> {
                    lastCompleteClick = now
                    compose.semanticClickDesc("إكمال المهمة: $title")
                    false
                }
                else -> {
                    runCatching {
                        compose.onAllNodesWithText("المكتملة")[0].performSemanticsAction(SemanticsActions.OnClick)
                    }
                    false
                }
            }
        }
        awaitTrue(20_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }

        compose.clickDesc("حذف المهمة: $title")
        awaitTrue(15_000) {
            compose.onAllNodesWithText("متأكد إنك عايز تحذف", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        // زرار التأكيد: عنصر نصه "حذف" وقابل للضغط (مش أي عنصر بنفس النص). بنكرر الضغط طول ما الديالوج ظاهر،
        // والصف مفروض يختفي بعد ما الديالوج يقفل.
        compose.awaitOrDump("task-delete", 25_000) {
            val dialogUp = compose.onAllNodesWithText("متأكد إنك عايز تحذف", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
            if (dialogUp) {
                runCatching {
                    compose.onAllNodes(hasText("حذف") and hasClickAction())[0]
                        .performSemanticsAction(SemanticsActions.OnClick)
                }
            }
            !dialogUp && compose.onAllNodesWithText(title).fetchSemanticsNodes().isEmpty()
        }
    }
}
