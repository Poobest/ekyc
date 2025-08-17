package com.example.social_void_ekyc_app.card

import android.content.Context
import android.hardware.usb.*
import android.util.Log
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min

class CcidSmartCardReader(private val context: Context) {

    private val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    private var device: UsbDevice? = null
    private var connection: UsbDeviceConnection? = null
    private var intf: UsbInterface? = null
    private var epIn: UsbEndpoint? = null
    private var epOut: UsbEndpoint? = null
    private var seq: Byte = 0

    /** เพิ่มเวลา I/O เผื่ออุปกรณ์ช้า */
    var ioTimeoutMs: Int = 15_000

    /** เลือกเฉพาะ Interface ที่ interfaceClass = 0x0B (Smart Card/CCID) และมี Bulk IN/OUT */
    fun connect(d: UsbDevice): Boolean {
        if (!usbManager.hasPermission(d)) return false

        val idx = (0 until d.interfaceCount).firstOrNull { i ->
            val f = d.getInterface(i)
            if (f.interfaceClass != 0x0B) return@firstOrNull false
            var hasIn = false; var hasOut = false
            for (e in 0 until f.endpointCount) {
                val ep = f.getEndpoint(e)
                if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                    if (ep.direction == UsbConstants.USB_DIR_IN) hasIn = true
                    if (ep.direction == UsbConstants.USB_DIR_OUT) hasOut = true
                }
            }
            hasIn && hasOut
        } ?: return false

        val f = d.getInterface(idx)
        val c = usbManager.openDevice(d) ?: return false
        if (!c.claimInterface(f, true)) { c.close(); return false }

        var bulkIn: UsbEndpoint? = null
        var bulkOut: UsbEndpoint? = null
        for (e in 0 until f.endpointCount) {
            val ep = f.getEndpoint(e)
            if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                if (ep.direction == UsbConstants.USB_DIR_IN) bulkIn = ep
                if (ep.direction == UsbConstants.USB_DIR_OUT) bulkOut = ep
            }
        }
        if (bulkIn == null || bulkOut == null) {
            c.releaseInterface(f); c.close(); return false
        }

        device = d
        connection = c
        intf = f
        epIn = bulkIn
        epOut = bulkOut
        seq = 0
        Log.d("CCID", "Connected ifaceClass=${f.interfaceClass} in=${bulkIn!!.address} out=${bulkOut!!.address}")
        return true
    }

    fun close() {
        try { intf?.let { connection?.releaseInterface(it) } } catch (_: Exception) {}
        connection?.close()
        device = null; connection = null; intf = null; epIn = null; epOut = null
    }

    /** ===== CCID commands ===== */

    /** Power On บัตร — คืน ATR (ต้องยาว > 0) */
    fun iccPowerOn(): String {
        ensureReady()
        val hdr = ByteArray(10).apply {
            this[0] = 0x62.toByte()              // PC_to_RDR_IccPowerOn
            putLe32(this, 1, 0)                 // dwLength
            this[5] = 0x00                      // bSlot
            this[6] = nextSeq()                 // bSeq
            this[7] = 0x00; this[8] = 0x00; this[9] = 0x00
        }
        bulkWrite(hdr)
        val resp = bulkRead()
        require(resp.size >= 10) { "PowerOn short header" }
        require(resp[0] == 0x80.toByte()) { "PowerOn bad msg" } // RDR_to_PC_DataBlock
        val len = getLe32(resp, 1)
        require(len > 0) { "PowerOn no ATR" }
        val data = resp.copyOfRange(10, 10 + len)
        return toHex(data)
    }

    /** ปิดบัตร */
    fun iccPowerOff() {
        ensureReady()
        val hdr = ByteArray(10).apply {
            this[0] = 0x63.toByte()              // PC_to_RDR_IccPowerOff
            putLe32(this, 1, 0)
            this[5] = 0x00
            this[6] = nextSeq()
            this[7] = 0x00; this[8] = 0x00; this[9] = 0x00
        }
        bulkWrite(hdr)
        val resp = bulkRead()
        require(resp.isNotEmpty() && resp[0] == 0x81.toByte()) { "PowerOff failed" } // RDR_to_PC_SlotStatus
    }

    /** ขอสถานะบัตร: bStatus (bit0..1) 0=present&active, 1=present but inactive, 2=no card */
    fun getSlotStatus(): Int {
        ensureReady()
        val hdr = ByteArray(10).apply {
            this[0] = 0x65.toByte()              // PC_to_RDR_GetSlotStatus
            putLe32(this, 1, 0)
            this[5] = 0x00
            this[6] = nextSeq()
            this[7] = 0x00; this[8] = 0x00; this[9] = 0x00
        }
        bulkWrite(hdr)
        val resp = bulkRead()
        require(resp.size >= 10) { "GetSlotStatus short header" }
        require(resp[0] == 0x81.toByte()) { "GetSlotStatus bad msg" } // RDR_to_PC_SlotStatus
        return resp[7].toInt() and 0xFF
    }

    data class ApduResponse(val data: ByteArray, val sw1: Int, val sw2: Int)

    /** ส่ง APDU หนึ่งครั้ง (PC_to_RDR_XfrBlock) + คืน data/SW1/SW2 */
    // ใน CcidSmartCardReader.kt
    fun transmitApduResp(apdu: ByteArray): ApduResponse {
        ensureReady()

        // ส่ง XfrBlock
        val hdr = ByteArray(10).apply {
            this[0] = 0x6F.toByte()             // PC_to_RDR_XfrBlock
            putLe32(this, 1, apdu.size)
            this[5] = 0x00                      // bSlot
            this[6] = nextSeq()                 // bSeq
            this[7] = 0x00; this[8] = 0x00; this[9] = 0x00
        }
        bulkWrite(hdr + apdu)

        var combined = ByteArray(0)
        var guard = 0

        while (true) {
            val resp = bulkRead()
            require(resp.size >= 10) { "XfrBlock short header" }

            val msg = resp[0].toInt() and 0xFF
            val dwLength = getLe32(resp, 1)
            val bStatus  = resp[7].toInt() and 0xFF
            val bError   = resp[8].toInt() and 0xFF

            when (msg) {
                0x81 -> {
                    // RDR_to_PC_SlotStatus โผล่มาคั่น — ข้ามแล้วอ่านต่อ
                    guard++; if (guard > 30) throw IllegalArgumentException("Too many SlotStatus interleaves")
                    continue
                }
                0x80 -> {
                    val cmdStat = bStatus and 0x03 // 00=OK, 01=FAILED, 10=TIME_EXTENSION
                    if (cmdStat == 0x02) {
                        // TIME_EXTENSION — อ่านต่อ
                        guard++; if (guard > 50) throw IllegalArgumentException("Too many time extensions")
                        continue
                    }
                    if (cmdStat == 0x01 && dwLength == 0) {
                        // FAIL จริงและไม่มีข้อมูล
                        throw IllegalArgumentException("CCID failed (bError=0x%02X)".format(bError))
                    }

                    val body = resp.copyOfRange(10, 10 + dwLength)
                    if (body.isNotEmpty()) combined += body

                    // ถ้ายังไม่มี SW1/SW2 ให้รออ่านต่อ
                    if (combined.size < 2) {
                        guard++; if (guard > 10) {
                            throw IllegalArgumentException(
                                "APDU response too short (acc=${combined.size}, bStatus=0x%02X bError=0x%02X)"
                                    .format(bStatus, bError)
                            )
                        }
                        continue
                    }

                    val sw1 = combined[combined.lastIndex - 1].toInt() and 0xFF
                    val sw2 = combined[combined.lastIndex].toInt() and 0xFF
                    val data = combined.copyOf(combined.size - 2)
                    return ApduResponse(data, sw1, sw2)
                }
                else -> {
                    // เฟรมไม่รู้จัก — ข้าม
                    guard++; if (guard > 30) throw IllegalArgumentException("Unexpected msg 0x%02X".format(msg))
                    continue
                }
            }
        }
    }



    /** เวอร์ชันฉลาด: จัดการ 61xx / 6Cxx อัตโนมัติ */
    fun transmitApduSmart(apdu: ByteArray): ApduResponse {
        var cmd = apdu
        var acc = ByteArray(0)
        var guard = 0
        while (true) {
            val r = transmitApduResp(cmd)
            when (r.sw1) {
                0x61 -> { // GET RESPONSE
                    acc += r.data
                    val getResp = byteArrayOf(0x00, 0xC0.toByte(), 0x00, 0x00, r.sw2.toByte())
                    val gr = transmitApduResp(getResp)
                    if (gr.sw1 == 0x90 && gr.sw2 == 0x00) {
                        return ApduResponse(acc + gr.data, 0x90, 0x00)
                    } else if (gr.sw1 == 0x61) {
                        acc += gr.data
                        cmd = byteArrayOf(0x00, 0xC0.toByte(), 0x00, 0x00, gr.sw2.toByte())
                    } else {
                        return ApduResponse(acc + gr.data, gr.sw1, gr.sw2)
                    }
                }
                0x6C -> { // แก้ Le ตาม SW2 แล้วส่งใหม่
                    val fixed = cmd.copyOf()
                    fixed[fixed.lastIndex] = r.sw2.toByte()
                    cmd = fixed
                }
                0x90 -> return ApduResponse(acc + r.data, 0x90, 0x00)
                else  -> return ApduResponse(acc + r.data, r.sw1, r.sw2)
            }
            guard++
            if (guard > 12) error("APDU loop overflow")
        }
    }

    /** ===== low-level I/O ===== */

    private fun bulkWrite(bytes: ByteArray) {
        val out = epOut ?: error("OUT null"); val c = connection ?: error("Conn null")
        var off = 0
        while (off < bytes.size) {
            val n = min(bytes.size - off, out.maxPacketSize)
            val w = c.bulkTransfer(out, bytes, off, n, ioTimeoutMs)
            if (w <= 0) error("bulk OUT timeout")
            off += w
        }
    }

    /**
     * อ่านสะสมหลายรอบจนกว่าจะครบ 10+dwLength (เฟรม CCID เต็ม)
     * แก้ปัญหา response สั้น/ขาดช่วง
     */
    private fun bulkRead(): ByteArray {
        val `in` = epIn ?: error("IN null"); val c = connection ?: error("Conn null")
        val buf = ByteArray(4096)
        val out = java.io.ByteArrayOutputStream()
        var total = 0
        var need = 10
        var bodyLen = -1

        while (true) {
            val n = c.bulkTransfer(`in`, buf, buf.size, ioTimeoutMs)
            if (n <= 0) error("bulk IN timeout")
            out.write(buf, 0, n)
            total += n

            val bytes = out.toByteArray()
            if (total >= 10 && bodyLen < 0) {
                bodyLen = getLe32(bytes, 1)   // dwLength
                need = 10 + bodyLen
            }
            if (bodyLen >= 0 && total >= need) {
                return bytes
            }
            // ยังไม่ครบ → ลูปอ่านต่อ
        }
    }


    private fun ensureReady() {
        check(connection != null && epIn != null && epOut != null) { "Device not connected" }
    }

    private fun nextSeq(): Byte = (seq++).toByte()

    private fun putLe32(dst: ByteArray, off: Int, v: Int) {
        val bb = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v)
        System.arraycopy(bb.array(), 0, dst, off, 4)
    }
    private fun getLe32(src: ByteArray, off: Int): Int =
        ByteBuffer.wrap(src, off, 4).order(ByteOrder.LITTLE_ENDIAN).int

    private fun toHex(data: ByteArray): String = data.joinToString("") { "%02X".format(it) }
}