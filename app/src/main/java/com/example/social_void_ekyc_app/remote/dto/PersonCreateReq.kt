package com.example.social_void_ekyc_app.remote.dto

import com.google.gson.annotations.SerializedName

data class PersonCreateReq(
    @SerializedName("id") val id: String,
    @SerializedName("firstname_th") val firstname_th: String,
    @SerializedName("lastname_th") val lastname_th: String,
    @SerializedName("firstname_en") val firstname_en: String,
    @SerializedName("lastname_en") val lastname_en: String,
    @SerializedName("phonenumber") val phonenumber: String,
    @SerializedName("social") val social: SocialDto,
    /** PROMPTPAY หรือ BANK_ACCOUNT */
    @SerializedName("type") val type: String,
    @SerializedName("PROMPTPAY_NUMBER") val PROMPTPAY_NUMBER: String?,
    @SerializedName("BANK_NAME") val BANK_NAME: String?,
    @SerializedName("BANK_ACCOUNT_NUMBER") val BANK_ACCOUNT_NUMBER: String?,
    /** แนบพิกัดได้ (optional) */
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    /** NEW: รูปจากบัตรประชาชน (Base64 JPEG, ไม่มี prefix data:...) */
    @SerializedName("photoImg") val photoImg: String? = null
)

