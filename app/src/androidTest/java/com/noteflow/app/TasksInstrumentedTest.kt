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

/**
 * شاشة المهام: بتتفتح على طول براوت "tasks" (مش من الدرج ولا من كارت الرئيسية).
 * قبل كده الاختبار كان بيدخل من كارت «المهام» في الرئيسية، وده بيفتح شاشة المهام المصغّرة
 * جوه الرئيسية اللي مفيهاش زرار إضافة — عشان كده «إضافة مهمة» مكانش بيتلاقى.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class TasksInstrumentedTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("tasks")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun tasksScreenOpens() {
        hilt.inject()
        awaitTrue(25_000) { compose.tagExists("tasks_add") }
    }

    @Test
    fun addedTaskAppearsInTheList() {
        hilt.inject()
        awaitTrue(25_000) { compose.tagExists("tasks_add") }

        val title = "مهمة اختبار ${System.currentTimeMillis() % 100000}"
        compose.clickTag("tasks_add")
        awaitTrue(15_000) {
            compose.onAllNodesWithText("اسم المهمة").fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithText("اسم المهمة").performTextInput(title)
        compose.onAllNodesWithText("حفظ")[0].performClick()

        awaitTrue(20_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
