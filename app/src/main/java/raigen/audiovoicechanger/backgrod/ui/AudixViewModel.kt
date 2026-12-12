package raigen.audiovoicechanger.backgrod.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import raigen.audiovoicechanger.backgrod.audio.AudioEngineManager
import raigen.audiovoicechanger.backgrod.engine.InjectionController
import raigen.audiovoicechanger.backgrod.engine.RootManager
import raigen.audiovoicechanger.backgrod.engine.ShizukuBridgeManager
import raigen.audiovoicechanger.backgrod.model.InjectMethod
import raigen.audiovoicechanger.backgrod.model.VoiceParams
import raigen.audiovoicechanger.backgrod.network.ConnectivityObserver
import raigen.audiovoicechanger.backgrod.service.OverlayService

enum class StudioTab(val route: String, val title: String) {
    AUDIO("audio", "Audio"),
    YOUTUBE("youtube", "Web"),
    CLIPS("clips", "Clips"),
    VOICE("voice", "Voice"),
    SETUP("setup", "Setup")
}

class AudixViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application

    val audioEngine = AudioEngineManager(app)
    val shizukuBridge = ShizukuBridgeManager(app)
    val rootManager = RootManager(app)
    val injectionController = InjectionController(app, shizukuBridge, rootManager)
    val connectivity = ConnectivityObserver(app)

    private val _showSplash = MutableStateFlow(true)
    val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

    private val _selectedTab = MutableStateFlow(StudioTab.VOICE)
    val selectedTab: StateFlow<StudioTab> = _selectedTab.asStateFlow()

    private val _audioSearch = MutableStateFlow("")
    val audioSearch: StateFlow<String> = _audioSearch.asStateFlow()

    private val _clipSearch = MutableStateFlow("")
    val clipSearch: StateFlow<String> = _clipSearch.asStateFlow()

    private val _clipCategory = MutableStateFlow("All")
    val clipCategory: StateFlow<String> = _clipCategory.asStateFlow()

    private val _webDesktopMode = MutableStateFlow(false)
    val webDesktopMode: StateFlow<Boolean> = _webDesktopMode.asStateFlow()

    private val _webUrl = MutableStateFlow("https://m.youtube.com")
    val webUrl: StateFlow<String> = _webUrl.asStateFlow()

    private val _overlayRunning = MutableStateFlow(OverlayService.isRunning)
    val overlayRunning: StateFlow<Boolean> = _overlayRunning.asStateFlow()

    private val _overlayPermGranted = MutableStateFlow(Settings.canDrawOverlays(app))
    val overlayPermGranted: StateFlow<Boolean> = _overlayPermGranted.asStateFlow()

    private val _toastBanner = MutableStateFlow<String?>(null)
    val toastBanner: StateFlow<String?> = _toastBanner.asStateFlow()

    private val _moduleActionBusy = MutableStateFlow(false)
    val moduleActionBusy: StateFlow<Boolean> = _moduleActionBusy.asStateFlow()

    init {
        connectivity.start()
        shizukuBridge.registerListeners()
        audioEngine.refreshLocalAudioLibrary()
        refreshRootDiagnostics()

        viewModelScope.launch {
            delay(1150L)
            _showSplash.value = false
        }

        viewModelScope.launch {
            while (true) {
                audioEngine.pollPlaybackProgress()
                _overlayRunning.value = OverlayService.isRunning
                _overlayPermGranted.value = Settings.canDrawOverlays(app)
                delay(280L)
            }
        }
    }

    fun selectTab(tab: StudioTab) {
        _selectedTab.value = tab
    }

    fun setAudioSearch(q: String) {
        _audioSearch.value = q
    }

    fun setClipSearch(q: String) {
        _clipSearch.value = q
    }

    fun setClipCategory(cat: String) {
        _clipCategory.value = cat
    }

    fun setWebDesktopMode(desktop: Boolean) {
        _webDesktopMode.value = desktop
        _webUrl.value = if (desktop) "https://www.youtube.com" else "https://m.youtube.com"
    }

    fun loadWebUrl(url: String) {
        val clean = url.trim()
        if (clean.isEmpty()) return
        _webUrl.value = if (clean.startsWith("http://") || clean.startsWith("https://")) {
            clean
        } else {
            "https://m.youtube.com/results?search_query=${Uri.encode(clean)}"
        }
    }

    fun retryConnection() {
        val online = connectivity.recheck()
        _toastBanner.value = if (online) "Connection restored!" else "Still offline — check Wi-Fi or mobile data."
    }

    fun clearBanner() {
        _toastBanner.value = null
    }

    fun showNotice(msg: String) {
        _toastBanner.value = msg
    }

    fun refreshPermissionsAndBackends() {
        _overlayPermGranted.value = Settings.canDrawOverlays(app)
        audioEngine.refreshLocalAudioLibrary()
        shizukuBridge.refreshStatus()
        refreshRootDiagnostics()
    }

    fun refreshRootDiagnostics() {
        viewModelScope.launch {
            rootManager.checkRootStatus()
        }
    }

    fun installMagiskModule() {
        viewModelScope.launch {
            _moduleActionBusy.value = true
            val (_, msg) = rootManager.installPrivModule()
            _moduleActionBusy.value = false
            _toastBanner.value = msg
        }
    }

    fun removeMagiskModule() {
        viewModelScope.launch {
            _moduleActionBusy.value = true
            val (_, msg) = rootManager.removePrivModule()
            _moduleActionBusy.value = false
            _toastBanner.value = msg
        }
    }

    fun requestShizukuPermission() {
        _toastBanner.value = shizukuBridge.requestShizukuPermission()
    }

    fun bindShizukuService() {
        shizukuBridge.bindAudioService()
        _toastBanner.value = "Binding Shizuku AudioService..."
    }

    fun openShizukuApp() {
        val launched = shizukuBridge.openShizukuApp()
        if (!launched) {
            _toastBanner.value = "Opening Shizuku download page..."
        }
    }

    fun setInjectionMethod(method: InjectMethod) {
        injectionController.setMethod(method)
    }

    fun toggleInjection() {
        injectionController.toggleInjection()
        _toastBanner.value = injectionController.statusMessage.value
    }

    fun selectVoicePreset(id: String) {
        audioEngine.selectVoicePreset(id)
    }

    fun updateVoiceParams(params: VoiceParams) {
        audioEngine.updateVoiceParams(params)
    }

    fun toggleOverlayService() {
        if (!Settings.canDrawOverlays(app)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${app.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            app.startActivity(intent)
            _toastBanner.value = "Grant 'Display over other apps' permission for Floating Studio."
            return
        }

        val svcIntent = Intent(app, OverlayService::class.java)
        if (OverlayService.isRunning) {
            svcIntent.action = OverlayService.ACTION_STOP
            app.startService(svcIntent)
            _overlayRunning.value = false
            _toastBanner.value = "Floating Studio Overlay stopped."
        } else {
            svcIntent.action = OverlayService.ACTION_START
            if (Build.VERSION.SDK_INT >= 26) {
                app.startForegroundService(svcIntent)
            } else {
                app.startService(svcIntent)
            }
            _overlayRunning.value = true
            _toastBanner.value = "Floating Studio Overlay launched!"
        }
    }

    override fun onCleared() {
        connectivity.stop()
        shizukuBridge.unregisterListeners()
        audioEngine.release()
        super.onCleared()
    }
}
