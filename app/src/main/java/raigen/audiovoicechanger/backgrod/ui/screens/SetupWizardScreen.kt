package raigen.audiovoicechanger.backgrod.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import raigen.audiovoicechanger.backgrod.model.RootStatus
import raigen.audiovoicechanger.backgrod.model.ShizukuStatus
import raigen.audiovoicechanger.backgrod.ui.components.StudioStatusBadge
import raigen.audiovoicechanger.backgrod.ui.theme.StudioColors

@Composable
fun SetupWizardScreen(
    shizukuStatus: ShizukuStatus,
    rootStatus: RootStatus,
    micGranted: Boolean,
    audioPermGranted: Boolean,
    overlayGranted: Boolean,
    notifGranted: Boolean,
    moduleActionBusy: Boolean,
    overlayRunning: Boolean,
    onOpenShizukuApp: () -> Unit,
    onRequestShizukuPerm: () -> Unit,
    onBindShizukuService: () -> Unit,
    onRefreshBackends: () -> Unit,
    onInstallModule: () -> Unit,
    onRemoveModule: () -> Unit,
    onRequestMic: () -> Unit,
    onRequestAudio: () -> Unit,
    onRequestNotif: () -> Unit,
    onToggleOverlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("setup_wizard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Connection & Setup Studio",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Shizuku wizard, Root / KernelSU bridge & permissions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onRefreshBackends,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("refresh_backends_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh status")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Probe")
                }
            }
        }

        // Shizuku Interactive Setup Wizard
        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (shizukuStatus.serviceBound) StudioColors.Green.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(StudioColors.PrimaryCont),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = StudioColors.Primary
                                )
                            }
                            Column {
                                Text(
                                    text = "Shizuku Setup Wizard",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Non-root privileged audio routing",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioColors.Sub
                                )
                            }
                        }
                        StudioStatusBadge(
                            label = when {
                                shizukuStatus.serviceBound -> "UID ${shizukuStatus.serviceUid}"
                                shizukuStatus.binderAlive -> "RUNNING"
                                shizukuStatus.appInstalled -> "STOPPED"
                                else -> "MISSING"
                            },
                            active = shizukuStatus.serviceBound,
                            warning = shizukuStatus.binderAlive && !shizukuStatus.serviceBound
                        )
                    }

                    Text(
                        text = shizukuStatus.statusDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    WizardStepRow(
                        stepNum = 1,
                        title = "Install Shizuku App",
                        subtitle = if (shizukuStatus.appInstalled) "moe.shizuku.privileged.api detected" else "Required for wireless ADB audio bridge",
                        completed = shizukuStatus.appInstalled
                    )
                    WizardStepRow(
                        stepNum = 2,
                        title = "Start Shizuku Service",
                        subtitle = if (shizukuStatus.binderAlive) "Binder alive — ready for commands" else "Open Shizuku -> Start via Wireless Debugging",
                        completed = shizukuStatus.binderAlive
                    )
                    WizardStepRow(
                        stepNum = 3,
                        title = "Grant AudixFF Permission",
                        subtitle = if (shizukuStatus.permissionGranted) "API_V23 permission granted" else "Tap Authorize below and allow prompt",
                        completed = shizukuStatus.permissionGranted
                    )
                    WizardStepRow(
                        stepNum = 4,
                        title = "Bind Shizuku AudioService",
                        subtitle = if (shizukuStatus.serviceBound) "AIDL pipe bound (UID ${shizukuStatus.serviceUid})" else "Connects low-latency audio pump",
                        completed = shizukuStatus.serviceBound
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenShizukuApp,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_shizuku_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (shizukuStatus.appInstalled) "Open Shizuku" else "Get Shizuku")
                        }

                        Button(
                            onClick = {
                                if (!shizukuStatus.permissionGranted) onRequestShizukuPerm()
                                else onBindShizukuService()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("authorize_shizuku_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioColors.Primary,
                                contentColor = StudioColors.OnPrimary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (!shizukuStatus.permissionGranted) "Authorize" else "Bind Service")
                        }
                    }
                }
            }
        }

        // Root / Magisk / KernelSU Connection Card
        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (rootStatus.suAvailable) StudioColors.Green.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(StudioColors.GreenCont),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = StudioColors.Green
                                )
                            }
                            Column {
                                Text(
                                    text = "Root & Module Studio",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Manager: ${rootStatus.managerName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioColors.Sub
                                )
                            }
                        }
                        StudioStatusBadge(
                            label = if (rootStatus.suAvailable) "UID ${rootStatus.uid}" else "NO ROOT",
                            active = rootStatus.suAvailable
                        )
                    }

                    Text(
                        text = rootStatus.statusDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        color = StudioColors.Bg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StudioColors.Line)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = StudioColors.Primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "su -> ${if (rootStatus.suAvailable) rootStatus.suPath else "not granted"} • Module: ${
                                    when {
                                        rootStatus.moduleRemovePending -> "Removing on reboot"
                                        rootStatus.moduleInstalled -> "Installed"
                                        else -> "Not installed"
                                    }
                                }",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioColors.Txt
                            )
                        }
                    }

                    AnimatedVisibility(visible = moduleActionBusy) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Updating Magisk / KernelSU module...", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onInstallModule,
                            enabled = !moduleActionBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("install_root_module_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioColors.GreenCont,
                                contentColor = StudioColors.Green
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Install Module")
                        }
                        OutlinedButton(
                            onClick = onRemoveModule,
                            enabled = !moduleActionBusy && rootStatus.moduleInstalled,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("remove_root_module_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = StudioColors.Red,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Remove")
                        }
                    }
                }
            }
        }

        // Permissions & Floating Studio Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Device Permissions & Overlay",
                        style = MaterialTheme.typography.titleMedium
                    )

                    PermissionActionRow(
                        title = "Microphone Capture",
                        subtitle = "Required for live voice morphing",
                        granted = micGranted,
                        icon = Icons.Rounded.Mic,
                        actionLabel = "Allow",
                        onAction = onRequestMic
                    )
                    PermissionActionRow(
                        title = "Audio Library Access",
                        subtitle = "Scan device music tracks",
                        granted = audioPermGranted,
                        icon = Icons.Rounded.AdminPanelSettings,
                        actionLabel = "Allow",
                        onAction = onRequestAudio
                    )
                    PermissionActionRow(
                        title = "Floating Studio Overlay",
                        subtitle = if (overlayRunning) "Bubble active over games" else "Draw voice bubble on screen",
                        granted = overlayGranted,
                        icon = Icons.Rounded.Layers,
                        actionLabel = if (!overlayGranted) "Enable" else if (overlayRunning) "Stop" else "Launch",
                        onAction = onToggleOverlay
                    )
                    PermissionActionRow(
                        title = "Foreground Notifications",
                        subtitle = "Keep background voice service alive",
                        granted = notifGranted,
                        icon = Icons.Rounded.Notifications,
                        actionLabel = "Allow",
                        onAction = onRequestNotif
                    )
                }
            }
        }
    }
}

@Composable
private fun WizardStepRow(
    stepNum: Int,
    title: String,
    subtitle: String,
    completed: Boolean
) {
    val bg by animateColorAsState(
        targetValue = if (completed) StudioColors.GreenCont.copy(alpha = 0.65f) else StudioColors.SurfaceHigh,
        label = "stepBg"
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, if (completed) StudioColors.Green.copy(alpha = 0.4f) else StudioColors.Line)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (completed) "Completed" else "Pending",
                tint = if (completed) StudioColors.Green else StudioColors.Sub,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$stepNum. $title",
                    style = MaterialTheme.typography.titleSmall,
                    color = StudioColors.Txt,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.Sub
                )
            }
        }
    }
}

@Composable
private fun PermissionActionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioColors.SurfaceHigh,
        border = BorderStroke(1.dp, StudioColors.Line)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (granted) StudioColors.GreenCont else StudioColors.AmberCont),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (granted) StudioColors.Green else StudioColors.Amber,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.Sub
                )
            }
            OutlinedButton(
                onClick = onAction,
                modifier = Modifier.height(44.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (granted && actionLabel == "Allow") "OK" else actionLabel)
            }
        }
    }
}
