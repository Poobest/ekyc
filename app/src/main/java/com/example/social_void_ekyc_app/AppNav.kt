package com.example.social_void_ekyc_app

import AppViewModel
import android.os.Build
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.social_void_ekyc_app.screen.CreatePinScreen
import com.example.social_void_ekyc_app.screen.EkycScreen.EkycResultScreen
import com.example.social_void_ekyc_app.screen.EnterPinScreen
import com.example.social_void_ekyc_app.screen.HomeScreen
import com.example.social_void_ekyc_app.screen.LoginScreen
import com.example.social_void_ekyc_app.screen.VerificationResultScreen
import com.example.social_void_ekyc_app.ui.screens.EkycWaitScreen
import com.example.social_void_ekyc_app.viewmodel.EkycReaderState
import com.example.social_void_ekyc_app.viewmodel.EkycViewModel

import android.widget.Toast
import androidx.annotation.RequiresExtension
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.social_void_ekyc_app.data.model.SessionStore
import com.example.social_void_ekyc_app.viewmodel.EkycUiEvent
import kotlinx.coroutines.delay

import com.example.social_void_ekyc_app.data.model.ThaiIdCardData
import com.example.social_void_ekyc_app.screen.SplashScreen
import com.example.social_void_ekyc_app.utills.JwtUtils
import com.example.social_void_ekyc_app.utills.Prefs

sealed class Route(val path: String) {

    data object Splash : Route("splash")
    data object Login : Route("login")
    data object CreatePin : Route("create_pin")
    data object EnterPin : Route("enter_pin")
    data object Home : Route("home")
    data object EKycWait : Route("ekyc_wait")
    data object EKycResult : Route("ekyc_result")

    object CheckWait : Route("check_wait")
    data object VerificationResult : Route("verification-result")
}

@RequiresExtension(extension = Build.VERSION_CODES.S, version = 7)
@Composable
fun AppNav(appVm: AppViewModel, nav: NavHostController = rememberNavController()) {
    val ui by appVm.ui.collectAsState()
    val ctx = LocalContext.current

    // สร้าง EkycViewModel ที่ scope ระดับ AppNav เพื่อให้ใช้ร่วมกันได้
    val ekycViewModel: EkycViewModel = viewModel()

    NavHost(navController = nav, startDestination = Route.Splash.path) {


        composable(Route.Splash.path) {
            SplashScreen()
            androidx.compose.runtime.LaunchedEffect(Unit) {
                val storedJwt = Prefs.getJwt(ctx)
                val storedPhone = Prefs.getPhone(ctx)
                if (!storedJwt.isNullOrBlank() && !JwtUtils.isExpired(storedJwt)) {
                    // เติม SessionStore เพื่อให้ flow เดิมทำงานต่อได้
                    SessionStore.jwt = storedJwt
                    SessionStore.phoneNumber = storedPhone
                    nav.navigate(Route.EnterPin.path) { popUpTo(0) }
                } else {
                    nav.navigate(Route.Login.path) { popUpTo(0) }
                }
            }
        }



        composable(Route.Login.path) {
            LoginScreen(
                ui = ui,
                onLogin = { u, p ->
                    appVm.login(u, p) { res ->
                        when (res) {
                            is LoginResult.Success -> {
                                Prefs.saveJwt(ctx, SessionStore.jwt)
                                Prefs.savePhone(ctx, u)

                                if (res.firstLogin) {
                                    nav.navigate(Route.CreatePin.path) { popUpTo(0) }
                                } else {
                                    nav.navigate(Route.EnterPin.path) { popUpTo(0) }
                                }
                            }

                            is LoginResult.Failure -> appVm.showToast(res.message)
                        }
                    }
                }
            )
        }

        composable(Route.CreatePin.path) {
            CreatePinScreen(
                onSubmit = { pin ->
                    appVm.createPin(pin) { ok ->
                        if (ok) nav.navigate(Route.Home.path) {
                            popUpTo(0)
                            launchSingleTop = true
                        }
                    }
                },
                onBack = { nav.popBackStack() }
            )
        }

        composable(Route.EnterPin.path) {
            val ui = appVm.ui.collectAsState().value
            EnterPinScreen(
                errorText = ui.toast,
                loading = ui.loading,
                onSubmit = { pin ->
                    appVm.verifyPin(pin) { ok ->
                        if (ok) {
                            nav.navigate(Route.Home.path) {
                                popUpTo(0); launchSingleTop = true
                            }
                        }
                    }
                },
                onForgot = { /* TODO */ },
                onBack = { nav.popBackStack() }
            )
        }

        composable(Route.Home.path) {
            val ctx = LocalContext.current
            HomeScreen(
                onClickEKyc = { nav.navigate(Route.EKycWait.path) },
                onClickCheckStatus = { nav.navigate(Route.CheckWait.path) },
                onLogout = {
                    // ล้างข้อมูล session/prefs แล้วกลับหน้า Login
                    Prefs.clear(ctx)
                    SessionStore.clear()
                    nav.navigate(Route.Login.path) {
                        popUpTo(0)           // ล้าง back stack
                        launchSingleTop = true
                    }
                }
            )
        }

        // eKYC: Waiting/Reading
        composable(
            route = "${Route.EKycWait.path}?fromVerify={fromVerify}",
            arguments = listOf(
                navArgument("fromVerify") {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )) { navBackStackEntry ->
            val fromVerify = navBackStackEntry.arguments?.getBoolean("fromVerify") ?: false
            val ekycState by ekycViewModel.state.collectAsState()
            val context = LocalContext.current


            LaunchedEffect(Unit) {
                ekycViewModel.resetCardUsageConditional(fromVerify)
            }

            // รีเซ็ต card usage เมื่อกลับมาจากหน้าอื่น (เช่น หน้า verify)
            LaunchedEffect(Unit) {
                if (fromVerify) {
                    Log.d("AppNav", "กลับจาก VerificationResult - set card as used")
                    ekycViewModel.setCardAsUsed()
                } else {
                    Log.d("AppNav", "เข้าหน้าปกติ - reset card usage")
                    ekycViewModel.resetCardUsage()
                }
            }

            // Handle UI events (Toasts)
            LaunchedEffect(Unit) {
                ekycViewModel.events.collect { event ->
                    when (event) {
                        is EkycUiEvent.Toast -> {
                            Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }

            // Navigate to result when card reading is successful
            LaunchedEffect(ekycState) {
                Log.d("AppNav", "EkycWait - Current state: ${ekycState::class.simpleName}")

                if (ekycState is EkycReaderState.Success) {
                    Log.d("AppNav", "Card read success, navigating to result")
                    try {
                        nav.navigate(Route.EKycResult.path)
                    } catch (e: Exception) {
                        Log.e("AppNav", "Navigation error", e)
//                        Toast.makeText(context, "เกิดข้อผิดพลาดในการนำทาง", Toast.LENGTH_LONG).show()
                    }
                }
            }

            EkycWaitScreen(
                title = "eKYC Verification",
                ekycViewModel = ekycViewModel,
                onBack = {
                    // รีเซ็ต card usage เมื่อออกจากหน้า
                    ekycViewModel.resetCardUsage()
                    nav.popBackStack()
                },
                onCardReadSuccess = { cardData: ThaiIdCardData ->
                    // Navigation จะถูกจัดการใน LaunchedEffect ข้างบน
                    Log.d("AppNav", "onCardReadSuccess called with: ${cardData.thName}")
                }
            )
        }


        // eKYC: Result
        composable(Route.EKycResult.path) {
            val ekyc = appVm.ekyc.collectAsState().value
            val ekycState by ekycViewModel.state.collectAsState()
            val context = LocalContext.current

            LaunchedEffect(Unit) {
                appVm.resetEkycState()
            }

            LaunchedEffect(ekycState) {
                Log.d("AppNav", "EkycResult - Current state: ${ekycState::class.simpleName}")
            }

            // เช็คว่ามีข้อมูลบัตรจาก EkycViewModel หรือไม่
            when (val currentState = ekycState) {
                is EkycReaderState.Success -> {
                    val cardData = currentState.cardData

                    EkycResultScreen(
                        cardData = cardData,
                        state = ekyc,
                        onConfirm = { req -> appVm.createPerson(req) },
                        onClose = {
                            ekycViewModel.clearError()
                            nav.navigate(Route.Home.path) {
                                popUpTo(0)
                                launchSingleTop = true
                            }
                        },
                        onSimRemoveCard = {
                            ekycViewModel.simulateRemoveCard()
                            nav.navigate(Route.EKycWait.path) {
                                popUpTo(Route.EKycResult.path) {
                                    inclusive = true
                                }
                            }
                        },
                        onNavigateToResult = { isSuccess ->
                            nav.navigate("${Route.VerificationResult.path}/$isSuccess?from=ekyc") {
                                popUpTo(Route.EKycResult.path) {
                                    inclusive = true
                                }
                            }
                        }
                    )
                }

                is EkycReaderState.Error -> {
                    // Toast error message
                    LaunchedEffect(currentState.message) {
                        Toast.makeText(
                            context,
                            "เกิดข้อผิดพลาด: ${currentState.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                    // กลับไปหน้า EkycWait เมื่อเกิด error
                    LaunchedEffect(Unit) {
                        delay(2000) // รอให้ user อ่าน toast
                        nav.navigate(Route.EKycWait.path) {
                            popUpTo(Route.EKycResult.path) {
                                inclusive = true
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = Color.Red
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "เกิดข้อผิดพลาด",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = currentState.message,
                                fontSize = 14.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                else -> {
                    // ถ้าไม่มีข้อมูลบัตร ให้กลับไปหน้า EkycWait
                    LaunchedEffect(Unit) {
                        Log.w(
                            "AppNav",
                            "No card data found, state: ${currentState::class.simpleName}"
                        )
                        Toast.makeText(
                            context,
                            "ไม่พบข้อมูลบัตร กลับไปหน้าอ่านบัตร",
                            Toast.LENGTH_SHORT
                        ).show()
                        nav.navigate(Route.EKycWait.path) {
                            popUpTo(Route.EKycResult.path) {
                                inclusive = true
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "กำลังตรวจสอบข้อมูลบัตร...",
                                fontSize = 14.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }
        }

        composable(Route.CheckWait.path) {
            EkycWaitScreen(
                title = "Check Status",
                onBack = { nav.popBackStack() },
                onCardReadSuccess = { cardData ->
                    // อ่านบัตรสำเร็จ -> verify ทันที
                    appVm.verifyPersonFromCard(cardData) { isOk ->
                        nav.navigate("${Route.VerificationResult.path}/$isOk?from=check") {
                            popUpTo(Route.Home.path)
                        }
                    }
                }
            )
        }

        // VerificationResult
        composable(
            "${Route.VerificationResult.path}/{isSuccess}?from={from}", arguments = listOf(
            navArgument("isSuccess") { type = NavType.BoolType },
            navArgument("from") { type = NavType.StringType; defaultValue = "ekyc" }
        )
        ) { backStackEntry ->
            val isSuccess = backStackEntry.arguments?.getBoolean("isSuccess") ?: false
            val from = backStackEntry.arguments?.getString("from") ?: "ekyc"
            val goRoute = if (from == "check") Route.CheckWait.path else Route.EKycWait.path


            val ekycState = appVm.ekyc.collectAsState().value


            VerificationResultScreen(
                isSuccess = isSuccess,
                message = ekycState.saveMessage,
                onRetryVerification = {
                    appVm.resetEkycState()
                    nav.navigate(goRoute) { popUpTo(Route.Home.path) }
                },
                onStartNewSession = {
                    appVm.resetEkycState()
                    nav.navigate(goRoute) { popUpTo(Route.Home.path) }
                },
                onBackToHome = {
                    appVm.resetEkycState()
                    nav.navigate(Route.Home.path) { popUpTo(0); launchSingleTop = true }
                }
            )
        }
    }
}