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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.navigation.NavController
import androidx.palette.graphics.Palette
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.nexamusic.music.constants.AudioEffectStyleKey
import com.nexamusic.music.extensions.togglePlayPause
import com.nexamusic.music.extensions.toggleRepeatMode
import com.nexamusic.music.models.MediaMetadata
import com.nexamusic.music.playback.PlayerConnection
import com.nexamusic.music.playback.audio.AudioEffectStyle
import com.nexamusic.music.ui.component.BottomSheetState
import com.nexamusic.music.ui.component.SoundEffectsDialog
import com.nexamusic.music.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * **PIKA DJ — COMIC UNIVERSE 2.0** Full-Bleed Player.
 * Follows the exact proportions and calm hierarchy of PikaDJ's native Full-Bleed
 * (`Player_v2` HERO) player — uninterrupted edge-to-edge album artwork with smooth
 * bottom fade, overlay grab handle, inline Title/Artist/Like/More row, signature
 * Film-Strip Seek Bar, and subtle editorial halftone/paper grain seamlessly integrated.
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
    canvasController: com.nexamusic.music.ui.player.CanvasVideoController? = null,
    hasCanvasVideo: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val djState by playerConnection.djRemixController.state.collectAsState()
    val (effectStyleId) = rememberPreference(AudioEffectStyleKey, AudioEffectStyle.NONE.id)
    val activeEffect = remember(effectStyleId) { AudioEffectStyle.fromId(effectStyleId) }

    var positionMs by remember { mutableLongStateOf(playerConnection.player.currentPosition.coerceAtLeast(0L)) }
    var durationMs by remember { mutableLongStateOf(playerConnection.player.duration.takeIf { it > 0 } ?: (mediaMetadata.duration * 1000L)) }
    var showMenu by remember { mutableStateOf(false) }
    var showSoundEffects by remember { mutableStateOf(false) }
    var adaptiveAccent by remember(mediaMetadata.id) { mutableStateOf<Color?>(null) }

    // Sample editorial dominant accent directly from the album cover when enabled in Studio
    LaunchedEffect(mediaMetadata.id, mediaMetadata.thumbnailUrl, config.artworkAdaptiveAccent) {
        if (!config.artworkAdaptiveAccent || mediaMetadata.thumbnailUrl.isNullOrBlank()) {
            adaptiveAccent = null
            return@LaunchedEffect
        }
        val sampled = withContext(Dispatchers.IO) {
            runCatching {
                val loader = ImageLoader(context)
                val req = ImageRequest.Builder(context)
                    .data(mediaMetadata.thumbnailUrl)
                    .allowHardware(false)
                    .size(160)
                    .build()
                val bmp = loader.execute(req).image?.toBitmap() ?: return@runCatching null
                val p = Palette.from(bmp).generate()
                val argb = p.getVibrantColor(p.getMutedColor(p.getDominantColor(0)))
                if (argb != 0) Color(argb) else null
            }.getOrNull()
        }
        adaptiveAccent = sampled
    }

    LaunchedEffect(mediaMetadata.id, isPlaying) {
        while (isActive) {
            positionMs = playerConnection.player.currentPosition.coerceAtLeast(0L)
            val d = playerConnection.player.duration
            if (d > 0) durationMs = d
            delay(250L)
        }
    }

    val isSecondaryPlate = remember(mediaMetadata.id) { (mediaMetadata.id.hashCode() and 1) != 0 }
    val heroTint = adaptiveAccent ?: if (isSecondaryPlate) palette.blue else palette.red
    val duotoneFilter = remember(config.artworkTreatment) { createComicDuotoneFilter(config.artworkTreatment) }
    val artistLine = remember(mediaMetadata.artists) {
        mediaMetadata.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" }
    }
    val stroke = config.inkThicknessDp.coerceIn(1.4f, 2.6f).dp
    val subtleGrain = (0.03f * config.paperGrainIntensity * config.textureIntensity).coerceIn(0f, 0.07f)
    val subtleHt = (0.045f * config.halftoneDensity * config.textureIntensity).coerceIn(0f, 0.11f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.paper),
    ) {
        // 1. Uninterrupted Full-Bleed album artwork (top 68%, behind status bar — exact HERO look)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxSize(0.68f)
                .align(Alignment.TopCenter)
                .background(heroTint),
        ) {
            AsyncImage(
                model = mediaMetadata.thumbnailUrl,
                contentDescription = mediaMetadata.title,
                contentScale = ContentScale.Crop,
                colorFilter = duotoneFilter,
                modifier = Modifier.fillMaxSize(),
            )

            // Live Spotify / Apple Canvas video layer (stays visible on top of album art)
            if (canvasController != null && hasCanvasVideo) {
                com.nexamusic.music.ui.player.CanvasVideoSurface(
                    controller = canvasController,
                    crop = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Optional subtle comic print tint when user raises Artwork Treatment in Studio
            if (config.artworkTreatment > 0.25f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(heroTint.copy(alpha = 0.14f * (config.artworkTreatment - 0.25f)))
                )
            }

            // Optional fine halftone print gradient strictly along lower fade edge
            if (subtleHt > 0.008f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .comicHalftoneBackground(
                            dotColor = palette.deepInk.copy(alpha = subtleHt * 1.4f),
                            spacingDp = 9.dp,
                            dotRadiusDp = 1.2.dp,
                            gradientDensity = true,
                        )
                )
            }

            // Exact Full-Bleed smooth gradient overlay: light top scrim + silky ivory bottom melt
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.00f to palette.deepInk.copy(alpha = 0.34f),
                            0.16f to Color.Transparent,
                            0.50f to Color.Transparent,
                            0.74f to palette.paper.copy(alpha = 0.52f),
                            0.89f to palette.paper.copy(alpha = 0.92f),
                            1.00f to palette.paper,
                        )
                    )
            )

            // Native Player_v2-style top overlay grab handle + optional subtle effect stamp
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.5.dp)
                        .clip(CircleShape)
                        .background(palette.paper.copy(alpha = 0.85f))
                        .border(0.8.dp, palette.deepInk.copy(alpha = 0.45f), CircleShape)
                        .clickable { state.collapseSoft() }
                )
                if (activeEffect != AudioEffectStyle.NONE) {
                    ComicLabel(
                        text = activeEffect.title,
                        rotationDegrees = 0f,
                        backgroundColor = palette.red,
                        textColor = palette.paper,
                        dotColor = palette.paper,
                    )
                }
            }
        }

        // 2. Native Player_v2-style lower controls fused with Comic Universe 2.0 typography & textures
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .comicPaperGrain(inkColor = palette.ink, intensity = subtleGrain)
                .padding(horizontal = 24.dp)
                .padding(top = 4.dp, bottom = 14.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Exact Player_v2 header row: Title + Artist (left) · Like + More (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = mediaMetadata.title.uppercase(),
                        fontFamily = config.displayFont.toFontFamily(),
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        lineHeight = 25.sp,
                        letterSpacing = (-0.4).sp,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ComicScriptText(
                        text = artistLine,
                        fontSize = 18.5f,
                        color = palette.inkGrey,
                        maxLines = 1,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ComicCircularControl(
                        icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favourite",
                        onClick = { playerConnection.toggleLike() },
                        size = 38.dp,
                        iconSize = 19.dp,
                        borderWidth = stroke,
                        shadowOffset = (config.shadowIntensity * 2f).dp,
                        active = isLiked,
                    )
                    Box {
                        ComicCircularControl(
                            icon = Icons.Rounded.MoreHoriz,
                            contentDescription = "More options",
                            onClick = { showMenu = true },
                            size = 38.dp,
                            iconSize = 19.dp,
                            borderWidth = stroke,
                            shadowOffset = (config.shadowIntensity * 2f).dp,
                        )
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier
                                .background(palette.paper)
                                .border(stroke, palette.deepInk, RoundedCornerShape(8.dp)),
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
                                text = { Text("Share Issue Cover", fontWeight = FontWeight.Bold, color = palette.ink) },
                                leadingIcon = { Icon(Icons.Rounded.Share, null, tint = palette.red) },
                                onClick = {
                                    showMenu = false
                                    scope.launch {
                                        shareComicIssueCover(
                                            context = context,
                                            title = mediaMetadata.title,
                                            artist = artistLine,
                                            artworkUrl = mediaMetadata.thumbnailUrl,
                                            palette = palette.copy(red = heroTint),
                                        )
                                    }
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
            }

            // Signature Film-Strip Seek Bar (sleek editorial progress)
            ComicFilmStripSeekBar(
                positionMs = positionMs,
                durationMs = durationMs,
                onSeek = { target ->
                    playerConnection.player.seekTo(target)
                    positionMs = target
                },
            )

            // Balanced transport controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ComicCircularControl(
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    onClick = { playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled },
                    size = 38.dp,
                    iconSize = 18.dp,
                    borderWidth = 1.3.dp,
                    shadowOffset = 0.dp,
                    active = shuffleModeEnabled,
                )
                ComicCircularControl(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous",
                    onClick = { playerConnection.seekToPrevious() },
                    size = 48.dp,
                    iconSize = 26.dp,
                    borderWidth = stroke,
                    shadowOffset = (config.shadowIntensity * 2.2f).dp,
                )
                ComicHeroPlayButton(
                    isPlaying = isPlaying,
                    playIcon = Icons.Rounded.PlayArrow,
                    pauseIcon = Icons.Rounded.Pause,
                    bpm = djState.deckA.bpm.takeIf { it > 40f },
                    onClick = { playerConnection.player.togglePlayPause() },
                )
                ComicCircularControl(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    onClick = { playerConnection.seekToNext() },
                    size = 48.dp,
                    iconSize = 26.dp,
                    borderWidth = stroke,
                    shadowOffset = (config.shadowIntensity * 2.2f).dp,
                )
                ComicCircularControl(
                    icon = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat",
                    onClick = { playerConnection.player.toggleRepeatMode() },
                    size = 38.dp,
                    iconSize = 18.dp,
                    borderWidth = 1.3.dp,
                    shadowOffset = 0.dp,
                    active = repeatMode != Player.REPEAT_MODE_OFF,
                )
            }

            // Native Player_v2-style bottom action row: Lyrics · DJ · FX · EQ · Queue
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ComicFooterAction(Icons.Rounded.Lyrics, "Lyrics", onClick = onOpenLyrics)
                ComicFooterAction(Icons.Rounded.Tune, "DJ", onClick = {
                    navController.navigate("dj_console")
                    state.collapseSoft()
                })
                ComicFooterAction(
                    Icons.Rounded.Equalizer,
                    if (activeEffect != AudioEffectStyle.NONE) activeEffect.title.take(6) else "FX",
                    active = activeEffect != AudioEffectStyle.NONE,
                    onClick = { showSoundEffects = true },
                )
                ComicFooterAction(Icons.Rounded.Equalizer, "EQ", onClick = {
                    navController.navigate("settings/equalizer")
                    state.collapseSoft()
                })
                ComicFooterAction(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", onClick = onOpenQueue)
            }
        }
    }

    if (showSoundEffects) {
        SoundEffectsDialog(onDismiss = { showSoundEffects = false })
    }
}

@Composable
private fun ComicFooterAction(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalPikaComicPalette.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) palette.red else palette.ink.copy(alpha = 0.82f),
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            fontFamily = PikaComicTokens.BodyFont,
            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontSize = 10.sp,
            color = if (active) palette.red else palette.inkGrey,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
