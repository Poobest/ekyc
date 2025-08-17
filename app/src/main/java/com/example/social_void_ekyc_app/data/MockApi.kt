package com.example.social_void_ekyc_app.data

import android.util.Log
import com.example.social_void_ekyc_app.data.model.IdCard
import com.example.social_void_ekyc_app.data.model.LoginRequest
import com.example.social_void_ekyc_app.data.model.LoginResponse
import com.example.social_void_ekyc_app.data.model.PayoutMethod
import com.example.social_void_ekyc_app.data.model.SaveResponse
import com.example.social_void_ekyc_app.data.model.SessionStore
import com.example.social_void_ekyc_app.data.model.ThaiIdCardData
import kotlinx.coroutines.delay

class MockApi {
    /**
     * Mock login rules:
     * - username: supervisor, password: 1234 => success & firstLogin=false
     * - username: newuser,     password: 1234 => success & firstLogin=true
     * - otherwise => fail
     */
    val TAG = "AUTH REPOSITORY"
    suspend fun login(req: LoginRequest): LoginResponse {
        delay(600)
        Log.d(TAG, "login: " + req.password + " " + req.username)
        return when {
            req.username == "test" && req.password == "test" -> LoginResponse(true, firstLogin = false, jwt = "jwt.supervisor.abc")
            req.username == "newuser" && req.password == "1234" -> LoginResponse(true, firstLogin = true, jwt = "jwt.new.abc")
            else -> LoginResponse(false, error = "Invalid username or password")
        }
    }

    suspend fun updatePin(jwt: String, pin: String): Boolean {
        delay(400)
        return jwt.startsWith("jwt.") && pin.length == 6
    }

    suspend fun verifyPin(jwt: String, pin: String): Boolean {
        delay(300)
        return jwt.startsWith("jwt.") && SessionStore.verifyPin(pin)
    }

    // ---- eKYC ----

    suspend fun readCard(): IdCard {
        delay(1000)
        // สุ่ม fail 20% เพื่อทดสอบ UX แจ้งเตือน
        if ((0..4).random() == 0) throw Exception("อ่านบัตรไม่สำเร็จ กรุณาลองอีกครั้ง")
        return IdCard(
            fullName = "test",
            dob = "test",
            idNumber = "test",
            address = "test",
            nationality = "test"
        )
    }

    suspend fun savePayout(jwt: String, method: PayoutMethod): SaveResponse {
        delay(700)
        val fail = when (method) {
            is PayoutMethod.PromptPay -> method.phone.endsWith('0')
            is PayoutMethod.Bank -> method.accountNo.endsWith('0')
        }
        return if (jwt.startsWith("jwt.") && !fail)
            SaveResponse(true, "Saved")
        else
            SaveResponse(false, "Save failed")
    }
}
