package com.motarikegi.goalswipe.e2e

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.motarikegi.goalswipe.mvp.ui.wireframes.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Ignore

@RunWith(AndroidJUnit4::class)
class ComposeE2EAcceptanceTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Ignore("skeleton - wireframe interaction only")
    @Test fun weekly_buttons_allocate_and_summarize() {
        composeRule.setContent {
            WeeklyPinnedGuidelineCard(
                themes = listOf("深い作業", "家族時間", "学習継続"),
                onAllocate = { /* set flag */ },
                onSummarize = { /* set flag */ }
            )
        }
        composeRule.onNodeWithText("指針から配分").performClick()
        composeRule.onNodeWithText("ロールから要約").performClick()
    }

    @Ignore("skeleton - quadrant and ABC binding on real screen")
    @Test fun quadrant_dashboard_interaction() {
        val r1 = androidx.compose.ui.graphics.Color(0xFF42A5F5)
        val r2 = androidx.compose.ui.graphics.Color(0xFF66BB6A)
        val r3 = androidx.compose.ui.graphics.Color(0xFFEF5350)
        composeRule.setContent {
            QuadrantDashboardGrid(
                q1 = QuadrantCardDataUi("第Ⅰ(緊急×重要)", 3, 180, "契約", listOf(r1 to 0.6f, r2 to 0.3f, r3 to 0.1f)),
                q2 = QuadrantCardDataUi("第Ⅱ(重要)", 7, 420, "資料作成", listOf(r2 to 0.7f, r1 to 0.2f, r3 to 0.1f)),
                q3 = QuadrantCardDataUi("第Ⅲ(緊急)", 4, 90, "電話", listOf(r3 to 0.6f, r1 to 0.4f)),
                q4 = QuadrantCardDataUi("第Ⅳ(その他)", 2, 30, "雑務", listOf(r3 to 1.0f))
            )
        }
        composeRule.onNodeWithText("第Ⅱ(重要)").performClick()
    }

    @Ignore("skeleton - drag to block on daily schedule")
    @Test fun daily_schedule_drag_time_block() {
        val roles = listOf(
            RoleUi(1, "開発", androidx.compose.ui.graphics.Color(0xFF42A5F5)),
            RoleUi(2, "家族", androidx.compose.ui.graphics.Color(0xFF66BB6A)),
        )
        val tasks = listOf(
            TaskUi(1, "API仕様レビュー", 45, roles[0]),
            TaskUi(2, "買い出し", 30, roles[1]),
        )
        composeRule.setContent { DailyScheduleList(tasks) }
        // wireframe: swipe gesture on list item area
        composeRule.onNodeWithText("API仕様レビュー").performTouchInput { swipeRight() }
    }
}

