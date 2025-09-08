package com.motarikegi.goalswipe.analytics

/**
 * イベントスキーマ(JSON)と匿名化ポリシー
 * - 個人特定子(ユーザー名/メール/生デバイスID)は送信しない
 * - deviceId/userIdはSHA-256(pepper+salt)ハッシュ
 * - 位置情報/連絡先などPIIは収集しない
 * - 画面文言はキー化し、自由入力は100文字以内にクリップ
 */
object EventSchemaJson {
    val schema: String = run {
        val s = StringBuilder()
        s.append("{")
        s.append("\n  \"$schema\": \"https://example.com/goal-swipe/analytics.schema.json\",")
        s.append("\n  \"title\": \"GoalSwipe Analytics Event\",")
        s.append("\n  \"type\": \"object\",")
        s.append("\n  \"properties\": {")
        s.append("\n    \"event_id\": {\"type\":\"string\"},")
        s.append("\n    \"ts\": {\"type\":\"integer\"},")
        s.append("\n    \"type\": {\"type\":\"string\"},")
        s.append("\n    \"session_id\": {\"type\":\"string\"},")
        s.append("\n    \"device_hash\": {\"type\":\"string\"},")
        s.append("\n    \"user_hash\": {\"type\":\"string\"},")
        s.append("\n    \"app_version\": {\"type\":\"string\"},")
        s.append("\n    \"locale\": {\"type\":\"string\"},")
        s.append("\n    \"properties\": {\"type\":\"object\"}")
        s.append("\n  },")
        s.append("\n  \"required\": [\"event_id\",\"ts\",\"type\",\"session_id\",\"device_hash\",\"app_version\"]")
        s.append("\n}")
        s.toString()
    }
}

object HashingPolicy {
    fun hash(input: String, pepper: String = "ppr", salt: String): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        val bytes = (pepper + input + salt).toByteArray()
        return md.digest(bytes).joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
    }
}
