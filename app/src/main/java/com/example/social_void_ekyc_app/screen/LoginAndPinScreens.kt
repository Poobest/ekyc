package com.example.social_void_ekyc_app.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Create
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import UiState
import androidx.compose.material.icons.filled.KeyboardArrowLeft


@Composable
fun LoginScreen(ui: UiState, onLogin: (String, String) -> Unit) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(Color(0xFFE3F2FD), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBox,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = Color(0xFF2196F3)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "Welcome Back!",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(48.dp))

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username", color = Color(0xFF666666)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF2196F3),
                    unfocusedBorderColor = Color(0xFFE0E0E0),
                    focusedLabelColor = Color(0xFF2196F3),
                    unfocusedLabelColor = Color(0xFF666666)
                ),
                shape = RoundedCornerShape(8.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password", color = Color(0xFF666666)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF2196F3),
                    unfocusedBorderColor = Color(0xFFE0E0E0),
                    focusedLabelColor = Color(0xFF2196F3),
                    unfocusedLabelColor = Color(0xFF666666)
                ),
                shape = RoundedCornerShape(8.dp)
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = { /* TODO */ },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF2196F3))
                ) {
                    Text("Forgot password?", fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { onLogin(username, password) },
                enabled = !ui.loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2196F3),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (ui.loading) "Loading..." else "Login",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (ui.toast != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = ui.toast!!,
                    color = Color(0xFFFF5722),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(text = "Don't have an account? ", color = Color(0xFF666666), fontSize = 14.sp)
                TextButton(
                    onClick = { /* TODO */ },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF2196F3)),
                    contentPadding = PaddingValues(0.dp)
                ) { Text(text = "Sign up", fontSize = 14.sp, fontWeight = FontWeight.Medium) }
            }
        }
    }
}

@Composable
fun CreatePinScreen(onSubmit: (String) -> Unit, onBack: () -> Unit) {
    // step 1: สร้าง, step 2: ยืนยัน
    var step by remember { mutableStateOf(1) }
    var firstPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var resetSignal by remember { mutableStateOf(0) } // ใช้กระตุ้นให้คีย์แพดเคลียร์

    fun handleComplete(pin: String) {
        if (step == 1) {
            firstPin = pin
            step = 2
            error = null
            resetSignal++ // เคลียร์คีย์แพดเพื่อลง PIN ยืนยัน
        } else {
            if (pin == firstPin) {
                // ตรงกัน → ส่งให้ชั้นบนไป call API /auth/setpin
                onSubmit(pin)
            } else {
                // ไม่ตรง → แสดง error และรีเซ็ตกลับไปเริ่มใหม่
                error = "PIN ไม่ตรงกัน กรุณากรอกใหม่ให้เหมือนกันทั้งสองครั้ง"
                firstPin = ""
                step = 1
                resetSignal++
            }
        }
    }

    PinKeypadScreen(
        title = "Create PIN",
        caption = if (step == 1) "Please create your 6-digit PIN." else "Please confirm your 6-digit PIN.",
        showForgot = false,
        onBack = onBack,
        onComplete = ::handleComplete,
        resetSignal = resetSignal,
        footer = {
            if (error != null) {
                Spacer(Modifier.height(12.dp))
                Text(error!!, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            } else if (step == 2) {
                Spacer(Modifier.height(8.dp))
                Text("กรอก PIN เดิมอีกครั้งเพื่อยืนยัน", color = MaterialTheme.colorScheme.primary)
            }
        }
    )
}

@Composable
fun EnterPinScreen(
    onSubmit: (String) -> Unit, onForgot: () -> Unit, onBack: () -> Unit, errorText: String? = null,
    loading: Boolean = false
) {

    var resetTick by remember { mutableStateOf(0) }
    LaunchedEffect(errorText) {
        if (!errorText.isNullOrBlank()) {
            resetTick++              // สั่ง PinKeypadScreen เคลียร์ PIN
        }
    }

    PinKeypadScreen(
        title = "Enter PIN",
        caption = if (loading) "Verifying..." else "Please enter your 6-digit PIN.",
        showForgot = true,
        onBack = onBack,
        onForgot = onForgot,
        onComplete = onSubmit,
        footer = {
            if (!errorText.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = errorText,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
        },
        resetSignal = resetTick,
        enabled = !loading
    )
}

@Composable
private fun PinKeypadScreen(
    title: String,
    caption: String,
    showForgot: Boolean,
    onBack: () -> Unit,
    onComplete: (String) -> Unit,
    onForgot: (() -> Unit)? = null,
    resetSignal: Int = 0,
    footer: (@Composable () -> Unit)? = null,
    enabled: Boolean = true
) {
    var pin by remember { mutableStateOf("") }

    // เมื่อ resetSignal เปลี่ยน → ล้าง PIN
    LaunchedEffect(resetSignal) { pin = "" }

    fun onNumber(n: Int) {
        if (pin.length < 6) {
            pin += n.toString()
            if (pin.length == 6) onComplete(pin)
        }
    }

    fun onBackspace() {
        if (pin.isNotEmpty()) pin = pin.dropLast(1)
    }

    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, start = 16.dp, end = 16.dp, bottom = 0.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            footer?.invoke()

            Text(caption, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            DotsIndicator(count = 6, filled = pin.length)
            Spacer(Modifier.height(24.dp))

            KeypadRow(listOf(1, 2, 3)) { onNumber(it) }
            Spacer(Modifier.height(12.dp))
            KeypadRow(listOf(4, 5, 6)) { onNumber(it) }
            Spacer(Modifier.height(12.dp))
            KeypadRow(listOf(7, 8, 9)) { onNumber(it) }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.size(64.dp))
                NumberKey("0") { onNumber(0) }
                IconButton(onClick = { onBackspace() }, modifier = Modifier.size(64.dp)) {
                    Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Delete")
                }
            }

            if (showForgot) {
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = { onForgot?.invoke() }) { Text("Forgot PIN?") }
            }

        }
    }
}

@Composable
private fun DotsIndicator(count: Int, filled: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { idx ->
            val color =
                if (idx < filled) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun KeypadRow(nums: List<Int>, onClick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        nums.forEach { n -> NumberKey(n.toString()) { onClick(n) } }
    }
}

@Composable
private fun NumberKey(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, shape = CircleShape, modifier = Modifier.size(64.dp)) {
        Text(text, fontSize = 20.sp, textAlign = TextAlign.Center)
    }
}
