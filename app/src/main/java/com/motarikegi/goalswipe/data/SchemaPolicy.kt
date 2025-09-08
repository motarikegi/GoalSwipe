package com.motarikegi.goalswipe.data

/**
 * Room スキーマのバージョン管理方針（コード内ドキュメント）
 *
 * 1) バージョニングとエクスポート
 *  - AppDatabase @Database(version = N, exportSchema = true)
 *  - app/schemas/com.motarikegi.goalswipe.data.AppDatabase/N.json を必ずコミット（ゴールデン）
 *  - 変更PRには: 変更点の要約 / 影響テーブル / マイグレーション手順 / ロールアウト計画 を含める
 *
 * 2) 後方互換（原則）
 *  - 追加(Additive): 列追加/テーブル追加は既定値/NULL許容をつけ後方互換に
 *  - 変更(Compatible): 列の型変更は避け、新列を追加→アプリ更新→旧列廃止
 *  - 削除(Removal): 段階的にDeprecated化→2バージョン先で削除（移行あり）
 *
 * 3) マイグレーション手順
 *  - すべての version-1 -> version の Migration オブジェクトを追加
 *  - ALTER TABLE / CREATE INDEX / データ移送(INSERT..SELECT)
 *  - 失敗時は例外を投げてクラッシュさせず、スナップショットから復旧（SnapshotRollback参照）
 *
 * 4) 破損/失敗からの安全復旧
 *  - アプリ起動/停止/バックグラウンド遷移で、DB/SHM/WAL の軽量スナップショットを保存
 *  - 起動時オープンに失敗したら、直近スナップショットにロールバックして再オープン
 *  - スナップショットは暗号化バックアップ(別機能)とは独立。世代は最新3件を保持
 *
 * 5) マイグレーションテスト
 *  - room-testing の MigrationTestHelper を使用
 *  - 旧版のゴールデンDB(assets/databases/golden_vX.db)→マイグレーション→検証
 *  - SELECT COUNT/カラム存在/データ整合のアサーション
 */
object SchemaPolicy

