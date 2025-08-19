import android.os.Build
import androidx.annotation.RequiresExtension
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.social_void_ekyc_app.data.model.IdCard
import com.example.social_void_ekyc_app.data.model.PayoutMethod
import com.example.social_void_ekyc_app.data.model.SessionStore
import com.example.social_void_ekyc_app.data.model.ThaiIdCardData
import com.example.social_void_ekyc_app.data.repository.AuthRepository
import com.example.social_void_ekyc_app.data.repository.SessionStoreCard
import com.example.social_void_ekyc_app.remote.dto.PersonCreateReq
import com.example.social_void_ekyc_app.remote.dto.PersonVerifyReq
import com.example.social_void_ekyc_app.util.PersonRequestFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

sealed interface LoginResult {
    data class Success(val firstLogin: Boolean) : LoginResult
    data class Failure(val message: String) : LoginResult
}

data class UiState(
    val loading: Boolean = false,
    val toast: String? = null,
    val pinError: Boolean = false,
)

class AppViewModel(private val repo: AuthRepository = AuthRepository()) : ViewModel() {
    private val _ui = MutableStateFlow(UiState())
    val ui = _ui.asStateFlow()

    private val _toasts = MutableSharedFlow<String>(extraBufferCapacity = 16)

    // ---------- eKYC ----------
    data class EkycUiState(
        val readerConnected: Boolean = false,
        val cardInserted: Boolean = false,
        val reading: Boolean = false,
        val card: IdCard? = null,
        val readError: String? = null,
        val saving: Boolean = false,
        val saveOk: Boolean? = null,
        val saveMessage: String? = null,
        val sessionCompleted: Boolean = false,
    )
    private val _ekyc = MutableStateFlow(EkycUiState())
    val ekyc = _ekyc.asStateFlow()

    fun showToast(msg: String) { _ui.value = _ui.value.copy(toast = msg) }
    fun showPinError() { _ui.value = _ui.value.copy(pinError = true) }
    private fun clearPinError() { _ui.value = _ui.value.copy(pinError = false) }

    fun resetEkycState() {
        _ekyc.value = EkycUiState() // รีเซ็ตเป็นค่าเริ่มต้น
    }

    private val _forceRemoveNextSession = MutableStateFlow(false)
    val forceRemoveNextSession = _forceRemoveNextSession.asStateFlow()

    fun requestForceRemoveNextSession() { _forceRemoveNextSession.value = true }

    fun consumeForceRemoveNextSession(): Boolean {
        val v = _forceRemoveNextSession.value
        _forceRemoveNextSession.value = false
        return v
    }


    // ---------- auth ----------
    @RequiresExtension(extension = Build.VERSION_CODES.S, version = 7)
    fun login(username: String, password: String, cb: (LoginResult) -> Unit) {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(loading = true, toast = null)
            val res = repo.login(username, password)
            if (res.success) {
                SessionStore.jwt = res.jwt
                SessionStore.hasPinForUser = res.firstLogin != true
                SessionStore.phoneNumber = username
                cb(LoginResult.Success(firstLogin = res.firstLogin == true))
            } else cb(LoginResult.Failure(res.error ?: "Unknown error"))
            _ui.value = _ui.value.copy(loading = false)
        }
    }

    fun createPin(pin: String, cb: (Boolean) -> Unit) {
        val jwt = SessionStore.jwt ?: return cb(false)
        val phone = SessionStore.phoneNumber
        if (phone.isNullOrBlank()) {
            _ui.value = _ui.value.copy(toast = "ไม่พบหมายเลขโทรศัพท์จากการเข้าสู่ระบบ")
            cb(false); return
        }

        viewModelScope.launch {
            _ui.value = _ui.value.copy(loading = true)
            val res = repo.updatePin(jwt, phone, pin)
            if (res.success) {
                SessionStore.setPin(pin)
                _ui.value = _ui.value.copy(loading = false)
                cb(true)
            } else {
                _ui.value = _ui.value.copy(loading = false, toast = res.message ?: "ตั้ง PIN ไม่สำเร็จ")
                cb(false)
            }
        }
    }

    fun verifyPin(pin: String, cb: (Boolean) -> Unit) {
        val phone = SessionStore.phoneNumber
        val jwt = SessionStore.jwt
        if (phone.isNullOrBlank()) {
            _ui.value = _ui.value.copy(toast = "ไม่พบหมายเลขโทรศัพท์จากการเข้าสู่ระบบ", pinError = true)
            cb(false); return
        }
        viewModelScope.launch {
            _ui.value = _ui.value.copy(loading = true, pinError = false, toast = null)
            val res = repo.verifyPin(jwt, phone, pin)
            _ui.value = _ui.value.copy(loading = false)
            if (res.success) {
                cb(true)
            } else {
                _ui.value = _ui.value.copy(pinError = true, toast = res.message ?: "PIN ไม่ถูกต้อง")
                cb(false)
            }
        }
    }

    // ---------- eKYC actions ----------
    fun resetEkycSession() { _ekyc.value = EkycUiState() }
    fun connectReader() { _ekyc.value = _ekyc.value.copy(readerConnected = true) }
    fun disconnectReader() { _ekyc.value = _ekyc.value.copy(readerConnected = false, cardInserted = false) }
    fun insertCard() { _ekyc.value = _ekyc.value.copy(cardInserted = true, sessionCompleted = false) }
    fun removeCard() { _ekyc.value = _ekyc.value.copy(cardInserted = false, card = null) }
    fun clearReadError() { _ekyc.value = _ekyc.value.copy(readError = null) }

    fun readCard(cb: (Boolean) -> Unit) {
        if (_ekyc.value.sessionCompleted) return
        viewModelScope.launch {
            _ekyc.value = _ekyc.value.copy(reading = true, readError = null)
            try {
                val card = repo.readCard()
                _ekyc.value = _ekyc.value.copy(reading = false, card = card)
                SessionStoreCard.lastCard = card    // <— บรรทัดใหม่
                cb(true)
            } catch (e: Exception) {
                _ekyc.value = _ekyc.value.copy(reading = false, readError = e.message ?: "อ่านบัตรไม่สำเร็จ")
                cb(false)
            }
        }
    }

    fun savePayout(method: PayoutMethod) {
        viewModelScope.launch {
            try {
                // เริ่มการบันทึก
                _ekyc.value = _ekyc.value.copy(saving = true, saveOk = null)

                // จำลองการส่งข้อมูลไป API
                delay(2000) // จำลองการรอ network response 2 วินาที

                // จำลองการตอบกลับจาก API
                val success = Random.nextBoolean() // สุ่มผลลัพธ์ 50/50

                if (success) {
                    // บันทึกสำเร็จ
                    _ekyc.value = _ekyc.value.copy(
                        saving = false,
                        saveOk = true,
                    )
                    _toasts.tryEmit("บันทึกข้อมูลสำเร็จ!")
                } else {
                    // บันทึกล้มเหลว
                    _ekyc.value = _ekyc.value.copy(
                        saving = false,
                        saveOk = false
                    )
                    _toasts.tryEmit("เกิดข้อผิดพลาด กรุณาลองใหม่อีกครั้ง")
                }

            } catch (e: Exception) {
                // จัดการ error
                _ekyc.value = _ekyc.value.copy(
                    saving = false,
                    saveOk = false
                )
                _toasts.tryEmit("เกิดข้อผิดพลาดในการเชื่อมต่อ")
            }
        }
    }


    fun createPerson(req: PersonCreateReq) {
        val jwt = SessionStore.jwt ?: return
        viewModelScope.launch {
            _ekyc.value = _ekyc.value.copy(saving = true, saveOk = null, saveMessage = null)
            val res = repo.personCreate(jwt, req)
            _ekyc.value = _ekyc.value.copy(
                saving = false,
                saveOk = res.success,
                saveMessage = res.message,
                sessionCompleted = res.success
            )
        }
    }


    fun verifyPersonFromCard(card: ThaiIdCardData, cb: (Boolean) -> Unit) {
        val jwt = SessionStore.jwt ?: return cb(false)
        val req = PersonRequestFactory.makeVerifyReq(card)

        viewModelScope.launch {
            _ekyc.value = _ekyc.value.copy(saving = true, saveOk = null, saveMessage = null)
            val res = repo.personVerify(jwt, req)
            _ekyc.value = _ekyc.value.copy(
                saving = false,
                saveOk = res.success,
                saveMessage = res.message
            )
            cb(res.success)
        }
    }
}
