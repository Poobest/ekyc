package com.example.social_void_ekyc_app.data.model

data class LoginRequest(val username: String, val password: String)

data class LoginResponse(
    val success: Boolean,
    val firstLogin: Boolean? = null,
    val jwt: String? = null,
    val error: String? = null
)

// A very tiny in-memory store for demo
object SessionStore {
    var jwt: String? = null
    var hasPinForUser: Boolean? = null
    private var savedPin: String? = null

    var phoneNumber: String? = null

    fun setPin(pin: String) { savedPin = pin; hasPinForUser = true }
    fun verifyPin(pin: String): Boolean = savedPin == pin
    fun clear() { jwt = null; hasPinForUser = null; savedPin = null }

}