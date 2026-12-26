package com.nexamusic.music.core.updater

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nexamusic.music.BuildConfig
import com.nexamusic.music.ui.ios.compat.AppTheme
import com.nexamusic.music.ui.theme.comic.LocalPikaComicEnabled
import com.nexamusic.music.ui.theme.comic.PikaComicTokens

/**
 * In-app popup shown automatically whenever a newer PikaDJ release is found on GitHub.
 * Adapts cleanly to both the default Liquid Glass UI and Pika Comic — Universal Edition.
 */
@Composable
fun UpdateAvailablePopupDialog(
    update: NexaMusicUpdateStatus.Available,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit,
    onSkipVersion: () -> Unit,
) {
    val isComic = LocalPikaComicEnabled.current
    val comicPalette = com.nexamusic.music.ui.theme.comic.LocalPikaComicPalette.current
    val comicConfig = com.nexamusic.music.ui.theme.comic.LocalComicConfig.current
    val variantLabel = if (isOriginIslandBuild()) "Origin Island" else "Standard"
    val cleanVersion = if (update.version.startsWith("v", ignoreCase = true)) {
        update.version
    } else {
        "v${update.version}"
    }

    val highlights = remember(update.changelog) {
        update.changelog
            .flatMap { it.items }
            .map { line ->
                line.trim()
                    .removePrefix("### ").removePrefix("## ").removePrefix("# ")
                    .removePrefix("- ").removePrefix("* ")
                    .replace("**", "")
                    .replace("`", "")
                    .trim()
            }
            .filter {
                it.isNotBlank() &&
                    !it.startsWith("Commit ") &&
                    !it.startsWith("🔗") &&
                    !it.startsWith("Standard APK:") &&
                    !it.startsWith("Origin Island Version APK:")
            }
            .take(10)
    }

    val containerColor = if (isComic) comicPalette.paper else AppTheme.colorScheme.surfaceContainerHigh
    val surfaceColor = if (isComic) comicPalette.vintagePaper else AppTheme.colorScheme.surfaceContainer
    val titleColor = if (isComic) comicPalette.ink else AppTheme.colorScheme.onSurface
    val subtitleColor = if (isComic) comicPalette.inkGrey else AppTheme.colorScheme.onSurfaceVariant
    val accentColor = if (isComic) comicPalette.red else AppTheme.colorScheme.primary
    val onAccentColor = if (isComic) comicPalette.paper else AppTheme.colorScheme.onPrimary
    val border = if (isComic) {
        BorderStroke(comicConfig.inkThicknessDp.coerceIn(1.8f, 3.5f).dp, comicPalette.deepInk)
    } else {
        BorderStroke(1.dp, AppTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    }
    val cardShape = RoundedCornerShape(if (isComic) 14.dp else 28.dp)
    val innerShape = RoundedCornerShape(if (isComic) 10.dp else 18.dp)
    val buttonShape = RoundedCornerShape(if (isComic) 10.dp else 16.dp)

    Dialog(
        onDismissRequest = onLater,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .widthIn(max = 380.dp),
            shape = cardShape,
            color = containerColor,
            border = border,
            shadowElevation = if (isComic) 0.dp else 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(if (isComic) RoundedCornerShape(10.dp) else CircleShape)
                            .background(accentColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = onAccentColor,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accentColor.copy(alpha = if (isComic) 1f else 0.14f),
                        ) {
                            Text(
                                text = "NEW UPDATE",
                                color = if (isComic) PikaComicTokens.WarmIvory else accentColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "PikaDJ $cleanVersion",
                            color = titleColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Version & variant metadata row
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = innerShape,
                    color = surfaceColor,
                    border = if (isComic) BorderStroke(1.5.dp, PikaComicTokens.InkBlack) else null,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} → $cleanVersion",
                                color = titleColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = buildString {
                                    append(variantLabel)
                                    if (update.size.isNotBlank()) append(" • ${update.size} MB")
                                },
                                color = subtitleColor,
                                fontSize = 12.sp,
                            )
                        }
                        if (update.releaseDate.isNotBlank()) {
                            Text(
                                text = update.releaseDate.substringBefore(","),
                                color = subtitleColor,
                                fontSize = 11.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Release highlights
                if (highlights.isNotEmpty() || !update.description.isNullOrBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "What's new",
                            color = titleColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        if (!update.description.isNullOrBlank()) {
                            Text(
                                text = update.description,
                                color = subtitleColor,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                            )
                        }
                        highlights.forEach { item ->
                            Text(
                                text = "• $item",
                                color = titleColor.copy(alpha = 0.88f),
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                            )
                        }
                    }
                }

                // Action buttons
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onLater,
                            modifier = Modifier.weight(1f),
                            shape = buttonShape,
                            border = BorderStroke(
                                if (isComic) 2.dp else 1.dp,
                                if (isComic) PikaComicTokens.InkBlack else AppTheme.colorScheme.outline,
                            ),
                        ) {
                            Text(
                                text = "Later",
                                color = titleColor,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Button(
                            onClick = onUpdateNow,
                            modifier = Modifier.weight(1.3f),
                            shape = buttonShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = onAccentColor,
                            ),
                        ) {
                            Text(
                                text = "Update Now",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextButton(onClick = onSkipVersion) {
                            Text(
                                text = "Skip this version",
                                color = subtitleColor,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}
