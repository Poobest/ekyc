package com.example.social_void_ekyc_app.data.model

import android.os.Build
import androidx.annotation.RequiresApi

data class ThaiIdCardData(
    val cid: String,                    // เลขบัตรประชาชน 13 หลัก
    val thName: String,                 // ชื่อ-สกุลภาษาไทย
    val enName: String,                 // ชื่อ-สกุลภาษาอังกฤษ
    val birth: String,                  // วันเกิด (YYYYMMDD)
    val issuer: String,                 // หน่วยงานที่ออกบัตร
    val issueDate: String,              // วันออกบัตร (YYYYMMDD)
    val expireDate: String,             // วันหมดอายุ (YYYYMMDD)
    val photoJpeg: ByteArray? = null,   // รูปถ่าย (JPEG format)
    val address: String? = null         // ที่อยู่ (ถ้าต้องการ)
) {
    // สำหรับ debug และ comparison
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
        if (address != other.address) return false

        return true
    }

    override fun hashCode(): Int {
        var result = cid.hashCode()
        result = 31 * result + thName.hashCode()
        result = 31 * result + enName.hashCode()
        result = 31 * result + birth.hashCode()
        result = 31 * result + issuer.hashCode()
        result = 31 * result + issueDate.hashCode()
        result = 31 * result + expireDate.hashCode()
        result = 31 * result + (photoJpeg?.contentHashCode() ?: 0)
        result = 31 * result + (address?.hashCode() ?: 0)
        return result
    }

    // Helper functions
    fun getBirthDateFormatted(): String {
        return formatThaiDate(birth)
    }

    fun getIssueDateFormatted(): String {
        return formatThaiDate(issueDate)
    }

    fun getExpireDateFormatted(): String {
        return formatThaiDate(expireDate)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun isExpired(): Boolean {
        val today = java.time.LocalDate.now()
        val expiry = try {
            java.time.LocalDate.parse(expireDate, java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"))
        } catch (e: Exception) {
            return false
        }
        return today.isAfter(expiry)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun getAge(): Int {
        val today = java.time.LocalDate.now()
        val birthDate = try {
            java.time.LocalDate.parse(birth, java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"))
        } catch (e: Exception) {
            return 0
        }
        return java.time.Period.between(birthDate, today).years
    }

    private fun formatThaiDate(dateString: String): String {
        return if (dateString.length == 8) {
            val year = dateString.substring(0, 4)
            val month = dateString.substring(4, 6)
            val day = dateString.substring(6, 8)
            "$day/$month/$year"
        } else {
            dateString
        }
    }
}