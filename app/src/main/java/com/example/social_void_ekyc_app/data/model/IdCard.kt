package com.example.social_void_ekyc_app.data.model

data class IdCard(
    val fullName: String,
    val dob: String,
    val idNumber: String,
    val address: String,
    val nationality: String
)

sealed class PayoutMethod {
    data class PromptPay(val phone: String) : PayoutMethod()
    data class Bank(val bankCode: String, val accountNo: String) : PayoutMethod()
}

data class SaveResponse(val success: Boolean, val message: String?)

object ThaiBanks {
    val list = listOf(
        "KBANK" to "Kasikorn Bank",
        "KTB"   to "Krungthai Bank",
        "SCB"   to "Siam Commercial Bank",
        "BBL"   to "Bangkok Bank",
        "BAY"   to "Krungsri",
        "TTB"   to "TTB Bank",
        "GSB"   to "Government Savings Bank",
    )
}