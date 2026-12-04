package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import com.noteflow.app.features.ai.data.AiRepository
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * من غير مفتاح AI: الأمر «أضف مهمة …» بيتنفّذ محليًا (LocalCommandParser) والرد بيظهر.
 * الشاشة بتتفتح براوت "ai"، والإدخال والزرار ليهم testTag (ai_input / ai_send).
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class AiOfflineCommandInstrumentedTest {

    @get:Rule(order = 0)
    val route = StartRouteRule("ai")

    @get:Rule(order = 1)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var aiRepository: AiRepository

    @Test
    fun addTaskCommandRunsOfflineWithoutKey() {
        hilt.inject()
        // "من غير مفتاح" بجد: البناء ممكن يكون فيه مفتاح Groq، وساعتها الأمر كان بيروح للشبكة.
        aiRepository.apiKeyOverride = ""
        awaitTrue(25_000) { compose.tagExists("ai_input") }

        compose.onNodeWithTag("ai_input").performTextInput("أضف مهمة من الاختبار")
        awaitTrue(10_000) { compose.tagExists("ai_send") }
        compose.semanticClickTag("ai_send")

        compose.awaitOrDump("ai-offline", 25_000) {
            compose.onAllNodesWithText("نفّذت الأمر من غير AI", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
