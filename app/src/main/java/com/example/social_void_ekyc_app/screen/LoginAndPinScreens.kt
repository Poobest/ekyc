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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.social_void_ekyc_app.UiState



@Composable
fun LoginScreen(ui: UiState, onLogin: (String, String) -> Unit) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Shield Icon
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(
                        Color(0xFFE3F2FD),
                        CircleShape
                    ),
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

            // Welcome Text
            Text(
                text = "Welcome Back!",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Username Field
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = {
                    Text(
                        "Username",
                        color = Color(0xFF666666)
                    )
                },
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

            // Password Field
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = {
                    Text(
                        "Password",
                        color = Color(0xFF666666)
                    )
                },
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

            // Forgot Password
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = { /* TODO: forgot flow */ },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = Color(0xFF2196F3)
                    )
                ) {
                    Text(
                        "Forgot password?",
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Login Button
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

            // Error Message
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

            // Sign Up Section
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Don't have an account? ",
                    color = Color(0xFF666666),
                    fontSize = 14.sp
                )
                TextButton(
                    onClick = { /* TODO: Sign up */ },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = Color(0xFF2196F3)
                    ),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = "Sign up",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }


//    Box(
//        Modifier
//            .fillMaxSize()
//            .padding(16.dp)
//            .background(MaterialTheme.colorScheme.background)
//    ) {
//        Card(
//            colors = CardDefaults.cardColors(
//                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
//            ),
//            modifier = Modifier.align(Alignment.Center),
//            shape = RoundedCornerShape(20.dp),
//            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
//        ) {
//            Column(
//                modifier = Modifier.widthIn(max = 360.dp).padding(24.dp),
//                horizontalAlignment = Alignment.CenterHorizontally
//            ) {
//                // Icon circle
//                Box(
//                    modifier = Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
//                    contentAlignment = Alignment.Center
//                ) {
//                    Text("🛡️", fontSize = 24.sp)
//                }
//                Spacer(Modifier.height(16.dp))
//                Text("Welcome Back!", style = MaterialTheme.typography.headlineSmall)
//                Spacer(Modifier.height(16.dp))
//
//                OutlinedTextField(
//                    value = username,
//                    onValueChange = { username = it },
//                    label = { Text("Username") },
//                    singleLine = true,
//                    modifier = Modifier.fillMaxWidth()
//                )
//                Spacer(Modifier.height(8.dp))
//                OutlinedTextField(
//                    value = password,
//                    onValueChange = { password = it },
//                    label = { Text("Password") },
//                    singleLine = true,
//                    visualTransformation = PasswordVisualTransformation(),
//                    modifier = Modifier.fillMaxWidth()
//                )
//
//                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
//                    TextButton(onClick = { /* TODO: forgot flow */ }) {
//                        Text("Forgot password?")
//                    }
//                }
//
//                Button(
//                    onClick = { onLogin(username, password) },
//                    enabled = !ui.loading,
//                    modifier = Modifier.fillMaxWidth().height(44.dp)
//                ) {
//                    Text(if (ui.loading) "Loading..." else "Login")
//                }
//
//                if (ui.toast != null) {
//                    Spacer(Modifier.height(8.dp))
//                    Text(ui.toast!!, color = MaterialTheme.colorScheme.error)
//                }
//
//                Spacer(Modifier.height(12.dp))
//                Row(verticalAlignment = Alignment.CenterVertically) {
//                    Text("Don't have an account? ")
//                    TextButton(onClick = { /* TODO: Sign up */ }) {
//                        Text("Sign up")
//                    }
//                }
//            }
//        }
//    }
}



@Composable
fun CreatePinScreen(onSubmit: (String) -> Unit, onBack: () -> Unit) {
    PinKeypadScreen(
        title = "Create PIN",
        caption = "Please create your 6-digit PIN.",
        showForgot = false,
        onBack = onBack,
        onComplete = onSubmit
    )
}

@Composable
fun EnterPinScreen(onSubmit: (String) -> Unit, onForgot: () -> Unit, onBack: () -> Unit) {
    PinKeypadScreen(
        title = "Enter PIN",
        caption = "Please enter your 6-digit PIN.",
        showForgot = true,
        onBack = onBack,
        onForgot = onForgot,
        onComplete = onSubmit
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
) {
    var pin by remember { mutableStateOf("") }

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
        // Top bar
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, start = 8.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Text(title, style = MaterialTheme.typography.titleMedium)
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(caption, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            DotsIndicator(count = 6, filled = pin.length)
            Spacer(Modifier.height(24.dp))

            // Keypad 1-9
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
                Spacer(Modifier.size(64.dp)) // empty slot to balance grid
                NumberKey("0") { onNumber(0) }
                IconButton(onClick = { onBackspace() }, modifier = Modifier.size(64.dp)) {
                    Icon(Icons.Filled.Create, contentDescription = "Delete")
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
                if (idx < filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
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
    OutlinedButton(
        onClick = onClick,
        shape = CircleShape,
        modifier = Modifier.size(64.dp)
    ) {
        Text(text, fontSize = 20.sp, textAlign = TextAlign.Center)
    }
}