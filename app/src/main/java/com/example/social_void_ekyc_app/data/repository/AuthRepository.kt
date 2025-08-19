package com.example.social_void_ekyc_app.data.repository

import android.os.Build
import androidx.annotation.RequiresExtension
import com.example.social_void_ekyc_app.data.MockApiLocal
import com.example.social_void_ekyc_app.data.model.IdCard
import com.example.social_void_ekyc_app.data.model.LoginRequest
import com.example.social_void_ekyc_app.data.model.LoginResponse
import com.example.social_void_ekyc_app.data.model.PayoutMethod
import com.example.social_void_ekyc_app.data.model.SaveResponse
import com.example.social_void_ekyc_app.remote.ApiErrorParser
import com.example.social_void_ekyc_app.remote.ApiService
import com.example.social_void_ekyc_app.remote.ServiceLocator
import com.example.social_void_ekyc_app.remote.dto.PersonCreateReq
import com.example.social_void_ekyc_app.remote.dto.PersonVerifyReq
import com.example.social_void_ekyc_app.remote.dto.PersonVerifyRes
import com.example.social_void_ekyc_app.remote.dto.SetPinReq
import com.example.social_void_ekyc_app.remote.dto.SignInReq
import com.example.social_void_ekyc_app.remote.dto.SocialDto
import com.example.social_void_ekyc_app.remote.dto.VerifyPinReq
import java.io.IOException
import retrofit2.HttpException

class AuthRepository(private val api: ApiService = ServiceLocator.api) {
    data class OpResult(val success: Boolean, val message: String? = null)

    // -------- Auth --------
    @RequiresExtension(extension = Build.VERSION_CODES.S, version = 7)
    suspend fun login(usernameOrPhone: String, password: String): LoginResponse {
        return try {
            val res = api.signIn(SignInReq(phonenumber = usernameOrPhone, password = password))
            if (res.success) {
                // map: firstLogin = !setPin, jwt = accessToken
                LoginResponse(
                    success = true,
                    firstLogin = !res.data.setPin,
                    jwt = res.data.accessToken
                )
            } else {
                LoginResponse(success = false, error = res.message)
            }
        } catch (e: HttpException) {
            // กรณี server ตอบ 401/4xx → แต่ส่ง error กลับไปให้ UI
            val msg = ApiErrorParser.messageFrom(e)
            LoginResponse(success = false, error = msg.ifBlank { "Unauthorized" })
        } catch (e: IOException) {
            // เน็ตหลุด/timeout
            LoginResponse(success = false, error = "Network error: ${e.message ?: "connection problem"}")
        } catch (e: Throwable) {
            LoginResponse(success = false, error = e.message ?: "Unexpected error")
        }
    }

    suspend fun updatePin(jwt: String, phonenumber: String, pin: String): OpResult {
        return try {
            val res = api.setPin("Bearer $jwt", SetPinReq(phonenumber = phonenumber, pin = pin))
            OpResult(success = res.success, message = res.message)
        } catch (e: HttpException) {
            OpResult(false, ApiErrorParser.messageFrom(e))
        } catch (e: IOException) {
            OpResult(false, "Network error: ${e.message ?: "connection problem"}")
        } catch (e: Throwable) {
            OpResult(false, e.message ?: "Unexpected error")
        }
    }

    suspend fun verifyPin(jwt: String?, phone: String, pin: String): OpResult {
        return try {
            val token = jwt?.let { "Bearer $it" } ?: ""   // ถ้าไม่มี jwt ก็ส่ง empty header ไป
            val res = api.verifyPin(token, VerifyPinReq(phonenumber = phone, pincode = pin))
            OpResult(success = res.success, message = res.message)
        } catch (e: HttpException) {
            OpResult(false, ApiErrorParser.messageFrom(e))
        } catch (e: IOException) {
            OpResult(false, "Network error: ${e.message ?: "connection problem"}")
        } catch (e: Throwable) {
            OpResult(false, e.message ?: "Unexpected error")
        }
    }
    // -------- eKYC / Person --------
    suspend fun readCard(): IdCard = api.readCardDemo()

    /** map จากหน้าผลลัพธ์ไปยัง person/create */
    suspend fun savePayout(jwt: String, method: PayoutMethod): SaveResponse {
        return try {
            val c = SessionStoreCard.lastCard ?: IdCard(
                fullName = "Unknown", dob = "", idNumber = "0000000000000", address = "", nationality = ""
            )
            val (firstEn, lastEn) = (c.fullName.trim().split(" ").let { it.firstOrNull() to it.drop(1).joinToString(" ") })

            val req = when (method) {
                is PayoutMethod.PromptPay -> PersonCreateReq(
                    id = c.idNumber,
                    firstname_th = "", lastname_th = "",
                    firstname_en = firstEn ?: "", lastname_en = lastEn,
                    phonenumber = method.phone, social = SocialDto(),
                    type = "PROMPTPAY", PROMPTPAY_NUMBER = method.phone,
                    BANK_NAME = null, BANK_ACCOUNT_NUMBER = null
                )
                is PayoutMethod.Bank -> PersonCreateReq(
                    id = c.idNumber,
                    firstname_th = "", lastname_th = "",
                    firstname_en = firstEn ?: "", lastname_en = lastEn,
                    phonenumber = "", social = SocialDto(),
                    type = "BANK_ACCOUNT", PROMPTPAY_NUMBER = null,
                    BANK_NAME = method.bankCode, BANK_ACCOUNT_NUMBER = method.accountNo
                )
            }

            val res = api.personCreate("Bearer $jwt", req)
            SaveResponse(success = res.success, message = res.message)
        } catch (e: HttpException) {
            SaveResponse(false, ApiErrorParser.messageFrom(e))
        } catch (e: IOException) {
            SaveResponse(false, "Network error: ${e.message ?: "connection problem"}")
        } catch (e: Throwable) {
            SaveResponse(false, e.message ?: "Unexpected error")
        }
    }

    suspend fun personVerify(jwt: String, req: PersonVerifyReq): SaveResponse {
        return try {
            val res: PersonVerifyRes = api.personVerify("Bearer $jwt", req)
            SaveResponse(success = res.success, message = res.message)
        } catch (e: HttpException) {
            SaveResponse(false, ApiErrorParser.messageFrom(e))
        } catch (e: IOException) {
            SaveResponse(false, "Network error: ${e.message ?: "connection problem"}")
        } catch (e: Throwable) {
            SaveResponse(false, e.message ?: "Unexpected error")
        }
    }
    suspend fun personCreate(jwt: String, req: PersonCreateReq): SaveResponse {
        return try {
            val res = api.personCreate("Bearer $jwt", req)
            SaveResponse(success = res.success, message = res.message)
        } catch (e: HttpException) {
            SaveResponse(false, ApiErrorParser.messageFrom(e))
        } catch (e: IOException) {
            SaveResponse(false, "Network error: ${e.message ?: "connection problem"}")
        } catch (e: Throwable) {
            SaveResponse(false, e.message ?: "Unexpected error")
        }
    }
}

/** เก็บบัตรล่าสุดเพื่อประกอบ body create person (mock ช่วย) */
object SessionStoreCard {
    var lastCard: IdCard? = null
}
