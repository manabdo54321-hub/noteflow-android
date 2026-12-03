package com.noteflow.app

import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/**
 * بيحدد شاشة البداية قبل ما الـActivity تتفتح، فالاختبار بيفتح الشاشة المستهدفة على طول
 * بدل ما يعدّي على الدرج باللمس.
 *
 * لازم يكون order = 0 (أول rule) عشان يشتغل قبل قاعدة Compose اللي بتفتح الـActivity.
 */
class StartRouteRule(private val route: String) : TestRule {
    override fun apply(base: Statement, description: Description): Statement =
        object : Statement() {
            override fun evaluate() {
                MainActivity.startRouteOverride = route
                try {
                    base.evaluate()
                } finally {
                    MainActivity.startRouteOverride = null
                }
            }
        }
}
