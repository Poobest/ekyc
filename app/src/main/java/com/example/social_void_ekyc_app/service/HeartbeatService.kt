package com.example.social_void_ekyc_app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ContentValues.TAG
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.social_void_ekyc_app.R
import com.example.social_void_ekyc_app.remote.dto.HeartbeatReq
import com.example.social_void_ekyc_app.utills.LocationUtils
import com.example.social_void_ekyc_app.utills.Prefs
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
class HeartbeatService : Service() {

    companion object {
        private const val CHANNEL_ID = "heartbeat_channel"
        private const val NOTI_ID = 101
        private const val INTERVAL_MS = 30 * 60 * 1000L // 30 นาที

        fun start(ctx: Context) {
            val i = Intent(ctx, HeartbeatService::class.java)
            androidx.core.content.ContextCompat.startForegroundService(ctx, i)
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, HeartbeatService::class.java))
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val api: ApiService by lazy {
        val BASE_URL = "http://192.168.100.15:3000"
        val client = OkHttpClient.Builder()
            .readTimeout(15, TimeUnit.SECONDS)
            .connectTimeout(10, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .client(client)
            .build()
            .create(ApiService::class.java)
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTI_ID, buildNotification("Preparing heartbeat..."))

        scope.launch {
            while (isActive) {
                try {
                    val phone = Prefs.getPhone(applicationContext) ?: ""
                    val loc = LocationUtils.currentLatLng(applicationContext)
                    val lat = loc?.latitude
                    val lon = loc?.longitude


                  Log.d(TAG, "beat -> $phone @ $lat,$lon")

                    // เรียก API
                    api.heartbeat(HeartbeatReq(
                        phonenumber = phone,
                        latitude = lat,
                        longitude = lon
                    ))
                    // อัปเดตข้อความแจ้งเตือนเบา ๆ
//                    updateNotification("Last sent • $phone • ${lat ?: "-"}, ${lon ?: "-"}")
                } catch (_: Throwable) {
//                    updateNotification("Last send error")
                } finally {
                    delay(INTERVAL_MS)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy: service stopped")
        scope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Heartbeat", NotificationManager.IMPORTANCE_MIN)
            )
        }
    }

    private fun buildNotification(text: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("eKYC Heartbeat")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun updateNotification(text: String) {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .notify(NOTI_ID, buildNotification(text))
    }
}