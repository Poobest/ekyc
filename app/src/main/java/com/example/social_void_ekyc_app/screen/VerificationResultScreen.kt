package com.example.social_void_ekyc_app.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerificationResultScreen(
    isSuccess: Boolean,
    message: String?,
    onStartNewSession: () -> Unit,
    onRetryVerification: () -> Unit,
    onBackToHome: () -> Unit
) {

    val desc = message?.takeIf { it.isNotBlank() } ?: run {
        if (isSuccess) "Verification completed." else "Verification failed."
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFF8F9FA)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "eKYC",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black
                    )
                }
            }

            // Content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Status Icon
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .background(
                                    color = if (isSuccess) Color(0xFF4CAF50) else Color(0xFFFF5722),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSuccess) Icons.Default.Check else Icons.Default.Close,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        // Title
                        Text(
                            text = if (isSuccess) "Verification Successful" else "Verification Failed",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Description
                        Text(
                            text = desc,
                            fontSize = 14.sp,
                            color = Color(0xFF666666),
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )
                        Spacer(modifier = Modifier.height(48.dp))

                        // Primary Button
                        Button(
                            onClick = if (isSuccess) onStartNewSession else onRetryVerification,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2196F3)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isSuccess) "Start New Session" else "Retry Verification",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Secondary Button
                        TextButton(
                            onClick = onBackToHome,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = Color(0xFF2196F3)
                            )
                        ) {
                            Text(
                                text = "Back to Home",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

// Success Screen Component
@Composable
fun VerificationSuccessScreen(
    message: String?,
    onStartNewSession: () -> Unit,
    onBackToHome: () -> Unit
) {
    VerificationResultScreen(
        isSuccess = true,
        message = message,
        onStartNewSession = onStartNewSession,
        onRetryVerification = { }, // Not used for success
        onBackToHome = onBackToHome
    )
}

// Failed Screen Component
@Composable
fun VerificationFailedScreen(
    message: String?,
    onRetryVerification: () -> Unit,
    onBackToHome: () -> Unit
) {
    VerificationResultScreen(
        isSuccess = false,
        message = message,
        onStartNewSession = { }, // Not used for failed
        onRetryVerification = onRetryVerification,
        onBackToHome = onBackToHome
    )
}

// Preview Components
@Preview(showBackground = true)
@Composable
fun VerificationSuccessPreview() {
    VerificationSuccessScreen(
        message = "Person verified successfully",
        onStartNewSession = {

        },
        onBackToHome = { }
    )
}

@Preview(showBackground = true)
@Composable
fun VerificationFailedPreview() {
    VerificationFailedScreen(
        message = "Person already exists",
        onRetryVerification = { },
        onBackToHome = { }
    )
}