package com.example.social_void_ekyc_app.ui.screens

import AppViewModel
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.social_void_ekyc_app.R
import com.example.social_void_ekyc_app.viewmodel.EkycViewModel
import com.example.social_void_ekyc_app.viewmodel.EkycReaderState
import com.example.social_void_ekyc_app.viewmodel.EkycUiEvent
import com.example.social_void_ekyc_app.data.model.ThaiIdCardData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EkycWaitScreen(
    ekycViewModel: EkycViewModel? = null,
    title: String = "eKYC Verification",
    onBack: () -> Unit,
    onCardReadSuccess: (ThaiIdCardData) -> Unit
) {
    val viewModel = ekycViewModel ?: viewModel<EkycViewModel>()
    val appVm: AppViewModel = viewModel()
    val readerState by viewModel.state.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        if (appVm.consumeForceRemoveNextSession()) {
            viewModel.requireRemoveCardNow()
        }
    }

    // Register/Unregister USB receivers
    DisposableEffect(Unit) {
        viewModel.registerReceivers()
        onDispose {
            viewModel.unregisterReceivers()
        }
    }

    // Handle UI events (Toasts)
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is EkycUiEvent.Toast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Navigate to result when card reading is successful
    LaunchedEffect(readerState) {
        if (readerState is EkycReaderState.Success) {
            val cardData = (readerState as EkycReaderState.Success).cardData
            onCardReadSuccess(cardData)
        }
    }

    // Loading dialog สำหรับการอ่านบัตร
    if (readerState is EkycReaderState.Reading) {
        BlockingLoadingDialog(
            text = (readerState as EkycReaderState.Reading).message
        )
    }

    // Error dialog
    if (readerState is EkycReaderState.Error) {
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            title = { Text("เกิดข้อผิดพลาด") },
            text = { Text((readerState as EkycReaderState.Error).message) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearError() }) {
                    Text("ลองใหม่")
                }
            }
        )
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
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.Black,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = title,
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
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Debug: แสดง current state
                    Text(
                        text = "Debug: ${readerState::class.simpleName}",
                        fontSize = 12.sp,
                        color = Color.Red,
                        modifier = Modifier.padding(8.dp)
                    )

                    when (readerState) {
                        // 1. รอเสียบเครื่องอ่าน
                        is EkycReaderState.WaitingReader -> {
                            Image(
                                painter = painterResource(R.drawable.usb_reader_warning),
                                contentDescription = null,
                                modifier = Modifier.size(120.dp),
                                contentScale = ContentScale.Fit
                            )

                            Spacer(Modifier.height(24.dp))

                            Text(
                                text = "กรุณาเสียบเครื่องอ่านบัตร",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(12.dp))

                            Text(
                                text = "เสียบเครื่องอ่านบัตร USB เพื่อเริ่มต้นการยืนยันตัวตน",
                                fontSize = 14.sp,
                                color = Color(0xFF666666),
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )

                            Spacer(Modifier.height(24.dp))

                            // ปุ่มจำลองสำหรับทดสอบ
                            Button(
                                onClick = { viewModel.simulateConnectReader() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF2196F3)
                                )
                            ) {
                                Text("จำลองเสียบเครื่องอ่าน")
                            }
                        }

                        // 2. เสียบเครื่องอ่านแล้ว รอเสียบบัตร
                        is EkycReaderState.ReaderConnected -> {
                            // รูป ID Card แบบการ์ตูน
                            Box(
                                modifier = Modifier.size(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                // สามารถใช้ Image หรือสร้าง card design ด้วย Compose
                                Image(
                                    painter = painterResource(R.drawable.id_card),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            Spacer(Modifier.height(32.dp))

                            Text(
                                text = "กรุณาเสียบบัตรประชาชน",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(16.dp))

                            Text(
                                text = "เสียบบัตรประชาชนลงในเครื่องอ่านเพื่อเริ่มการอ่านข้อมูล",
                                fontSize = 16.sp,
                                color = Color(0xFF666666),
                                textAlign = TextAlign.Center,
                                lineHeight = 22.sp,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )

                            Spacer(Modifier.height(48.dp))

                            // ปุ่ม 2 ปุ่มแนวนอน
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.padding(horizontal = 24.dp)
                            ) {
                                // ปุ่มหลัก - จำลองเสียบบัตร
                                Button(
                                    onClick = { viewModel.simulateInsertCard() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF007AFF)
                                    ),
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(26.dp)
                                ) {
                                    Text(
                                        "จำลองเสียบบัตร",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White
                                    )
                                }

                                // ปุ่มรอง - จำลองถอดเครื่องอ่าน
                                OutlinedButton(
                                    onClick = { viewModel.simulateDisconnectReader() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp),
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.5.dp,
                                        Color(0xFF007AFF)
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = Color(0xFF007AFF)
                                    )
                                ) {
                                    Text(
                                        "จำลองถอดเครื่องอ่าน",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        // 3. กำลังอ่านบัตร
                        is EkycReaderState.Reading -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(80.dp),
                                color = Color(0xFF4CAF50),
                                strokeWidth = 6.dp
                            )

                            Spacer(Modifier.height(24.dp))

                            Text(
                                text = "กำลังอ่านบัตรประชาชน",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(12.dp))

                            Text(
                                text = "กำลังดำเนินการอ่านข้อมูลจากบัตรประชาชน กรุณารอสักครู่",
                                fontSize = 14.sp,
                                color = Color(0xFF666666),
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )

                            Spacer(Modifier.height(24.dp))

                            TextButton(
                                onClick = { viewModel.simulateRemoveCard() }
                            ) {
                                Text("จำลองถอดบัตร")
                            }
                        }

                        // 4. อ่านสำเร็จแล้ว
                        is EkycReaderState.Success -> {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(80.dp),
                                tint = Color(0xFF4CAF50)
                            )

                            Spacer(Modifier.height(24.dp))

                            Text(
                                text = "อ่านข้อมูลสำเร็จ",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(12.dp))

                            Text(
                                text = "อ่านข้อมูลจากบัตรประชาชนเรียบร้อยแล้ว กำลังไปหน้าผลลัพธ์",
                                fontSize = 14.sp,
                                color = Color(0xFF666666),
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )
                        }

                        // Default fallback

                        // 5. เกิดข้อผิดพลาด (จัดการใน AlertDialog แล้ว)
                        is EkycReaderState.Error -> {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                modifier = Modifier.size(80.dp),
                                tint = Color(0xFFFF5722)
                            )

                            Spacer(Modifier.height(24.dp))

                            Text(
                                text = "เกิดข้อผิดพลาด",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(12.dp))

                            Text(
                                text = "เกิดข้อผิดพลาดระหว่างการอ่านบัตร กรุณาลองใหม่อีกครั้ง",
                                fontSize = 14.sp,
                                color = Color(0xFF666666),
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )
                        }
                        // 6.เสียบบัตรค้าง
                        is EkycReaderState.CardInsertedButUsed -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Warning Icon
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    modifier = Modifier.size(80.dp),
                                    tint = Color(0xFFFF9800)
                                )

                                Spacer(Modifier.height(24.dp))

                                Text(
                                    text = "กรุณาถอดบัตรออก",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFF9800),
                                    textAlign = TextAlign.Center
                                )

                                Spacer(Modifier.height(12.dp))

                                Text(
                                    text = "บัตรนี้ถูกใช้งานแล้ว\nกรุณาถอดบัตรออกแล้วเสียบใหม่",
                                    fontSize = 14.sp,
                                    color = Color(0xFF666666),
                                    textAlign = TextAlign.Center,
                                    lineHeight = 20.sp
                                )

                                Spacer(Modifier.height(32.dp))

                                // Buttons
                                Button(
                                    onClick = { viewModel.forceRemoveCard() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .padding(horizontal = 32.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFF9800)
                                    ),
                                    shape = RoundedCornerShape(24.dp)
                                ) {
                                    Text(
                                        "ตรวจสอบอีกครั้ง",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                TextButton(
                                    onClick = { viewModel.simulateRemoveCard() }
                                ) {
                                    Text(
                                        "จำลองถอดบัตร",
                                        fontSize = 14.sp,
                                        color = Color(0xFFFF9800)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockingLoadingDialog(text: String) {
    Dialog(onDismissRequest = { /* block */ }) {
        Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            tonalElevation = 8.dp,
            color = Color.White
        ) {
            Column(
                Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = Color(0xFF2196F3),
                    strokeWidth = 4.dp
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = text,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    color = Color.Black
                )
            }
        }
    }
}