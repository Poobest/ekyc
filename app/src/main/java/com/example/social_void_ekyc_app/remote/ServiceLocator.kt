package com.example.social_void_ekyc_app.remote

object ServiceLocator {
    //TODO: MOCK & API
    private const val USE_MOCK = false // เปลี่ยนเป็น false เมื่อพร้อมต่อ backend จริง
    val api: ApiService by lazy { if (USE_MOCK) MockApiService() else RetrofitProvider.api }
}