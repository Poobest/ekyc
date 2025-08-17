package com.example.social_void_ekyc_app.screen.EkycScreen


import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.social_void_ekyc_app.AppViewModel.EkycUiState
import com.example.social_void_ekyc_app.data.model.PayoutMethod
import com.example.social_void_ekyc_app.data.model.ThaiBanks
import com.example.social_void_ekyc_app.data.model.ThaiIdCardData


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EkycResultScreen(
    cardData: com.example.social_void_ekyc_app.data.model.ThaiIdCardData? = null,
    state: EkycUiState,
    onConfirm: (PayoutMethod) -> Unit,
    onClose: () -> Unit,
    onSimRemoveCard: () -> Unit,
    onNavigateToResult: (Boolean) -> Unit
) {
    var method by remember { mutableStateOf<String?>(null) } // "pp" or "bank"
    var phone by remember { mutableStateOf("") }
    var bankExpanded by remember { mutableStateOf(false) }
    var bankCode by remember { mutableStateOf("") }
    var account by remember { mutableStateOf("") }

    val canConfirm = when (method) {
        "pp" -> phone.isNotBlank() && phone.length >= 10
        "bank" -> bankCode.isNotBlank() && account.isNotBlank() && account.length >= 9
        else -> false
    }

    if (state.saveOk == true) {
        LaunchedEffect(state.saveOk) {
            kotlinx.coroutines.delay(3000)
            onClose()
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
                        text = "Confirm Your Information",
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
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Profile Image
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .background(
                                            Color(0xFFE8D5B7),
                                            RoundedCornerShape(8.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp),
                                        tint = Color(0xFF8B7355)
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp)
                                ) {
                                    InfoFieldInCard("Full Name", c.thName)

                                    Spacer(modifier = Modifier.height(20.dp))

                                    InfoFieldInCard("Date of Birth", c.birth)

                                    Spacer(modifier = Modifier.height(20.dp))

                                    InfoFieldInCard("ID Number", c.cid)

                                    Spacer(modifier = Modifier.height(20.dp))

//                                    InfoFieldInCard("Address", c.address)

                                    Spacer(modifier = Modifier.height(20.dp))

//                                    InfoFieldInCard("Nationality", c.address)
                                }
                            }
                        }
                    }
                }

// Payment Method Selection Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Text(
                                text = "เลือกวิธีรับเงิน",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.Black
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // PromptPay Option
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { method = "pp" },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = method == "pp",
                                    onClick = { method = "pp" },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = Color(0xFF2196F3)
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "พร้อมเพย์",
                                    fontSize = 16.sp,
                                    color = Color.Black
                                )
                            }

                            // PromptPay Phone Input
                            if (method == "pp") {
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = it.filter(Char::isDigit).take(10) },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("เบอร์โทรพร้อมเพย์") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(8.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Bank Option
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { method = "bank" },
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
                                Text(
                                    text = "ธนาคาร",
                                    fontSize = 16.sp,
                                    color = Color.Black
                                )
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
                                    onValueChange = { account = it.filter(Char::isDigit).take(12) },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("หมายเลขบัญชี") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(8.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom spacing for button
                item {
                    Spacer(modifier = Modifier.height(80.dp))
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
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                // Confirm & Send Button
                Button(
                    onClick = {
                        when (method) {
                            "pp" -> onConfirm(PayoutMethod.PromptPay(phone))
                            "bank" -> onConfirm(PayoutMethod.Bank(bankCode, account))
                            else -> {
                                // No method selected, button should be disabled
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canConfirm && !state.saving) {
                            Color(0xFF2196F3)
                        } else {
                            Color(0xFFE0E0E0)
                        },
                        contentColor = if (canConfirm && !state.saving) {
                            Color.White
                        } else {
                            Color(0xFF9E9E9E)
                        }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !state.saving && canConfirm
                ) {
                    Text(
                        text = if (state.saving) "Saving..." else "Confirm & Send",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                // Status messages
                when (state.saveOk) {
                    true -> {
                        LaunchedEffect(state.saveOk) {
                            kotlinx.coroutines.delay(500) // delay เล็กน้อย
                            onNavigateToResult(true)
                        }
                    }

                    false -> {
                        LaunchedEffect(state.saveOk) {
                            kotlinx.coroutines.delay(500) // delay เล็กน้อย
                            onNavigateToResult(false)
                        }
                    }

                    null -> {}
                }
            }
        }
    }


    // Debug button (hidden in production)
//            Box(
//                modifier = Modifier.fillMaxSize(),
//                contentAlignment = Alignment.TopEnd
//            ) {
//                FloatingActionButton(
//                    onClick = onSimRemoveCard,
//                    modifier = Modifier.padding(16.dp),
//                    containerColor = MaterialTheme.colorScheme.secondary
//                ) {
//                    Text("Debug", fontSize = 10.sp)
//                }
//            }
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
            color = Color(0xFF999999),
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