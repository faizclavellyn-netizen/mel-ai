package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ShareCardExporter {
    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1350
    private const val MAX_BODY_CHARS = 780

    suspend fun shareAiCard(
        context: Context,
        title: String,
        body: String,
        badgeLabel: String = "Mel 4.0 Quantum",
        isCodeCard: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderShareCardBitmap(
                context = context,
                title = title,
                body = body,
                badgeLabel = badgeLabel,
                isCodeCard = isCodeCard
            )
            val cardsDir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            cardsDir.listFiles()?.sortedBy { it.lastModified() }?.dropLast(6)?.forEach { it.delete() }
            val outFile = File(cardsDir, "mel_share_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
                stream.flush()
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "Dibuat bersama Mel AI")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Bagikan Kartu Mel AI").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    private fun renderShareCardBitmap(
        context: Context,
        title: String,
        body: String,
        badgeLabel: String,
        isCodeCard: Boolean
    ): Bitmap {
        val bmp = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Deep obsidian aurora canvas
        paint.shader = LinearGradient(
            0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(),
            intArrayOf(Color.parseColor("#07090F"), Color.parseColor("#0C1020"), Color.parseColor("#110D1D")),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), paint)
        paint.shader = null

        // Ambient liquid light pools
        drawGlowPool(canvas, paint, 200f, 220f, 520f, Color.parseColor("#4438D9F5"))
        drawGlowPool(canvas, paint, 890f, 460f, 500f, Color.parseColor("#38A78BFA"))
        drawGlowPool(canvas, paint, 620f, 1180f, 560f, Color.parseColor("#3DFF72B6"))

        // Frosted Liquid Glass Card Container
        val cardRect = RectF(68f, 96f, CARD_WIDTH - 68f, CARD_HEIGHT - 96f)
        paint.shader = LinearGradient(
            cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
            intArrayOf(Color.parseColor("#D8181C28"), Color.parseColor("#D010131C")),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(cardRect, 54f, 54f, paint)
        paint.shader = null

        // Optical rim stroke
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            shader = LinearGradient(
                cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                intArrayOf(
                    Color.parseColor("#8867E8F9"),
                    Color.parseColor("#40FFFFFF"),
                    Color.parseColor("#66FB7185")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(cardRect, 54f, 54f, rimPaint)

        // Header: rounded Mel AI logo + brand title + badge
        val logoRect = RectF(128f, 158f, 224f, 254f)
        val rawLogo = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.mel_logo_brand)
        }.getOrNull()
        if (rawLogo != null) {
            canvas.save()
            val clipPath = android.graphics.Path().apply {
                addRoundRect(logoRect, 26f, 26f, android.graphics.Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            canvas.drawColor(Color.parseColor("#F6F8FC"))
            canvas.drawBitmap(rawLogo, null, logoRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
            rawLogo.recycle()
        } else {
            paint.color = Color.parseColor("#38D9F5")
            canvas.drawRoundRect(logoRect, 26f, 26f, paint)
        }

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 42f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Mel AI", 252f, 206f, brandPaint)

        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 25f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(title.ifBlank { "Wawasan & Karya AI" }, 252f, 242f, subtitlePaint)

        // Badge pill on top right
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 22f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val cleanBadge = badgeLabel.take(20)
        val badgeWidth = badgePaint.measureText(cleanBadge) + 46f
        val badgeRect = RectF(cardRect.right - 60f - badgeWidth, 178f, cardRect.right - 60f, 232f)
        paint.color = Color.parseColor("#2638D9F5")
        canvas.drawRoundRect(badgeRect, 27f, 27f, paint)
        val badgeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.parseColor("#6638D9F5")
        }
        canvas.drawRoundRect(badgeRect, 27f, 27f, badgeBorder)
        canvas.drawText(cleanBadge, badgeRect.left + 23f, badgeRect.centerY() + 8f, badgePaint)

        // Subtle divider
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1FFFFFFF")
            strokeWidth = 2f
        }
        canvas.drawLine(128f, 298f, cardRect.right - 60f, 298f, divPaint)

        // Body content box
        val cleaned = body
            .replace(Regex("```[a-zA-Z0-9_+#.-]*\\n?"), if (isCodeCard) "" else "\n")
            .replace("```", "")
            .replace("**", "")
            .trim()
        val displayBody = if (cleaned.length > MAX_BODY_CHARS) {
            cleaned.take(MAX_BODY_CHARS).trimEnd() + "…"
        } else {
            cleaned
        }

        val contentLeft = 128f
        val contentRight = cardRect.right - 60f
        val contentWidth = (contentRight - contentLeft).toInt()
        val bodyTop = 344f
        val bodyBottom = cardRect.bottom - 140f

        if (isCodeCard) {
            val codeBox = RectF(contentLeft, bodyTop - 16f, contentRight, bodyBottom)
            paint.color = Color.parseColor("#E60B0E16")
            canvas.drawRoundRect(codeBox, 30f, 30f, paint)
            val codeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = Color.parseColor("#24FFFFFF")
            }
            canvas.drawRoundRect(codeBox, 30f, 30f, codeStroke)
        }

        val bodyTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isCodeCard) Color.parseColor("#E2E8F0") else Color.parseColor("#F1F5F9")
            textSize = when {
                isCodeCard && displayBody.length > 420 -> 23f
                isCodeCard -> 27f
                displayBody.length > 480 -> 30f
                displayBody.length > 260 -> 35f
                else -> 40f
            }
            typeface = if (isCodeCard) Typeface.MONOSPACE else Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val innerWidth = if (isCodeCard) (contentWidth - 68).coerceAtLeast(100) else contentWidth
        val layout = StaticLayout.Builder
            .obtain(displayBody, 0, displayBody.length, bodyTextPaint, innerWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(10f, 1.18f)
            .setMaxLines(if (isCodeCard) 24 else 18)
            .build()

        canvas.save()
        canvas.translate(if (isCodeCard) contentLeft + 34f else contentLeft, if (isCodeCard) bodyTop + 18f else bodyTop)
        canvas.clipRect(0f, 0f, innerWidth.toFloat(), (bodyBottom - bodyTop - if (isCodeCard) 36f else 0f).coerceAtLeast(100f))
        layout.draw(canvas)
        canvas.restore()

        // Footer
        canvas.drawLine(128f, cardRect.bottom - 102f, cardRect.right - 60f, cardRect.bottom - 102f, divPaint)
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText("Dibuat bersama Mel AI", 128f, cardRect.bottom - 52f, footerPaint)

        val rightFooterPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7DD3FC")
            textSize = 22f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("©2028 RIZVERSE.ID", cardRect.right - 60f, cardRect.bottom - 52f, rightFooterPaint)

        return bmp
    }

    private fun drawGlowPool(
        canvas: Canvas,
        paint: Paint,
        cx: Float,
        cy: Float,
        radius: Float,
        centerColor: Int
    ) {
        paint.shader = RadialGradient(
            cx, cy, radius,
            centerColor,
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius, paint)
        paint.shader = null
    }
}
