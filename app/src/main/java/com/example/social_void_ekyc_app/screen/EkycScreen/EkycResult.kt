package com.example.social_void_ekyc_app.screen.EkycScreen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import AppViewModel.EkycUiState
import android.Manifest
import android.app.Activity
import com.example.social_void_ekyc_app.data.model.ThaiBanks
import com.example.social_void_ekyc_app.data.model.ThaiIdCardData
import android.graphics.BitmapFactory
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import com.example.social_void_ekyc_app.remote.dto.PersonCreateReq
import com.example.social_void_ekyc_app.util.PersonRequestFactory
import com.example.social_void_ekyc_app.utills.LocationUtils
import com.example.social_void_ekyc_app.utills.Prefs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


// Helper function สำหรับแปลงวันที่
private fun formatThaiDate(dateString: String): String {
    return if (dateString.length == 8) {
        val year = dateString.substring(0, 4)
        val month = dateString.substring(4, 6)
        val day = dateString.substring(6, 8)
        "$day/$month/$year"
    } else {
        dateString
    }
}

// Helper function สำหรับแปลง ByteArray เป็น ImageBitmap
private fun ByteArray.toImageBitmap(): ImageBitmap? {
    return try {
        val bitmap = BitmapFactory.decodeByteArray(this, 0, this.size)
        bitmap?.asImageBitmap()
    } catch (e: Exception) {
        null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EkycResultScreen(
    cardData: ThaiIdCardData? = null,
    state: EkycUiState,
    onConfirm: (PersonCreateReq) -> Unit,
    onClose: () -> Unit,
    onSimRemoveCard: () -> Unit,
    onNavigateToResult: (Boolean) -> Unit
) {
    val ctx = LocalContext.current
    val activity = ctx as? Activity
    val scope = rememberCoroutineScope()
    val loginPhone = Prefs.getPhone(ctx) ?: ""
    var pendingSubmit by remember { mutableStateOf(false) }
    var showPrePrompt by remember { mutableStateOf(false) }
    var showGoSettings by remember { mutableStateOf(false) }

    var method by remember { mutableStateOf<String?>(null) } // "pp" or "bank"
    var phone by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var bankExpanded by remember { mutableStateOf(false) }
    var bankCode by remember { mutableStateOf("") }
    var account by remember { mutableStateOf("") }


    suspend fun submitWithOptionalLocation() {
        if (cardData == null) return
        val loc = LocationUtils.currentLatLng(ctx)
        val lat = loc?.latitude
        val lon = loc?.longitude


        val req = when (method) {
            "pp" -> PersonRequestFactory.makePromptPayReq(
                card = cardData, contactPhone = contactPhone, promptPayPhone = phone,
                latitude = lat, longitude = lon,
            )

            "bank" -> PersonRequestFactory.makeBankReq(
                card = cardData,
                contactPhone = contactPhone,
                bankCode = bankCode,
                accountNo = account,
                latitude = lat,
                longitude = lon
            )

            else -> null
        }
        req?.let { onConfirm(it) }
    }

    suspend fun submitWithoutLocation() {
        if (cardData == null) return
        val req = when (method) {
            "pp" -> PersonRequestFactory.makePromptPayReq(
                card = cardData, contactPhone = contactPhone, promptPayPhone = phone,
                latitude = null, longitude = null
            )

            "bank" -> PersonRequestFactory.makeBankReq(
                card = cardData,
                contactPhone = contactPhone,
                bankCode = bankCode,
                accountNo = account,
            )

            else -> null
        }
        req?.let { onConfirm(it) }
    }


    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = (results[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
                (results[Manifest.permission.ACCESS_COARSE_LOCATION] == true)

        if (granted) {
            scope.launch { submitWithOptionalLocation() }
        } else {
            val shouldShowRationale: Boolean = activity?.let { act ->
                listOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ).any { perm ->
                    ActivityCompat.shouldShowRequestPermissionRationale(act, perm)
                }
            } ?: false

            if (!shouldShowRationale) {
                showGoSettings = true
            } else {
                scope.launch { submitWithoutLocation() }
            }
        }
    }

    val contactOk = contactPhone.filter(Char::isDigit).length == 10
    val canConfirm = when (method) {
        "pp" -> contactOk && phone.filter(Char::isDigit).length == 10
        "bank" -> contactOk && bankCode.isNotBlank() && account.length >= 9
        else -> false
    }

//    if (state.saveOk == true) {
//        LaunchedEffect(state.saveOk) {
//            kotlinx.coroutines.delay(3000)
//            onClose()
//        }
//    }

    LaunchedEffect(state.saveOk) {
        state.saveOk?.let { ok ->
            delay(500)
            onNavigateToResult(ok)
        }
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
                        onClick = onClose,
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
                        text = "ยืนยันข้อมูลบัตรประชาชน",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black
                    )
                }
            }

            // Scrollable Content
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {

                // Information Card
                cardData?.let { c ->
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp)
                            ) {
                                // Header with photo
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    // Profile Image
                                    Box(
                                        modifier = Modifier
                                            .size(100.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFE8D5B7)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (c.photoJpeg != null) {
                                            val imageBitmap = c.photoJpeg.toImageBitmap()
                                            if (imageBitmap != null) {
                                                Image(
                                                    bitmap = imageBitmap,
                                                    contentDescription = "รูปถ่ายบัตรประชาชน",
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.Person,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(50.dp),
                                                    tint = Color(0xFF8B7355)
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = null,
                                                modifier = Modifier.size(50.dp),
                                                tint = Color(0xFF8B7355)
                                            )
                                        }
                                    }


                                    // Quick info

                                }

                                Spacer(modifier = Modifier.height(24.dp))

                                // Detailed Information
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    InfoFieldInCard("ชื่อ-สกุล (ไทย)", c.thName)
                                    InfoFieldInCard("ชื่อ-สกุล (อังกฤษ)", c.enName)
                                    InfoFieldInCard("เลขบัตรประชาชน", c.cid)
                                    InfoFieldInCard("วันเกิด", formatThaiDate(c.birth))
                                    InfoFieldInCard("หน่วยงานที่ออกบัตร", c.issuer)
                                    InfoFieldInCard("วันออกบัตร", formatThaiDate(c.issueDate))
                                    InfoFieldInCard("วันหมดอายุ", formatThaiDate(c.expireDate))
                                }

                                // แสดงสถานะความถูกต้องของบัตร
                                Spacer(modifier = Modifier.height(16.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Color(0xFFE8F5E8),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF4CAF50),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "อ่านข้อมูลบัตรประชาชนสำเร็จ",
                                        fontSize = 14.sp,
                                        color = Color(0xFF2E7D32),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
                // เบอร์โทรติดต่อ
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        ) {
                            Text(
                                text = "ข้อมูลติดต่อ",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = contactPhone,
                                onValueChange = {
                                    contactPhone = it.filter(Char::isDigit).take(10)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("เบอร์โทรติดต่อ") },
                                placeholder = { Text("หมายเลขโทรศัพท์ 10 หลัก") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }

                // Payment Method Selection Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        ) {
                            Text(
                                text = "เลือกวิธีรับเงิน",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            // PromptPay Option
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        method = "pp"
                                        if (contactPhone.isNotBlank()) {
                                            phone = contactPhone.filter(Char::isDigit).take(10)
                                        }
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (method == "pp") Color(0xFFF3F8FF) else Color(
                                        0xFFFAFAFA
                                    )
                                ),
                                border = BorderStroke(
                                    width = if (method == "pp") 2.dp else 1.dp,
                                    color = if (method == "pp") Color(0xFF2196F3) else Color(
                                        0xFFE0E0E0
                                    )
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = method == "pp",
                                            onClick = {
                                                method = "pp"

                                                phone = contactPhone.filter(Char::isDigit).take(10)
                                            },
                                            colors = RadioButtonDefaults.colors(
                                                selectedColor = Color(0xFF2196F3)
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "พร้อมเพย์ (PromptPay)",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color.Black
                                            )
                                            Text(
                                                text = "โอนเงินผ่านเบอร์โทรศัพท์",
                                                fontSize = 12.sp,
                                                color = Color(0xFF666666)
                                            )
                                        }
                                    }

                                    // PromptPay Phone Input
                                    if (method == "pp") {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        OutlinedTextField(
                                            value = phone,
                                            onValueChange = {
                                                phone = it.filter(Char::isDigit).take(10)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            label = { Text("เบอร์โทรพร้อมเพย์") },
                                            placeholder = { Text("หมายเลขโทรศัพท์ 10 หลัก") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Bank Option
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { method = "bank" },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (method == "bank") Color(0xFFF3F8FF) else Color(
                                        0xFFFAFAFA
                                    )
                                ),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (method == "bank") 2.dp else 1.dp,
                                    color = if (method == "bank") Color(0xFF2196F3) else Color(
                                        0xFFE0E0E0
                                    )
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = method == "bank",
                                            onClick = { method = "bank" },
                                            colors = RadioButtonDefaults.colors(
                                                selectedColor = Color(0xFF2196F3)
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "บัญชีธนาคาร",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color.Black
                                            )
                                            Text(
                                                text = "โอนเงินเข้าบัญชีธนาคาร",
                                                fontSize = 12.sp,
                                                color = Color(0xFF666666)
                                            )
                                        }
                                    }

                                    // Bank Selection and Account Input
                                    if (method == "bank") {
                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Bank Dropdown
                                        ExposedDropdownMenuBox(
                                            expanded = bankExpanded,
                                            onExpandedChange = { bankExpanded = it }
                                        ) {
                                            OutlinedTextField(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .menuAnchor(),
                                                value = ThaiBanks.list.find { it.first == bankCode }?.second
                                                    ?: "",
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text("เลือกธนาคาร") },
                                                placeholder = { Text("กรุณาเลือกธนาคาร") },
                                                trailingIcon = {
                                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                                        expanded = bankExpanded
                                                    )
                                                },
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            ExposedDropdownMenu(
                                                expanded = bankExpanded,
                                                onDismissRequest = { bankExpanded = false }
                                            ) {
                                                ThaiBanks.list.forEach { (code, name) ->
                                                    DropdownMenuItem(
                                                        text = { Text(name) },
                                                        onClick = {
                                                            bankCode = code
                                                            bankExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Account Number Input
                                        OutlinedTextField(
                                            value = account,
                                            onValueChange = {
                                                account = it.filter(Char::isDigit).take(12)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            label = { Text("หมายเลขบัญชี") },
                                            placeholder = { Text("0-12 หลัก") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom spacing for button
                item {
                    Spacer(modifier = Modifier.height(100.dp))
                }
            }
        }
    }

    // Fixed Bottom Button
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Column(Modifier.padding(20.dp)) {

                val btnEnabled = canConfirm && !state.saving

                Button(
                    onClick = {
                        if (!btnEnabled) return@Button
                        if (LocationUtils.hasPermission(ctx)) {
                            // มีสิทธิ์แล้ว → ดึง location (อาจได้ null) แล้วส่ง
                            scope.launch { submitWithOptionalLocation() }
                        } else {
                            // ยังไม่มีสิทธิ์ → เปิด pre-prompt
                            showPrePrompt = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (btnEnabled) Color(0xFF2196F3) else Color(0xFFE0E0E0),
                        contentColor = if (btnEnabled) Color.White else Color(0xFF9E9E9E)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    enabled = btnEnabled
                ) {
                    Text(
                        text = if (state.saving) "กำลังบันทึก..." else "ยืนยันและส่งข้อมูล",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    if (showPrePrompt) {
        AlertDialog(
            onDismissRequest = { showPrePrompt = false },
            title = { Text("ขออนุญาตเข้าถึงตำแหน่ง") },
            text = {
                Text(
                    "เราจะส่งพิกัดโดยประมาณไปกับคำขอรับเงิน เพื่อช่วยยืนยันบริบทการใช้งานและป้องกันการทุจริต " +
                            "คุณสามารถกดไม่อนุญาตและดำเนินการต่อได้เช่นกัน"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showPrePrompt = false
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }) { Text("อนุญาต") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPrePrompt = false
                    // ผู้ใช้ไม่อยากให้สิทธิ์ -> ส่งต่อโดยไม่ใส่ location
                    scope.launch { submitWithoutLocation() }
                }) { Text("ยังไม่อนุญาต") }
            }
        )
    }


}

@Composable
private fun InfoFieldInCard(
    label: String,
    value: String
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = Color(0xFF666666),
            fontWeight = FontWeight.Normal
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = value,
            fontSize = 16.sp,
            color = Color.Black,
            fontWeight = FontWeight.Medium,
            lineHeight = 22.sp
        )
    }
}

