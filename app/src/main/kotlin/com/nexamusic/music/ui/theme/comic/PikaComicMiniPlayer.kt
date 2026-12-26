package com.nexamusic.music.ui.theme.comic

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage

/**
 * Compact **Pika Comic — Universal Edition** mini-player bar.
 * Warm ivory paper, bold black ink border, offset shadow, halftone texture,
 * framed comic artwork, uppercase display title, and script artist subtitle.
 */
@Composable
fun PikaComicMiniPlayer(
    title: String,
    artist: String,
    thumbnailUrl: String?,
    isPlaying: Boolean,
    progressFraction: Float,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ComicPaperSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .clickable(onClick = onExpand),
        backgroundColor = PikaComicTokens.WarmIvory,
        shadowOffset = 3.dp,
        borderWidth = 2.4.dp,
        cornerRadius = 10.dp,
        halftoneAlpha = 0.08f,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(PikaComicTokens.MidnightBlue)
                        .border(2.dp, PikaComicTokens.DeepBlack, RoundedCornerShape(5.dp)),
                ) {
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = title.uppercase(),
                        fontFamily = PikaComicTokens.DisplayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = PikaComicTokens.InkBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = artist,
                        fontFamily = PikaComicTokens.ScriptFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = PikaComicTokens.PopRed,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                ComicCircularControl(
                    icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    onClick = onTogglePlayPause,
                    size = 36.dp,
                    iconSize = 20.dp,
                    shadowOffset = 1.5.dp,
                )
                Spacer(Modifier.width(6.dp))
                ComicCircularControl(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    onClick = onNext,
                    size = 36.dp,
                    iconSize = 20.dp,
                    shadowOffset = 1.5.dp,
                )
            }
            // Film-strip ink progress bar along bottom edge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(PikaComicTokens.PaperGrey)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(PikaComicTokens.PopRed)
                )
            }
        }
    }
}
