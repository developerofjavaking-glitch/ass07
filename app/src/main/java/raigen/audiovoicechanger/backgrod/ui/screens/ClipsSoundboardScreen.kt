package raigen.audiovoicechanger.backgrod.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import raigen.audiovoicechanger.backgrod.R
import raigen.audiovoicechanger.backgrod.model.SoundClip
import raigen.audiovoicechanger.backgrod.ui.components.AnimatedNoInternetCard
import raigen.audiovoicechanger.backgrod.ui.theme.StudioColors

@Composable
fun ClipsSoundboardScreen(
    clips: List<SoundClip>,
    playingClipId: String?,
    selectedCategory: String,
    searchQuery: String,
    isOnline: Boolean,
    onCategoryChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onPlayClip: (SoundClip) -> Unit,
    onStopClip: () -> Unit,
    onToggleLike: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onImportLocalClip: () -> Unit,
    onRenameLocalClip: (String, String) -> Unit,
    onDeleteLocalClip: (String) -> Unit,
    onRetryNetwork: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = listOf("All", "Gaming", "Meme", "Anime", "Radio", "Favorites", "Local")
    var renameClip by remember { mutableStateOf<SoundClip?>(null) }
    var renameInput by remember { mutableStateOf("") }

    val filtered = remember(clips, selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        clips.filter { clip ->
            val catOk = when (selectedCategory) {
                "All" -> true
                "Favorites" -> clip.isFavorite
                "Local" -> clip.isLocal
                else -> clip.category.equals(selectedCategory, ignoreCase = true)
            }
            val searchOk = q.isEmpty() || clip.title.lowercase().contains(q) || clip.category.lowercase().contains(q)
            catOk && searchOk
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("clips_soundboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_clips_hero),
                        contentDescription = "Soundboard launchpad art",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        StudioColors.Bg.copy(alpha = 0.25f),
                                        StudioColors.Bg.copy(alpha = 0.9f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Soundboard Clips",
                                style = MaterialTheme.typography.titleLarge,
                                color = StudioColors.Txt
                            )
                            Text(
                                text = "Instant gaming FX • works offline & live",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioColors.Sub
                            )
                        }
                        Button(
                            onClick = onImportLocalClip,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("import_local_clip_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioColors.Primary,
                                contentColor = StudioColors.OnPrimary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Clip")
                        }
                    }
                }
            }
        }

        if (!isOnline) {
            item {
                AnimatedNoInternetCard(
                    onRetry = onRetryNetwork,
                    compact = true
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clips_search_input"),
                singleLine = true,
                placeholder = { Text("Search sound effects or local clips...") },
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
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onCategoryChange(cat) },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudioColors.PrimaryCont,
                            selectedLabelColor = StudioColors.Primary
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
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
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = StudioColors.Sub,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No clips match \"$selectedCategory\"",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Switch category or tap Add Clip to import your own sound FX.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            val rows = filtered.chunked(2)
            rows.forEach { pair ->
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { clip ->
                            ClipCard(
                                clip = clip,
                                isPlaying = playingClipId == clip.id,
                                onTogglePlay = {
                                    if (playingClipId == clip.id) onStopClip() else onPlayClip(clip)
                                },
                                onToggleLike = { onToggleLike(clip.id) },
                                onToggleFav = { onToggleFavorite(clip.id) },
                                onRename = if (clip.isLocal) {
                                    {
                                        renameClip = clip
                                        renameInput = clip.title
                                    }
                                } else null,
                                onDelete = if (clip.isLocal) {
                                    { onDeleteLocalClip(clip.id) }
                                } else null,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    renameClip?.let { clip ->
        AlertDialog(
            onDismissRequest = { renameClip = null },
            title = { Text("Rename Clip") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    label = { Text("Clip Title") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameLocalClip(clip.id, renameInput)
                        renameClip = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameClip = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ClipCard(
    clip: SoundClip,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleFav: () -> Unit,
    onRename: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onTogglePlay)
            .testTag("clip_card_${clip.id}"),
        shape = MaterialTheme.shapes.medium,
        color = if (isPlaying) StudioColors.GreenCont else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (isPlaying) StudioColors.Green else MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = StudioColors.SurfaceHigh,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = clip.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioColors.Primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) StudioColors.Green else StudioColors.PrimaryCont),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Stop clip" else "Play clip",
                        tint = if (isPlaying) StudioColors.Bg else StudioColors.Primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = clip.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "${clip.durationSec}s • ${clip.plays} plays",
                style = MaterialTheme.typography.labelSmall,
                color = StudioColors.Sub
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleLike, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (clip.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Like clip",
                            tint = if (clip.isLiked) StudioColors.Red else StudioColors.Sub,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onToggleFav, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (clip.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Favorite clip",
                            tint = if (clip.isFavorite) StudioColors.Amber else StudioColors.Sub,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (onRename != null && onDelete != null) {
                    Row {
                        IconButton(onClick = onRename, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Rename", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete",
                                tint = StudioColors.Red,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
