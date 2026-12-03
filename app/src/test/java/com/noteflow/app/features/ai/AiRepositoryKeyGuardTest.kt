package com.noteflow.app.features.ai

import com.noteflow.app.features.ai.data.AiRepository
import com.noteflow.app.features.ai.data.MissingAiKeyException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * من غير مفتاح، الـ repository لازم يرفض من غير ما يعمل أي طلب شبكة،
 * ويرجّع رسالة عربية مفهومة بدل 401 من السيرفر.
 */
class AiRepositoryKeyGuardTest {

    @Test
    fun blankKeyFailsFastWithFriendlyMessage() = runBlocking {
        val repository = AiRepository().apply { apiKeyOverride = "" }

        val result = repository.sendMessage(
            history = emptyList(),
            userMessage = "أضف مهمة",
            systemContext = ""
        )

        assertTrue("المفروض يفشل", result.isFailure)
        val error = result.exceptionOrNull()
        assertTrue("نوع الخطأ غلط: $error", error is MissingAiKeyException)
        assertTrue("الرسالة لازم تشرح المطلوب", error!!.message!!.contains("مفتاح"))
    }

    @Test
    fun blankKeyDoesNotTouchTheNetwork() = runBlocking {
        val repository = AiRepository().apply { apiKeyOverride = "   " }
        val started = System.currentTimeMillis()
        val result = repository.sendMessage(emptyList(), "مرحبا", "")
        val elapsed = System.currentTimeMillis() - started

        assertTrue(result.isFailure)
        // طلب شبكة حقيقي كان هياخد وقت أطول بكتير.
        assertTrue("واخد وقت كبير: $elapsed ms", elapsed < 2_000)
    }
}
