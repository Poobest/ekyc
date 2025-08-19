package com.example.social_void_ekyc_app.data.repository

import com.example.social_void_ekyc_app.data.MockApiLocal
import com.example.social_void_ekyc_app.data.model.IdCard
import com.example.social_void_ekyc_app.data.model.LoginRequest
import com.example.social_void_ekyc_app.data.model.LoginResponse
import com.example.social_void_ekyc_app.data.model.PayoutMethod
import com.example.social_void_ekyc_app.data.model.SaveResponse
import com.example.social_void_ekyc_app.remote.ApiService
import com.example.social_void_ekyc_app.remote.ServiceLocator
import com.example.social_void_ekyc_app.remote.dto.PersonCreateReq
import com.example.social_void_ekyc_app.remote.dto.SetPinReq
import com.example.social_void_ekyc_app.remote.dto.SignInReq
import com.example.social_void_ekyc_app.remote.dto.SocialDto
import com.example.social_void_ekyc_app.remote.dto.VerifyPinReq

class AuthRepository(private val api: ApiService = ServiceLocator.api) {
    // -------- Auth --------
    suspend fun login(usernameOrPhone: String, password: String): LoginResponse {
        val res = api.signIn(SignInReq(phonenumber = usernameOrPhone, password = password))
        return if (res.success) {
            // map: firstLogin = !setPin, jwt = accessToken
            LoginResponse(
                success = true,
                firstLogin = !res.data.setPin,
                jwt = res.data.accessToken
            )
        } else {
            LoginResponse(success = false, error = res.message)
        }
    }

    suspend fun updatePin(jwt: String, pin: String): Boolean {
        val res = api.setPin("Bearer $jwt", SetPinReq(pin, pin))
        return res.success
    }

    suspend fun verifyPin(jwt: String, pin: String): Boolean {
        val res = api.verifyPin("Bearer $jwt", VerifyPinReq(pin))
        return res.success
    }

    // -------- eKYC / Person --------
    suspend fun readCard(): IdCard = api.readCardDemo()

    /** map จากหน้าผลลัพธ์ไปยัง person/create */
    suspend fun savePayout(jwt: String, method: PayoutMethod): SaveResponse {
        val c = SessionStoreCard.lastCard ?: IdCard(
            fullName = "Unknown", dob = "", idNumber = "0000000000000", address = "", nationality = ""
        )
        val (firstEn, lastEn) = (c.fullName.trim().split(" ").let { it.firstOrNull() to it.drop(1).joinToString(" ") })
        val req = when (method) {
            is PayoutMethod.PromptPay -> PersonCreateReq(
                id = c.idNumber,
                firstname_th = "",
                lastname_th = "",
                firstname_en = firstEn ?: "",
                lastname_en = lastEn,
                phonenumber = method.phone,
                social = SocialDto(),
                type = "PROMPTPAY",
                PROMPTPAY_NUMBER = method.phone,
                BANK_NAME = null,
                BANK_ACCOUNT_NUMBER = null
            )
            is PayoutMethod.Bank -> PersonCreateReq(
                id = c.idNumber,
                firstname_th = "",
                lastname_th = "",
                firstname_en = firstEn ?: "",
                lastname_en = lastEn,
                phonenumber = "",
                social = SocialDto(),
                type = "BANK_ACCOUNT",
                PROMPTPAY_NUMBER = null,
                BANK_NAME = method.bankCode,
                BANK_ACCOUNT_NUMBER = method.accountNo
            )
        }

        val res = api.personCreate("Bearer $jwt", req)
        return SaveResponse(success = res.success, message = res.message)
    }

    suspend fun personVerify(jwt: String): SaveResponse {
        val res = api.personVerify("Bearer $jwt")
        return SaveResponse(success = res.success, message = res.message)
    }
}

/** เก็บบัตรล่าสุดเพื่อประกอบ body create person (mock ช่วย) */
object SessionStoreCard {
    var lastCard: IdCard? = null
}
