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
    val state: StateFlow<EkycReaderState> = _state.asStateFlow()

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
            _state.value = EkycReaderState.WaitingReader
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
        _state.value = EkycReaderState.WaitingReader
    }

    private fun onDeviceReady(device: UsbDevice) {
        val r = CcidSmartCardReader(app)
        if (r.connect(device)) {
            r.ioTimeoutMs = 15_000
            reader = r
            _state.value = EkycReaderState.ReaderConnected
            startPollingCard()
            postToast("เครื่องอ่านบัตรเชื่อมต่อแล้ว")
        } else {
            _state.value = EkycReaderState.Error("เชื่อมต่อเครื่องอ่านไม่สำเร็จ")
        }
    }

    private fun startPollingCard() {
        stopPolling()
        statusJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive && reader != null) {
                try {
                    val r = reader!!
                    val slot = runCatching { r.getSlotStatus() }.getOrElse { 0x02 } and 0x03

                    when (slot) {
                        2 -> { // no card
                            runCatching { r.iccPowerOff() }
                            withContext(Dispatchers.Main) {
                                if (_state.value !is EkycReaderState.ReaderConnected) {
                                    _state.value = EkycReaderState.ReaderConnected
                                }
                            }
                        }

                        1 -> { // present but inactive
                            runCatching { r.iccPowerOn() }
                            withContext(Dispatchers.Main) {
                                if (_state.value !is EkycReaderState.ReaderConnected) {
                                    _state.value = EkycReaderState.ReaderConnected
                                }
                            }
                        }

                        0 -> { // present & active - เริ่มอ่านทันที
                            withContext(Dispatchers.Main) {
                                _state.value = EkycReaderState.Reading()
                            }
                            delay(500) // เผื่อ firmware ตั้งตัว

                            val cardData = withTimeoutOrNull(15_000) {
                                readThaiIdCard(r)
                            }

                            withContext(Dispatchers.Main) {
                                if (cardData != null) {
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
                    postToast("ข้อผิดพลาด: $msg")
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
        val nameTh = tis(nameThResp.data)

        val nameEnResp = r.transmitApduSmart(ThaiCardCmd.NAME_EN)
        val nameEn = ascii(nameEnResp.data)

        val birthResp = r.transmitApduSmart(ThaiCardCmd.BIRTH)
        val birth = ascii(birthResp.data)

        val issuerResp = r.transmitApduSmart(ThaiCardCmd.ISSUER)
        val issuer = tis(issuerResp.data)

        val issueDtResp = r.transmitApduSmart(ThaiCardCmd.ISSUE_DATE)
        val issueDt = ascii(issueDtResp.data)

        val expireDtResp = r.transmitApduSmart(ThaiCardCmd.EXPIRE_DATE)
        val expireDt = ascii(expireDtResp.data)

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

    fun simulateInsertCard() {
        Log.d("EkycViewModel", "simulateInsertCard called, current state: ${_state.value}")
        if (_state.value is EkycReaderState.ReaderConnected) {
            _state.value = EkycReaderState.Reading("กำลังอ่านบัตรจำลอง...")
            postToast("เริ่มอ่านบัตรจำลอง...")

            viewModelScope.launch {
                try {
                    delay(2000) // จำลองการอ่าน

                    // สร้าง mock photo data (ไฟล์ JPEG เล็กๆ)
                    val mockPhotoJpeg: ByteArray? = null // หรือใส่ real JPEG bytes ถ้ามี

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

                    Log.d("EkycViewModel", "Setting success state with data: ${mockData.thName}")
                    _state.value = EkycReaderState.Success(mockData)
                    postToast("จำลองอ่านบัตรสำเร็จ: ${mockData.thName}")

                } catch (e: Exception) {
                    Log.e("EkycViewModel", "Error in simulateInsertCard", e)
                    _state.value = EkycReaderState.Error("จำลองอ่านบัตรล้มเหลว: ${e.message}")
                    postToast("จำลองอ่านบัตรล้มเหลว")
                }
            }
        } else {
            Log.w("EkycViewModel", "simulateInsertCard called but state is not ReaderConnected: ${_state.value}")
            postToast("กรุณาเสียบเครื่องอ่านก่อน")
        }
    }

    fun simulateRemoveCard() {
        Log.d("EkycViewModel", "simulateRemoveCard called, current state: ${_state.value}")
        if (_state.value is EkycReaderState.Success || _state.value is EkycReaderState.Reading) {
            _state.value = EkycReaderState.ReaderConnected
            postToast("จำลองถอดบัตรแล้ว")
        } else {
            postToast("ไม่มีบัตรให้ถอด")
        }
    }

    fun clearError() {
        if (_state.value is EkycReaderState.Error) {
            _state.value = EkycReaderState.WaitingReader
            findExistingDeviceAndRequest()
        }
    }

    override fun onCleared() {
        super.onCleared()
        unregisterReceivers()
    }
}

// Thai Card Commands (เหมือนเดิม)

// CCID Smart Card Reader (ใช้เดิมจาก UsbViewModel)
// สามารถ copy class CcidSmartCardReader มาใส่ที่นี่ หรือ import จาก package เดิม