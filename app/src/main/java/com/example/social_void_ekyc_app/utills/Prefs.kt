package com.example.social_void_ekyc_app.utills

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

object Prefs {
    private const val FILE = "sv_ekyc_prefs"
    private const val KEY_JWT = "jwt"
    private const val KEY_PHONE = "phone"

    private fun sp(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun saveJwt(ctx: Context, jwt: String?) {
        sp(ctx).edit { putString(KEY_JWT, jwt) }
    }
    fun getJwt(ctx: Context): String? = sp(ctx).getString(KEY_JWT, null)

    fun savePhone(ctx: Context, phone: String?) {
        sp(ctx).edit { putString(KEY_PHONE, phone) }
    }
    fun getPhone(ctx: Context): String? = sp(ctx).getString(KEY_PHONE, null)

    fun clear(ctx: Context) {
        sp(ctx).edit { remove(KEY_JWT); remove(KEY_PHONE) }
    }
}