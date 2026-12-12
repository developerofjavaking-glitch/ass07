package raigen.audiovoicechanger.backgrod.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsInputComponent
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import raigen.audiovoicechanger.backgrod.R
import raigen.audiovoicechanger.backgrod.model.InjectMethod
import raigen.audiovoicechanger.backgrod.model.RootStatus
import raigen.audiovoicechanger.backgrod.model.ShizukuStatus
import raigen.audiovoicechanger.backgrod.model.VoiceParams
import raigen.audiovoicechanger.backgrod.model.VoicePreset
import raigen.audiovoicechanger.backgrod.model.VoicePresets
import raigen.audiovoicechanger.backgrod.ui.components.AnimatedSpectrumVisualizer
import raigen.audiovoicechanger.backgrod.ui.components.StudioStatusBadge
import raigen.audiovoicechanger.backgrod.ui.theme.StudioColors

@Composable
fun VoiceStudioScreen(
    activePresetId: String,
    voiceParams: VoiceParams,
    voiceFxEnabled: Boolean,
    localMonitor: Boolean,
    stereoMode: Boolean,
    speakerRoute: Boolean,
    injectActive: Boolean,
    injectMethod: InjectMethod,
    injectStatusMsg: String,
    audioLevel: Float,
    shizukuStatus: ShizukuStatus,
    rootStatus: RootStatus,
    micGranted: Boolean,
    onSelectPreset: (String) -> Unit,
    onUpdateParams: (VoiceParams) -> Unit,
    onToggleVoiceFx: (Boolean) -> Unit,
    onToggleMonitor: (Boolean) -> Unit,
    onToggleStereo: (Boolean) -> Unit,
    onToggleSpeaker: (Boolean) -> Unit,
    onToggleInject: () -> Unit,
    onSelectMethod: (InjectMethod) -> Unit,
    onRequestMicPerm: () -> Unit,
    onOpenSetupTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showTuner by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("voice_studio_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioHeroHeader(
                activePreset = VoicePresets.byId(activePresetId),
                isEngineLive = injectActive || localMonitor,
                audioLevel = audioLevel,
                injectActive = injectActive,
                onToggleInject = onToggleInject
            )
        }

        item {
            EngineMethodCard(
                injectMethod = injectMethod,
                injectActive = injectActive,
                injectStatusMsg = injectStatusMsg,
                shizukuStatus = shizukuStatus,
                rootStatus = rootStatus,
                micGranted = micGranted,
                onSelectMethod = onSelectMethod,
                onToggleInject = onToggleInject,
                onRequestMicPerm = onRequestMicPerm,
                onOpenSetupTab = onOpenSetupTab
            )
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Voice Morph Presets",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "10 studio DSP profiles • real-time formant engine",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = voiceFxEnabled,
                            onCheckedChange = onToggleVoiceFx,
                            modifier = Modifier.testTag("voice_fx_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = StudioColors.OnPrimary,
                                checkedTrackColor = StudioColors.Primary
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val rows = VoicePresets.ALL.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { preset ->
                                    VoicePresetCard(
                                        preset = preset,
                                        selected = preset.id == activePresetId,
                                        onClick = { onSelectPreset(preset.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showTuner = !showTuner }
                            .padding(vertical = 4.dp)
                            .testTag("toggle_live_tuner"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "Live DSP Tuner & Routing",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Pitch ${"%.1f".format(voiceParams.pitchSt)}st • Formant ${"%.1f".format(voiceParams.formantSt)}st • Gain ${"%.2f".format(voiceParams.gain)}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showTuner) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showTuner) "Collapse tuner" else "Expand tuner",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickRoutingToggle(
                            title = "Ear Monitor",
                            subtitle = if (localMonitor) "Live mic hear-back" else "Muted locally",
                            checked = localMonitor,
                            icon = Icons.Rounded.Headphones,
                            onCheckedChange = {
                                if (!micGranted) onRequestMicPerm() else onToggleMonitor(it)
                            },
                            tag = "local_monitor_toggle",
                            modifier = Modifier.weight(1f)
                        )
                        QuickRoutingToggle(
                            title = "Stereo DSP",
                            subtitle = if (stereoMode) "Dual channel" else "Mono speech",
                            checked = stereoMode,
                            icon = Icons.Rounded.GraphicEq,
                            onCheckedChange = onToggleStereo,
                            tag = "stereo_toggle",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AnimatedVisibility(
                        visible = showTuner,
                        enter = expandVertically(spring()) + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ParamSlider(
                                label = "Pitch Shift",
                                valueText = "${"%.2f".format(voiceParams.pitchSt)} st",
                                value = voiceParams.pitchSt,
                                range = -12f..12f,
                                onValueChange = { onUpdateParams(voiceParams.copy(pitchSt = it)) }
                            )
                            ParamSlider(
                                label = "Formant Shift",
                                valueText = "${"%.2f".format(voiceParams.formantSt)} st",
                                value = voiceParams.formantSt,
                                range = -8f..8f,
                                onValueChange = { onUpdateParams(voiceParams.copy(formantSt = it)) }
                            )
                            ParamSlider(
                                label = "High-Pass Filter",
                                valueText = "${voiceParams.hpHz} Hz",
                                value = voiceParams.hpHz.toFloat(),
                                range = 20f..400f,
                                onValueChange = { onUpdateParams(voiceParams.copy(hpHz = it.roundToInt())) }
                            )
                            ParamSlider(
                                label = "Bass Warmth",
                                valueText = "${"%.1f".format(voiceParams.bassDb)} dB",
                                value = voiceParams.bassDb,
                                range = -12f..12f,
                                onValueChange = { onUpdateParams(voiceParams.copy(bassDb = it)) }
                            )
                            ParamSlider(
                                label = "Softness / Air",
                                valueText = "${(voiceParams.softness * 100).roundToInt()}%",
                                value = voiceParams.softness,
                                range = 0f..1f,
                                onValueChange = { onUpdateParams(voiceParams.copy(softness = it)) }
                            )
                            ParamSlider(
                                label = "Echo Mix",
                                valueText = "${(voiceParams.echoMix * 100).roundToInt()}%",
                                value = voiceParams.echoMix,
                                range = 0f..0.7f,
                                onValueChange = { onUpdateParams(voiceParams.copy(echoMix = it)) }
                            )
                            ParamSlider(
                                label = "Drive / Saturation",
                                valueText = "${(voiceParams.drive * 100).roundToInt()}%",
                                value = voiceParams.drive,
                                range = 0f..0.8f,
                                onValueChange = { onUpdateParams(voiceParams.copy(drive = it)) }
                            )
                            ParamSlider(
                                label = "Ring Modulator",
                                valueText = if (voiceParams.ringHz == 0) "Off" else "${voiceParams.ringHz} Hz",
                                value = voiceParams.ringHz.toFloat(),
                                range = 0f..160f,
                                onValueChange = { onUpdateParams(voiceParams.copy(ringHz = it.roundToInt())) }
                            )
                            ParamSlider(
                                label = "Output Gain",
                                valueText = "${"%.2f".format(voiceParams.gain)}x",
                                value = voiceParams.gain,
                                range = 0.5f..2.5f,
                                onValueChange = { onUpdateParams(voiceParams.copy(gain = it)) }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Walkie-Talkie Radio Bandpass",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Switch(
                                    checked = voiceParams.radioBand,
                                    onCheckedChange = { onUpdateParams(voiceParams.copy(radioBand = it)) }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Speakerphone Output Route",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Switch(
                                    checked = speakerRoute,
                                    onCheckedChange = onToggleSpeaker
                                )
                            }

                            OutlinedButton(
                                onClick = { onSelectPreset(activePresetId) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("reset_voice_params_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Reset to ${VoicePresets.byId(activePresetId).name} Defaults")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioHeroHeader(
    activePreset: VoicePreset,
    isEngineLive: Boolean,
    audioLevel: Float,
    injectActive: Boolean,
    onToggleInject: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_studio_banner),
                contentDescription = "Studio frequency banner",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(174.dp),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(174.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                StudioColors.Bg.copy(alpha = 0.28f),
                                StudioColors.Bg.copy(alpha = 0.88f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioStatusBadge(
                        label = if (injectActive) "INJECTING LIVE" else "STUDIO STANDBY",
                        active = injectActive,
                        warning = !injectActive
                    )
                    Text(
                        text = "48 kHz • STFT",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioColors.Primary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                AnimatedSpectrumVisualizer(
                    isActive = isEngineLive,
                    intensity = if (isEngineLive) audioLevel.coerceAtLeast(0.45f) else 0.25f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activePreset.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = StudioColors.Txt
                        )
                        Text(
                            text = activePreset.tag,
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioColors.Sub
                        )
                    }
                    Button(
                        onClick = onToggleInject,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hero_inject_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (injectActive) StudioColors.RedCont else StudioColors.Primary,
                            contentColor = if (injectActive) StudioColors.Red else StudioColors.OnPrimary
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = if (injectActive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (injectActive) "Stop" else "Start")
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineMethodCard(
    injectMethod: InjectMethod,
    injectActive: Boolean,
    injectStatusMsg: String,
    shizukuStatus: ShizukuStatus,
    rootStatus: RootStatus,
    micGranted: Boolean,
    onSelectMethod: (InjectMethod) -> Unit,
    onToggleInject: () -> Unit,
    onRequestMicPerm: () -> Unit,
    onOpenSetupTab: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SettingsInputComponent,
                        contentDescription = null,
                        tint = StudioColors.Primary
                    )
                    Text(
                        text = "Injection Bridge",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                val backendOk = if (injectMethod == InjectMethod.SHIZUKU) {
                    shizukuStatus.serviceBound || shizukuStatus.permissionGranted
                } else {
                    rootStatus.suAvailable
                }
                StudioStatusBadge(
                    label = if (backendOk) "READY" else "SETUP NEEDED",
                    active = backendOk,
                    warning = !backendOk
                )
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                InjectMethod.entries.forEachIndexed { index, method ->
                    SegmentedButton(
                        selected = injectMethod == method,
                        onClick = { onSelectMethod(method) },
                        shape = SegmentedButtonDefaults.itemShape(index, InjectMethod.entries.size),
                        modifier = Modifier.testTag("method_${method.id}_button")
                    ) {
                        Text(
                            text = if (method == InjectMethod.SHIZUKU) "Shizuku" else "Root / KSU",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Text(
                text = injectStatusMsg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!micGranted) {
                    Button(
                        onClick = onRequestMicPerm,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("grant_mic_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioColors.AmberCont,
                            contentColor = StudioColors.Amber
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Allow Mic")
                    }
                } else {
                    Button(
                        onClick = onToggleInject,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("toggle_inject_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (injectActive) StudioColors.RedCont else StudioColors.GreenCont,
                            contentColor = if (injectActive) StudioColors.Red else StudioColors.Green
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = if (injectActive) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (injectActive) "Stop Injection" else "Start Injection")
                    }
                }

                OutlinedButton(
                    onClick = onOpenSetupTab,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("open_setup_wizard_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Wizard")
                }
            }
        }
    }
}

@Composable
private fun VoicePresetCard(
    preset: VoicePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) StudioColors.PrimaryCont else StudioColors.SurfaceHigh,
        label = "presetBg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) StudioColors.Primary else StudioColors.Line,
        label = "presetBorder"
    )

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("preset_card_${preset.id}"),
        shape = MaterialTheme.shapes.medium,
        color = bg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (selected) StudioColors.Primary else StudioColors.SurfaceHighest),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = if (selected) StudioColors.OnPrimary else StudioColors.Sub,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) StudioColors.OnPrimaryCont else StudioColors.Txt,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.tag,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) StudioColors.Primary else StudioColors.Sub,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickRoutingToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        color = if (checked) StudioColors.GreenCont else StudioColors.SurfaceHigh,
        border = BorderStroke(1.dp, if (checked) StudioColors.Green.copy(alpha = 0.5f) else StudioColors.Line)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) StudioColors.Green else StudioColors.Sub
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (checked) StudioColors.Green else StudioColors.Txt,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.Sub,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ParamSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = StudioColors.Primary,
                activeTrackColor = StudioColors.Primary,
                inactiveTrackColor = StudioColors.SurfaceHighest
            )
        )
    }
}
