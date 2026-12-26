package com.nexamusic.music.ui.theme.comic

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Ultra-fast comic halftone dot pattern cached via [drawWithCache] + tiled [ImageShader].
 * Renders in a single GPU draw call for locked 60/120fps scrolling with zero lag.
 */
fun Modifier.comicHalftoneBackground(
    dotColor: Color = PikaComicTokens.InkBlack.copy(alpha = 0.08f),
    spacingDp: Dp = 8.dp,
    dotRadiusDp: Dp = 1.4.dp,
    gradientDensity: Boolean = false,
): Modifier = drawWithCache {
    val spacing = spacingDp.toPx().coerceAtLeast(6f)
    val baseRadius = dotRadiusDp.toPx().coerceAtLeast(0.8f)

    if (!gradientDensity) {
        val tileW = spacing.roundToInt().coerceAtLeast(6)
        val tileH = (spacing * 2f).roundToInt().coerceAtLeast(12)
        val bitmap = android.graphics.Bitmap.createBitmap(tileW, tileH, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = dotColor.toArgb()
            style = android.graphics.Paint.Style.FILL
        }
        canvas.drawCircle(tileW * 0.25f, tileH * 0.25f, baseRadius, paint)
        canvas.drawCircle(tileW * 0.75f, tileH * 0.75f, baseRadius, paint)
        val shader = ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated)
        val brush = ShaderBrush(shader)
        onDrawBehind {
            drawRect(brush = brush)
        }
    } else {
        // Pre-compute gradient-density dots once per size change (zero allocations per frame)
        val step = spacing.coerceAtLeast(12f)
        val cols = (size.width / step).toInt() + 2
        val rows = (size.height / step).toInt() + 2
        val dotPositions = ArrayList<Float>(rows * cols * 3)
        val invH = 1f / size.height.coerceAtLeast(1f)
        for (r in 0 until rows) {
            val y = r * step
            val rowShift = if (r % 2 == 0) 0f else step * 0.5f
            val densityFactor = (y * invH).coerceIn(0.25f, 1.15f)
            val radius = baseRadius * densityFactor
            for (c in 0 until cols) {
                dotPositions.add(c * step + rowShift)
                dotPositions.add(y)
                dotPositions.add(radius)
            }
        }
        onDrawBehind {
            var i = 0
            while (i + 2 < dotPositions.size) {
                drawCircle(
                    color = dotColor,
                    radius = dotPositions[i + 2],
                    center = Offset(dotPositions[i], dotPositions[i + 1]),
                )
                i += 3
            }
        }
    }
}

/** Crisp comic paper surface with hand-drawn black ink outline & offset drop shadow. */
@Composable
fun ComicPaperSurface(
    modifier: Modifier = Modifier,
    backgroundColor: Color = PikaComicTokens.WarmIvory,
    borderColor: Color = PikaComicTokens.DeepBlack,
    shadowOffset: Dp = 4.dp,
    borderWidth: Dp = 2.5.dp,
    cornerRadius: Dp = 8.dp,
    halftoneAlpha: Float = 0.06f,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier) {
        if (shadowOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadowOffset, y = shadowOffset)
                    .clip(shape)
                    .background(PikaComicTokens.DeepBlack)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(backgroundColor)
                .comicHalftoneBackground(
                    dotColor = borderColor.copy(alpha = halftoneAlpha),
                    spacingDp = 9.dp,
                    dotRadiusDp = 1.2.dp,
                )
                .border(borderWidth, borderColor, shape),
            content = content,
        )
    }
}

/** Tilted black rectangular editorial banner (e.g. `STARRING`, `SPECIAL EDITION`, `NOW PLAYING`). */
@Composable
fun ComicLabel(
    text: String,
    modifier: Modifier = Modifier,
    rotationDegrees: Float = -2.5f,
    backgroundColor: Color = PikaComicTokens.DeepBlack,
    textColor: Color = PikaComicTokens.WarmIvory,
    dotColor: Color? = null,
) {
    Row(
        modifier = modifier
            .rotate(rotationDegrees)
            .background(backgroundColor, RoundedCornerShape(3.dp))
            .border(1.5.dp, PikaComicTokens.DeepBlack, RoundedCornerShape(3.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = text.uppercase(),
            fontFamily = PikaComicTokens.DisplayFont,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
            color = textColor,
            maxLines = 1,
        )
    }
}

/** Large uppercase comic display text with optional subtle offset ink shadow. */
@Composable
fun ComicDisplayText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: Float = 24f,
    color: Color = PikaComicTokens.InkBlack,
    shadowColor: Color? = PikaComicTokens.PaperGrey,
    maxLines: Int = 2,
) {
    Box(modifier = modifier) {
        if (shadowColor != null) {
            Text(
                text = text.uppercase(),
                fontFamily = PikaComicTokens.DisplayFont,
                fontWeight = FontWeight.Black,
                fontSize = fontSize.sp,
                lineHeight = (fontSize * 1.12f).sp,
                letterSpacing = (-0.5).sp,
                color = shadowColor,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.offset(x = 2.dp, y = 2.dp),
            )
        }
        Text(
            text = text.uppercase(),
            fontFamily = PikaComicTokens.DisplayFont,
            fontWeight = FontWeight.Black,
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 1.12f).sp,
            letterSpacing = (-0.5).sp,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Expressive cursive/editorial text for artist names, subtitles, and metadata. */
@Composable
fun ComicScriptText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: Float = 18f,
    color: Color = PikaComicTokens.InkBlack,
    maxLines: Int = 1,
) {
    Text(
        text = text,
        fontFamily = PikaComicTokens.ScriptFont,
        fontWeight = FontWeight.Bold,
        fontStyle = FontStyle.Italic,
        fontSize = fontSize.sp,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** Hand-drawn circular black-outlined ivory button with snappy ink-pop press animation. */
@Composable
fun ComicCircularControl(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    backgroundColor: Color = PikaComicTokens.WarmIvory,
    iconTint: Color = PikaComicTokens.DeepBlack,
    borderWidth: Dp = 2.2.dp,
    shadowOffset: Dp = 2.5.dp,
    active: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "inkPop",
    )
    val fill = if (active) PikaComicTokens.PopRed else backgroundColor
    val tint = if (active) PikaComicTokens.WarmIvory else iconTint

    Box(
        modifier = modifier
            .size(size + shadowOffset)
            .scale(scale)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (shadowOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .size(size)
                    .offset(x = shadowOffset * 0.6f, y = shadowOffset * 0.6f)
                    .clip(CircleShape)
                    .background(PikaComicTokens.DeepBlack)
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(fill)
                .border(borderWidth, PikaComicTokens.DeepBlack, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * Signature **Film-Strip Progress Bar**:
 * Thick black irregular film silhouette, crisp white sprocket perforations top & bottom,
 * grey rail, warm ivory progress indicator, large circular seek thumb & tabular timestamps.
 */
@Composable
fun ComicFilmStripSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val liveFraction = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val displayFraction = if (isDragging) dragFraction else liveFraction
    val displayPositionMs = if (isDragging) (dragFraction * safeDuration).toLong() else positionMs

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .pointerInput(safeDuration) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeek((frac * safeDuration).toLong())
                    }
                }
                .pointerInput(safeDuration) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            onSeek((dragFraction * safeDuration).toLong())
                            isDragging = false
                        },
                        onDragCancel = { isDragging = false },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stripHeight = 30.dp.toPx()
                val stripTop = (size.height - stripHeight) / 2f
                val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                // Offset ink shadow
                drawRoundRect(
                    color = PikaComicTokens.PaperGrey,
                    topLeft = Offset(3.dp.toPx(), stripTop + 3.dp.toPx()),
                    size = Size(size.width, stripHeight),
                    cornerRadius = corner,
                )

                // Film-strip black body
                drawRoundRect(
                    color = PikaComicTokens.DeepBlack,
                    topLeft = Offset(0f, stripTop),
                    size = Size(size.width, stripHeight),
                    cornerRadius = corner,
                )

                // White rectangular film perforations along top and bottom
                val holeW = 7.dp.toPx()
                val holeH = 4.dp.toPx()
                val holeGap = 13.dp.toPx()
                var x = 7.dp.toPx()
                while (x + holeW < size.width - 5.dp.toPx()) {
                    drawRoundRect(
                        color = PikaComicTokens.WarmIvory,
                        topLeft = Offset(x, stripTop + 3.dp.toPx()),
                        size = Size(holeW, holeH),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                    )
                    drawRoundRect(
                        color = PikaComicTokens.WarmIvory,
                        topLeft = Offset(x, stripTop + stripHeight - 3.dp.toPx() - holeH),
                        size = Size(holeW, holeH),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                    )
                    x += holeGap
                }

                // Inner progress track
                val trackLeft = 10.dp.toPx()
                val trackRight = size.width - 10.dp.toPx()
                val trackW = (trackRight - trackLeft).coerceAtLeast(1f)
                val trackY = size.height / 2f
                val trackH = 6.dp.toPx()

                drawLine(
                    color = PikaComicTokens.InkGrey.copy(alpha = 0.65f),
                    start = Offset(trackLeft, trackY),
                    end = Offset(trackRight, trackY),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round,
                )

                val thumbX = trackLeft + trackW * displayFraction
                drawLine(
                    color = PikaComicTokens.WarmIvory,
                    start = Offset(trackLeft, trackY),
                    end = Offset(thumbX, trackY),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round,
                )

                // Large circular seek thumb
                val thumbRadius = 11.dp.toPx()
                drawCircle(
                    color = PikaComicTokens.DeepBlack,
                    radius = thumbRadius + 2.5.dp.toPx(),
                    center = Offset(thumbX, trackY),
                )
                drawCircle(
                    color = PikaComicTokens.WarmIvory,
                    radius = thumbRadius,
                    center = Offset(thumbX, trackY),
                )
                drawCircle(
                    color = PikaComicTokens.PopRed,
                    radius = 4.dp.toPx(),
                    center = Offset(thumbX, trackY),
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatComicTime(displayPositionMs),
                fontFamily = PikaComicTokens.BodyFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                color = PikaComicTokens.InkBlack,
            )
            Text(
                text = "-${formatComicTime((safeDuration - displayPositionMs).coerceAtLeast(0L))}",
                fontFamily = PikaComicTokens.BodyFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                color = PikaComicTokens.InkGrey,
            )
        }
    }
}

private fun formatComicTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "%d:%02d".format(m, s)
}

/**
 * Central Play/Pause button surrounded by an animated rotating dashed circle & decorative ink dots.
 */
@Composable
fun ComicHeroPlayButton(
    isPlaying: Boolean,
    playIcon: ImageVector,
    pauseIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "dashedRing")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 14000 else 36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ringAngle",
    )

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
        label = "heroScale",
    )

    Box(
        modifier = modifier
            .size(102.dp)
            .scale(scale)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f - 5.dp.toPx()
            rotate(degrees = spin, pivot = center) {
                drawCircle(
                    color = PikaComicTokens.DeepBlack,
                    radius = outerR,
                    center = center,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f),
                    ),
                )
                for (i in 0 until 8) {
                    val rad = Math.toRadians((i * 45.0))
                    val px = center.x + (outerR + 4.dp.toPx()) * cos(rad).toFloat()
                    val py = center.y + (outerR + 4.dp.toPx()) * sin(rad).toFloat()
                    drawCircle(
                        color = if (i % 2 == 0) PikaComicTokens.PopRed else PikaComicTokens.DeepBlack,
                        radius = if (i % 2 == 0) 2.8.dp.toPx() else 2.dp.toPx(),
                        center = Offset(px, py),
                    )
                }
            }
        }
        // Offset shadow
        Box(
            modifier = Modifier
                .size(72.dp)
                .offset(x = 3.dp, y = 3.dp)
                .clip(CircleShape)
                .background(PikaComicTokens.DeepBlack)
        )
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(PikaComicTokens.WarmIvory)
                .border(3.dp, PikaComicTokens.DeepBlack, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) pauseIcon else playIcon,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = PikaComicTokens.DeepBlack,
                modifier = Modifier.size(34.dp),
            )
        }
    }
}

/**
 * Exclusive **Pika Comic — Universal Edition** card shown prominently inside
 * **Settings → Appearance → Themes** with live halftone preview, toggle & Live Preview dialog.
 */
@Composable
fun PikaComicThemeCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPreview by remember { mutableStateOf(false) }

    ComicPaperSurface(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = PikaComicTokens.WarmIvory,
        shadowOffset = 5.dp,
        borderWidth = 2.8.dp,
        cornerRadius = 10.dp,
        halftoneAlpha = 0.08f,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Top badges row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ComicLabel(
                    text = "SPECIAL EDITION",
                    rotationDegrees = -2f,
                    backgroundColor = PikaComicTokens.PopRed,
                    dotColor = PikaComicTokens.WarmIvory,
                )
                ComicLabel(
                    text = if (enabled) "ACTIVE" else "UNIVERSAL THEME",
                    rotationDegrees = 1.5f,
                    backgroundColor = if (enabled) PikaComicTokens.MidnightBlue else PikaComicTokens.DeepBlack,
                )
            }

            // Illustrated comic split preview (Pop Red + Midnight Blue halftone panels)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(2.2.dp, PikaComicTokens.DeepBlack, RoundedCornerShape(6.dp)),
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(PikaComicTokens.PopRed)
                            .comicHalftoneBackground(
                                dotColor = PikaComicTokens.DarkCrimson.copy(alpha = 0.45f),
                                spacingDp = 7.dp,
                                dotRadiusDp = 1.8.dp,
                                gradientDensity = true,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        ComicLabel(text = "ISSUE #01", rotationDegrees = -4f)
                    }
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxSize()
                            .background(PikaComicTokens.DeepBlack)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(PikaComicTokens.MidnightBlue)
                            .comicHalftoneBackground(
                                dotColor = PikaComicTokens.ElectricBlue.copy(alpha = 0.55f),
                                spacingDp = 7.dp,
                                dotRadiusDp = 1.8.dp,
                                gradientDensity = true,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        ComicLabel(text = "ON AIR", rotationDegrees = 3f, dotColor = PikaComicTokens.PopRed)
                    }
                }
                // Mini ivory paper overlay strip
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(PikaComicTokens.WarmIvory)
                        .border(width = 2.dp, color = PikaComicTokens.DeepBlack)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "PIKA COMIC EDITION",
                            fontFamily = PikaComicTokens.DisplayFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = PikaComicTokens.InkBlack,
                        )
                        Text(
                            text = "Halftone • Film-Strip • Ink",
                            fontFamily = PikaComicTokens.ScriptFont,
                            fontSize = 12.sp,
                            color = PikaComicTokens.PopRed,
                        )
                    }
                }
            }

            // Title & description
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ComicDisplayText(
                    text = "Pika Comic — Universal Edition",
                    fontSize = 17f,
                    color = PikaComicTokens.InkBlack,
                )
                Text(
                    text = "A complete comic-book transformation of Pika Music.",
                    fontFamily = PikaComicTokens.BodyFont,
                    fontSize = 13.sp,
                    color = PikaComicTokens.InkGrey,
                )
            }

            // Controls row: Live Preview button + Enable/Disable Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(PikaComicTokens.VintagePaper)
                        .border(2.dp, PikaComicTokens.DeepBlack, RoundedCornerShape(6.dp))
                        .clickable { showPreview = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = "LIVE PREVIEW",
                        fontFamily = PikaComicTokens.DisplayFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = PikaComicTokens.InkBlack,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (enabled) "ON" else "OFF",
                        fontFamily = PikaComicTokens.DisplayFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = if (enabled) PikaComicTokens.PopRed else PikaComicTokens.InkGrey,
                    )
                    Switch(
                        checked = enabled,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PikaComicTokens.WarmIvory,
                            checkedTrackColor = PikaComicTokens.PopRed,
                            checkedBorderColor = PikaComicTokens.DeepBlack,
                            uncheckedThumbColor = PikaComicTokens.InkBlack,
                            uncheckedTrackColor = PikaComicTokens.PaperGrey,
                            uncheckedBorderColor = PikaComicTokens.DeepBlack,
                        ),
                    )
                }
            }
        }
    }

    if (showPreview) {
        Dialog(onDismissRequest = { showPreview = false }) {
            ComicPaperSurface(
                modifier = Modifier.fillMaxWidth(),
                shadowOffset = 6.dp,
                borderWidth = 3.dp,
                cornerRadius = 12.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ComicLabel(text = "LIVE PREVIEW", backgroundColor = PikaComicTokens.PopRed, rotationDegrees = -2f)
                        ComicLabel(text = "NOW PLAYING", rotationDegrees = 2f, dotColor = PikaComicTokens.PopRed)
                    }
                    ComicDisplayText(text = "SAMPLE TRACK", fontSize = 22f)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ComicLabel(text = "STARRING", rotationDegrees = -1f)
                        ComicScriptText(text = "Pika Music Artist", fontSize = 18f)
                    }
                    ComicFilmStripSeekBar(positionMs = 74_000L, durationMs = 210_000L, onSeek = {})
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(PikaComicTokens.VintagePaper)
                                .border(2.dp, PikaComicTokens.DeepBlack, RoundedCornerShape(6.dp))
                                .clickable { showPreview = false }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text("CLOSE", fontFamily = PikaComicTokens.DisplayFont, fontSize = 12.sp, color = PikaComicTokens.InkBlack)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (enabled) PikaComicTokens.DeepBlack else PikaComicTokens.PopRed)
                                .border(2.dp, PikaComicTokens.DeepBlack, RoundedCornerShape(6.dp))
                                .clickable {
                                    onToggle(!enabled)
                                    showPreview = false
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = if (enabled) "DISABLE THEME" else "ENABLE THEME",
                                fontFamily = PikaComicTokens.DisplayFont,
                                fontSize = 12.sp,
                                color = PikaComicTokens.WarmIvory,
                            )
                        }
                    }
                }
            }
        }
    }
}
