package com.example.social_void_ekyc_app.viewmodel

import android.app.Application
import android.app.PendingIntent
import android.content.*
import android.hardware.usb.*
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.social_void_ekyc_app.card.CcidSmartCardReader
import com.example.social_void_ekyc_app.card.ThaiCardCmd
import com.example.social_void_ekyc_app.data.model.ThaiIdCardData
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.nio.charset.Charset

// Data class สำหรับข้อมูลบัตร

// State สำหรับ EkycScreen
sealed class EkycReaderState {
    data object WaitingReader : EkycReaderState()           // รอเสียบเครื่องอ่าน
    data object ReaderConnected : EkycReaderState()         // เสียบเครื่องอ่านแล้ว รอเสียบบัตร
    data object CardInsertedButUsed : EkycReaderState()     // ← บัตรยังเสียบอยู่
    data class Reading(val message: String = "กำลังอ่านบัตร…") : EkycReaderState()
    data class Error(val message: String) : EkycReaderState()
    data class Success(val cardData: ThaiIdCardData) : EkycReaderState()
}

// Thai Card Commands object (เหมือนใน UsbViewModel)


// UI Events
sealed interface EkycUiEvent {
    data class Toast(val message: String) : EkycUiEvent
}

private const val USB_CLASS_SMART_CARD = 0x0B

private fun UsbDevice.hasSmartCardInterface(): Boolean =
    (0 until interfaceCount).any { getInterface(it).interfaceClass == USB_CLASS_SMART_CARD }

class EkycViewModel(application: Application) : AndroidViewModel(application) {

    private val app = getApplication<Application>()
    private val usbManager = app.getSystemService(Context.USB_SERVICE) as UsbManager

    private val _state = MutableStateFlow<EkycReaderState>(EkycReaderState.WaitingReader)

    private var isReaderConnected = false
    private var isCardInserted = false

    val state: StateFlow<EkycReaderState> = _state.asStateFlow()
    private var forceRemoveOverride = false

    private fun setState(s: EkycReaderState) {
        _state.value = if (forceRemoveOverride) EkycReaderState.CardInsertedButUsed else s
    }

    // เรียกเมื่อเริ่ม session ใหม่ ถ้ามีบัตรคาอยู่ให้เตือน
    fun requireRemoveCardNow() {
        forceRemoveOverride = true
        _state.value = EkycReaderState.CardInsertedButUsed
    }

    private val _events = MutableSharedFlow<EkycUiEvent>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    private var reader: CcidSmartCardReader? = null
    private var statusJob: Job? = null
    private val permissionAction = "com.example.social_void_ekyc_app.USB_PERMISSION"

    private val permIntent by lazy {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            PendingIntent.FLAG_MUTABLE
        else
            0
        PendingIntent.getBroadcast(app, 0, Intent(permissionAction), flags)
    }

    private fun postToast(msg: String) {
        _events.tryEmit(EkycUiEvent.Toast(msg))
    }

    private var cardUsed = false
    private var lastReadCardId: String? = null

    // BroadcastReceiver สำหรับ USB events
    val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                permissionAction -> {
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    val dev = intent.getParcelableExtra<UsbDevice>(UsbManager.EXTRA_DEVICE)
                    if (!granted) {
                        _state.value = EkycReaderState.Error("ผู้ใช้ไม่อนุญาตการเข้าถึง USB")
                        return
                    }
                    if (dev != null) {
                        onDeviceReady(dev)
                    } else {
                        val d = usbManager.deviceList.values.firstOrNull {
                            it.deviceClass == USB_CLASS_SMART_CARD || it.hasSmartCardInterface()
                        }
                        if (d != null) onDeviceReady(d)
                        else _state.value = EkycReaderState.Error("ไม่พบเครื่องอ่านหลังได้รับสิทธิ์")
                    }
                }

                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    val d = intent.getParcelableExtra<UsbDevice>(UsbManager.EXTRA_DEVICE) ?: return
                    handleDeviceAttached(d)
                }

                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    val d = intent.getParcelableExtra<UsbDevice>(UsbManager.EXTRA_DEVICE) ?: return
                    handleDeviceDetached(d)
                }
            }
        }
    }

    fun registerReceivers() {
        val f = IntentFilter().apply {
            addAction(permissionAction)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        ContextCompat.registerReceiver(app, usbReceiver, f, ContextCompat.RECEIVER_NOT_EXPORTED)
        findExistingDeviceAndRequest()
    }

    fun unregisterReceivers() {
        runCatching { app.unregisterReceiver(usbReceiver) }
        stopPolling()
        reader?.close()
        reader = null
    }

    private fun findExistingDeviceAndRequest() {
        val dev = usbManager.deviceList.values.firstOrNull { d ->
            d.deviceClass == USB_CLASS_SMART_CARD || d.hasSmartCardInterface()
        }
        if (dev != null) {
            if (usbManager.hasPermission(dev)) onDeviceReady(dev)
            else usbManager.requestPermission(dev, permIntent)
        } else {
            _state.value = if (forceRemoveOverride) {
                EkycReaderState.CardInsertedButUsed
            } else {
                EkycReaderState.WaitingReader
            }
        }
    }
    private fun handleDeviceAttached(device: UsbDevice) {
        if (device.deviceClass != USB_CLASS_SMART_CARD && !device.hasSmartCardInterface()) return
        if (!usbManager.hasPermission(device)) {
            usbManager.requestPermission(device, permIntent)
        } else {
            onDeviceReady(device)
        }
    }

    private fun handleDeviceDetached(device: UsbDevice) {
        stopPolling()
        reader?.close()
        reader = null
        forceRemoveOverride = false
        _state.value = EkycReaderState.WaitingReader
    }

    private fun onDeviceReady(device: UsbDevice) {
        val r = CcidSmartCardReader(app)
        if (r.connect(device)) {
            r.ioTimeoutMs = 15_000
            reader = r
//            _state.value = EkycReaderState.ReaderConnected
            setState(EkycReaderState.ReaderConnected)
            startPollingCard()
            postToast("เครื่องอ่านบัตรเชื่อมต่อแล้ว")
        } else {
            _state.value = EkycReaderState.Error("เชื่อมต่อเครื่องอ่านไม่สำเร็จ")
        }
    }

    private fun startPollingCard() {
        if (statusJob?.isActive == true) {
            Log.d("EkycViewModel", "Polling already active - skipping")
            return
        }

        stopPolling()
        Log.d("EkycViewModel", "Starting polling card - cardUsed: $cardUsed")

        statusJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive && reader != null) {
                try {
                    // เช็คก่อนว่า state ยังควรทำ polling หรือไม่
                    val currentState = _state.value
                    if (currentState is EkycReaderState.Success) {
                        Log.d("EkycViewModel", "Already in Success state - stopping polling")
                        break
                    }

                    val r = reader!!
                    val slot = runCatching { r.getSlotStatus() }.getOrElse { 0x02 } and 0x03
                    if (forceRemoveOverride) {
                        withContext(Dispatchers.Main) {
                            when (slot) {
                                0, 1 -> {
                                    // ยังมีบัตรคาอยู่ -> บังคับให้เตือนถอด
                                    _state.value = EkycReaderState.CardInsertedButUsed
                                }
                                2 -> {
                                    // ไม่พบการ์ดแล้ว -> ปลดธง และพร้อมใช้งาน
                                    forceRemoveOverride = false
                                    _state.value = EkycReaderState.ReaderConnected
                                }
                            }
                        }
                        // ข้ามรอบนี้ไปเลย รอ polling รอบถัดไป
                        delay(300)
                        continue
                    }

                    Log.d("EkycViewModel", "Polling - slot: $slot, cardUsed: $cardUsed, state: ${currentState::class.simpleName}")
                    when (slot) {
                        2 -> { // no card
                            runCatching { r.iccPowerOff() }

                            val wasCardUsed = cardUsed

                            // รีเซ็ต flag เมื่อถอดบัตร
                            cardUsed = false
                            lastReadCardId = null
                            withContext(Dispatchers.Main) {
                                if (wasCardUsed) {
                                    // เพิ่งอ่านบัตรเสร็จ แล้วถอดบัตรออก - ไปหน้า result ต่อ
                                    Log.d("EkycViewModel", "Card removed after successful read - staying in current state")
                                    // ไม่เปลี่ยน state ให้ยังอยู่ที่ Success
                                } else {
                                    // ไม่เคยอ่านบัตร หรือ reset แล้ว - กลับเป็น ReaderConnected
                                    if (_state.value !is EkycReaderState.ReaderConnected) {
                                        _state.value = EkycReaderState.ReaderConnected
                                        Log.d("EkycViewModel", "No card - set state to ReaderConnected")
                                    }
                                }
                            }
                        }

                        1 -> { // present but inactive
                            runCatching { r.iccPowerOn() }
                            withContext(Dispatchers.Main) {
                                // ตรวจสอบว่าบัตรใช้งานแล้วหรือยัง
                                if (cardUsed) {
                                    _state.value = EkycReaderState.CardInsertedButUsed
                                } else if (_state.value !is EkycReaderState.ReaderConnected) {
                                    _state.value = EkycReaderState.ReaderConnected
                                }
                            }
                        }

                        0 -> { // present & active
                            withContext(Dispatchers.Main) {
                                // ตรวจสอบว่าบัตรใช้งานแล้วหรือยัง
                                if (cardUsed) {
                                    _state.value = EkycReaderState.CardInsertedButUsed
                                    return@withContext
                                }
                            }

                            // ถ้ายังไม่เคยใช้ ให้อ่านบัตร
                            withContext(Dispatchers.Main) {
                                _state.value = EkycReaderState.Reading()
                            }
                            delay(500) // เผื่อ firmware ตั้งตัว

                            val cardData = withTimeoutOrNull(15_000) {
                                readThaiIdCard(r)
                            }

                            withContext(Dispatchers.Main) {
                                if (cardData != null) {
                                    // ทำเครื่องหมายว่าบัตรใช้งานแล้ว
                                    cardUsed = true
                                    lastReadCardId = cardData.cid

                                    _state.value = EkycReaderState.Success(cardData)
                                    postToast("อ่านบัตรสำเร็จ: ${cardData.thName}")
                                    stopPolling() // หยุด polling เมื่ออ่านสำเร็จ
                                } else {
                                    _state.value = EkycReaderState.Error("อ่านบัตรไม่สำเร็จ (หมดเวลา)")
                                    runCatching { r.iccPowerOff() }
                                    delay(1000)
                                    _state.value = EkycReaderState.ReaderConnected
                                }
                            }
                        }
                    }

                    delay(300) // polling interval

                } catch (e: Throwable) {
                    val msg = when {
                        e.message?.contains("time", true) == true -> "การ์ดช้าหรือขอขยายเวลา"
                        e.message?.contains("short", true) == true -> "ข้อมูลตอบกลับไม่ครบ"
                        e.message?.contains("failed", true) == true -> "เครื่องอ่านรายงานผิดพลาด"
                        else -> e.message ?: "ไม่ทราบสาเหตุ"
                    }
//                    postToast("ข้อผิดพลาด: $msg")
                    runCatching { reader?.iccPowerOff() }
                    delay(1000)
                    withContext(Dispatchers.Main) {
                        _state.value = EkycReaderState.ReaderConnected
                    }
                    delay(1000) // backoff
                }
            }
        }
    }

    private fun stopPolling() {
        statusJob?.cancel()
        statusJob = null
        Log.d("EkycViewModel", "Polling stopped")
    }

    private suspend fun readThaiIdCard(r: CcidSmartCardReader): ThaiIdCardData {
        // Power on + SELECT AID
        runCatching { r.iccPowerOn() }

        val sel00 = byteArrayOf(
            0x00, 0xA4.toByte(), 0x04, 0x00, 0x08,
            0xA0.toByte(), 0x00, 0x00, 0x00, 0x54, 0x48, 0x00, 0x01
        )
        val sel0C = sel00.copyOf().also { it[3] = 0x0C }

        var sel = r.transmitApduSmart(sel00)
        if (!(sel.sw1 == 0x90 && sel.sw2 == 0x00)) {
            sel = r.transmitApduSmart(sel0C)
            require(sel.sw1 == 0x90 && sel.sw2 == 0x00) {
                "SELECT AID ล้มเหลว: %02X/%02X".format(sel.sw1, sel.sw2)
            }
        }
        delay(250)

        fun ascii(b: ByteArray) = String(b, Charsets.US_ASCII).trim('\u0000', ' ')
        val tis620 = Charset.forName("TIS-620")
        fun tis(b: ByteArray) = String(b, tis620).trim('\u0000', ' ')

        // อ่านข้อมูลตามคำสั่ง
        val cidResp = r.transmitApduSmart(ThaiCardCmd.CID)
        val cid = ascii(cidResp.data).filter { it.isDigit() }

        val nameThResp = r.transmitApduSmart(ThaiCardCmd.NAME_TH)
        val nameTh = tis(nameThResp.data).replace('#', ' ')

        val nameEnResp = r.transmitApduSmart(ThaiCardCmd.NAME_EN)
        val nameEn = ascii(nameEnResp.data).replace('#', ' ')

        val birthResp = r.transmitApduSmart(ThaiCardCmd.BIRTH)
        val birth = ascii(birthResp.data)

        val issuerResp = r.transmitApduSmart(ThaiCardCmd.ISSUER)
        val issuer = tis(issuerResp.data)

        val issueDtResp = r.transmitApduSmart(ThaiCardCmd.ISSUE_DATE)
        val issueDt = ascii(issueDtResp.data)

        val expireDtResp = r.transmitApduSmart(ThaiCardCmd.EXPIRE_DATE)
        val expireDt = ascii(expireDtResp.data)

        //TODO: อ่านภาพ
        // อ่านรูปภาพ (แบ่งเป็นหลายส่วน)
        val photoJpeg: ByteArray? = try {
            Log.d("EkycViewModel", "เริ่มอ่านรูปภาพ...")
            val photoChunks = mutableListOf<ByteArray>()
            var totalSize = 0

            for (i in ThaiCardCmd.PHOTO_PARTS.indices) {
                try {
                    val photoResp = r.transmitApduSmart(ThaiCardCmd.PHOTO_PARTS[i])

                    if (photoResp.sw1 == 0x90 && photoResp.sw2 == 0x00) {
                        if (photoResp.data.isNotEmpty()) {
                            photoChunks.add(photoResp.data)
                            totalSize += photoResp.data.size
                            Log.d("EkycViewModel", "อ่านส่วนที่ ${i + 1}/${ThaiCardCmd.PHOTO_PARTS.size} สำเร็จ (${photoResp.data.size} bytes)")
                        } else {
                            Log.d("EkycViewModel", "ส่วนที่ ${i + 1} ไม่มีข้อมูล - หยุดอ่าน")
                            break
                        }
                    } else {
//                        Log.w("EkycViewModel", "อ่านส่วนที่ ${i + 1} ล้มเหลว: ${photoResp.sw1:02X}/${photoResp.sw2:02X}")
                        Log.w("EkycViewModel", "อ่านส่วนที่ ${i + 1} ล้มเหลว:")
                        break
                    }

                    // delay เล็กน้อยระหว่างการอ่านแต่ละส่วน
                    delay(50)

                } catch (e: Exception) {
                    Log.w("EkycViewModel", "Error อ่านส่วนที่ ${i + 1}: ${e.message}")
                    break
                }
            }

            // รวมข้อมูลทุกส่วนเข้าด้วยกัน
            if (photoChunks.isNotEmpty()) {
                val completePhoto = ByteArray(totalSize)
                var offset = 0

                for (chunk in photoChunks) {
                    System.arraycopy(chunk, 0, completePhoto, offset, chunk.size)
                    offset += chunk.size
                }

                Log.d("EkycViewModel", "อ่านรูปภาพสำเร็จ: ${completePhoto.size} bytes รวม")

                // ตรวจสอบว่าเป็น JPEG ที่ถูกต้องหรือไม่
                if (completePhoto.size >= 2 &&
                    completePhoto[0] == 0xFF.toByte() &&
                    completePhoto[1] == 0xD8.toByte()) {
                    completePhoto
                } else {
                    Log.w("EkycViewModel", "ข้อมูลรูปภาพไม่ใช่ JPEG ที่ถูกต้อง")
                    null
                }
            } else {
                Log.w("EkycViewModel", "ไม่พบข้อมูลรูปภาพ")
                null
            }

        } catch (e: Exception) {
            Log.w("EkycViewModel", "ไม่สามารถอ่านรูปภาพได้: ${e.message}")
            null
        }

        return ThaiIdCardData(
            cid = cid,
            thName = nameTh,
            enName = nameEn,
            birth = birth,
            issuer = issuer,
            issueDate = issueDt,
            expireDate = expireDt,
            photoJpeg = photoJpeg
        )
    }

            // Functions สำหรับจำลอง (สำหรับทดสอบ)
    fun simulateConnectReader() {
        _state.value = EkycReaderState.ReaderConnected
        postToast("จำลองเสียบเครื่องอ่าน")
    }

    fun simulateDisconnectReader() {
        stopPolling()
        reader?.close()
        reader = null
        _state.value = EkycReaderState.WaitingReader
        postToast("จำลองถอดเครื่องอ่าน")
    }

    fun resetCardUsage() {
        cardUsed = false
        lastReadCardId = null
        Log.d("EkycViewModel", "Card usage reset")
    }

    // เพิ่ม function สำหรับบังคับให้ถอดบัตร
    fun forceRemoveCard() {
        Log.d("EkycViewModel", "forceRemoveCard called - checking card status")

        // ตรวจสอบ slot status ก่อนเพื่อดูว่ามีบัตรหรือไม่
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val r = reader
                if (r != null) {
                    val slot = runCatching { r.getSlotStatus() }.getOrElse { 0x02 } and 0x03
                    Log.d("EkycViewModel", "forceRemoveCard - slot status: $slot")

                    if (forceRemoveOverride) {
                        withContext(Dispatchers.Main) {
                            when (slot) {
                                0, 1 -> {
                                    // ยังมีบัตรคาอยู่ -> บังคับให้เตือนถอด
                                    _state.value = EkycReaderState.CardInsertedButUsed
                                }
                                2 -> {
                                    // ไม่พบการ์ดแล้ว -> ปลดธง และพร้อมใช้งาน
                                    forceRemoveOverride = false
                                    _state.value = EkycReaderState.ReaderConnected
                                }
                            }
                        }
                        delay(300)
                    }


                    withContext(Dispatchers.Main) {
                        when (slot) {
                            2 -> {
                                // ไม่มีบัตร - รีเซ็ตและกลับ flow ปกติ
                                Log.d("EkycViewModel", "No card detected - resetting to normal flow")
                                cardUsed = false
                                lastReadCardId = null
                                _state.value = EkycReaderState.ReaderConnected
                                startPollingCard()
                                postToast("ไม่พบบัตร พร้อมใช้งาน")
                            }
                            1, 0 -> {
                                // ยังมีบัตรเสียบอยู่ - ยังต้องถอดก่อน
                                Log.d("EkycViewModel", "Card still present (slot: $slot) - need to remove first")
                                _state.value = EkycReaderState.CardInsertedButUsed
                                postToast("ยังพบบัตรในเครื่องอ่าน กรุณาถอดออกก่อน")
                            }
                            else -> {
                                // กรณีอื่นๆ - กลับ flow ปกติ
                                Log.d("EkycViewModel", "Unknown slot status: $slot - resetting to normal flow")
                                cardUsed = false
                                lastReadCardId = null
                                _state.value = EkycReaderState.ReaderConnected
                                startPollingCard()
                                postToast("ตรวจสอบแล้ว พร้อมใช้งาน")
                            }
                        }
                    }
                } else {
                    // ไม่มีเครื่องอ่าน
                    Log.w("EkycViewModel", "No card reader available")
                    withContext(Dispatchers.Main) {
                        cardUsed = false
                        lastReadCardId = null
                        _state.value = EkycReaderState.WaitingReader
                        postToast("ไม่พบเครื่องอ่านบัตร")
                    }
                }
            } catch (e: Exception) {
                Log.e("EkycViewModel", "Error checking card status in forceRemoveCard", e)
                withContext(Dispatchers.Main) {
                    // เกิด error ให้กลับ flow ปกติ
                    cardUsed = false
                    lastReadCardId = null
                    _state.value = EkycReaderState.ReaderConnected
                    startPollingCard()
                    postToast("เกิดข้อผิดพลาด ลองใหม่อีกครั้ง")
                }
            }
        }
    }

    fun simulateRemoveCard() {
        Log.d("EkycViewModel", "simulateRemoveCard called, current state: ${_state.value}")
        forceRemoveOverride = false

        if (_state.value is EkycReaderState.Success ||
            _state.value is EkycReaderState.Reading ||
            _state.value is EkycReaderState.CardInsertedButUsed) {

            resetCardUsage()
            setState(EkycReaderState.ReaderConnected)  // <— ใช้ setState แทน
            startPollingCard()
            postToast("จำลองถอดบัตรแล้ว")
        } else {
            postToast("ไม่มีบัตรให้ถอด")
        }
    }

    // อัปเดต simulateInsertCard
    fun simulateInsertCard() {
        Log.d("EkycViewModel", "simulateInsertCard called, current state: ${_state.value}")

        if (forceRemoveOverride) {
            _state.value = EkycReaderState.CardInsertedButUsed
            postToast("กรุณาถอดบัตรออกก่อน แล้วเสียบใหม่")
            return
        }


        when (val currentState = _state.value) {
            is EkycReaderState.ReaderConnected -> {
                _state.value = EkycReaderState.Reading("กำลังอ่านบัตรจำลอง...")
                postToast("เริ่มอ่านบัตรจำลอง...")

                viewModelScope.launch {
                    try {
//                        delay(2000) // จำลองการอ่าน

                        val mockPhotoJpeg: ByteArray? = createMockJpegPhoto()

                        val mockData = ThaiIdCardData(
                            cid = "1234567890123",
                            thName = "นางสาว ทดสอบ ระบบ",
                            enName = "Miss Test System",
                            birth = "19900101",
                            issuer = "สำนักบริการทะเบียน กรุงเทพมหานคร",
                            issueDate = "20200101",
                            expireDate = "20300101",
                            photoJpeg = mockPhotoJpeg
                        )

                        // ทำเครื่องหมายว่าบัตรใช้งานแล้ว
                        cardUsed = true
                        lastReadCardId = mockData.cid

                        Log.d("EkycViewModel", "Setting success state with data: ${mockData.thName}")
                        _state.value = EkycReaderState.Success(mockData)
//                        postToast("จำลองอ่านบัตรสำเร็จ: ${mockData.thName}")

                    } catch (e: Exception) {
                        Log.e("EkycViewModel", "Error in simulateInsertCard", e)
                        _state.value = EkycReaderState.Error("จำลองอ่านบัตรล้มเหลว: ${e.message}")
                        postToast("จำลองอ่านบัตรล้มเหลว")
                    }
                }
            }
            is EkycReaderState.CardInsertedButUsed -> {
                postToast("กรุณาถอดบัตรออกก่อน แล้วเสียบใหม่")
            }
            else -> {
                Log.w("EkycViewModel", "simulateInsertCard called but state is: ${currentState::class.simpleName}")
                postToast("กรุณาเสียบเครื่องอ่านก่อน")
            }
        }
    }


    fun setCardAsUsed() {
        Log.d("EkycViewModel", "setCardAsUsed called - checking if card is present")

        // หยุด polling ก่อนเพื่อไม่ให้อ่านบัตรต่อ
        stopPolling()

        // ตรวจสอบว่ามีบัตรเสียบอยู่หรือไม่
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val r = reader
                if (r != null) {
                    val slot = runCatching { r.getSlotStatus() }.getOrElse { 0x02 } and 0x03
                    Log.d("EkycViewModel", "setCardAsUsed - slot status: $slot")

                    if (forceRemoveOverride) {
                        withContext(Dispatchers.Main) {
                            when (slot) {
                                0, 1 -> {
                                    // ยังมีบัตรคาอยู่ -> บังคับให้เตือนถอด
                                    _state.value = EkycReaderState.CardInsertedButUsed
                                }
                                2 -> {
                                    // ไม่พบการ์ดแล้ว -> ปลดธง และพร้อมใช้งาน
                                    forceRemoveOverride = false
                                    _state.value = EkycReaderState.ReaderConnected
                                }
                            }
                        }
                        // ข้ามรอบนี้ไปเลย รอ polling รอบถัดไป
                        delay(300)
                    }

                    withContext(Dispatchers.Main) {
                        when (slot) {
                            2 -> {
                                // ไม่มีบัตร - กลับ flow ปกติเลย
                                Log.d("EkycViewModel", "No card present - back to normal flow")
                                cardUsed = false
                                lastReadCardId = null
                                _state.value = EkycReaderState.ReaderConnected
                                startPollingCard()
                                postToast("ไม่พบบัตร พร้อมใช้งาน")
                            }
                            1, 0 -> {
                                // มีบัตรเสียบอยู่ - ต้องถอดก่อน
                                Log.d("EkycViewModel", "Card present (slot: $slot) - need to remove first")
                                cardUsed = true
                                _state.value = EkycReaderState.CardInsertedButUsed
                                postToast("บัตรถูกใช้งานแล้ว กรุณาถอดบัตรออกแล้วเสียบใหม่")
                            }
                            else -> {
                                // กรณีอื่นๆ - กลับ flow ปกติ
                                Log.d("EkycViewModel", "Unknown slot status: $slot - back to normal flow")
                                cardUsed = false
                                lastReadCardId = null
                                _state.value = EkycReaderState.ReaderConnected
                                startPollingCard()
                                postToast("พร้อมใช้งาน")
                            }
                        }
                    }
                } else {
                    // ไม่มีเครื่องอ่าน
                    Log.w("EkycViewModel", "No card reader available")
                    withContext(Dispatchers.Main) {
                        cardUsed = false
                        lastReadCardId = null
                        _state.value = EkycReaderState.WaitingReader
                        postToast("ไม่พบเครื่องอ่านบัตร")
                    }
                }
            } catch (e: Exception) {
                Log.e("EkycViewModel", "Error checking card status in setCardAsUsed", e)
                withContext(Dispatchers.Main) {
                    // เกิด error ให้กลับ flow ปกติ
                    cardUsed = false
                    lastReadCardId = null
                    _state.value = EkycReaderState.ReaderConnected
                    startPollingCard()
                    postToast("เกิดข้อผิดพลาด พร้อมใช้งาน")
                }
            }
        }
    }

    fun resetCardUsageConditional(fromVerifyResult: Boolean = false) {
        if (fromVerifyResult) {
            // กลับจาก verify - ไม่รีเซ็ต cardUsed แต่ set state ที่ถูกต้อง
            setCardAsUsed()
        } else {
            // กรณีอื่นๆ - รีเซ็ตปกติ
            resetCardUsage()
        }
    }


    // แก้ไข clearError
    fun clearError() {
        if (_state.value is EkycReaderState.Error) {
            // รีเซ็ต card usage เมื่อ clear error
            resetCardUsage()
            _state.value = EkycReaderState.WaitingReader
            findExistingDeviceAndRequest()
        }
    }

    private fun createMockJpegPhoto(): ByteArray {
        // สร้าง JPEG header พื้นฐาน (1x1 pixel red image)
        return byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(), // JPEG SOI
            0xFF.toByte(), 0xE0.toByte(), // APP0
            0x00, 0x10, // Length
            0x4A, 0x46, 0x49, 0x46, 0x00, // "JFIF"
            0x01, 0x01, // Version
            0x01, 0x00, 0x01, 0x00, 0x01, // Units and density
            0x00, 0x00, // Thumbnail
            0xFF.toByte(), 0xDB.toByte(), // Quantization table
            0x00, 0x43, // Length
            0x00, // Quantization table data (simplified)
            *(ByteArray(66) { 0x10.toByte() }), // Dummy quantization values
            0xFF.toByte(), 0xC0.toByte(), // Start of frame
            0x00, 0x11, // Length
            0x08, 0x00, 0x01, 0x00, 0x01, 0x01, 0x01, 0x11, 0x00, 0x02, 0x11, 0x01, 0x03, 0x11, 0x01,
            0xFF.toByte(), 0xDA.toByte(), // Start of scan
            0x00, 0x0C, 0x03, 0x01, 0x00, 0x02, 0x11, 0x03, 0x11, 0x00, 0x3F, 0x00,
            0xD2.toByte(), 0xCF.toByte(), 0x20.toByte(), // Image data
            0xFF.toByte(), 0xD9.toByte() // JPEG EOI
        )
    }

    override fun onCleared() {
        super.onCleared()
        unregisterReceivers()
    }
}

// Thai Card Commands (เหมือนเดิม)

// CCID Smart Card Reader (ใช้เดิมจาก UsbViewModel)
// สามารถ copy class CcidSmartCardReader มาใส่ที่นี่ หรือ import จาก package เดิม