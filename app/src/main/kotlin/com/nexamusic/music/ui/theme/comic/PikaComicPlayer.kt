package com.nexamusic.music.ui.theme.comic

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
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
import kotlin.math.roundToInt
import kotlin.random.Random

/** Diagonal comic panel clip rising ~8.5° from left to right. */
private class DiagonalComicPanelShape(
    private val leftBottomFrac: Float = 0.96f,
    private val rightBottomFrac: Float = 0.78f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height * rightBottomFrac)
            lineTo(0f, size.height * leftBottomFrac)
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * **PIKA DJ — COMIC UNIVERSE 2.0** Flagship Player — faithful to the supplied
 * manga / retro-comic broadcast reference design:
 * - Diagonal halftone-screened artwork hero panel (+ live Canvas video!)
 * - Tilted `CHANNEL 94 • ON AIR` pill, pager dots, `MEANWHILE, ON CHANNEL 94...` caption box
 * - City-spike ink silhouette + torn-ivory diagonal ribbon + gradient halftone fade band
 * - Tilted heavy display title with hard offset shadow + `STARRING` badge & script artist
 * - Inline film-strip seek bar (`elapsed  [film strip]  duration`)
 * - Orbiting beaded dashed ring Hero Play/Pause (solid ink circle)
 * - Hand-inked floating bottom dock (`Lyrics · Queue · DJ · FX · Sound`)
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

    // Sample bold editorial halftone tint directly from the album artwork when enabled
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
                val argb = p.getVibrantColor(p.getDarkVibrantColor(p.getMutedColor(p.getDominantColor(0))))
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
    val subtleGrain = (0.025f * config.paperGrainIntensity * config.textureIntensity).coerceIn(0f, 0.06f)
    val leftCut = 0.96f
    val rightCut = 0.78f
    val panelShape = remember { DiagonalComicPanelShape(leftCut, rightCut) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.paper)
            .comicPaperGrain(inkColor = palette.ink, intensity = subtleGrain),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. TOP DIAGONAL HALFTONE-SCREENED ARTWORK HERO (~51% height)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.54f),
            ) {
                // Clipped artwork + Canvas + halftone dot screen + city spikes
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(panelShape)
                        .background(heroTint),
                ) {
                    AsyncImage(
                        model = mediaMetadata.thumbnailUrl,
                        contentDescription = mediaMetadata.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = duotoneFilter,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Live Spotify / Apple Canvas video stays visible underneath halftone
                    if (canvasController != null && hasCanvasVideo) {
                        com.nexamusic.music.ui.player.CanvasVideoSurface(
                            controller = canvasController,
                            crop = true,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Bold comic color wash + cached diagonal Ben-Day halftone screen
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to heroTint.copy(alpha = 0.42f),
                                    0.65f to heroTint.copy(alpha = 0.28f),
                                    1f to palette.deepInk.copy(alpha = 0.56f),
                                )
                            )
                            .comicHalftoneScreen(
                                dotColor = heroTint.copy(alpha = 0.50f),
                                shadowDotColor = palette.deepInk.copy(alpha = 0.36f),
                                spacingDp = 6.dp,
                            )
                    )

                    // City-spike / speed-line ink silhouettes rising from the diagonal cut
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .comicSpikeSilhouette(
                                inkColor = palette.deepInk.copy(alpha = 0.72f),
                                leftCutFrac = leftCut,
                                rightCutFrac = rightCut,
                            )
                    )
                }

                // Diagonal torn-ivory ribbon + double thick hand-inked borders + halftone fade band
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .comicDiagonalCutBand(
                            paperColor = palette.paper,
                            inkColor = palette.deepInk,
                            dotColor = palette.ink.copy(alpha = 0.24f),
                            leftCutFrac = leftCut,
                            rightCutFrac = rightCut,
                        )
                )

                // Top overlay controls: [⌄]  [CHANNEL 94 • ON AIR + dots]  [⋯]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        ComicCircularControl(
                            icon = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Collapse",
                            onClick = { state.collapseSoft() },
                            size = 44.dp,
                            iconSize = 26.dp,
                            borderWidth = 2.6.dp,
                            shadowOffset = 3.dp,
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            // Tilted black caption pill: CHANNEL 94 ● ON AIR
                            Row(
                                modifier = Modifier
                                    .rotate(-2.2f)
                                    .background(palette.deepInk, RoundedCornerShape(3.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "CHANNEL 94",
                                    fontFamily = PikaComicTokens.BodyFont,
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 10.5.sp,
                                    letterSpacing = 0.5.sp,
                                    color = palette.paper,
                                )
                                Box(
                                    modifier = Modifier
                                        .size(6.5.dp)
                                        .clip(CircleShape)
                                        .background(palette.red)
                                )
                                Text(
                                    text = if (hasCanvasVideo) "LIVE" else "ON AIR",
                                    fontFamily = PikaComicTokens.BodyFont,
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 10.5.sp,
                                    letterSpacing = 0.5.sp,
                                    color = palette.paper,
                                )
                            }
                            // 3 small pager indicator dots (Cover · Lyrics · Queue)
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(palette.deepInk.copy(alpha = 0.85f))
                                        .clickable { onOpenLyrics() }
                                )
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(palette.paper)
                                        .border(1.dp, palette.deepInk, CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(palette.deepInk.copy(alpha = 0.85f))
                                        .clickable { onOpenQueue() }
                                )
                            }
                        }

                        Box {
                            ComicCircularControl(
                                icon = Icons.Rounded.MoreHoriz,
                                contentDescription = "More options",
                                onClick = { showMenu = true },
                                size = 44.dp,
                                iconSize = 24.dp,
                                borderWidth = 2.6.dp,
                                shadowOffset = 3.dp,
                            )
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                modifier = Modifier
                                    .background(palette.paper)
                                    .border(2.4.dp, palette.deepInk, RoundedCornerShape(8.dp)),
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

                    // Tilted narration caption strip on the left
                    Box(
                        modifier = Modifier
                            .rotate(-2.4f)
                            .background(palette.deepInk, RoundedCornerShape(2.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (activeEffect != AudioEffectStyle.NONE) {
                                "NOW PLAYING: ${activeEffect.title.uppercase()}..."
                            } else {
                                "MEANWHILE, ON CHANNEL 94..."
                            },
                            fontFamily = PikaComicTokens.BodyFont,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            fontSize = 11.sp,
                            letterSpacing = 0.4.sp,
                            color = palette.paper,
                        )
                    }
                }
            }

            // 2. LOWER EDITORIAL CONTENT AREA (warm ivory paper + bold comic controls)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.46f)
                    .padding(horizontal = 20.dp)
                    .padding(top = 18.dp, bottom = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Tilted heavy comic title with warm beige offset shadow
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .rotate(-1.6f),
                ) {
                    Text(
                        text = mediaMetadata.title.uppercase(),
                        fontFamily = config.displayFont.toFontFamily(),
                        fontWeight = FontWeight.Black,
                        fontSize = 27.sp,
                        lineHeight = 30.sp,
                        letterSpacing = (-0.5).sp,
                        color = palette.paperGrey,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.offset(x = 3.dp, y = 3.dp),
                    )
                    Text(
                        text = mediaMetadata.title.uppercase(),
                        fontFamily = config.displayFont.toFontFamily(),
                        fontWeight = FontWeight.Black,
                        fontSize = 27.sp,
                        lineHeight = 30.sp,
                        letterSpacing = (-0.5).sp,
                        color = palette.deepInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // STARRING badge + script artist name + circular Like button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .rotate(-2.2f)
                                .background(palette.deepInk, RoundedCornerShape(3.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "STARRING",
                                fontFamily = PikaComicTokens.BodyFont,
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic,
                                fontSize = 10.sp,
                                letterSpacing = 0.6.sp,
                                color = palette.paper,
                            )
                        }
                        Text(
                            text = artistLine,
                            fontFamily = config.secondaryFont.toFontFamily(),
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            fontSize = 20.sp,
                            color = palette.deepInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    ComicCircularControl(
                        icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favourite",
                        onClick = { playerConnection.toggleLike() },
                        size = 46.dp,
                        iconSize = 22.dp,
                        backgroundColor = palette.paper,
                        iconTint = if (isLiked) palette.red else palette.deepInk,
                        borderWidth = 2.6.dp,
                        shadowOffset = 3.dp,
                    )
                }

                // Signature inline Film-Strip Seek Bar (`2:23 [film strip] 5:39`)
                ComicFilmStripSeekBar(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = { target ->
                        playerConnection.player.seekTo(target)
                        positionMs = target
                    },
                )

                // Balanced transport controls with solid ink hero play + beaded dashed ring
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ComicCircularControl(
                        icon = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        onClick = { playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled },
                        size = 42.dp,
                        iconSize = 20.dp,
                        borderWidth = 2.4.dp,
                        shadowOffset = 2.5.dp,
                        active = shuffleModeEnabled,
                    )
                    ComicCircularControl(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        onClick = { playerConnection.seekToPrevious() },
                        size = 50.dp,
                        iconSize = 26.dp,
                        borderWidth = 2.5.dp,
                        shadowOffset = 3.dp,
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
                        size = 50.dp,
                        iconSize = 26.dp,
                        borderWidth = 2.5.dp,
                        shadowOffset = 3.dp,
                    )
                    ComicCircularControl(
                        icon = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        onClick = { playerConnection.player.toggleRepeatMode() },
                        size = 42.dp,
                        iconSize = 20.dp,
                        borderWidth = 2.4.dp,
                        shadowOffset = 2.5.dp,
                        active = repeatMode != Player.REPEAT_MODE_OFF,
                    )
                }

                // Bottom Floating Hand-Inked Dock Card (`Lyrics · Queue · DJ · FX · Sound`)
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Hard black offset shadow
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 3.5.dp, y = 4.5.dp)
                            .background(palette.deepInk, RoundedCornerShape(20.dp))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(palette.paper)
                            .comicHalftoneBackground(
                                dotColor = palette.ink.copy(alpha = 0.08f),
                                spacingDp = 9.dp,
                                dotRadiusDp = 1.2.dp,
                                gradientDensity = true,
                            )
                            .border(2.8.dp, palette.deepInk, RoundedCornerShape(20.dp))
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ComicDockAction(Icons.Rounded.Lyrics, "Lyrics", onClick = onOpenLyrics)
                        ComicDockAction(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", onClick = onOpenQueue)
                        ComicDockAction(Icons.Rounded.Tune, "DJ", onClick = {
                            navController.navigate("dj_console")
                            state.collapseSoft()
                        })
                        ComicDockAction(
                            Icons.Rounded.AutoAwesome,
                            if (activeEffect != AudioEffectStyle.NONE) activeEffect.title.take(5) else "FX",
                            active = activeEffect != AudioEffectStyle.NONE,
                            onClick = { showSoundEffects = true },
                        )
                        ComicDockAction(Icons.Rounded.Equalizer, "Sound", onClick = {
                            navController.navigate("settings/equalizer")
                            state.collapseSoft()
                        })
                    }
                }
            }
        }
    }

    if (showSoundEffects) {
        SoundEffectsDialog(onDismiss = { showSoundEffects = false })
    }
}

@Composable
private fun ComicDockAction(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) palette.red else palette.deepInk,
            modifier = Modifier.size(21.dp),
        )
        Text(
            text = label,
            fontFamily = config.secondaryFont.toFontFamily(),
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            fontSize = 11.5.sp,
            color = if (active) palette.red else palette.deepInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** GPU-cached angled Ben-Day halftone dot screen over the hero artwork panel. */
private fun Modifier.comicHalftoneScreen(
    dotColor: Color,
    shadowDotColor: Color,
    spacingDp: androidx.compose.ui.unit.Dp,
): Modifier = drawWithCache {
    val step = spacingDp.toPx().roundToInt().coerceAtLeast(6)
    val tile = step * 2
    val bmp = Bitmap.createBitmap(tile, tile, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    val p1 = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = dotColor.toArgb() }
    val p2 = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = shadowDotColor.toArgb() }
    val r = step * 0.28f
    c.drawCircle(step * 0.5f, step * 0.5f, r, p1)
    c.drawCircle(step * 1.5f, step * 1.5f, r, p1)
    c.drawCircle(step * 1.5f, step * 0.5f, r * 0.72f, p2)
    c.drawCircle(step * 0.5f, step * 1.5f, r * 0.72f, p2)
    val brush = ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    onDrawBehind {
        drawRect(brush = brush)
    }
}

/** Stylized dark ink vertical spikes rising cleanly from the diagonal comic cut. */
private fun Modifier.comicSpikeSilhouette(
    inkColor: Color,
    leftCutFrac: Float,
    rightCutFrac: Float,
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val path = Path()
    val rng = Random(9401)
    val count = 32
    for (i in 0 until count) {
        val xFrac = i.toFloat() / count
        val x = xFrac * w + rng.nextFloat() * (w / count * 0.45f)
        val baseY = h * (leftCutFrac + (rightCutFrac - leftCutFrac) * xFrac)
        val spikeW = (3.5f + rng.nextFloat() * 6.5f) * density
        val spikeH = (22f + rng.nextFloat() * 88f) * density
        path.moveTo(x - spikeW * 0.5f, baseY + 6f)
        path.lineTo(x + (rng.nextFloat() - 0.5f) * 3f, baseY - spikeH)
        path.lineTo(x + spikeW * 0.5f, baseY + 6f)
        path.close()
    }
    onDrawBehind {
        drawPath(path = path, color = inkColor)
    }
}

/** Diagonal torn-ivory ribbon + double thick hand-inked borders + gradient halftone fade band. */
private fun Modifier.comicDiagonalCutBand(
    paperColor: Color,
    inkColor: Color,
    dotColor: Color,
    leftCutFrac: Float,
    rightCutFrac: Float,
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val yL = h * leftCutFrac
    val yR = h * rightCutFrac
    val ribbonH = 12.dp.toPx()
    val fadeH = 74.dp.toPx()

    // Cached diagonal gradient halftone bitmap placed directly below the ribbon
    val step = 10.dp.toPx().roundToInt().coerceAtLeast(10)
    val bmpH = (fadeH + 4.dp.toPx()).roundToInt().coerceAtLeast(24)
    val bmpW = (w * 1.15f).roundToInt().coerceAtLeast(16)
    val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    val dp = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = dotColor.toArgb() }
    var row = 0
    var y = step * 0.5f
    while (y < bmpH) {
        val progress = (y / bmpH).coerceIn(0f, 1f)
        val radius = step * 0.42f * (1f - progress * 0.92f)
        if (radius >= 0.8f) {
            var x = if (row % 2 == 0) step * 0.5f else step.toFloat()
            while (x < bmpW) {
                c.drawCircle(x, y, radius, dp)
                x += step
            }
        }
        y += step * 0.86f
        row++
    }
    val imgBmp = bmp.asImageBitmap()

    val topLine = Path().apply {
        moveTo(-4f, yL)
        lineTo(w + 4f, yR)
    }
    val botLine = Path().apply {
        moveTo(-4f, yL + ribbonH)
        lineTo(w + 4f, yR + ribbonH)
    }
    val ribbon = Path().apply {
        moveTo(-4f, yL)
        lineTo(w + 4f, yR)
        lineTo(w + 4f, yR + ribbonH)
        lineTo(-4f, yL + ribbonH)
        close()
    }
    val belowFill = Path().apply {
        moveTo(-4f, yL + ribbonH)
        lineTo(w + 4f, yR + ribbonH)
        lineTo(w + 4f, h + 120f)
        lineTo(-4f, h + 120f)
        close()
    }
    val strokeW = 3.8.dp.toPx()

    onDrawBehind {
        // Fill area below diagonal cut cleanly with warm ivory paper
        drawPath(belowFill, color = paperColor)
        // Draw tilted gradient halftone fade directly beneath the lower ink border
        val angleDeg = Math.toDegrees(kotlin.math.atan2((yR - yL).toDouble(), w.toDouble())).toFloat()
        drawContext.canvas.save()
        drawContext.canvas.translate(0f, yL + ribbonH)
        drawContext.canvas.rotate(angleDeg)
        drawImage(imgBmp, topLeft = Offset(-20f, 0f))
        drawContext.canvas.restore()
        // Crisp torn-ivory ribbon + double thick black ink borders
        drawPath(ribbon, color = paperColor)
        drawPath(topLine, color = inkColor, style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(botLine, color = inkColor, style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
