package com.example.social_void_ekyc_app.screen

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.social_void_ekyc_app.service.HeartbeatService
import com.example.social_void_ekyc_app.utills.Prefs


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onClickEKyc: () -> Unit, onClickCheckStatus: () -> Unit,  onLogout: () -> Unit,   ) {
    val context = LocalContext.current
    var showExit by remember { mutableStateOf(false) }
    var showLogout by remember { mutableStateOf(false) }

    val phone = remember { Prefs.getPhone(context) ?: "" }

    // Intercept system back from Home and show confirm modal
    BackHandler(enabled = true) { showExit = true }

    if (showExit) {
        AlertDialog(
            onDismissRequest = { showExit = false },
            title = { Text("ยืนยันออกจากแอป?") },
            text = { Text("คุณต้องการออกจากแอปหรือไม่") },
            confirmButton = {
                TextButton(onClick = {
                    showExit = false
                    (context as? Activity)?.finish() // ออกจากแอป
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showExit = false }) { Text("Cancel") }
            }
        )
    }

    if (showLogout) {
        AlertDialog(
            onDismissRequest = { showLogout = false },
            title = { Text("ออกจากระบบ") },
            text = { Text("คุณต้องการออกจากระบบหรือไม่") },
            confirmButton = {
                TextButton(onClick = {
                    showLogout = false
                    HeartbeatService.stop(context)
                    onLogout()                     // <-- เรียก callback
                }) { Text("Logout") }
            },
            dismissButton = {
                TextButton(onClick = { showLogout = false }) { Text("Cancel") }
            }
        )
    }

    LaunchedEffect(Unit) {
       HeartbeatService.start(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "eKYC",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = {showLogout = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },

    ) { paddingValues ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            color = Color(0xFFF8F9FA)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Welcome Section
                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    text = "Welcome, $phone",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "What would you like to do today?",
                    fontSize = 16.sp,
                    color = Color(0xFF666666),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(48.dp))

                // Action Cards
                ActionCard(
                    icon = Icons.Default.AccountCircle,
                    iconColor = Color(0xFF2196F3),
                    iconBackgroundColor = Color(0xFFE3F2FD),
                    title = "EKYC",
                    subtitle = "Start a new verification",
                    onClick = onClickEKyc
                )

                Spacer(modifier = Modifier.height(16.dp))

                ActionCard(
                    icon = Icons.Default.CheckCircle,
                    iconColor = Color(0xFF2196F3),
                    iconBackgroundColor = Color(0xFFE3F2FD),
                    title = "Check Status",
                    subtitle = "Review an existing session",
                    onClick = onClickCheckStatus
                )

                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ActionCard(
    icon: ImageVector,
    iconColor: Color,
    iconBackgroundColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon Container
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        iconBackgroundColor,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = iconColor
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Text Content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Black
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = subtitle,
                    fontSize = 14.sp,
                    color = Color(0xFF666666)
                )
            }
        }
    }
}