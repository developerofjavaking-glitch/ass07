package raigen.audiovoicechanger.backgrod.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import raigen.audiovoicechanger.backgrod.model.AudioBoostMode
import raigen.audiovoicechanger.backgrod.model.AudioItem
import raigen.audiovoicechanger.backgrod.model.VoicePresets
import raigen.audiovoicechanger.backgrod.ui.components.AnimatedSpectrumVisualizer
import raigen.audiovoicechanger.backgrod.ui.theme.StudioColors

@Composable
fun AudioLibraryScreen(
    tracks: List<AudioItem>,
    currentTrack: AudioItem?,
    isPlaying: Boolean,
    isLooping: Boolean,
    positionMs: Long,
    durationMs: Long,
    boostMode: AudioBoostMode,
    activePresetId: String,
    searchQuery: String,
    audioLevel: Float,
    hasAudioPerm: Boolean,
    overlayRunning: Boolean,
    onSearchChange: (String) -> Unit,
    onImportAudio: () -> Unit,
    onRequestAudioPerm: () -> Unit,
    onPlayTrack: (AudioItem) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onToggleLoop: () -> Unit,
    onCycleBoost: () -> Unit,
    onSelectPreset: (String) -> Unit,
    onRenameTrack: (AudioItem, String) -> Unit,
    onDeleteTrack: (AudioItem) -> Unit,
    onMaxVolume: () -> Unit,
    onToggleOverlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    var renamingItem by remember { mutableStateOf<AudioItem?>(null) }
    var renameText by remember { mutableStateOf("") }

    val filtered = remember(tracks, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) tracks
        else tracks.filter {
            it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("audio_library_screen")
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Audio Studio Deck",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "${filtered.size} tracks ready • ${boostMode.label} EQ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onToggleOverlay,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("audio_overlay_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = "Toggle floating overlay",
                                tint = if (overlayRunning) StudioColors.Green else StudioColors.Primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (overlayRunning) "Live" else "Overlay")
                        }
                        Button(
                            onClick = onImportAudio,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("import_audio_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioColors.PrimaryCont,
                                contentColor = StudioColors.OnPrimaryCont
                            )
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Import audio")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Import")
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audio_search_input"),
                    singleLine = true,
                    placeholder = { Text("Search tracks or artists...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    shape = RoundedCornerShape(16.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoicePresets.ALL.forEach { preset ->
                        FilterChip(
                            selected = preset.id == activePresetId,
                            onClick = { onSelectPreset(preset.id) },
                            label = { Text(preset.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioColors.PrimaryCont,
                                selectedLabelColor = StudioColors.Primary
                            )
                        )
                    }
                }
            }

            if (!hasAudioPerm && tracks.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = StudioColors.Primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Load Local Music & Voice Clips",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Grant audio library access to scan device music, or tap Import to pick any audio file with zero permissions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onRequestAudioPerm,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("grant_audio_perm_button")
                                ) {
                                    Text("Scan Device Audio")
                                }
                                OutlinedButton(
                                    onClick = onImportAudio,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Pick File")
                                }
                            }
                        }
                    }
                }
            } else if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = StudioColors.Sub,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No audio tracks found",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Tap Import above to add MP3, WAV, OGG, or M4A tracks.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val isCurrent = currentTrack?.id == item.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onPlayTrack(item) }
                            .testTag("audio_track_row_${item.id}"),
                        shape = MaterialTheme.shapes.medium,
                        color = if (isCurrent) StudioColors.PrimaryCont else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) StudioColors.Primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isCurrent) StudioColors.Primary else StudioColors.SurfaceHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AudioFile,
                                    contentDescription = null,
                                    tint = if (isCurrent) StudioColors.OnPrimary else StudioColors.Primary
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCurrent) StudioColors.OnPrimaryCont else StudioColors.Txt,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.artist} • ${formatMs(item.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioColors.Sub,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (item.isImported) {
                                IconButton(
                                    onClick = {
                                        renamingItem = item
                                        renameText = item.title
                                    }
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename track")
                                }
                                IconButton(onClick = { onDeleteTrack(item) }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete track",
                                        tint = StudioColors.Red
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Player Dock
        Surface(
            color = StudioColors.NavBg,
            border = BorderStroke(1.dp, StudioColors.Line)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentTrack?.title ?: "No track playing",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatMs(positionMs)} / ${formatMs(durationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioColors.Sub
                        )
                    }
                    AnimatedSpectrumVisualizer(
                        isActive = isPlaying,
                        intensity = audioLevel,
                        barCount = 14,
                        modifier = Modifier
                            .width(72.dp)
                            .height(26.dp)
                    )
                }

                Slider(
                    value = if (durationMs > 0) positionMs.toFloat().coerceIn(0f, durationMs.toFloat()) else 0f,
                    onValueChange = { onSeek(it.toLong()) },
                    valueRange = 0f..(durationMs.coerceAtLeast(1L).toFloat()),
                    colors = SliderDefaults.colors(
                        thumbColor = StudioColors.Primary,
                        activeTrackColor = StudioColors.Primary,
                        inactiveTrackColor = StudioColors.SurfaceHighest
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = boostMode != AudioBoostMode.NORMAL,
                        onClick = onCycleBoost,
                        label = { Text(boostMode.label) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Equalizer,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("boost_mode_chip")
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = onToggleLoop, modifier = Modifier.testTag("loop_button")) {
                            Icon(
                                Icons.Rounded.Repeat,
                                contentDescription = "Loop track",
                                tint = if (isLooping) StudioColors.Green else StudioColors.Sub
                            )
                        }
                        IconButton(onClick = onPrevTrack, modifier = Modifier.testTag("prev_track_button")) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track")
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(StudioColors.Primary)
                                .clickable(onClick = onTogglePlayPause)
                                .testTag("play_pause_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = StudioColors.OnPrimary
                            )
                        }
                        IconButton(onClick = onNextTrack, modifier = Modifier.testTag("next_track_button")) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next track")
                        }
                        IconButton(onClick = onMaxVolume, modifier = Modifier.testTag("max_vol_button")) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Maximize volume")
                        }
                    }
                }
            }
        }
    }

    renamingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { renamingItem = null },
            title = { Text("Rename Track") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Title") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameTrack(item, renameText)
                        renamingItem = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingItem = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun formatMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000
    val m = totalSec / 60
    val s = totalSec % 60
    return "$m:${s.toString().padStart(2, '0')}"
}
