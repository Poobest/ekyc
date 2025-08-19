package com.example.social_void_ekyc_app.remote

import com.example.social_void_ekyc_app.service.ApiService
import com.google.gson.GsonBuilder
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit


object RetrofitProvider {
    // TODO เปลี่ยนเป็นของจริง
//    private const val BASE_URL = "http://localhost:3000/"
//    private const val BASE_URL = "http://10.0.2.2:3000"

    private const val BASE_URL = "http://192.168.100.15:3000"





    private val gson = GsonBuilder().setLenient().create()


    private val logging: Interceptor = HttpLoggingInterceptor().apply {
        (this as HttpLoggingInterceptor).level = HttpLoggingInterceptor.Level.BODY
    }


    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(logging)
        .build()


    val api: ApiService = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(ApiService::class.java)
}