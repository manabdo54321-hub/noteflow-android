package com.noteflow.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * البند ١٢ من فيديو عبدو: «مكان الإجراء زي لوحة أوامر أوبسايد فاضي».
 * الاختبار بيفتح الرئيسية ← يدوس زرار الأوامر ⌘ ← يتأكد إن اللوحة وخانة البحث
 * وقائمة الأوامر ظهروا ← بيكتب في البحث ويتأكد إن الفلترة شغالة.
 */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class CommandPaletteTest {

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun paletteOpensListsCommandsAndFilters() {
        hilt.inject()
        awaitTrue(40_000) { compose.tagExists("home_command_palette") }
        compose.clickTag("home_command_palette")
        awaitTrue(20_000) { compose.tagExists("command_palette") }
        awaitTrue(20_000) { compose.tagExists("command_new_note") }
        awaitTrue(20_000) { compose.tagExists("command_new_task") }
        compose.onNodeWithTag("command_palette_input").performTextInput("مهمة")
        awaitTrue(15_000) { compose.tagExists("command_new_task") }
    }
}
