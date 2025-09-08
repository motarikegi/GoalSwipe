package com.motarikegi.goalswipe.perf

import com.motarikegi.goalswipe.domain.AbcClassifierV2
import com.motarikegi.goalswipe.domain.ABC
import org.junit.Test
import kotlin.system.measureNanoTime
import java.time.Instant

/**
 * 簡易マイクロベンチマーク: classify 1e6回 ~ 目安 < 100ms/1e5 (環境依存)
 * 実際の測定は Benchmark ライブラリ推奨。本テストは参考用(アサート無し)。
 */
class MicroClassifierBenchmark {
    @Test
    fun classify_speed_smoke() {
        val now = Instant.now().plusSeconds(3600)
        val n = 100_000
        val t = measureNanoTime {
            var acc = 0
            repeat(n) {
                val (abc, rank) = AbcClassifierV2.classify(
                    urgency = (it % 3),
                    importance = ((it / 3) % 3),
                    dueAt = now,
                    estimateMin = 45,
                    roleWeight = 1.0
                )
                if (abc == ABC.A) acc += rank
            }
        }
        println("classify $n calls took ${t / 1_000_000} ms")
    }
}

