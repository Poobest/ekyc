package com.example.social_void_ekyc_app.data.repository

import com.example.social_void_ekyc_app.data.MockApi
import com.example.social_void_ekyc_app.data.model.IdCard
import com.example.social_void_ekyc_app.data.model.LoginRequest
import com.example.social_void_ekyc_app.data.model.LoginResponse
import com.example.social_void_ekyc_app.data.model.PayoutMethod
import com.example.social_void_ekyc_app.data.model.SaveResponse

class AuthRepository(private val api: MockApi = MockApi()) {
    suspend fun login(username: String, password: String): LoginResponse = api.login(
        LoginRequest(
            username,
            password
        )
    )
    suspend fun updatePin(jwt: String, pin: String): Boolean = api.updatePin(jwt, pin)
    suspend fun verifyPin(jwt: String, pin: String): Boolean = api.verifyPin(jwt, pin)

    suspend fun readCard(): IdCard = api.readCard()
    suspend fun savePayout(jwt: String, method: PayoutMethod): SaveResponse =
        api.savePayout(jwt, method)
}