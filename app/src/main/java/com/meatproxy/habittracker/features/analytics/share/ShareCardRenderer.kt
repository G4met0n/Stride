package com.meatproxy.habittracker.features.analytics.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.ThemeMode
import com.meatproxy.habittracker.core.domain.engine.ColorPhaseEngine
import com.meatproxy.habittracker.core.domain.model.DailyScorePoint
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.OverallHabitScore
import com.meatproxy.habittracker.core.domain.model.StreakSummary
import com.meatproxy.habittracker.core.domain.model.TargetMode
import com.meatproxy.habittracker.features.analytics.domain.YearWrappedSummary
import com.meatproxy.habittracker.features.habits.domain.HeatmapCell
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * Offscreen high-DPI PNG renderer for Habit Heatmap cards, Habit Score cards,
 * and Year-in-Review ("Wrapped") summaries. Respects Light, Dark, and Pure Black OLED themes.
 */
object ShareCardRenderer {

    private data class CardThemePalette(
        val bg: Int,
        val cardBg: Int,
        val border: Int,
        val textPrimary: Int,
        val textMuted: Int,
        val emptyTile: Int,
        val isDark: Boolean,
    )

    private fun paletteFor(themeMode: ThemeMode, systemDark: Boolean): CardThemePalette {
        val isOled = themeMode == ThemeMode.OLED_BLACK
        val isDark = when (themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.OLED_BLACK -> true
            ThemeMode.SYSTEM -> systemDark
        }
        return when {
            isOled -> CardThemePalette(
                bg = Color.BLACK,
                cardBg = Color.parseColor("#0A0A0C"),
                border = Color.parseColor("#1E1E24"),
                textPrimary = Color.WHITE,
                textMuted = Color.parseColor("#8E95A3"),
                emptyTile = Color.parseColor("#1A1A20"),
                isDark = true,
            )
            isDark -> CardThemePalette(
                bg = Color.parseColor("#0E0F12"),
                cardBg = Color.parseColor("#17181C"),
                border = Color.parseColor("#2A2D36"),
                textPrimary = Color.parseColor("#F3F4F6"),
                textMuted = Color.parseColor("#9CA3AF"),
                emptyTile = Color.parseColor("#24262E"),
                isDark = true,
            )
            else -> CardThemePalette(
                bg = Color.parseColor("#F6F7F9"),
                cardBg = Color.WHITE,
                border = Color.parseColor("#E2E8F0"),
                textPrimary = Color.parseColor("#0F172A"),
                textMuted = Color.parseColor("#64748B"),
                emptyTile = Color.parseColor("#EBEDF0"),
                isDark = false,
            )
        }
    }

    fun renderHabitCard(
        context: Context,
        habit: Habit,
        streak: StreakSummary,
        heatmapWeeks: List<List<HeatmapCell>>,
        averageValue: Double?,
        themeMode: ThemeMode,
        systemDark: Boolean,
    ): File {
        val width = 1080
        val height = 760
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = paletteFor(themeMode, systemDark)
        val accent = HabitColorPalette.fromKey(habit.colorKey)
        val accentInt = accent.primary.toArgb()

        canvas.drawColor(p.bg)

        val cardRect = RectF(48f, 48f, width - 48f, height - 48f)
        drawCard(canvas, cardRect, p.cardBg, p.border)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textPrimary
            textSize = 54f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textMuted
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        canvas.drawText(habit.name, 96f, 148f, titlePaint)
        val subtitleText = buildString {
            append("${streak.totalCompletions} completions · ${streak.consistencyPercent.roundToInt()}% consistency")
            if (averageValue != null) {
                val avgStr = if (averageValue % 1.0 == 0.0) averageValue.toInt().toString() else "%.1f".format(averageValue)
                append(" · avg $avgStr ${habit.unit}".trimEnd())
            }
        }
        canvas.drawText(subtitleText, 96f, 198f, subtitlePaint)

        // Stat pills row
        val statY = 264f
        canvas.drawText("${streak.currentStreak}d", 96f, statY, accentPaint)
        canvas.drawText("Current Streak", 96f, statY + 34f, subtitlePaint)

        canvas.drawText("${streak.bestStreak}d", 390f, statY, accentPaint)
        canvas.drawText("Best Streak", 390f, statY + 34f, subtitlePaint)

        // 52-week heatmap
        val cols = heatmapWeeks.size.coerceAtLeast(1)
        val gridLeft = 96f
        val gridRight = width - 96f
        val gridTop = 344f
        val gap = 4f
        val cellSize = ((gridRight - gridLeft) - gap * (cols - 1)) / cols
        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val composeEmpty = androidx.compose.ui.graphics.Color(p.emptyTile)

        heatmapWeeks.forEachIndexed { colIdx, week ->
            val x = gridLeft + colIdx * (cellSize + gap)
            week.forEachIndexed { rowIdx, cell ->
                if (cell.isFuture) return@forEachIndexed
                val y = gridTop + rowIdx * (cellSize + gap)
                tilePaint.color = when {
                    cell.isRelapse -> Color.parseColor("#EF4444")
                    cell.overrideColorHex != null -> cell.overrideColorHex.toInt()
                    cell.ratio > 0f -> accent.tileColor(cell.ratio, composeEmpty, p.isDark).toArgb()
                    else -> p.emptyTile
                }
                canvas.drawRoundRect(
                    RectF(x, y, x + cellSize, y + cellSize),
                    cellSize * 0.25f,
                    cellSize * 0.25f,
                    tilePaint,
                )
            }
        }

        // Legend for Ideal-Range habits
        if (habit.targetMode == TargetMode.IDEAL_RANGE) {
            val legend = ColorPhaseEngine.buildLegend(habit)
            var lx = 96f
            val ly = gridTop + 7 * (cellSize + gap) + 46f
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val legendTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.textMuted
                textSize = 26f
            }
            legend.forEach { item ->
                dotPaint.color = item.colorHex.toInt()
                canvas.drawCircle(lx + 10f, ly - 8f, 10f, dotPaint)
                canvas.drawText(item.label, lx + 28f, ly, legendTextPaint)
                lx += legendTextPaint.measureText(item.label) + 64f
            }
        }

        // Footer branding
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textMuted
            textSize = 24f
        }
        canvas.drawText("Tracked with Stride · Open Source", 96f, height - 86f, footerPaint)

        return saveBitmapToCache(context, bmp, "habit_${habit.id}.png")
    }

    fun renderHabitScoreCard(
        context: Context,
        overall: OverallHabitScore,
        trend: List<DailyScorePoint>,
        themeMode: ThemeMode,
        systemDark: Boolean,
    ): File {
        val width = 1080
        val height = 1080
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = paletteFor(themeMode, systemDark)
        val accentInt = Color.parseColor("#10B981")

        canvas.drawColor(p.bg)
        drawCard(canvas, RectF(48f, 48f, width - 48f, height - 48f), p.cardBg, p.border)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textPrimary
            textSize = 52f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textMuted
            textSize = 32f
        }

        canvas.drawText("Habit Score", 96f, 148f, titlePaint)
        canvas.drawText("Level ${overall.level.level} · ${overall.level.title}", 96f, 198f, mutedPaint)

        // Circular score gauge
        val cx = width / 2f
        val cy = 440f
        val radius = 175f
        val arcRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.emptyTile
            style = Paint.Style.STROKE
            strokeWidth = 30f
            strokeCap = Paint.Cap.ROUND
        }
        val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            style = Paint.Style.STROKE
            strokeWidth = 30f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(arcRect, 135f, 270f, false, trackPaint)
        val sweep = (overall.score / 100.0).coerceIn(0.0, 1.0).toFloat() * 270f
        canvas.drawArc(arcRect, 135f, sweep, false, progressPaint)

        val bigScorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textPrimary
            textSize = 112f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("${overall.score.roundToInt()}", cx, cy + 38f, bigScorePaint)

        // 30-day trend sparkline
        if (trend.size >= 2) {
            val left = 110f
            val right = width - 110f
            val top = 690f
            val bottom = 900f
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentInt
                strokeWidth = 7f
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            }
            val stepX = (right - left) / (trend.size - 1)
            for (i in 0 until trend.lastIndex) {
                val x1 = left + i * stepX
                val y1 = bottom - ((trend[i].score / 100.0).toFloat().coerceIn(0f, 1f) * (bottom - top))
                val x2 = left + (i + 1) * stepX
                val y2 = bottom - ((trend[i + 1].score / 100.0).toFloat().coerceIn(0f, 1f) * (bottom - top))
                canvas.drawLine(x1, y1, x2, y2, linePaint)
            }
            canvas.drawText("30-Day Consistency Trend", 110f, 945f, mutedPaint)
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textMuted
            textSize = 24f
        }
        canvas.drawText("Stride Habit Tracker · 100% Offline & Open Source", 96f, height - 86f, footerPaint)

        return saveBitmapToCache(context, bmp, "habit_score_card.png")
    }

    fun renderYearWrappedCard(
        context: Context,
        summary: YearWrappedSummary,
        themeMode: ThemeMode,
        systemDark: Boolean,
    ): File {
        val width = 1080
        val height = 1280
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = paletteFor(themeMode, systemDark)
        val accentInt = Color.parseColor("#10B981")

        canvas.drawColor(p.bg)
        drawCard(canvas, RectF(48f, 48f, width - 48f, height - 48f), p.cardBg, p.border)

        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            textSize = 92f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textPrimary
            textSize = 52f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textMuted
            textSize = 30f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textPrimary
            textSize = 62f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        canvas.drawText("${summary.year}", 96f, 170f, heroPaint)
        canvas.drawText("Year in Review", 96f, 232f, titlePaint)
        canvas.drawText("${summary.activeHabitCount} active habits tracked", 96f, 282f, labelPaint)

        val rows = listOf(
            "Total Check-Ins" to "${summary.totalCheckIns}",
            "Active Days" to "${summary.activeDaysCount} days",
            "Longest Streak" to "${summary.longestStreak} days" + (summary.longestStreakHabitName?.let { " ($it)" } ?: ""),
            "Most Consistent" to (summary.topHabitName?.let { "$it · ${summary.topHabitConsistency.roundToInt()}%" } ?: "—"),
            "Habit Score" to "${summary.overallScore.roundToInt()} / 100 · ${summary.levelTitle}",
        )

        var y = 390f
        rows.forEach { (label, value) ->
            canvas.drawText(label, 96f, y, labelPaint)
            canvas.drawText(value, 96f, y + 66f, valuePaint.apply { textSize = if (value.length > 24) 40f else 56f })
            y += 155f
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textMuted
            textSize = 24f
        }
        canvas.drawText("Stride Wrapped · Open Source Habit Tracker", 96f, height - 86f, footerPaint)

        return saveBitmapToCache(context, bmp, "stride_wrapped_${summary.year}.png")
    }

    fun sharePng(context: Context, file: File, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun drawCard(canvas: Canvas, rect: RectF, bgColor: Int, borderColor: Int) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(rect, 44f, 44f, fillPaint)
        canvas.drawRoundRect(rect, 44f, 44f, strokePaint)
    }

    private fun saveBitmapToCache(context: Context, bmp: Bitmap, fileName: String): File {
        val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        return file
    }
}
