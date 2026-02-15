@file:Suppress("unused")

package com.motarikegi.goalswipe.policy

/**
 * 商標回避の用語集（アプリ内での表示名称を統一）
 */
object Glossary {
    val terms: Map<String, String> = mapOf(
        "週間コンパス" to "ロール最優先",
        "コンパス" to "ロール重点",
        "週テーマ" to "今週の指針(テーマ)",
        "ガント" to "実施時間",
        "KPI" to "主要指標",
    )
}
