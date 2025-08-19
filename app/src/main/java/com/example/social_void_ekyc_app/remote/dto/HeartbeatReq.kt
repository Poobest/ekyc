package com.example.social_void_ekyc_app.remote.dto

import com.google.gson.annotations.SerializedName

data class HeartbeatReq(
    @SerializedName("phonenumber") val phonenumber: String,
    @SerializedName("latitude") val latitude: Double?,
    // Backend ระบุเป็น "longtitude" (สะกดตามที่ให้มา)
    @SerializedName("longtitude") val longitude: Double?
)

data class BasicResponse(
    val message: String?,
    val success: Boolean
)