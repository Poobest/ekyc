package com.example.social_void_ekyc_app.remote


import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.social_void_ekyc_app.data.model.IdCard
import com.example.social_void_ekyc_app.remote.dto.*
import com.example.social_void_ekyc_app.service.ApiService
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap

/** Mock ให้รูปแบบ response/ฟิลด์ ตรงกับ Postman */
class MockApiService : ApiService {

    override suspend fun heartbeat(req: HeartbeatReq): BasicResponse {
        // กติกา mock ง่าย ๆ: ต้องมีเบอร์โทร
        if (req.phonenumber.isBlank()) {
            return BasicResponse(
                message = "Missing phone number",
                success = false
            )
        }

        Log.d("MockApiService", "heartbeat: ${req.phonenumber} @ ${req.latitude}, ${req.longitude}")

        return BasicResponse(
            message = "Heartbeat received",
            success = true
        )
    }

    private val createdPersons = ConcurrentHashMap.newKeySet<String>()
    @RequiresApi(Build.VERSION_CODES.O)
    private fun nowIso(): String = DateTimeFormatter.ISO_INSTANT.format(Instant.now())

    // -------- Misc --------
    @RequiresApi(Build.VERSION_CODES.O)
    override suspend fun health(): HealthDto = HealthDto("OK", nowIso())
    override suspend fun version(): VersionDto = VersionDto("20250815")

    // -------- Auth --------
    @RequiresApi(Build.VERSION_CODES.O)
    override suspend fun signIn(body: SignInReq): SignInRes {
        val ok = body.password == "test"
        if (!ok) {
            return SignInRes(
                message = "Invalid credentials",
                success = false,
                data = SignInData("", body.phonenumber, setPin = false, updatedAt = nowIso())
            )
        }
        val setPin = body.phonenumber != "0638816168" // ตัวอย่าง: หมายเลขนี้ยังไม่ได้ตั้ง PIN
        return SignInRes(
            message = "Set pin successfully",
            success = true,
            data = SignInData(
                accessToken = "mock-access-token-${body.phonenumber}",
                phonenumber = body.phonenumber,
                setPin = setPin,
                updatedAt = nowIso()
            )
        )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override suspend fun me(token: String): MeRes {
        val phone = token.removePrefix("Bearer mock-access-token-").ifBlank { "0688888888" }
        return MeRes(
            message = "Set pin successfully",
            success = true,
            data = MeData(phonenumber = phone, setPin = false, updateAt = nowIso())
        )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override suspend fun setPin(token: String, body: SetPinReq): BasicRes {
        val ok = body.pin.length == 6 && body.phonenumber.isNotBlank()
        return BasicRes(
            message = if (ok) "Set pin successfully" else "Pin not match",
            success = ok,
            data = if (ok) BasicData(id = token.takeLast(10), updatedAt = nowIso()) else null
        )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override suspend fun verifyPin(token: String, body: VerifyPinReq): VerifyPinRes {
        val ok = body.pincode == "123456" && body.phonenumber.isNotBlank()
        return if (ok) {
            VerifyPinRes(
                message = "Verify successfully",
                success = true,
                data = VerifyData(
                    id = body.phonenumber,
                    status = "ACTIVE",
                    updatedAt = nowIso()
                )
            )
        } else {
            VerifyPinRes(message = "PIN incorrect", success = false, error = "PIN_INCORRECT")
        }
    }

    // -------- Person --------
    @RequiresApi(Build.VERSION_CODES.O)
    override suspend fun personCreate(token: String, body: PersonCreateReq): PersonCreateRes {
        return if (createdPersons.contains(body.id)) {
            PersonCreateRes(message = "Person already exists", success = false, data = null)
        } else {
            createdPersons.add(body.id)
            PersonCreateRes(
                message = "Person created successfully",
                success = true,
                data = BasicData(id = body.id, createdAt = nowIso())
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override suspend fun personVerify(token: String, body: PersonVerifyReq): PersonVerifyRes {
        // rule จำลองง่าย ๆ: ลงท้ายด้วย 8 -> success, 9 -> verified (fail), อย่างอื่น -> not found
        return when {
            body.id.endsWith("8") -> PersonVerifyRes(
                message = "Person verify successfully",
                success = true,
                data = PersonVerifyData(id = body.id, updatedAt = nowIso())
            )
            body.id.endsWith("9") -> PersonVerifyRes(
                message = "Person verified",
                success = false,
                error = "PERSON_VERIFIED"
            )
            else -> PersonVerifyRes(
                message = "Person not found",
                success = false,
                error = "PERSON_NOT_FOUND"
            )
        }
    }

    // -------- eKYC demo (ยังคงไว้ใช้แอปอ่านการ์ดจำลอง) --------
    override suspend fun readCardDemo(): IdCard = IdCard(
        fullName = "Ethan Carter",
        dob = "1985-07-22",
        idNumber = "1234567890123",
        address = "123 Maple Street, Anytown, USA",
        nationality = "Thai"
    )
}
