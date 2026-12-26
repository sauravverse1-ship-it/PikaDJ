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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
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
import com.nexamusic.music.extensions.togglePlayPause
import com.nexamusic.music.extensions.toggleRepeatMode
import com.nexamusic.music.models.MediaMetadata
import com.nexamusic.music.playback.PlayerConnection
import com.nexamusic.music.playback.audio.AudioEffectStyle
import com.nexamusic.music.ui.component.BottomSheetState
import com.nexamusic.music.ui.component.SoundEffectsDialog
import com.nexamusic.music.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * **PIKA DJ — COMIC UNIVERSE 2.0** Full-Screen Music Player.
 * Dramatic manga-framed upper artwork plate contrasted against a quiet,
 * warm ivory editorial paper lower section with generous negative space,
 * cached print textures, film-strip seek bar, and custom ink controls.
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
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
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

    // Alternate primary accent / secondary manga plate deterministically per track
    val isSecondaryPlate = remember(mediaMetadata.id) { (mediaMetadata.id.hashCode() and 1) != 0 }
    val heroPlateColor = if (isSecondaryPlate) palette.blue else palette.red
    val artistLine = remember(mediaMetadata.artists) {
        mediaMetadata.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" }
    }
    val stroke = config.inkThicknessDp.coerceIn(1.5f, 3.6f).dp
    val paperGrain = (0.04f * config.paperGrainIntensity * config.textureIntensity).coerceIn(0f, 0.1f)
    val htAlpha = (0.05f * config.halftoneDensity * config.textureIntensity).coerceIn(0f, 0.12f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.paper)
            .comicPaperGrain(inkColor = palette.ink, intensity = paperGrain),
    ) {
        // Upper dramatic illustrated artwork plate
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.51f)
                .background(heroPlateColor)
                .then(
                    if (config.textureIntensity > 0.05f) {
                        Modifier.comicScreentonePattern(
                            lineColor = palette.deepInk.copy(alpha = 0.14f * config.textureIntensity),
                            spacingDp = 6.dp,
                        )
                    } else Modifier
                )
                .then(
                    if (config.topographicVisible) {
                        Modifier.comicTopographicContours(
                            lineColor = palette.paper.copy(alpha = 0.14f),
                            lineCount = 6,
                        )
                    } else Modifier
                )
                .then(
                    if (config.halftoneDensity > 0.05f) {
                        Modifier.comicHalftoneBackground(
                            dotColor = palette.deepInk.copy(alpha = 0.28f * config.halftoneDensity * config.artworkTreatment),
                            spacingDp = 9.dp,
                            dotRadiusDp = 1.6.dp,
                            gradientDensity = true,
                        )
                    } else Modifier
                ),
        ) {
            // Framed actual album artwork (never replaced with fake illustrations)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 18.dp, end = 18.dp, top = 74.dp, bottom = 20.dp)
                    .then(
                        if (config.decorationsVisible) {
                            Modifier.comicRegistrationTicks(
                                color = palette.paper.copy(alpha = 0.7f),
                                tickLengthDp = 10.dp,
                                insetDp = 0.dp,
                            )
                        } else Modifier
                    ),
            ) {
                AsyncImage(
                    model = mediaMetadata.thumbnailUrl,
                    contentDescription = mediaMetadata.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (config.decorationsVisible) 6.dp else 0.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .border(stroke + 1.dp, palette.deepInk, RoundedCornerShape(5.dp)),
                )
            }

            // Delicate vertical edge vignette for editorial depth
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to heroPlateColor.copy(alpha = 0.42f * config.artworkTreatment),
                            0.28f to Color.Transparent,
                            0.82f to Color.Transparent,
                            1f to palette.deepInk.copy(alpha = 0.30f * config.artworkTreatment),
                        )
                    )
            )

            // Header bar: minimize circle, black NOW PLAYING banner, overflow circle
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

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    ComicLabel(
                        text = if (isPlaying) "NOW PLAYING" else "PAUSED",
                        rotationDegrees = -1.6f,
                        dotColor = if (isPlaying) palette.red else palette.inkGrey,
                    )
                    if (activeEffect != AudioEffectStyle.NONE) {
                        ComicLabel(
                            text = activeEffect.title,
                            rotationDegrees = 1.4f,
                            backgroundColor = palette.red,
                            textColor = palette.paper,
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
                            .background(palette.paper)
                            .border(stroke, palette.deepInk, RoundedCornerShape(6.dp)),
                    ) {
                        DropdownMenuItem(
                            text = { Text("DJ Remix Console", fontWeight = FontWeight.Bold, color = palette.ink) },
                            leadingIcon = { Icon(Icons.Rounded.Tune, null, tint = palette.ink) },
                            onClick = {
                                showMenu = false
                                navController.navigate("dj_console")
                                state.collapseSoft()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Sound Effects (${activeEffect.title})", fontWeight = FontWeight.Bold, color = palette.ink) },
                            leadingIcon = { Icon(Icons.Rounded.Equalizer, null, tint = palette.red) },
                            onClick = {
                                showMenu = false
                                showSoundEffects = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Equalizer", fontWeight = FontWeight.Bold, color = palette.ink) },
                            leadingIcon = { Icon(Icons.Rounded.Equalizer, null, tint = palette.ink) },
                            onClick = {
                                showMenu = false
                                navController.navigate("settings/equalizer")
                                state.collapseSoft()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Comic Universe Studio", fontWeight = FontWeight.Bold, color = palette.ink) },
                            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, tint = palette.blue) },
                            onClick = {
                                showMenu = false
                                navController.navigate("settings/appearance/comic")
                                state.collapseSoft()
                            },
                        )
                    }
                }
            }

            // Crisp editorial panel divider rule separating artwork from ivory lower sheet
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(stroke + 1.5.dp)
                    .background(palette.deepInk)
            )
        }

        // Lower quiet ivory paper editorial control sheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.49f)
                .background(palette.paper)
                .comicPaperGrain(inkColor = palette.ink, intensity = paperGrain)
                .then(
                    if (htAlpha > 0.004f) {
                        Modifier.comicHalftoneBackground(
                            dotColor = palette.ink.copy(alpha = htAlpha),
                            spacingDp = 10.dp,
                            dotRadiusDp = 1.0.dp,
                        )
                    } else Modifier
                )
                .then(
                    if (config.topographicVisible) {
                        Modifier.comicTopographicContours(
                            lineColor = palette.ink.copy(alpha = 0.04f),
                            lineCount = 5,
                            topOffsetFraction = 0.12f,
                            seed = 7,
                        )
                    } else Modifier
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
                Column(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ComicDisplayText(
                        text = mediaMetadata.title,
                        fontSize = 22f,
                        color = palette.ink,
                        shadowColor = palette.paperGrey,
                        maxLines = 2,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ComicLabel(text = "STARRING", rotationDegrees = -1.2f)
                        ComicScriptText(
                            text = artistLine,
                            fontSize = 17.5f,
                            color = palette.ink,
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

            // Signature Film-Strip Seek Bar
            ComicFilmStripSeekBar(
                positionMs = positionMs,
                durationMs = durationMs,
                onSeek = { target ->
                    playerConnection.player.seekTo(target)
                    positionMs = target
                },
            )

            // Playback controls: Shuffle • Prev • Hero Play/Pause • Next • Repeat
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

            // Organic outlined bottom paper toolbar: Lyrics · Queue · DJ · FX · EQ
            ComicPaperSurface(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = palette.vintagePaper,
                shadowOffset = (config.shadowIntensity * 3f).dp,
                borderWidth = stroke,
                cornerRadius = 10.dp,
                halftoneAlpha = 0.03f,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ComicToolbarChip(Icons.Rounded.Lyrics, "Lyrics", onClick = onOpenLyrics)
                    ComicToolbarChip(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", onClick = onOpenQueue)
                    ComicToolbarChip(
                        Icons.Rounded.Tune,
                        "DJ",
                        onClick = {
                            navController.navigate("dj_console")
                            state.collapseSoft()
                        },
                    )
                    ComicToolbarChip(
                        Icons.Rounded.Equalizer,
                        if (activeEffect != AudioEffectStyle.NONE) activeEffect.title.take(6) else "FX",
                        highlighted = activeEffect != AudioEffectStyle.NONE,
                        onClick = { showSoundEffects = true },
                    )
                    ComicToolbarChip(
                        Icons.Rounded.Equalizer,
                        "EQ",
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
private fun ComicToolbarChip(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (highlighted) palette.red else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) palette.paper else palette.deepInk,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            fontFamily = config.secondaryFont.toFontFamily(),
            fontStyle = config.secondaryFont.defaultStyle(),
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = if (highlighted) palette.paper else palette.ink,
            maxLines = 1,
        )
    }
}
