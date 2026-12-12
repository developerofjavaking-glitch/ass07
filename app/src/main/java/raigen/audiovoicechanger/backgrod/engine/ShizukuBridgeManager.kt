package raigen.audiovoicechanger.backgrod.engine

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.IBinder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import raigen.audiovoicechanger.backgrod.BuildConfig
import raigen.audiovoicechanger.backgrod.IShizukuAudioService
import raigen.audiovoicechanger.backgrod.model.ShizukuStatus
import rikka.shizuku.Shizuku

class ShizukuBridgeManager(private val context: Context) {
    companion object {
        const val SHIZUKU_PKG = "moe.shizuku.privileged.api"
        const val PERMISSION_REQUEST_CODE = 1007
    }

    private val _status = MutableStateFlow(ShizukuStatus())
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    private var boundService: IShizukuAudioService? = null
    private var serviceArgs: Shizuku.UserServiceArgs? = null

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        boundService = null
        refreshStatus()
    }

    private val permResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == PERMISSION_REQUEST_CODE) {
            refreshStatus()
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                bindAudioService()
            }
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            boundService = IShizukuAudioService.Stub.asInterface(service)
            val uid = runCatching { boundService?.uid ?: -1 }.getOrDefault(-1)
            _status.value = _status.value.copy(
                serviceBound = boundService != null,
                serviceUid = uid,
                statusDetail = if (boundService != null) {
                    "Connected to Shizuku AudioService (UID $uid)"
                } else {
                    "Shizuku binder attached, waiting for service"
                }
            )
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            boundService = null
            refreshStatus()
        }
    }

    fun registerListeners() {
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permResultListener)
        }
        refreshStatus()
    }

    fun unregisterListeners() {
        runCatching {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permResultListener)
            serviceArgs?.let { Shizuku.unbindUserService(it, serviceConnection, true) }
        }
        boundService = null
    }

    fun isShizukuInstalled(): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(SHIZUKU_PKG, 0)
            true
        }.getOrDefault(false)
    }

    fun refreshStatus() {
        val installed = isShizukuInstalled()
        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val granted = if (alive) {
            runCatching {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        } else false

        val uid = if (boundService != null) {
            runCatching { boundService?.uid ?: -1 }.getOrDefault(-1)
        } else -1

        val detail = when {
            !installed -> "Shizuku app not installed — tap Install Shizuku below"
            !alive -> "Shizuku service stopped — open Shizuku & start via Wireless Debugging or Root"
            !granted -> "Shizuku running — tap Authorize AudixFF to grant permission"
            boundService == null -> "Permission granted — ready to bind Shizuku AudioService"
            else -> "Connected & ready (UID $uid)"
        }

        _status.value = ShizukuStatus(
            appInstalled = installed,
            binderAlive = alive,
            permissionGranted = granted,
            serviceBound = boundService != null,
            serviceUid = uid,
            statusDetail = detail
        )
    }

    fun requestShizukuPermission(): String {
        refreshStatus()
        val st = _status.value
        if (!st.appInstalled) return "Install Shizuku first."
        if (!st.binderAlive) return "Start Shizuku service in the Shizuku app first."
        if (st.permissionGranted) {
            bindAudioService()
            return "Shizuku permission already granted — binding service."
        }
        return runCatching {
            Shizuku.requestPermission(PERMISSION_REQUEST_CODE)
            "Permission prompt sent to Shizuku."
        }.getOrElse {
            "Could not request Shizuku permission: ${it.localizedMessage}"
        }
    }

    fun bindAudioService() {
        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            refreshStatus()
            return
        }
        if (runCatching { Shizuku.checkSelfPermission() }.getOrDefault(-1) != PackageManager.PERMISSION_GRANTED) {
            refreshStatus()
            return
        }
        runCatching {
            val args = Shizuku.UserServiceArgs(
                ComponentName(context.packageName, ShizukuAudioService::class.java.name)
            )
                .daemon(false)
                .processNameSuffix("audix_shizuku")
                .debuggable(BuildConfig.DEBUG)
                .version(BuildConfig.VERSION_CODE)
            serviceArgs = args
            Shizuku.bindUserService(args, serviceConnection)
        }.onFailure { err ->
            _status.value = _status.value.copy(
                serviceBound = false,
                statusDetail = "Bind failed: ${err.localizedMessage}"
            )
        }
    }

    fun getService(): IShizukuAudioService? = boundService

    fun openShizukuApp(): Boolean {
        val launch = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PKG)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
            return true
        }
        val playIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://shizuku.rikka.app/download/")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(playIntent) }
        return false
    }
}
