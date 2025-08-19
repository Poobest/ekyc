package com.example.social_void_ekyc_app.utills

import android.util.Base64
import org.json.JSONObject
import kotlin.math.max

object JwtUtils {
    /**
     * ตรวจสอบหมดอายุจาก claim "exp" (วินาทีตั้งแต่ epoch)
     * - ถ้าถอดไม่ได้/ไม่มี exp -> ถือว่า "ยังไม่หมดอายุ" (ให้ผ่าน)
     * - leewaySec กันเวลาคลาดเคลื่อนเล็กน้อย
     */
    fun isExpired(jwt: String, leewaySec: Long = 60L): Boolean {
        return try {
            val parts = jwt.split(".")
            if (parts.size < 2) return false
            val payload = String(Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING))
            val exp = JSONObject(payload).optLong("exp", 0L)
            if (exp <= 0L) return false
            val now = System.currentTimeMillis() / 1000
            now >= max(0, exp - leewaySec)
        } catch (_: Throwable) {
            false
        }
    }
}