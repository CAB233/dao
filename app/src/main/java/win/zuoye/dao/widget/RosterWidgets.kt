package win.zuoye.dao.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.core.content.edit
import androidx.core.os.BundleCompat
import kotlin.math.sqrt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import win.zuoye.dao.MainActivity
import win.zuoye.dao.R
import win.zuoye.dao.data.PlanRepository
import win.zuoye.dao.data.Ymd

object RosterWidgets {
    internal const val ACTION_REFRESH = "win.zuoye.dao.widget.REFRESH"
    internal const val ACTION_PREVIOUS = "win.zuoye.dao.widget.PREVIOUS"
    internal const val ACTION_NEXT = "win.zuoye.dao.widget.NEXT"
    internal const val EXTRA_NAVIGATION_KIND = "navigation_kind"

    private const val PREFERENCES = "roster_widgets"
    private const val DEFAULT_WIDGET_WIDTH_DP = 300f
    private const val DEFAULT_WEEK_HEIGHT_DP = 90f
    private const val DEFAULT_MONTH_HEIGHT_DP = 320f
    private const val MAX_EXACT_SIZES = 4
    private const val MAX_BITMAP_SCALE = 2f
    // 单次更新的位图总像素上限约 50 万像素（约 2MB ARGB_8888），控制 Binder 与桌面缓存占用。
    private const val MAX_BITMAP_PIXELS = 500_000f

    private val mutex = Mutex()

    fun requestRefresh(context: Context) {
        if (widgetIds(context).values.all { it.isEmpty() }) return
        context.sendBroadcast(
            Intent(context, WeekRosterWidgetProvider::class.java).setAction(ACTION_REFRESH),
        )
    }

    internal suspend fun updateAll(context: Context) = mutex.withLock {
        val ids = widgetIds(context)
        val hasWidgets = ids.values.any { it.isNotEmpty() }
        if (hasWidgets) {
            val document = PlanRepository.get(context).document.first()
            val today = Ymd.today()
            val inputs = WidgetRenderInputs.of(context, document, today)
            val openApp = openAppPendingIntent(context)
            ids.forEach { (kind, values) ->
                if (values.isNotEmpty()) {
                    updateViews(context, kind, values, today, inputs, openApp)
                }
            }
        }
        setWidgetDayAlarm(context, hasWidgets)
    }

    internal suspend fun update(context: Context, kind: RosterWidgetKind, ids: IntArray) =
        mutex.withLock {
            if (ids.isNotEmpty()) {
                val document = PlanRepository.get(context).document.first()
                val today = Ymd.today()
                val inputs = WidgetRenderInputs.of(context, document, today)
                updateViews(context, kind, ids, today, inputs, openAppPendingIntent(context))
            }
            scheduleNextDay(context)
        }

    internal suspend fun navigate(
        context: Context,
        kind: RosterWidgetKind,
        id: Int,
        delta: Int,
        navigationKind: RosterWidgetKind = kind,
    ) = mutex.withLock {
        val today = Ymd.today()
        val document = PlanRepository.get(context).document.first()
        val preferences = prefs(context)
        if (navigationKind == RosterWidgetKind.WEEK) {
            val key = weekKey(id)
            val currentWeek = currentWidgetWeek(today, document.weekStartDay)
            val week =
                moveWidgetWeek(
                    displayedWeek(preferences, key, currentWeek, document.weekStartDay),
                    delta,
                    document.weekStartDay,
                )
            preferences.edit { if (week == currentWeek) remove(key) else putLong(key, week) }
        } else {
            val key = monthKey(id)
            val currentMonth = currentWidgetMonth(today)
            val month = moveWidgetMonth(preferences.getInt(key, currentMonth), delta)
            preferences.edit { if (month == currentMonth) remove(key) else putInt(key, month) }
        }
        val inputs = WidgetRenderInputs.of(context, document, today)
        updateViews(context, kind, intArrayOf(id), today, inputs, openAppPendingIntent(context))
    }

    internal fun remove(context: Context, ids: IntArray) {
        prefs(context).edit {
            ids.forEach {
                remove(monthKey(it))
                remove(weekKey(it))
            }
        }
    }

    internal fun restore(context: Context, oldIds: IntArray, newIds: IntArray) {
        val preferences = prefs(context)
        val snapshots = oldIds.map { id ->
            val mKey = monthKey(id)
            val wKey = weekKey(id)
            Pair(
                if (preferences.contains(mKey)) preferences.getInt(mKey, 0) else null,
                if (preferences.contains(wKey)) preferences.getLong(wKey, 0) else null,
            )
        }
        preferences.edit {
            oldIds.forEach {
                remove(monthKey(it))
                remove(weekKey(it))
            }
            newIds.forEachIndexed { index, id ->
                val (month, week) = snapshots.getOrNull(index) ?: return@forEachIndexed
                month?.let { putInt(monthKey(id), it) }
                week?.let { putLong(weekKey(id), it) }
            }
        }
    }

    internal fun scheduleNextDay(context: Context) {
        setWidgetDayAlarm(context, widgetIds(context).values.any { it.isNotEmpty() })
    }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    private fun widgetIds(context: Context): Map<RosterWidgetKind, IntArray> {
        val manager = AppWidgetManager.getInstance(context)
        return RosterWidgetKind.entries.associateWith { kind ->
            manager.getAppWidgetIds(ComponentName(context, kind.providerClass()))
        }
    }

    private fun updateViews(
        context: Context,
        kind: RosterWidgetKind,
        ids: IntArray,
        today: Ymd,
        inputs: WidgetRenderInputs,
        openApp: PendingIntent,
    ) {
        val manager = AppWidgetManager.getInstance(context)
        val currentMonth = currentWidgetMonth(today)
        val currentWeek = currentWidgetWeek(today, inputs.weekStartDay)
        val preferences = prefs(context)
        ids.forEach { id ->
            val (month, week) =
                resolveDisplayedPeriod(
                    preferences = preferences,
                    id = id,
                    currentMonth = currentMonth,
                    currentWeek = currentWeek,
                    weekStartDay = inputs.weekStartDay,
                )
            val resolvedSizes = resolveWidgetSizes(manager.getAppWidgetOptions(id), kind)
            val scale = computeBitmapScale(context, resolvedSizes.sizes)
            val views =
                resolvedSizes.sizes.associateWith { size ->
                    createViews(
                        context = context,
                        kind = kind,
                        id = id,
                        today = today,
                        month = month,
                        week = week,
                        size = size,
                        scale = scale,
                        inputs = inputs,
                        openApp = openApp,
                    )
                }
            val remoteViews =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && resolvedSizes.usesExactSizes)
                    RemoteViews(views)
                else if (resolvedSizes.sizes.size == 1) views.getValue(resolvedSizes.portrait)
                else
                    RemoteViews(
                        views.getValue(resolvedSizes.landscape),
                        views.getValue(resolvedSizes.portrait),
                    )
            manager.updateAppWidget(id, remoteViews)
        }
    }

    private fun resolveDisplayedPeriod(
        preferences: SharedPreferences,
        id: Int,
        currentMonth: Int,
        currentWeek: Long,
        weekStartDay: Int,
    ): Pair<Int, Ymd> {
        val mKey = monthKey(id)
        val month =
            preferences.getInt(mKey, currentMonth).coerceIn(FIRST_WIDGET_MONTH, LAST_WIDGET_MONTH)
        val wKey = weekKey(id)
        val weekEpochDay = displayedWeek(preferences, wKey, currentWeek, weekStartDay)
        val clearMonth = month == currentMonth && preferences.contains(mKey)
        val clearWeek = weekEpochDay == currentWeek && preferences.contains(wKey)
        if (clearMonth || clearWeek) {
            preferences.edit {
                if (clearMonth) remove(mKey)
                if (clearWeek) remove(wKey)
            }
        }
        return month to Ymd.fromEpochDay(weekEpochDay)
    }

    private data class ResolvedWidgetSizes(
        val portrait: SizeF,
        val landscape: SizeF,
        val sizes: List<SizeF>,
        val usesExactSizes: Boolean,
    )

    private fun resolveWidgetSizes(options: Bundle, kind: RosterWidgetKind): ResolvedWidgetSizes {
        val fallbackHeight =
            if (kind == RosterWidgetKind.WEEK) DEFAULT_WEEK_HEIGHT_DP else DEFAULT_MONTH_HEIGHT_DP
        val portrait =
            SizeF(
                options.positiveFloat(
                    AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,
                    DEFAULT_WIDGET_WIDTH_DP,
                ),
                options.positiveFloat(
                    AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,
                    fallbackHeight,
                ),
            )
        val landscape =
            SizeF(
                options.positiveFloat(
                    AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,
                    portrait.width,
                ),
                options.positiveFloat(
                    AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,
                    fallbackHeight,
                ),
            )
        val exactSizes =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                BundleCompat.getParcelableArrayList(
                        options,
                        AppWidgetManager.OPTION_APPWIDGET_SIZES,
                        SizeF::class.java,
                    )
                    ?.filter { it.width > 0 && it.height > 0 }
                    ?.distinct()
                    ?.take(MAX_EXACT_SIZES)
                    .orEmpty()
            } else {
                emptyList()
            }
        val sizes = exactSizes.ifEmpty { listOf(portrait, landscape).distinct() }
        return ResolvedWidgetSizes(
            portrait = portrait,
            landscape = landscape,
            sizes = sizes,
            usesExactSizes = exactSizes.isNotEmpty(),
        )
    }

    private fun computeBitmapScale(context: Context, sizes: List<SizeF>): Float {
        val totalArea = sizes.sumOf { (it.width * it.height).toDouble() }.toFloat()
        return minOf(
            context.resources.displayMetrics.density,
            MAX_BITMAP_SCALE,
            sqrt(MAX_BITMAP_PIXELS / totalArea),
        )
    }

    private fun createViews(
        context: Context,
        kind: RosterWidgetKind,
        id: Int,
        today: Ymd,
        month: Int,
        week: Ymd,
        size: SizeF,
        scale: Float,
        inputs: WidgetRenderInputs,
        openApp: PendingIntent,
    ): RemoteViews {
        val layout = widgetLayout(size.height)
        val rendering = renderRosterWidget(context, today, month, week, size, scale, layout, inputs)
        val monthly = layout.navigationKind == RosterWidgetKind.MONTH
        val canGoPrevious =
            if (monthly) month > FIRST_WIDGET_MONTH
            else moveWidgetWeek(week.epochDay, -1, inputs.weekStartDay) < week.epochDay
        val canGoNext =
            if (monthly) month < LAST_WIDGET_MONTH
            else moveWidgetWeek(week.epochDay, 1, inputs.weekStartDay) > week.epochDay

        return RemoteViews(context.packageName, R.layout.roster_widget).apply {
            setImageViewBitmap(R.id.widget_calendar, rendering.bitmap)
            setViewVisibility(R.id.widget_loading, View.GONE)
            setContentDescription(R.id.widget_calendar, rendering.description)
            setOnClickPendingIntent(R.id.widget_calendar, openApp)
            setViewVisibility(
                R.id.widget_month_controls,
                if (layout.hasHeader) View.VISIBLE else View.GONE,
            )
            bindNavButton(
                context = context,
                viewId = R.id.widget_previous,
                descriptionRes =
                    if (monthly) R.string.widget_previous_month else R.string.widget_previous_week,
                actionColor = rendering.actionColor,
                enabled = canGoPrevious,
                pendingIntent =
                    widgetBroadcast(context, kind, layout.navigationKind, id, ACTION_PREVIOUS),
            )
            bindNavButton(
                context = context,
                viewId = R.id.widget_next,
                descriptionRes =
                    if (monthly) R.string.widget_next_month else R.string.widget_next_week,
                actionColor = rendering.actionColor,
                enabled = canGoNext,
                pendingIntent =
                    widgetBroadcast(context, kind, layout.navigationKind, id, ACTION_NEXT),
            )
        }
    }

    private fun RemoteViews.bindNavButton(
        context: Context,
        @IdRes viewId: Int,
        @StringRes descriptionRes: Int,
        actionColor: Int,
        enabled: Boolean,
        pendingIntent: PendingIntent,
    ) {
        setContentDescription(viewId, context.getString(descriptionRes))
        setTextColor(viewId, actionColor)
        setBoolean(viewId, "setEnabled", enabled)
        setOnClickPendingIntent(viewId, pendingIntent)
    }

    private fun openAppPendingIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun currentWidgetMonth(today: Ymd): Int =
        today.widgetMonth().coerceIn(FIRST_WIDGET_MONTH, LAST_WIDGET_MONTH)

    private fun currentWidgetWeek(today: Ymd, weekStartDay: Int): Long =
        clampWidgetWeek(widgetWeekStart(today, weekStartDay), weekStartDay)

    private fun displayedWeek(
        preferences: SharedPreferences,
        key: String,
        currentWeek: Long,
        weekStartDay: Int,
    ): Long {
        val stored = preferences.getLong(key, currentWeek)
        return clampWidgetWeek(
            widgetWeekStart(Ymd.fromEpochDay(stored), weekStartDay),
            weekStartDay,
        )
    }

    private fun Bundle.positiveFloat(key: String, fallback: Float): Float =
        getInt(key, fallback.toInt()).takeIf { it > 0 }?.toFloat() ?: fallback

    private fun monthKey(id: Int): String = "month_$id"

    private fun weekKey(id: Int): String = "week_$id"
}
