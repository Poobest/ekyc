package com.example.social_void_ekyc_app.service

import com.example.social_void_ekyc_app.data.model.IdCard
import com.example.social_void_ekyc_app.remote.dto.BasicRes
import com.example.social_void_ekyc_app.remote.dto.BasicResponse
import com.example.social_void_ekyc_app.remote.dto.HealthDto
import com.example.social_void_ekyc_app.remote.dto.HeartbeatReq
import com.example.social_void_ekyc_app.remote.dto.MeRes
import com.example.social_void_ekyc_app.remote.dto.PersonCreateReq
import com.example.social_void_ekyc_app.remote.dto.PersonCreateRes
import com.example.social_void_ekyc_app.remote.dto.PersonVerifyReq
import com.example.social_void_ekyc_app.remote.dto.PersonVerifyRes
import com.example.social_void_ekyc_app.remote.dto.SetPinReq
import com.example.social_void_ekyc_app.remote.dto.SignInReq
import com.example.social_void_ekyc_app.remote.dto.SignInRes
import com.example.social_void_ekyc_app.remote.dto.VerifyPinReq
import com.example.social_void_ekyc_app.remote.dto.VerifyPinRes
import com.example.social_void_ekyc_app.remote.dto.VersionDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST


/** API schema (ปรับ path ให้ตรงกับ backend จริงเมื่อพร้อม) */
interface ApiService {
    // ---- Misc
    @GET("health") suspend fun health(): HealthDto
    @GET("version") suspend fun version(): VersionDto

    // ---- Auth
    @POST("auth/signin") suspend fun signIn(@Body body: SignInReq): SignInRes
    @GET("auth/me") suspend fun me(@Header("Authorization") token: String): MeRes

    @POST("auth/setpin")
    suspend fun setPin(
        @Header("Authorization") token: String,
        @Body body: SetPinReq
    ): BasicRes

    @POST("auth/verify")
    suspend fun verifyPin(
        @Header("Authorization") token: String,
        @Body body: VerifyPinReq
    ): VerifyPinRes

    // ---- Person
    @POST("person/create")
    suspend fun personCreate(
        @Header("Authorization") token: String,
        @Body body: PersonCreateReq
    ): PersonCreateRes

    @POST("person/verify")
    suspend fun personVerify(
        @Header("Authorization") token: String,
        @Body body: PersonVerifyReq
    ): PersonVerifyRes

    // (Optional) สำหรับเดโม่เดิมที่อ่านบัตรในแอปเอง
    @GET("ekyc/read") suspend fun readCardDemo(): IdCard

    @POST("heartbeat")
    suspend fun heartbeat(@Body req: HeartbeatReq): BasicResponse
}


data class ApiEnvelope<T>(val success: Boolean, val data: T, val message: String? = null)