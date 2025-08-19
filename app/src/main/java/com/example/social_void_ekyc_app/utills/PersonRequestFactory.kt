package com.example.social_void_ekyc_app.util

import com.example.social_void_ekyc_app.data.model.ThaiIdCardData
import com.example.social_void_ekyc_app.remote.dto.PersonCreateReq
import com.example.social_void_ekyc_app.remote.dto.PersonVerifyReq
import com.example.social_void_ekyc_app.remote.dto.SocialDto

object PersonRequestFactory {

    private val TH_TITLES = setOf("นาย", "นาง", "นางสาว", "เด็กชาย", "เด็กหญิง")
    private val EN_TITLES = setOf("Mr.", "Mrs.", "Ms.", "Miss", "Mr", "Mrs", "Ms")

    fun splitThaiName(full: String): Pair<String, String> {
        val tokens = full.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
        val core = tokens.dropWhile { TH_TITLES.contains(it) }
        return when {
            core.isEmpty() -> "" to ""
            core.size == 1 -> core[0] to ""
            else -> core.first() to core.last()
        }
    }

    fun splitEnName(full: String): Pair<String, String> {
        val tokens = full.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
        val core = tokens.dropWhile { EN_TITLES.contains(it) }
        return when {
            core.isEmpty() -> "" to ""
            core.size == 1 -> core[0] to ""
            else -> core.first() to core.last()
        }
    }

    /** ปั้น req สำหรับ PROMPTPAY */
    fun makePromptPayReq(
        card: ThaiIdCardData,
        loginPhone: String,
        promptPayPhone: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): PersonCreateReq {
        val (firstTh, lastTh) = splitThaiName(card.thName)
        val (firstEn, lastEn) = splitEnName(card.enName)
        return PersonCreateReq(
            id = card.cid,
            firstname_th = firstTh,
            lastname_th = lastTh,
            firstname_en = firstEn,
            lastname_en = lastEn,
            phonenumber = loginPhone,
            social = SocialDto(),
            type = "PROMPTPAY",
            PROMPTPAY_NUMBER = promptPayPhone,
            BANK_NAME = "",
            BANK_ACCOUNT_NUMBER = "",
            latitude = latitude,
            longitude = longitude
        )
    }

    /** ปั้น req สำหรับบัญชีธนาคาร */
    fun makeBankReq(
        card: ThaiIdCardData,
        loginPhone: String,
        bankCode: String,
        accountNo: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): PersonCreateReq {
        val (firstTh, lastTh) = splitThaiName(card.thName)
        val (firstEn, lastEn) = splitEnName(card.enName)
        return PersonCreateReq(
            id = card.cid,
            firstname_th = firstTh,
            lastname_th = lastTh,
            firstname_en = firstEn,
            lastname_en = lastEn,
            phonenumber = loginPhone,
            social = SocialDto(),
            type = "BANK_ACCOUNT",
            PROMPTPAY_NUMBER = "",
            BANK_NAME = bankCode,
            BANK_ACCOUNT_NUMBER = accountNo,
            latitude = latitude,
            longitude = longitude
        )
    }

    fun makeVerifyReq(card: ThaiIdCardData): PersonVerifyReq {
        val (firstTh, lastTh) = splitThaiName(card.thName)
        val (firstEn, lastEn) = splitEnName(card.enName)
        return PersonVerifyReq(
            id = card.cid,
            firstname_th = firstTh,
            lastname_th = lastTh,
            firstname_en = firstEn,
            lastname_en = lastEn
        )
    }

}
