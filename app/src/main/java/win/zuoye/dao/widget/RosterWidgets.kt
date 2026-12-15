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
import androidx.core.content.edit
import androidx.core.os.BundleCompat
import kotlin.math.sqrt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import win.zuoye.dao.MainActivity
import win.zuoye.dao.R
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.PlanRepository
import win.zuoye.dao.data.Ymd

object RosterWidgets {
    internal const val ACTION_REFRESH = "win.zuoye.dao.widget.REFRESH"
    internal const val ACTION_PREVIOUS = "win.zuoye.dao.widget.PREVIOUS"
    internal const val ACTION_NEXT = "win.zuoye.dao.widget.NEXT"
    internal const val EXTRA_NAVIGATION_KIND = "navigation_kind"
    private val mutex = Mutex()
    private const val PREFERENCES = "roster_widgets"

    /** 通知已有小组件刷新。 */
    fun requestRefresh(context: Context) {
        if (widgetIds(context).values.all { it.isEmpty() }) return
        context.sendBroadcast(
            Intent(context, WeekRosterWidgetProvider::class.java).setAction(ACTION_REFRESH),
        )
    }

    internal suspend fun updateAll(context: Context) = mutex.withLock {
        val ids = widgetIds(context)
        if (ids.values.any { it.isNotEmpty() }) {
            val document = PlanRepository.get(context).document.first()
            val today = Ymd.today()
            val inputs = WidgetRenderInputs.of(context, document, today)
            val openApp = openAppPendingIntent(context)
            ids.forEach { (kind, values) ->
                if (values.isNotEmpty()) {
                    updateViews(context, document, kind, values, today, inputs, openApp)
                }
            }
        }
        scheduleNextDay(context)
    }

    internal suspend fun update(context: Context, kind: RosterWidgetKind, ids: IntArray) =
        mutex.withLock {
            if (ids.isNotEmpty()) {
                val document = PlanRepository.get(context).document.first()
                val today = Ymd.today()
                val inputs = WidgetRenderInputs.of(context, document, today)
                updateViews(
                    context,
                    document,
                    kind,
                    ids,
                    today,
                    inputs,
                    openAppPendingIntent(context),
                )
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
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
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
            val currentMonth = today.widgetMonth().coerceIn(FIRST_WIDGET_MONTH, LAST_WIDGET_MONTH)
            val month = moveWidgetMonth(preferences.getInt(key, currentMonth), delta)
            preferences.edit { if (month == currentMonth) remove(key) else putInt(key, month) }
        }
        val inputs = WidgetRenderInputs.of(context, document, today)
        updateViews(
            context,
            document,
            kind,
            intArrayOf(id),
            today,
            inputs,
            openAppPendingIntent(context),
        )
    }

    internal fun remove(context: Context, ids: IntArray) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit {
            ids.forEach {
                remove(monthKey(it))
                remove(weekKey(it))
            }
        }
    }

    internal fun restore(context: Context, oldIds: IntArray, newIds: IntArray) {
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val months = oldIds.map { id ->
            val key = monthKey(id)
            if (preferences.contains(key)) preferences.getInt(key, 0) else null
        }
        val weeks = oldIds.map { id ->
            val key = weekKey(id)
            if (preferences.contains(key)) preferences.getLong(key, 0) else null
        }
        preferences.edit {
            oldIds.forEach {
                remove(monthKey(it))
                remove(weekKey(it))
            }
            newIds.forEachIndexed { index, id ->
                months.getOrNull(index)?.let { putInt(monthKey(id), it) }
                weeks.getOrNull(index)?.let { putLong(weekKey(id), it) }
            }
        }
    }

    internal fun scheduleNextDay(context: Context) {
        setWidgetDayAlarm(context, widgetIds(context).values.any { it.isNotEmpty() })
    }

    private fun widgetIds(context: Context): Map<RosterWidgetKind, IntArray> {
        val manager = AppWidgetManager.getInstance(context)
        return mapOf(
            RosterWidgetKind.WEEK to
                manager.getAppWidgetIds(
                    ComponentName(context, WeekRosterWidgetProvider::class.java),
                ),
            RosterWidgetKind.MONTH to
                manager.getAppWidgetIds(
                    ComponentName(context, MonthRosterWidgetProvider::class.java),
                ),
        )
    }

    private fun updateViews(
        context: Context,
        document: PlanDocument,
        kind: RosterWidgetKind,
        ids: IntArray,
        today: Ymd,
        inputs: WidgetRenderInputs,
        openApp: PendingIntent,
    ) {
        val manager = AppWidgetManager.getInstance(context)
        val currentMonth = today.widgetMonth().coerceIn(FIRST_WIDGET_MONTH, LAST_WIDGET_MONTH)
        val currentWeek = currentWidgetWeek(today, document.weekStartDay)
        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        ids.forEach { id ->
            val mKey = monthKey(id)
            val month =
                preferences
                    .getInt(mKey, currentMonth)
                    .coerceIn(FIRST_WIDGET_MONTH, LAST_WIDGET_MONTH)
            val wKey = weekKey(id)
            val weekEpochDay = displayedWeek(preferences, wKey, currentWeek, document.weekStartDay)
            val week = Ymd.fromEpochDay(weekEpochDay)
            val clearMonth = month == currentMonth && preferences.contains(mKey)
            val clearWeek = weekEpochDay == currentWeek && preferences.contains(wKey)
            if (clearMonth || clearWeek) {
                preferences.edit {
                    if (clearMonth) remove(mKey)
                    if (clearWeek) remove(wKey)
                }
            }
            val options = manager.getAppWidgetOptions(id)
            val fallbackHeight = if (kind == RosterWidgetKind.WEEK) 90f else 320f
            val portrait =
                SizeF(
                    options.positiveFloat(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 300f),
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
                if (Build.VERSION.SDK_INT >= 31)
                    BundleCompat.getParcelableArrayList(
                            options,
                            AppWidgetManager.OPTION_APPWIDGET_SIZES,
                            SizeF::class.java,
                        )
                        ?.filter { it.width > 0 && it.height > 0 }
                        ?.distinct()
                        ?.take(4)
                        .orEmpty()
                else emptyList()
            val sizes = exactSizes.ifEmpty { listOf(portrait, landscape).distinct() }
            // 单次更新的位图总像素上限约为 50 万像素（约 2MB ARGB_8888），控制 Binder 与桌面缓存占用。
            val scale =
                minOf(
                    context.resources.displayMetrics.density,
                    2f,
                    sqrt(500_000f / sizes.sumOf { (it.width * it.height).toDouble() }.toFloat()),
                )
            val views = sizes.associateWith { size ->
                createViews(
                    context,
                    kind,
                    id,
                    today,
                    month,
                    week,
                    size,
                    scale,
                    inputs,
                    openApp,
                )
            }
            val remoteViews =
                if (Build.VERSION.SDK_INT >= 31 && exactSizes.isNotEmpty()) RemoteViews(views)
                else if (sizes.size == 1) views.getValue(portrait)
                else RemoteViews(views.getValue(landscape), views.getValue(portrait))
            manager.updateAppWidget(id, remoteViews)
        }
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
        return RemoteViews(context.packageName, R.layout.roster_widget).apply {
            setImageViewBitmap(R.id.widget_calendar, rendering.bitmap)
            setViewVisibility(R.id.widget_loading, View.GONE)
            setContentDescription(R.id.widget_calendar, rendering.description)
            setOnClickPendingIntent(R.id.widget_calendar, openApp)
            setViewVisibility(
                R.id.widget_month_controls,
                if (layout.hasHeader) View.VISIBLE else View.GONE,
            )
            val monthly = layout.navigationKind == RosterWidgetKind.MONTH
            setContentDescription(
                R.id.widget_previous,
                context.getString(
                    if (monthly) R.string.widget_previous_month else R.string.widget_previous_week,
                ),
            )
            setContentDescription(
                R.id.widget_next,
                context.getString(
                    if (monthly) R.string.widget_next_month else R.string.widget_next_week,
                ),
            )
            setTextColor(R.id.widget_previous, rendering.actionColor)
            setTextColor(R.id.widget_next, rendering.actionColor)
            setBoolean(
                R.id.widget_previous,
                "setEnabled",
                if (monthly) month > FIRST_WIDGET_MONTH
                else moveWidgetWeek(week.epochDay, -1, inputs.weekStartDay) < week.epochDay,
            )
            setBoolean(
                R.id.widget_next,
                "setEnabled",
                if (monthly) month < LAST_WIDGET_MONTH
                else moveWidgetWeek(week.epochDay, 1, inputs.weekStartDay) > week.epochDay,
            )
            setOnClickPendingIntent(
                R.id.widget_previous,
                widgetBroadcast(context, kind, layout.navigationKind, id, ACTION_PREVIOUS),
            )
            setOnClickPendingIntent(
                R.id.widget_next,
                widgetBroadcast(context, kind, layout.navigationKind, id, ACTION_NEXT),
            )
        }
    }

    private fun openAppPendingIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun currentWidgetWeek(today: Ymd, weekStartDay: Int): Long =
        moveWidgetWeek(widgetWeekStart(today, weekStartDay), 0, weekStartDay)

    private fun displayedWeek(
        preferences: SharedPreferences,
        key: String,
        currentWeek: Long,
        weekStartDay: Int,
    ): Long {
        val stored = preferences.getLong(key, currentWeek)
        return moveWidgetWeek(
            widgetWeekStart(Ymd.fromEpochDay(stored), weekStartDay),
            0,
            weekStartDay,
        )
    }

    private fun Bundle.positiveFloat(key: String, fallback: Float): Float =
        getInt(key, fallback.toInt()).takeIf { it > 0 }?.toFloat() ?: fallback

    private fun monthKey(id: Int): String = "month_$id"

    private fun weekKey(id: Int): String = "week_$id"
}
