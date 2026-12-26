package com.nexamusic.music.ui.theme.comic

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a crisp `1080×1350` shareable **PikaDJ Issue Cover** manga magazine PNG
 * featuring the actual album cover art, editorial badges, barcode, and registration ticks.
 */
suspend fun shareComicIssueCover(
    context: Context,
    title: String,
    artist: String,
    artworkUrl: String?,
    palette: PikaComicPalette,
    issueLabel: String = "ISSUE #02",
) {
    val outFile = withContext(Dispatchers.IO) {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.paper.toArgb() }
        val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.deepInk.toArgb() }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.red.toArgb() }
        val greyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.inkGrey.toArgb() }
        val paperTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.paper.toArgb() }

        // Background paper
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Subtle print halftone edge dots
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.copy(alpha = 0.06f).toArgb()
        }
        var y = 24f
        while (y < h) {
            var x = if (((y / 28f).toInt() and 1) == 0) 20f else 34f
            while (x < w) {
                c.drawCircle(x, y, 2.2f, dotPaint)
                x += 28f
            }
            y += 28f
        }

        // Top editorial masthead
        val headerPaint = Paint(inkPaint).apply {
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.06f
        }
        c.drawText("PIKADJ", 64f, 102f, headerPaint)

        // Issue pill stamp
        val stampRect = RectF(w - 290f, 56f, w - 64f, 114f)
        c.drawRoundRect(stampRect, 8f, 8f, accentPaint)
        val strokePaint = Paint(inkPaint).apply { style = Paint.Style.STROKE; strokeWidth = 5f }
        c.drawRoundRect(stampRect, 8f, 8f, strokePaint)
        val stampText = Paint(paperTextPaint).apply {
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText(issueLabel, stampRect.centerX(), stampRect.centerY() + 9f, stampText)

        // Double newsprint rule
        c.drawRect(64f, 134f, w - 64f, 140f, inkPaint)
        c.drawRect(64f, 148f, w - 64f, 151f, inkPaint)

        // Album artwork plate
        val artRect = RectF(64f, 184f, w - 64f, 944f)
        // Offset shadow
        c.drawRoundRect(RectF(artRect.left + 12f, artRect.top + 12f, artRect.right + 12f, artRect.bottom + 12f), 14f, 14f, inkPaint)

        val artBitmap: Bitmap? = runCatching {
            if (!artworkUrl.isNullOrBlank()) {
                val loader = ImageLoader(context)
                val req = ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .allowHardware(false)
                    .size(960)
                    .build()
                loader.execute(req).image?.toBitmap()
            } else null
        }.getOrNull()

        if (artBitmap != null) {
            val dst = Rect(artRect.left.toInt(), artRect.top.toInt(), artRect.right.toInt(), artRect.bottom.toInt())
            c.drawBitmap(artBitmap, null, dst, null)
        } else {
            c.drawRect(artRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.blue.toArgb() })
        }
        c.drawRect(artRect, Paint(strokePaint).apply { strokeWidth = 8f })

        // Track Title & Artist
        val titlePaint = Paint(inkPaint).apply {
            textSize = 54f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cleanTitle = title.uppercase().let { if (it.length > 24) it.take(23) + "…" else it }
        c.drawText(cleanTitle, 64f, 1054f, titlePaint)

        val artistPaint = Paint(accentPaint).apply {
            textSize = 40f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
        }
        val cleanArtist = artist.let { if (it.length > 34) it.take(33) + "…" else it }
        c.drawText(cleanArtist, 64f, 1114f, artistPaint)

        // Bottom rule + Editorial barcode
        c.drawRect(64f, 1168f, w - 64f, 1172f, inkPaint)
        val metaPaint = Paint(greyPaint).apply {
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        c.drawText("COMIC UNIVERSE 2.0 • NOW SPINNING", 64f, 1236f, metaPaint)
        c.drawText("PIKADJ AUDIO EDITION", 64f, 1272f, metaPaint)

        // Crisp decorative barcode bars
        var bx = w - 260f
        val barPattern = intArrayOf(4, 2, 6, 3, 2, 5, 3, 4, 2, 2, 6, 4, 3, 2, 5, 2, 3, 6, 2, 4)
        for (i in barPattern.indices) {
            val bw = barPattern[i] * 2f
            if (i % 2 == 0) {
                c.drawRect(bx, 1200f, bx + bw, 1276f, inkPaint)
            }
            bx += bw + 4f
        }

        // Corner registration ticks
        val t = Paint(inkPaint).apply { strokeWidth = 3f }
        c.drawLine(24f, 24f, 64f, 24f, t); c.drawLine(24f, 24f, 24f, 64f, t)
        c.drawLine(w - 64f, 24f, w - 24f, 24f, t); c.drawLine(w - 24f, 24f, w - 24f, 64f, t)
        c.drawLine(24f, h - 24f, 64f, h - 24f, t); c.drawLine(24f, h - 64f, 24f, h - 24f, t)
        c.drawLine(w - 64f, h - 24f, w - 24f, h - 24f, t); c.drawLine(w - 24f, h - 64f, w - 24f, h - 24f, t)

        val dir = File(context.cacheDir, "comic_cards").apply { mkdirs() }
        val file = File(dir, "pikadj_issue_cover.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bmp.recycle()
        file
    }

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.FileProvider", outFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "$title — $artist (via PikaDJ Comic Universe 2.0)")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Issue Cover"))
}
