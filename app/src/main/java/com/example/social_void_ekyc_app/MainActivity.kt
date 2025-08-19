package com.example.social_void_ekyc_app

import AppViewModel
import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresExtension

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.social_void_ekyc_app.service.HeartbeatService
import com.example.social_void_ekyc_app.ui.theme.AppTheme
import com.example.social_void_ekyc_app.utills.LocationUtils

class MainActivity : ComponentActivity() {

    private val launcher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        // จะได้ callback ทั้งกรณีอนุญาตและไม่อนุญาต
        HeartbeatService.start(this)
    }

    @RequiresExtension(extension = Build.VERSION_CODES.S, version = 7)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                add(Manifest.permission.POST_NOTIFICATIONS)
            // ถ้าต้องการจริง ๆ ค่อยเปิด background
            // add(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
        launcher.launch(perms.toTypedArray())

        // เผื่อกรณีเคยอนุญาตไว้แล้ว → สตาร์ททันที (กัน callback ไม่มา)
        if (LocationUtils.hasPermission(this)) {
            HeartbeatService.start(this)
        }


        setContent {
            AppTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    val appVm: AppViewModel = viewModel()
                    AppNav(appVm = appVm)
                }
            }
        }
    }


    override fun onStart() {
        super.onStart()
        HeartbeatService.start(this)
    }

    override fun onStop() {
        super.onStop()
        HeartbeatService.stop(this)
    }

    override fun onDestroy() {
        super.onDestroy()
         HeartbeatService.stop(this)
    }
}

//@Composable
//fun Greeting(name: String, modifier: Modifier = Modifier) {
//    Text(
//        text = "Hello $name!",
//        modifier = modifier
//    )
//}

//@Preview(showBackground = true)
//@Composable
//fun GreetingPreview() {
//    SocialvoidekycappTheme {
//        Greeting("Android")
//    }
//}