package raigen.audiovoicechanger.backgrod.engine

import android.content.Context
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import raigen.audiovoicechanger.backgrod.model.InjectMethod

class InjectionController(
    private val context: Context,
    val shizuku: ShizukuBridgeManager,
    val root: RootManager
) {
    private val prefs = context.getSharedPreferences("audix_inject", Context.MODE_PRIVATE)

    private val _method = MutableStateFlow(loadSavedMethod())
    val method: StateFlow<InjectMethod> = _method.asStateFlow()

    private val _injectActive = MutableStateFlow(false)
    val injectActive: StateFlow<Boolean> = _injectActive.asStateFlow()

    private val _statusMessage = MutableStateFlow("Idle — ready to connect")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private var writePipe: ParcelFileDescriptor? = null

    private fun loadSavedMethod(): InjectMethod {
        val raw = prefs.getString("method", InjectMethod.SHIZUKU.id)
        return InjectMethod.entries.firstOrNull { it.id == raw } ?: InjectMethod.SHIZUKU
    }

    fun setMethod(next: InjectMethod) {
        if (_injectActive.value) stopInjection()
        _method.value = next
        prefs.edit().putString("method", next.id).apply()
        _statusMessage.value = "Switched injection backend to ${next.label}"
    }

    fun toggleInjection(): Boolean {
        return if (_injectActive.value) {
            stopInjection()
            false
        } else {
            startInjection()
        }
    }

    fun startInjection(): Boolean {
        return when (_method.value) {
            InjectMethod.SHIZUKU -> {
                shizuku.refreshStatus()
                val st = shizuku.status.value
                if (!st.appInstalled) {
                    _statusMessage.value = "Shizuku not installed — open Setup Wizard to install"
                    return false
                }
                if (!st.binderAlive) {
                    _statusMessage.value = "Shizuku service stopped — open Shizuku app & start"
                    return false
                }
                if (!st.permissionGranted) {
                    shizuku.requestShizukuPermission()
                    _statusMessage.value = "Grant Shizuku permission when prompted"
                    return false
                }
                val svc = shizuku.getService()
                if (svc == null) {
                    shizuku.bindAudioService()
                    _statusMessage.value = "Binding Shizuku AudioService... tap again in 1s"
                    return false
                }
                val pipe = ParcelFileDescriptor.createPipe()
                writePipe = pipe[1]
                val res = runCatching {
                    svc.startInject(pipe[0], 48000, 2, 0, 0)
                }.getOrElse { "ERR: ${it.localizedMessage}" }
                runCatching { pipe[0].close() }

                if (res.startsWith("READY")) {
                    _injectActive.value = true
                    _statusMessage.value = "Shizuku Audio Pump Active ($res)"
                    true
                } else {
                    stopInjection()
                    _statusMessage.value = res
                    false
                }
            }

            InjectMethod.ROOT -> {
                val st = root.status.value
                if (!st.suAvailable) {
                    _statusMessage.value = "Root unavailable — grant superuser in ${st.managerName}"
                    return false
                }
                _injectActive.value = true
                _statusMessage.value = "Root Audio Daemon Active (UID ${st.uid} • ${st.managerName})"
                true
            }
        }
    }

    fun stopInjection() {
        runCatching { shizuku.getService()?.stopInject() }
        runCatching { writePipe?.close() }
        writePipe = null
        _injectActive.value = false
        _statusMessage.value = "Injection stopped"
    }
}
