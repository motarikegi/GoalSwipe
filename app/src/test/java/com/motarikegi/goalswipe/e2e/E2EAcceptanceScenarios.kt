package com.motarikegi.goalswipe.e2e

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.motarikegi.goalswipe.mvp.MvpMainActivity
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ActivityController

/**
 * 受入条件 E2E シナリオ（簡易スケルトン / Robolectric）
 *
 * a) 日次→価値観トレース（タップ）
 *    - 前提: Value/Mission/Goal/Task を作成
 *    - 日次タスクリストのパンくずチップをタップ → Goal/Mission/Value 詳細へ遷移
 *    - 期待: 遷移先で対象IDのタイトルが表示
 *
 * b) 4象限選択でABC即付与
 *    - 前提: Daily 画面に象限ダッシュとタスクリスト
 *    - 操作: Q1/Q2/Q3/Q4 カードをタップ → タスクに ABC が付与/更新
 *    - 期待: DBの Task.abc が即時変更（'A','B','C'）
 *
 * c) 週初の自動配分
 *    - 前提: WeeklyGuideline(Themes3-5), 複数Role
 *    - 操作: 「指針から配分」ボタン押下
 *    - 期待: CompassItem が Role×最大3で生成、Themeタグが紐付く
 *
 * d) 週末未達の次週提案
 *    - 前提: 今週の完了していないタスク/CompassItem が存在
 *    - 操作: 週末レビューで「次週提案」を実行
 *    - 期待: 次週 weekStart の CompassItem が提案で作成
 *
 * e) 未配分・期限超過警告
 *    - 前提: 期限付きGoalがあり、Monthly/Weekly/Task未配分
 *    - 操作: 月/週画面を開く
 *    - 期待: 未配分/逆算アラートバナー表示
 */
@RunWith(RobolectricTestRunner::class)
class E2EAcceptanceScenarios {

    private fun launchMvp(): ActivityController<MvpMainActivity> {
        val app = ApplicationProvider.getApplicationContext<Application>()
        return Robolectric.buildActivity(MvpMainActivity::class.java).setup()
    }

    @Ignore("skeleton - DB seeding & navigation bindings to be wired")
    @Test fun trace_from_daily_to_value() {
        val controller = launchMvp()
        // TODO: seed DB (Value->Mission->Goal->Task), render Daily, click breadcrumb, assert destination UI
        controller.pause().stop().destroy()
    }

    @Ignore("skeleton - quadrant tap to ABC binding")
    @Test fun quadrant_tap_assigns_abc() {
        val controller = launchMvp()
        // TODO: tap Q2 card → verify Task.abc == 'B'
        controller.pause().stop().destroy()
    }

    @Ignore("skeleton - weekly allocation")
    @Test fun weekly_auto_allocation_from_guideline() {
        val controller = launchMvp()
        // TODO: seed Roles/Themes; click "指針から配分"; assert Compass items
        controller.pause().stop().destroy()
    }

    @Ignore("skeleton - propose next week")
    @Test fun propose_next_week_for_undone() {
        val controller = launchMvp()
        // TODO: create undone items; run proposal; verify next-week compass created
        controller.pause().stop().destroy()
    }

    @Ignore("skeleton - unallocated overdue alert")
    @Test fun overdue_unallocated_alert() {
        val controller = launchMvp()
        // TODO: seed Goal with deadline; open Monthly/Weekly; assert alert banner
        controller.pause().stop().destroy()
    }
}

