package com.example.social_void_ekyc_app.remote.dto


// ---------- General ----------
data class HealthDto(val status: String, val time: String)
data class VersionDto(val version: String)

// ---------- Auth ----------
data class SignInReq(val phonenumber: String, val password: String)
data class SignInRes(
    val message: String,
    val success: Boolean,
    val data: SignInData
)

data class SignInData(
    val accessToken: String,
    val phonenumber: String,
    val setPin: Boolean,
    val updatedAt: String
)

data class MeRes(
    val message: String,
    val success: Boolean,
    val data: MeData
)

data class MeData(
    val phonenumber: String,
    val setPin: Boolean,
    val updateAt: String
)

data class SetPinReq(
    val phonenumber: String,
    val pin: String
)

data class BasicRes(
    val message: String,
    val success: Boolean,
    val data: BasicData?
)

data class BasicData(val id: String, val updatedAt: String? = null, val createdAt: String? = null)

data class VerifyPinReq(
    val phonenumber: String,
    val pincode: String
)

data class VerifyPinRes(
    val message: String,
    val success: Boolean,
    val data: VerifyData? = null,
    val error: String? = null
)

data class VerifyData(val id: String, val status: String, val updatedAt: String)

// ---------- Person ----------
//data class PersonCreateReq(
//    val id: String,
//    val firstname_th: String,
//    val lastname_th: String,
//    val firstname_en: String,
//    val lastname_en: String,
//    val phonenumber: String,
//    val social: SocialDto,
//    val type: String, // PROMPTPAY / BANK_ACCOUNT
//    val PROMPTPAY_NUMBER: String?,
//    val BANK_NAME: String?,
//    val BANK_ACCOUNT_NUMBER: String?,
//    val latitude: Double? = null,
//    val longitude: Double? = null
//)

data class SocialDto(
    val facebook: String = "",
    val instagram: String = "",
    val tiktok: String = "",
    val x: String = ""
)

data class PersonCreateRes(
    val message: String,
    val success: Boolean,
    val data: BasicData?
)

data class PersonVerifyReq(
    val id: String,
    val firstname_th: String,
    val lastname_th: String,
    val firstname_en: String,
    val lastname_en: String
)

data class PersonVerifyData(
    val id: String?,
    val updatedAt: String?
)

data class PersonVerifyRes(
    val message: String,
    val success: Boolean,
    val data: PersonVerifyData? = null,
    val error: String? = null
)