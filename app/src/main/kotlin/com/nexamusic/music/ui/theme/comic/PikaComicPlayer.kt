package com.nexamusic.music.ui.theme.comic

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.nexamusic.music.constants.AudioEffectStyleKey
import com.nexamusic.music.models.MediaMetadata
import com.nexamusic.music.playback.PlayerConnection
import com.nexamusic.music.playback.audio.AudioEffectStyle
import com.nexamusic.music.ui.component.BottomSheetState
import com.nexamusic.music.ui.component.SoundEffectsDialog
import com.nexamusic.music.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Full-screen **Pika Comic — Universal Edition** music player.
 * Alternates between **Pop Red** and **Midnight Blue** comic artwork framing
 * per track, paired with a warm ivory paper lower panel, black ink outlines,
 * halftone dot textures, film-strip seek bar, and animated dashed play ring.
 */
@Composable
fun PikaComicPlayer(
    mediaMetadata: MediaMetadata,
    playerConnection: PlayerConnection,
    state: BottomSheetState,
    navController: NavController,
    isLiked: Boolean,
    isPlaying: Boolean,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val (effectStyleId) = rememberPreference(AudioEffectStyleKey, AudioEffectStyle.NONE.id)
    val activeEffect = remember(effectStyleId) { AudioEffectStyle.fromId(effectStyleId) }

    var positionMs by remember { mutableLongStateOf(playerConnection.player.currentPosition.coerceAtLeast(0L)) }
    var durationMs by remember { mutableLongStateOf(playerConnection.player.duration.takeIf { it > 0 } ?: (mediaMetadata.duration * 1000L)) }
    var showMenu by remember { mutableStateOf(false) }
    var showSoundEffects by remember { mutableStateOf(false) }

    LaunchedEffect(mediaMetadata.id, isPlaying) {
        while (isActive) {
            positionMs = playerConnection.player.currentPosition.coerceAtLeast(0L)
            val d = playerConnection.player.duration
            if (d > 0) durationMs = d
            delay(250L)
        }
    }

    // Alternate Pop Red / Midnight Blue comic issue framing deterministically by track ID
    val isBlueIssue = remember(mediaMetadata.id) { (mediaMetadata.id.hashCode() and 1) != 0 }
    val heroTint = if (isBlueIssue) PikaComicTokens.MidnightBlue else PikaComicTokens.PopRed
    val dotTint = if (isBlueIssue) PikaComicTokens.ElectricBlue else PikaComicTokens.DarkCrimson

    val artistLine = remember(mediaMetadata.artists) {
        mediaMetadata.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PikaComicTokens.WarmIvory)
            .comicHalftoneBackground(
                dotColor = PikaComicTokens.InkBlack.copy(alpha = 0.05f),
                spacingDp = 10.dp,
                dotRadiusDp = 1.1.dp,
            ),
    ) {
        // Upper dramatic comic artwork panel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.50f)
                .background(heroTint)
                .comicHalftoneBackground(
                    dotColor = dotTint.copy(alpha = 0.55f),
                    spacingDp = 7.dp,
                    dotRadiusDp = 1.8.dp,
                    gradientDensity = true,
                ),
        ) {
            // Album artwork framed with dramatic comic vignette
            AsyncImage(
                model = mediaMetadata.thumbnailUrl,
                contentDescription = mediaMetadata.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 18.dp, end = 18.dp, top = 74.dp, bottom = 22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(3.5.dp, PikaComicTokens.DeepBlack, RoundedCornerShape(6.dp)),
            )

            // Subtle halftone overlay over artwork edges
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to heroTint.copy(alpha = 0.55f),
                            0.35f to Color.Transparent,
                            0.78f to Color.Transparent,
                            1f to PikaComicTokens.DeepBlack.copy(alpha = 0.38f),
                        )
                    )
            )

            // Header bar: minimize circle, tilted NOW PLAYING label, overflow circle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ComicCircularControl(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Minimize player",
                    onClick = { state.collapseSoft() },
                    size = 42.dp,
                    iconSize = 24.dp,
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    ComicLabel(
                        text = if (isPlaying) "NOW PLAYING" else "PAUSED",
                        rotationDegrees = -2f,
                        dotColor = if (isPlaying) PikaComicTokens.PopRed else PikaComicTokens.InkGrey,
                    )
                    if (activeEffect != AudioEffectStyle.NONE) {
                        ComicLabel(
                            text = activeEffect.title,
                            rotationDegrees = 1.5f,
                            backgroundColor = PikaComicTokens.PopRed,
                        )
                    }
                }

                Box {
                    ComicCircularControl(
                        icon = Icons.Rounded.MoreHoriz,
                        contentDescription = "More options",
                        onClick = { showMenu = true },
                        size = 42.dp,
                        iconSize = 22.dp,
                    )
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier
                            .background(PikaComicTokens.WarmIvory)
                            .border(2.dp, PikaComicTokens.DeepBlack, RoundedCornerShape(6.dp)),
                    ) {
                        DropdownMenuItem(
                            text = { Text("DJ Remix Console", fontWeight = FontWeight.Bold, color = PikaComicTokens.InkBlack) },
                            leadingIcon = { Icon(Icons.Rounded.Tune, null, tint = PikaComicTokens.InkBlack) },
                            onClick = {
                                showMenu = false
                                navController.navigate("dj_console")
                                state.collapseSoft()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Sound Effects (${activeEffect.title})", fontWeight = FontWeight.Bold, color = PikaComicTokens.InkBlack) },
                            leadingIcon = { Icon(Icons.Rounded.Equalizer, null, tint = PikaComicTokens.PopRed) },
                            onClick = {
                                showMenu = false
                                showSoundEffects = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Equalizer", fontWeight = FontWeight.Bold, color = PikaComicTokens.InkBlack) },
                            leadingIcon = { Icon(Icons.Rounded.Equalizer, null, tint = PikaComicTokens.InkBlack) },
                            onClick = {
                                showMenu = false
                                navController.navigate("settings/equalizer")
                                state.collapseSoft()
                            },
                        )
                    }
                }
            }

            // Thick black comic panel divider bar along bottom of artwork
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(PikaComicTokens.DeepBlack)
            )
        }

        // Lower warm ivory paper panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.50f)
                .background(PikaComicTokens.WarmIvory)
                .comicHalftoneBackground(
                    dotColor = PikaComicTokens.InkBlack.copy(alpha = 0.06f),
                    spacingDp = 9.dp,
                    dotRadiusDp = 1.15.dp,
                )
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Track Title + STARRING Artist + Favourite Circle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ComicDisplayText(
                        text = mediaMetadata.title,
                        fontSize = 23f,
                        color = PikaComicTokens.InkBlack,
                        shadowColor = PikaComicTokens.PaperGrey,
                        maxLines = 2,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ComicLabel(text = "STARRING", rotationDegrees = -1.5f)
                        ComicScriptText(
                            text = artistLine,
                            fontSize = 18f,
                            color = PikaComicTokens.InkBlack,
                            maxLines = 1,
                        )
                    }
                }

                ComicCircularControl(
                    icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favourite",
                    onClick = { playerConnection.toggleLike() },
                    size = 46.dp,
                    iconSize = 22.dp,
                    active = isLiked,
                )
            }

            // Signature Film-Strip Progress Bar
            ComicFilmStripSeekBar(
                positionMs = positionMs,
                durationMs = durationMs,
                onSeek = { target ->
                    playerConnection.player.seekTo(target)
                    positionMs = target
                },
            )

            // Playback controls: Shuffle • Prev • Hero Play/Pause (rotating dashed ring) • Next • Repeat
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ComicCircularControl(
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    onClick = { playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled },
                    size = 40.dp,
                    iconSize = 18.dp,
                    active = shuffleModeEnabled,
                )
                ComicCircularControl(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous",
                    onClick = { playerConnection.seekToPrevious() },
                    size = 48.dp,
                    iconSize = 26.dp,
                )
                ComicHeroPlayButton(
                    isPlaying = isPlaying,
                    playIcon = Icons.Rounded.PlayArrow,
                    pauseIcon = Icons.Rounded.Pause,
                    onClick = { playerConnection.player.togglePlayPause() },
                )
                ComicCircularControl(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    onClick = { playerConnection.seekToNext() },
                    size = 48.dp,
                    iconSize = 26.dp,
                )
                ComicCircularControl(
                    icon = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat",
                    onClick = { playerConnection.player.toggleRepeatMode() },
                    size = 40.dp,
                    iconSize = 18.dp,
                    active = repeatMode != Player.REPEAT_MODE_OFF,
                )
            }

            // Bottom irregularly outlined ivory paper toolbar
            ComicPaperSurface(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = PikaComicTokens.VintagePaper,
                shadowOffset = 3.dp,
                borderWidth = 2.4.dp,
                cornerRadius = 10.dp,
                halftoneAlpha = 0.08f,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ComicToolbarItem(icon = Icons.Rounded.Lyrics, label = "Lyrics", onClick = onOpenLyrics)
                    ComicToolbarItem(icon = Icons.AutoMirrored.Rounded.QueueMusic, label = "Queue", onClick = onOpenQueue)
                    ComicToolbarItem(
                        icon = Icons.Rounded.Tune,
                        label = "DJ",
                        onClick = {
                            navController.navigate("dj_console")
                            state.collapseSoft()
                        },
                    )
                    ComicToolbarItem(
                        icon = Icons.Rounded.Equalizer,
                        label = "FX",
                        active = activeEffect != AudioEffectStyle.NONE,
                        onClick = { showSoundEffects = true },
                    )
                    ComicToolbarItem(
                        icon = Icons.Rounded.Equalizer,
                        label = "EQ",
                        onClick = {
                            navController.navigate("settings/equalizer")
                            state.collapseSoft()
                        },
                    )
                }
            }
        }
    }

    if (showSoundEffects) {
        SoundEffectsDialog(onDismiss = { showSoundEffects = false })
    }
}

@Composable
private fun ComicToolbarItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    active: Boolean = false,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) PikaComicTokens.PopRed else PikaComicTokens.DeepBlack,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            fontFamily = PikaComicTokens.ScriptFont,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = if (active) PikaComicTokens.PopRed else PikaComicTokens.InkBlack,
            maxLines = 1,
        )
    }
}

private fun Player.togglePlayPause() {
    if (isPlaying) pause() else play()
}

private fun Player.toggleRepeatMode() {
    repeatMode = when (repeatMode) {
        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
        else -> Player.REPEAT_MODE_OFF
    }
}
