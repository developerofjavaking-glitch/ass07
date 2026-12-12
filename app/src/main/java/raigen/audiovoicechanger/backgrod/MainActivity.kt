package raigen.audiovoicechanger.backgrod

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import raigen.audiovoicechanger.backgrod.ui.AudixViewModel
import raigen.audiovoicechanger.backgrod.ui.StudioTab
import raigen.audiovoicechanger.backgrod.ui.components.StudioSplashOverlay
import raigen.audiovoicechanger.backgrod.ui.screens.AudioLibraryScreen
import raigen.audiovoicechanger.backgrod.ui.screens.ClipsSoundboardScreen
import raigen.audiovoicechanger.backgrod.ui.screens.SetupWizardScreen
import raigen.audiovoicechanger.backgrod.ui.screens.VoiceStudioScreen
import raigen.audiovoicechanger.backgrod.ui.screens.WebPlayerScreen
import raigen.audiovoicechanger.backgrod.ui.theme.RaigenAudixTheme
import raigen.audiovoicechanger.backgrod.ui.theme.StudioColors

class MainActivity : ComponentActivity() {
    private val viewModel: AudixViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            RaigenAudixTheme {
                RaigenAudixApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionsAndBackends()
    }
}

@Composable
fun RaigenAudixApp(viewModel: AudixViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val toastBanner by viewModel.toastBanner.collectAsStateWithLifecycle()
    val isOnline by viewModel.connectivity.isOnline.collectAsStateWithLifecycle()

    val tracks by viewModel.audioEngine.tracks.collectAsStateWithLifecycle()
    val currentTrack by viewModel.audioEngine.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by viewModel.audioEngine.isPlaying.collectAsStateWithLifecycle()
    val isLooping by viewModel.audioEngine.isLooping.collectAsStateWithLifecycle()
    val positionMs by viewModel.audioEngine.positionMs.collectAsStateWithLifecycle()
    val durationMs by viewModel.audioEngine.durationMs.collectAsStateWithLifecycle()
    val boostMode by viewModel.audioEngine.boostMode.collectAsStateWithLifecycle()
    val voiceFxEnabled by viewModel.audioEngine.voiceFxEnabled.collectAsStateWithLifecycle()
    val localMonitor by viewModel.audioEngine.localMonitor.collectAsStateWithLifecycle()
    val stereoMode by viewModel.audioEngine.stereoMode.collectAsStateWithLifecycle()
    val speakerRoute by viewModel.audioEngine.speakerRoute.collectAsStateWithLifecycle()
    val activePresetId by viewModel.audioEngine.activePresetId.collectAsStateWithLifecycle()
    val voiceParams by viewModel.audioEngine.voiceParams.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioEngine.audioLevel.collectAsStateWithLifecycle()
    val clips by viewModel.audioEngine.clips.collectAsStateWithLifecycle()
    val playingClipId by viewModel.audioEngine.playingClipId.collectAsStateWithLifecycle()
    val audioErr by viewModel.audioEngine.lastError.collectAsStateWithLifecycle()

    val shizukuStatus by viewModel.shizukuBridge.status.collectAsStateWithLifecycle()
    val rootStatus by viewModel.rootManager.status.collectAsStateWithLifecycle()
    val injectActive by viewModel.injectionController.injectActive.collectAsStateWithLifecycle()
    val injectMethod by viewModel.injectionController.method.collectAsStateWithLifecycle()
    val injectStatusMsg by viewModel.injectionController.statusMessage.collectAsStateWithLifecycle()

    val audioSearch by viewModel.audioSearch.collectAsStateWithLifecycle()
    val clipSearch by viewModel.clipSearch.collectAsStateWithLifecycle()
    val clipCategory by viewModel.clipCategory.collectAsStateWithLifecycle()
    val webDesktopMode by viewModel.webDesktopMode.collectAsStateWithLifecycle()
    val webUrl by viewModel.webUrl.collectAsStateWithLifecycle()
    val overlayRunning by viewModel.overlayRunning.collectAsStateWithLifecycle()
    val overlayGranted by viewModel.overlayPermGranted.collectAsStateWithLifecycle()
    val moduleActionBusy by viewModel.moduleActionBusy.collectAsStateWithLifecycle()

    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var audioPermGranted by remember { mutableStateOf(viewModel.audioEngine.hasAudioPermission()) }
    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= 33) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        micGranted = granted
        viewModel.showNotice(if (granted) "Microphone permission granted" else "Microphone permission denied")
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        audioPermGranted = granted
        if (granted) viewModel.audioEngine.refreshLocalAudioLibrary()
        viewModel.showNotice(if (granted) "Audio library scanned" else "Use Import to pick audio files directly")
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
    }

    val importTrackLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.audioEngine.importAudioUri(uri)
            viewModel.showNotice("Audio track imported to Studio Deck")
        }
    }

    val importClipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.audioEngine.addLocalClip(uri, "")
            viewModel.showNotice("Local soundboard clip added")
        }
    }

    LaunchedEffect(toastBanner) {
        val msg = toastBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    LaunchedEffect(audioErr) {
        val err = audioErr
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
        }
    }

    if (selectedTab != StudioTab.VOICE) {
        BackHandler {
            viewModel.selectTab(StudioTab.VOICE)
        }
    }

    val navItems = listOf(
        Triple(StudioTab.AUDIO, "Audio", Icons.Rounded.LibraryMusic),
        Triple(StudioTab.YOUTUBE, "Web", Icons.Rounded.Public),
        Triple(StudioTab.CLIPS, "Clips", Icons.Rounded.GraphicEq),
        Triple(StudioTab.VOICE, "Voice", Icons.Rounded.Mic),
        Triple(StudioTab.SETUP, "Setup", Icons.Rounded.Security)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = StudioColors.Bg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = StudioColors.NavBg,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        navItems.forEach { (tab, label, icon) ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = StudioColors.Primary,
                                    selectedTextColor = StudioColors.Primary,
                                    indicatorColor = StudioColors.PrimaryCont,
                                    unselectedIconColor = StudioColors.Sub,
                                    unselectedTextColor = StudioColors.Sub
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = StudioColors.NavBg) {
                        navItems.forEach { (tab, label, icon) ->
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_${tab.route}"),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = StudioColors.Primary,
                                    selectedTextColor = StudioColors.Primary,
                                    indicatorColor = StudioColors.PrimaryCont,
                                    unselectedIconColor = StudioColors.Sub,
                                    unselectedTextColor = StudioColors.Sub
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                    ) {
                        when (selectedTab) {
                            StudioTab.AUDIO -> AudioLibraryScreen(
                                tracks = tracks,
                                currentTrack = currentTrack,
                                isPlaying = isPlaying,
                                isLooping = isLooping,
                                positionMs = positionMs,
                                durationMs = durationMs,
                                boostMode = boostMode,
                                activePresetId = activePresetId,
                                searchQuery = audioSearch,
                                audioLevel = audioLevel,
                                hasAudioPerm = audioPermGranted,
                                overlayRunning = overlayRunning,
                                onSearchChange = viewModel::setAudioSearch,
                                onImportAudio = { importTrackLauncher.launch(arrayOf("audio/*")) },
                                onRequestAudioPerm = {
                                    val perm = if (Build.VERSION.SDK_INT >= 33) {
                                        Manifest.permission.READ_MEDIA_AUDIO
                                    } else {
                                        Manifest.permission.READ_EXTERNAL_STORAGE
                                    }
                                    audioPermLauncher.launch(perm)
                                },
                                onPlayTrack = viewModel.audioEngine::playTrack,
                                onTogglePlayPause = viewModel.audioEngine::togglePlayPause,
                                onSeek = viewModel.audioEngine::seekTo,
                                onPrevTrack = { viewModel.audioEngine.playAdjacentTrack(-1) },
                                onNextTrack = { viewModel.audioEngine.playAdjacentTrack(1) },
                                onToggleLoop = viewModel.audioEngine::toggleLoop,
                                onCycleBoost = viewModel.audioEngine::cycleBoostMode,
                                onSelectPreset = viewModel::selectVoicePreset,
                                onRenameTrack = viewModel.audioEngine::renameImportedTrack,
                                onDeleteTrack = viewModel.audioEngine::deleteImportedTrack,
                                onMaxVolume = {
                                    val ok = viewModel.audioEngine.maxMediaVolume()
                                    viewModel.showNotice(if (ok) "Media volume set to MAX" else "Volume change blocked")
                                },
                                onToggleOverlay = viewModel::toggleOverlayService
                            )

                            StudioTab.YOUTUBE -> WebPlayerScreen(
                                url = webUrl,
                                desktopMode = webDesktopMode,
                                isOnline = isOnline,
                                overlayRunning = overlayRunning,
                                onLoadUrl = viewModel::loadWebUrl,
                                onToggleDesktop = viewModel::setWebDesktopMode,
                                onToggleOverlay = viewModel::toggleOverlayService,
                                onRetryNetwork = viewModel::retryConnection
                            )

                            StudioTab.CLIPS -> ClipsSoundboardScreen(
                                clips = clips,
                                playingClipId = playingClipId,
                                selectedCategory = clipCategory,
                                searchQuery = clipSearch,
                                isOnline = isOnline,
                                onCategoryChange = viewModel::setClipCategory,
                                onSearchChange = viewModel::setClipSearch,
                                onPlayClip = viewModel.audioEngine::playClip,
                                onStopClip = viewModel.audioEngine::stopClip,
                                onToggleLike = viewModel.audioEngine::toggleClipLike,
                                onToggleFavorite = viewModel.audioEngine::toggleClipFavorite,
                                onImportLocalClip = { importClipLauncher.launch(arrayOf("audio/*")) },
                                onRenameLocalClip = viewModel.audioEngine::renameLocalClip,
                                onDeleteLocalClip = viewModel.audioEngine::deleteLocalClip,
                                onRetryNetwork = viewModel::retryConnection
                            )

                            StudioTab.VOICE -> VoiceStudioScreen(
                                activePresetId = activePresetId,
                                voiceParams = voiceParams,
                                voiceFxEnabled = voiceFxEnabled,
                                localMonitor = localMonitor,
                                stereoMode = stereoMode,
                                speakerRoute = speakerRoute,
                                injectActive = injectActive,
                                injectMethod = injectMethod,
                                injectStatusMsg = injectStatusMsg,
                                audioLevel = audioLevel,
                                shizukuStatus = shizukuStatus,
                                rootStatus = rootStatus,
                                micGranted = micGranted,
                                onSelectPreset = viewModel::selectVoicePreset,
                                onUpdateParams = viewModel::updateVoiceParams,
                                onToggleVoiceFx = viewModel.audioEngine::setVoiceFxEnabled,
                                onToggleMonitor = viewModel.audioEngine::setLocalMonitor,
                                onToggleStereo = viewModel.audioEngine::setStereoMode,
                                onToggleSpeaker = viewModel.audioEngine::setSpeakerRoute,
                                onToggleInject = viewModel::toggleInjection,
                                onSelectMethod = viewModel::setInjectionMethod,
                                onRequestMicPerm = { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                onOpenSetupTab = { viewModel.selectTab(StudioTab.SETUP) }
                            )

                            StudioTab.SETUP -> SetupWizardScreen(
                                shizukuStatus = shizukuStatus,
                                rootStatus = rootStatus,
                                micGranted = micGranted,
                                audioPermGranted = audioPermGranted,
                                overlayGranted = overlayGranted,
                                notifGranted = notifGranted,
                                moduleActionBusy = moduleActionBusy,
                                overlayRunning = overlayRunning,
                                onOpenShizukuApp = viewModel::openShizukuApp,
                                onRequestShizukuPerm = viewModel::requestShizukuPermission,
                                onBindShizukuService = viewModel::bindShizukuService,
                                onRefreshBackends = viewModel::refreshPermissionsAndBackends,
                                onInstallModule = viewModel::installMagiskModule,
                                onRemoveModule = viewModel::removeMagiskModule,
                                onRequestMic = { micPermLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                onRequestAudio = {
                                    val perm = if (Build.VERSION.SDK_INT >= 33) {
                                        Manifest.permission.READ_MEDIA_AUDIO
                                    } else {
                                        Manifest.permission.READ_EXTERNAL_STORAGE
                                    }
                                    audioPermLauncher.launch(perm)
                                },
                                onRequestNotif = {
                                    if (Build.VERSION.SDK_INT >= 33) {
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onToggleOverlay = viewModel::toggleOverlayService
                            )
                        }
                    }
                }
            }
        }

        StudioSplashOverlay(visible = showSplash)
    }
}
