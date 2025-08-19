package com.example.social_void_ekyc_app.remote

import com.google.gson.JsonParser
import retrofit2.HttpException

object ApiErrorParser {
    fun messageFrom(e: HttpException): String {
        val raw = e.response()?.errorBody()?.string()
        if (raw.isNullOrBlank()) return "HTTP ${e.code()} ${e.message()}"
        return try {
            val json = JsonParser.parseString(raw).asJsonObject
            when {
                json.has("message") -> json.get("message").asString
                json.has("error") -> json.get("error").asString
                else -> raw
            }
        } catch (_: Throwable) {
            // ไม่ใช่ JSON ก็ส่งข้อความดิบกลับไป
            raw
        }
    }
}