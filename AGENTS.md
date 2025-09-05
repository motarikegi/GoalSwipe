# Repository Guidelines

## プロジェクト構成 / モジュール
- モジュール: `app`（単一モジュール）。
- ソース: `app/src/main/java/com/motarikegi/goalswipe/...`（UI は `ui/`、テーマは `ui/theme/`）。
- データ層: `data/`（`entity/`, `dao/`, `AppDatabase.kt`, `TaskRepository.kt`）。
- リソース: `app/src/main/res/`、マニフェスト: `app/src/main/AndroidManifest.xml`。
- テスト: 単体 `app/src/test/`、計測 `app/src/androidTest/`。
- Room スキーマ: `app/schemas/...`（DB 変更時に整合性維持）。

## ビルド・実行・テスト
- `./gradlew assembleDebug`: デバッグ APK を生成。
- `./gradlew installDebug`: 接続デバイス/エミュレータへインストール。
- `./gradlew testDebugUnitTest`: JVM 単体テストを実行。
- `./gradlew connectedDebugAndroidTest`: 計測テストを実行（要デバイス）。
- `./gradlew lint`: Android Lint 実行・レポート生成。
- `./gradlew clean`: ビルド成果物を削除。
  - Windows は `gradlew.bat` を使用（例: `gradlew.bat build`）。

## コーディング規約・命名
- 言語: Kotlin。インデント 4 スペース、公式スタイル（Android Studio 既定）。
- 命名: クラス/オブジェクトは PascalCase、関数/プロパティは camelCase、パッケージは小文字。
- ファイル例: `MainActivity.kt`, `TaskViewModel.kt`, `GoalDao.kt`, `TaskEntity.kt`, `TaskRepository.kt`。
- フォーマット: Android Studio の Reformat/Optimize Imports を適用。Lint 警告を放置しない。

## テスト指針
- フレームワーク: JUnit（例: `ExampleUnitTest.kt`, 計測は `ExampleInstrumentedTest.kt`）。
- 命名: `XxxTest.kt` とし対象クラスと同パッケージに配置。
- カバレッジ: ビジネスロジック（Repository/DAO/ViewModel）の主要経路を優先。
- 実行: 上記 Gradle タスク、計測はエミュレータ/実機必須。

## コミット / PR ガイド
- コミット: Conventional Commits を推奨（例: `feat: ...`, `fix: ...`, `refactor: ...`）。履歴にも準拠例あり。
- PR: 目的/変更点/テスト結果を明記、関連 Issue をリンク。UI 変更はスクリーンショット添付。
- 小さく頻繁に提出し、1 PR = 1 トピックを心掛ける。

## アーキテクチャ & 運用メモ
- 構成: MVVM（`ViewModel`）+ Repository + Room + Jetpack Compose。
- DB 変更時は `version`/`migrations` 更新と `app/schemas` の整合を確認。
- 機密情報は `local.properties`/環境変数に置き、リポジトリへコミットしない。

