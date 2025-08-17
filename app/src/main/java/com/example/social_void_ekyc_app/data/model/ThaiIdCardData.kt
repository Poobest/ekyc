package com.example.social_void_ekyc_app.data.model

import android.os.Build
import androidx.annotation.RequiresApi
import kotlinx.serialization.Serializable

/**
 * Data class สำหรับเก็บข้อมูลจากบัตรประชาชนไทย
 */
@Serializable
data class ThaiIdCardData(
    val cid: String,                    // เลขบัตรประชาชน 13 หลัก
    val thName: String,                 // ชื่อ-สกุลภาษาไทย
    val enName: String,                 // ชื่อ-สกุลภาษาอังกฤษ
    val birth: String,                  // วันเกิด (YYYYMMDD)
    val issuer: String,                 // หน่วยงานที่ออกบัตร
    val issueDate: String,              // วันออกบัตร (YYYYMMDD)
    val expireDate: String,             // วันหมดอายุ (YYYYMMDD)
    val photoJpeg: ByteArray? = null    // รูปถ่าย (JPEG format)
) {
    // Override equals เพราะมี ByteArray
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ThaiIdCardData

        if (cid != other.cid) return false
        if (thName != other.thName) return false
        if (enName != other.enName) return false
        if (birth != other.birth) return false
        if (issuer != other.issuer) return false
        if (issueDate != other.issueDate) return false
        if (expireDate != other.expireDate) return false
        if (photoJpeg != null) {
            if (other.photoJpeg == null) return false
            if (!photoJpeg.contentEquals(other.photoJpeg)) return false
        } else if (other.photoJpeg != null) return false

        return true
    }

    // Override hashCode เพราะมี ByteArray
    override fun hashCode(): Int {
        var result = cid.hashCode()
        result = 31 * result + thName.hashCode()
        result = 31 * result + enName.hashCode()
        result = 31 * result + birth.hashCode()
        result = 31 * result + issuer.hashCode()
        result = 31 * result + issueDate.hashCode()
        result = 31 * result + expireDate.hashCode()
        result = 31 * result + (photoJpeg?.contentHashCode() ?: 0)
        return result
    }

    /**
     * แปลงวันเกิดจาก YYYYMMDD เป็น DD/MM/YYYY
     */
    fun getFormattedBirthDate(): String {
        return if (birth.length == 8) {
            "${birth.substring(6, 8)}/${birth.substring(4, 6)}/${birth.substring(0, 4)}"
        } else {
            birth
        }
    }

    /**
     * แปลงวันออกบัตรจาก YYYYMMDD เป็น DD/MM/YYYY
     */
    fun getFormattedIssueDate(): String {
        return if (issueDate.length == 8) {
            "${issueDate.substring(6, 8)}/${issueDate.substring(4, 6)}/${issueDate.substring(0, 4)}"
        } else {
            issueDate
        }
    }

    /**
     * แปลงวันหมดอายุจาก YYYYMMDD เป็น DD/MM/YYYY
     */
    fun getFormattedExpireDate(): String {
        return if (expireDate.length == 8) {
            "${expireDate.substring(6, 8)}/${expireDate.substring(4, 6)}/${expireDate.substring(0, 4)}"
        } else {
            expireDate
        }
    }

    /**
     * เช็คว่าบัตรหมดอายุแล้วหรือไม่
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun isExpired(): Boolean {
        return try {
            val today = java.time.LocalDate.now()
            val expiry = java.time.LocalDate.parse(
                expireDate,
                java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd")
            )
            today.isAfter(expiry)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * แปลงเป็น format ที่ AppViewModel ใช้ (CardData)
     */
    fun toCardData(): CardData {
        return CardData(
            fullName = thName,
            dob = getFormattedBirthDate(),
            idNumber = cid,
            address = "", // บัตรประชาชนไม่มีที่อยู่ใน basic data
            nationality = "ไทย"
        )
    }

    companion object {
        /**
         * สร้าง mock data สำหรับทดสอบ
         */
        fun createMockData(): ThaiIdCardData {
            return ThaiIdCardData(
                cid = "1234567890123",
                thName = "นางสาว ทดสอบ ระบบ",
                enName = "Miss Test System",
                birth = "19900101",
                issuer = "สำนักบริการทะเบียน",
                issueDate = "20200101",
                expireDate = "20300101"
            )
        }
    }
}

/**
 * Data class สำหรับใช้ใน AppViewModel (ถ้ามี)
 */
data class CardData(
    val fullName: String,
    val dob: String,
    val idNumber: String,
    val address: String,
    val nationality: String
)