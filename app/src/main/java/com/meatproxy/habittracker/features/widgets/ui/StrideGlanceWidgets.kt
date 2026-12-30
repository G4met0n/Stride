package com.meatproxy.habittracker.features.widgets.ui

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity as appWidgetActionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.meatproxy.habittracker.MainActivity
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.ThemeMode
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.features.habits.ui.components.formatNumber
import com.meatproxy.habittracker.features.widgets.action.ToggleHabitWidgetAction
import com.meatproxy.habittracker.features.widgets.data.WidgetConfig
import com.meatproxy.habittracker.features.widgets.data.WidgetConfigStore
import com.meatproxy.habittracker.features.widgets.data.WidgetDataLoader
import com.meatproxy.habittracker.features.widgets.data.WidgetHabitSnapshot
import com.meatproxy.habittracker.features.widgets.data.WidgetThemeColors
import kotlinx.coroutines.flow.first

private fun buildCompleteAction(context: Context, habit: Habit): Action {
    return if (habit.type == HabitType.BOOLEAN) {
        actionRunCallback<ToggleHabitWidgetAction>(
            actionParametersOf(ToggleHabitWidgetAction.KEY_HABIT_ID to habit.id),
        )
    } else {
        val intent = Intent(context, WidgetQuickLogActivity::class.java).apply {
            putExtra(WidgetQuickLogActivity.EXTRA_HABIT_ID, habit.id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        appWidgetActionStartActivity(intent)
    }
}

/**
 * Small Single-Habit Widget (2x2 square matching HyperOS official 2x2 widgets):
 * Uses SizeMode.Exact + appWidgetBackground(), follows the active App Theme by default,
 * and collects live Room Flow for instantaneous updates.
 */
class SmallHabitWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val initialConfig = WidgetConfigStore.load(context, appWidgetId)
        val initialAppTheme = WidgetDataLoader.observeAppThemeMode(context).first()
        val initialSnapshot = WidgetDataLoader.loadSingleHabit(context, initialConfig.habitId, weekCount = 8)

        provideContent {
            val nonce = currentState<Preferences>()[ToggleHabitWidgetAction.WIDGET_REFRESH_NONCE_KEY] ?: 0L
            val config = remember(nonce) { WidgetConfigStore.load(context, appWidgetId) }
            val appTheme by remember { WidgetDataLoader.observeAppThemeMode(context) }
                .collectAsState(initial = initialAppTheme)
            val theme = remember(config.themeMode, appTheme, nonce) {
                WidgetDataLoader.resolveEffectiveThemeColors(context, config.themeMode, appTheme)
            }
            val size = LocalSize.current
            val weeks = if (size.width >= 220.dp) 14 else 8
            val snapshotFlow = remember(config.habitId, weeks) {
                WidgetDataLoader.observeSingleHabit(context, config.habitId, weekCount = weeks)
            }
            val snapshot by snapshotFlow.collectAsState(initial = initialSnapshot)
            val bmpW = (size.width.value.coerceIn(110f, 360f) * 2.4f).toInt()
            val bmpH = ((size.height.value - 54f).coerceIn(72f, 260f) * 2.4f).toInt()
            val bitmap = remember(snapshot, theme, bmpW, bmpH) {
                snapshot?.let {
                    WidgetDataLoader.renderHeatmapBitmap(it.habit, it.heatmapWeeks, theme, widthPx = bmpW, heightPx = bmpH)
                }
            }

            SingleHabitWidgetContent(
                context = context,
                snapshot = snapshot,
                heatmapBitmap = bitmap,
                config = config,
                theme = theme,
                showExtendedHeader = false,
            )
        }
    }
}

/**
 * Medium Single-Habit Widget (4x2 default, resizable down to 2x2):
 * Follows the active App Theme by default and collects live Room Flow for instant updates.
 */
class MediumHabitWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val initialConfig = WidgetConfigStore.load(context, appWidgetId)
        val initialAppTheme = WidgetDataLoader.observeAppThemeMode(context).first()
        val initialSnapshot = WidgetDataLoader.loadSingleHabit(context, initialConfig.habitId, weekCount = 24)

        provideContent {
            val nonce = currentState<Preferences>()[ToggleHabitWidgetAction.WIDGET_REFRESH_NONCE_KEY] ?: 0L
            val config = remember(nonce) { WidgetConfigStore.load(context, appWidgetId) }
            val appTheme by remember { WidgetDataLoader.observeAppThemeMode(context) }
                .collectAsState(initial = initialAppTheme)
            val theme = remember(config.themeMode, appTheme, nonce) {
                WidgetDataLoader.resolveEffectiveThemeColors(context, config.themeMode, appTheme)
            }
            val size = LocalSize.current
            val weeks = if (size.width < 200.dp) 8 else 24
            val snapshotFlow = remember(config.habitId, weeks) {
                WidgetDataLoader.observeSingleHabit(context, config.habitId, weekCount = weeks)
            }
            val snapshot by snapshotFlow.collectAsState(initial = initialSnapshot)
            val bmpW = (size.width.value.coerceIn(110f, 400f) * 2.4f).toInt()
            val bmpH = ((size.height.value - 54f).coerceIn(72f, 240f) * 2.4f).toInt()
            val bitmap = remember(snapshot, theme, bmpW, bmpH) {
                snapshot?.let {
                    WidgetDataLoader.renderHeatmapBitmap(it.habit, it.heatmapWeeks, theme, widthPx = bmpW, heightPx = bmpH)
                }
            }

            SingleHabitWidgetContent(
                context = context,
                snapshot = snapshot,
                heatmapBitmap = bitmap,
                config = config,
                theme = theme,
                showExtendedHeader = size.width >= 200.dp,
            )
        }
    }
}

/**
 * Multi-Habit Interactive List Widget (default 4x3, resizable down to 2x2 square):
 * Uses the clean rounded-card aesthetic and automatically follows the active App Theme.
 */
class MultiHabitWidget : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val initialAppTheme = WidgetDataLoader.observeAppThemeMode(context).first()
        val initialHabits = WidgetDataLoader.loadTodayHabits(context)

        provideContent {
            val nonce = currentState<Preferences>()[ToggleHabitWidgetAction.WIDGET_REFRESH_NONCE_KEY] ?: 0L
            val config = remember(nonce) { WidgetConfigStore.load(context, appWidgetId) }
            val appTheme by remember { WidgetDataLoader.observeAppThemeMode(context) }
                .collectAsState(initial = initialAppTheme)
            val theme = remember(config.themeMode, appTheme, nonce) {
                WidgetDataLoader.resolveEffectiveThemeColors(context, config.themeMode, appTheme)
            }
            val habitsFlow = remember(nonce) { WidgetDataLoader.observeTodayHabits(context) }
            val habits by habitsFlow.collectAsState(initial = initialHabits)

            val size = LocalSize.current
            val isNarrow = size.width < 200.dp

            MultiHabitWidgetContent(
                context = context,
                habits = habits,
                config = config,
                theme = theme,
                isNarrow = isNarrow,
            )
        }
    }
}

@Composable
private fun SingleHabitWidgetContent(
    context: Context,
    snapshot: WidgetHabitSnapshot?,
    heatmapBitmap: android.graphics.Bitmap?,
    config: WidgetConfig,
    theme: WidgetThemeColors,
    showExtendedHeader: Boolean,
) {
    val bg = Color(theme.background)
    val textPrimary = ColorProvider(Color(theme.textPrimary))
    val textMuted = ColorProvider(Color(theme.textMuted))

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(22.dp)
            .background(bg)
            .clickable(actionStartActivity<MainActivity>())
            .padding(12.dp),
    ) {
        if (snapshot == null) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Stride", style = TextStyle(color = textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp))
                Text("Tap to add a habit", style = TextStyle(color = textMuted, fontSize = 12.sp))
            }
        } else {
            val accent = HabitColorPalette.fromKey(snapshot.habit.colorKey).primary
            val isDone = snapshot.isCompletedToday && !snapshot.isTodayRelapse

            Column(modifier = GlanceModifier.fillMaxSize()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = snapshot.habit.name,
                            style = TextStyle(color = textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp),
                            maxLines = 1,
                        )
                        val sub = buildString {
                            append("🔥 ${snapshot.streak.currentStreak}d")
                            if (snapshot.habit.type.isNumeric) {
                                append(" · ${formatNumber(snapshot.todayValue)}/${formatNumber(snapshot.habit.targetValue)}${snapshot.habit.unit}")
                            } else if (snapshot.habit.type == HabitType.QUIT && snapshot.habit.dailyCap != null) {
                                append(" · ${formatNumber(snapshot.todayValue)}/${formatNumber(snapshot.habit.dailyCap)}${snapshot.habit.unit}")
                            } else if (showExtendedHeader && config.showDescription && snapshot.habit.description.isNotBlank()) {
                                append(" · ${snapshot.habit.description}")
                            }
                        }
                        Text(
                            text = sub,
                            style = TextStyle(color = textMuted, fontSize = 11.sp),
                            maxLines = 1,
                        )
                    }

                    if (config.showCompletionIndicator) {
                        Spacer(GlanceModifier.width(8.dp))
                        Box(
                            modifier = GlanceModifier
                                .size(32.dp)
                                .cornerRadius(10.dp)
                                .background(
                                    when {
                                        snapshot.isTodayRelapse -> Color(0xFFEF4444)
                                        isDone -> accent
                                        else -> accent.copy(alpha = 0.22f)
                                    },
                                )
                                .clickable(buildCompleteAction(context, snapshot.habit)),
                            contentAlignment = Alignment.Center,
                        ) {
                            val isNumericDisplay = snapshot.habit.type.isNumeric ||
                                (snapshot.habit.type == HabitType.QUIT && snapshot.habit.dailyCap != null)
                            val label = when {
                                snapshot.isTodayRelapse -> "✕"
                                isDone -> "✓"
                                isNumericDisplay && snapshot.todayValue > 0.0 ->
                                    formatNumber(snapshot.todayValue)
                                else -> "+"
                            }
                            Text(
                                text = label,
                                style = TextStyle(
                                    color = ColorProvider(if (isDone || snapshot.isTodayRelapse) Color.White else accent),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (label.length > 2) 10.sp else 14.sp,
                                ),
                            )
                        }
                    }
                }

                Spacer(GlanceModifier.height(8.dp))

                if (heatmapBitmap != null) {
                    Image(
                        provider = ImageProvider(heatmapBitmap),
                        contentDescription = "${snapshot.habit.name} heatmap",
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight(),
                    )
                }
            }
        }
    }
}

@Composable
internal fun WidgetHabitRowCard(
    context: Context,
    item: WidgetHabitSnapshot,
    theme: WidgetThemeColors,
    showSubtitle: Boolean,
    showIndicator: Boolean,
    isNarrow: Boolean,
) {
    val rowBg = Color(theme.surface)
    val textPrimary = ColorProvider(Color(theme.textPrimary))
    val textMuted = ColorProvider(Color(theme.textMuted))
    val accent = HabitColorPalette.fromKey(item.habit.colorKey).primary
    val isDone = item.isCompletedToday && !item.isTodayRelapse

    val rowPadH = if (isNarrow) 8.dp else 10.dp
    val rowPadV = if (isNarrow) 6.dp else 8.dp
    val btnSize = if (isNarrow) 26.dp else 30.dp

    Column(modifier = GlanceModifier.fillMaxWidth().padding(bottom = if (isNarrow) 5.dp else 6.dp)) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(12.dp)
                .background(rowBg)
                .padding(horizontal = rowPadH, vertical = rowPadV),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity<MainActivity>()),
            ) {
                Text(
                    text = item.habit.name,
                    style = TextStyle(
                        color = textPrimary,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (isNarrow) 12.sp else 13.sp,
                    ),
                    maxLines = 1,
                )
                if (showSubtitle) {
                    val sub = when {
                        item.habit.type.isNumeric -> {
                            val targetStr = if (item.habit.targetMode == com.meatproxy.habittracker.core.domain.model.TargetMode.AT_MOST) {
                                "≤${formatNumber(item.habit.targetValue)}"
                            } else {
                                formatNumber(item.habit.targetValue)
                            }
                            if (isNarrow) {
                                "${formatNumber(item.todayValue)}/$targetStr${item.habit.unit}"
                            } else {
                                "${formatNumber(item.todayValue)}/$targetStr ${item.habit.unit} · 🔥 ${item.streak.currentStreak}d".trim()
                            }
                        }
                        item.habit.type == HabitType.QUIT && item.habit.dailyCap != null -> {
                            if (isNarrow) {
                                "${formatNumber(item.todayValue)}/${formatNumber(item.habit.dailyCap)}${item.habit.unit}"
                            } else {
                                "${formatNumber(item.todayValue)}/${formatNumber(item.habit.dailyCap)} ${item.habit.unit} · 🔥 ${item.streak.currentStreak}d".trim()
                            }
                        }
                        else -> "🔥 ${item.streak.currentStreak}d"
                    }
                    Text(
                        text = sub,
                        style = TextStyle(color = textMuted, fontSize = 10.sp),
                        maxLines = 1,
                    )
                }
            }

            if (showIndicator) {
                Spacer(GlanceModifier.width(if (isNarrow) 6.dp else 8.dp))
                Box(
                    modifier = GlanceModifier
                        .size(btnSize)
                        .cornerRadius(9.dp)
                        .background(
                            when {
                                item.isTodayRelapse -> Color(0xFFEF4444)
                                isDone -> accent
                                else -> accent.copy(alpha = 0.22f)
                            },
                        )
                        .clickable(buildCompleteAction(context, item.habit)),
                    contentAlignment = Alignment.Center,
                ) {
                    val isNumericDisplay = item.habit.type.isNumeric ||
                        (item.habit.type == HabitType.QUIT && item.habit.dailyCap != null)
                    val label = when {
                        item.isTodayRelapse -> "✕"
                        isDone -> "✓"
                        isNumericDisplay && item.todayValue > 0.0 ->
                            formatNumber(item.todayValue)
                        else -> "+"
                    }
                    Text(
                        text = label,
                        style = TextStyle(
                            color = ColorProvider(if (isDone || item.isTodayRelapse) Color.White else accent),
                            fontWeight = FontWeight.Bold,
                            fontSize = if (label.length > 2) 10.sp else 13.sp,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiHabitWidgetContent(
    context: Context,
    habits: List<WidgetHabitSnapshot>,
    config: WidgetConfig,
    theme: WidgetThemeColors,
    isNarrow: Boolean,
) {
    val bg = Color(theme.background)
    val textPrimary = ColorProvider(Color(theme.textPrimary))
    val textMuted = ColorProvider(Color(theme.textMuted))
    val outerPad = if (isNarrow) 10.dp else 12.dp

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(22.dp)
            .background(bg)
            .padding(outerPad),
    ) {
        val doneCount = habits.count {
            (it.isCompletedToday ||
                (it.habit.type.isNumeric && it.habit.requireExactInput && it.habit.completeWhenValueLogged && it.isTodayLogged)) &&
                !it.isTodayRelapse
        }
        val visibleHabits = habits.filterNot {
            it.habit.shouldHideFromListWidget(
                isFulfilled = it.isCompletedToday,
                isRelapse = it.isTodayRelapse,
                hasLoggedCompletion = it.isTodayLogged,
            )
        }

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (isNarrow) "Today" else "Today's Habits",
                style = TextStyle(
                    color = textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isNarrow) 13.sp else 15.sp,
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(
                text = "$doneCount/${habits.size}",
                style = TextStyle(color = textMuted, fontSize = 12.sp),
                maxLines = 1,
            )
        }

        Spacer(GlanceModifier.height(if (isNarrow) 6.dp else 8.dp))

        if (habits.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isNarrow) "Tap +" else "Tap to create your first habit",
                    style = TextStyle(color = textMuted, fontSize = 12.sp),
                    maxLines = 1,
                )
            }
        } else if (visibleHabits.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isNarrow) "All done ✓" else "All done for today ✓",
                    style = TextStyle(color = textMuted, fontSize = 12.sp),
                    maxLines = 1,
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(visibleHabits, itemId = { it.habit.id.hashCode().toLong() }) { item ->
                    WidgetHabitRowCard(
                        context = context,
                        item = item,
                        theme = theme,
                        showSubtitle = config.showDescription,
                        showIndicator = config.showCompletionIndicator,
                        isNarrow = isNarrow,
                    )
                }
            }
        }
    }
}

class SmallHabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallHabitWidget()
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetConfigStore.delete(context, it) }
    }
}

class MediumHabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MediumHabitWidget()
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetConfigStore.delete(context, it) }
    }
}

class MultiHabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MultiHabitWidget()
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetConfigStore.delete(context, it) }
    }
}
