package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
        compose.awaitOrDump("task-complete", 15_000) {
            if (compose.descExists("إكمال المهمة: $title")) compose.semanticClickDesc("إكمال المهمة: $title")
            compose.descExists("إلغاء إكمال المهمة: $title") || !compose.descExists("إكمال المهمة: $title")
        }

        awaitTrue(15_000) {
            compose.onAllNodesWithText("المكتملة")[0].performClick()
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
        awaitTrue(20_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }

        compose.clickDesc("حذف المهمة: $title")
        awaitTrue(15_000) {
            compose.onAllNodesWithText("متأكد إنك عايز تحذف", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithText("حذف")[0].performClick()
        awaitTrue(20_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isEmpty()
        }
    }
}
