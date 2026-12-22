package win.zuoye.dao.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.text.TextPaint
import android.text.TextUtils
import android.util.SizeF
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.shape.CouiShape
import com.itos.coui.theme.CouiPresets
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.defaultTextStyles
import top.yukonga.miuix.kmp.theme.lightColorScheme
import win.zuoye.dao.R
import win.zuoye.dao.data.LegalHolidays
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.ThemeMode
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.domain.Roster
import win.zuoye.dao.ui.HolidayPalette
import win.zuoye.dao.ui.ShiftPalette
import win.zuoye.dao.ui.faded
import win.zuoye.dao.ui.shiftPillBackgroundColor
import win.zuoye.dao.ui.shiftPillTextColor
import win.zuoye.dao.ui.theme.resolveUiStyle

internal data class WidgetRendering(
    val bitmap: Bitmap,
    val description: String,
    val actionColor: Int,
)

private const val OUTSIDE_MONTH_FADE = 0.35f
private const val HORIZONTAL_PADDING = 12f
private const val CONTROLS_WIDTH = 80f
private const val COMPACT_WEEKDAY_Y = 14f
private const val REGULAR_WEEKDAY_Y = 57f
private const val COMPACT_GRID_TOP = 24f
private const val REGULAR_GRID_TOP = 68f
private const val COMPACT_BOTTOM_PADDING = 6f
private const val REGULAR_BOTTOM_PADDING = 12f
private const val HEADER_DATE_Y = 18f
private const val HEADER_TIME_Y = 37f
private const val CELL_INSET = 1.5f
private const val DAY_FONT_SIZE = 16f
private const val SHIFT_PILL_FONT_SIZE = 10f
private const val SHIFT_PILL_RADIUS = 5.5f
private const val SHIFT_PILL_MARGIN_H = 2.5f
private const val SHIFT_PILL_TEXT_PAD_H = 2.5f
private const val CAPTION_FONT_SIZE = 9f
private const val FOOTER_GAP = 4f
private const val MAX_FOOTER_RATIO = 0.4f
private const val HEADER_MAX_FONT_SCALE = 1.2f
private const val MONTH_WATERMARK_ALPHA = 0.065f
private const val GROUP_ROW_EXTRA_HEIGHT = 4f
private const val HOLIDAY_BADGE_MAX_SIZE = 12f
private const val HOLIDAY_BADGE_RADIUS = 3f
private const val HOLIDAY_BADGE_INSET = 1.5f

internal data class WidgetTheme(
    val uiStyle: UiStyle,
    val isDark: Boolean,
    val cardSurface: Color,
    val onSurface: Color,
    val summary: Color,
    val primary: Color,
    val onPrimary: Color,
    val actionColor: Color,
    val cardCornerRadius: Float,
) {
    companion object {
        fun of(uiStyle: UiStyle, dark: Boolean): WidgetTheme =
            if (uiStyle == UiStyle.COUI) {
                val scheme = if (dark) CouiPresets.Dark else CouiPresets.Light
                val pageColors = CouiPageDefaults.colors(accent = scheme.accent, dark = dark)
                WidgetTheme(
                    uiStyle = UiStyle.COUI,
                    isDark = dark,
                    // CouiPresets.Dark.card 为半透明叠色，合到页面底色上保证桌面小组件不透明且与卡面一致。
                    cardSurface = pageColors.card.compositeOver(pageColors.background),
                    onSurface = pageColors.title,
                    summary = pageColors.summary,
                    primary = scheme.accent,
                    onPrimary = scheme.onAccent,
                    actionColor = pageColors.summary,
                    cardCornerRadius = CouiPageDefaults.shape.radius.value,
                )
            } else {
                val colors = if (dark) darkColorScheme() else lightColorScheme()
                WidgetTheme(
                    uiStyle = UiStyle.MIUIX,
                    isDark = dark,
                    cardSurface = colors.surfaceContainer,
                    onSurface = colors.onSurface,
                    summary = colors.onSurfaceVariantSummary,
                    primary = colors.primary,
                    onPrimary = colors.onPrimary,
                    actionColor = colors.onSurfaceVariantActions,
                    cardCornerRadius = CardDefaults.CornerRadius.value,
                )
            }
    }
}

private data class WidgetDayCell(
    val date: Ymd,
    val template: ShiftTemplate?,
    val holiday: LegalHolidays.HolidayDay?,
    val detail: String?,
    val fade: Float,
)

private data class WidgetGridGeometry(
    val contentWidth: Float,
    val weekdayY: Float,
    val gridTop: Float,
    val rows: Int,
    val cellWidth: Float,
    val cellHeight: Float,
    val footerTop: Float,
    val footerHeight: Float,
)

internal class WidgetRenderInputs(
    val roster: Roster,
    val labels: WidgetDateLabels,
    val weekStartDay: Int,
    val todayTitle: String,
    val todayTime: String,
    val groupShifts: List<WidgetGroupShift>,
    val theme: WidgetTheme,
    val fontScale: Float,
    val weekdays: Array<String>,
    val noSchedule: String,
    val workBadge: String,
    val restBadge: String,
    val groupsToday: String,
    val emptyGroupMessage: String,
) {
    companion object {
        fun of(context: Context, document: PlanDocument, today: Ymd): WidgetRenderInputs {
            val roster = Roster.of(document)
            val todayTemplate = roster.templateFor(today.epochDay)
            val dark =
                when (document.themeMode) {
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                    ThemeMode.SYSTEM ->
                        context.resources.configuration.uiMode and
                            Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
                }
            val effectiveStyle = resolveUiStyle(document.uiStyle)
            return WidgetRenderInputs(
                roster = roster,
                labels =
                    WidgetDateLabels(
                        context,
                        document.calendarViewMode.showHolidays,
                        document.calendarViewMode.showLunar,
                    ),
                weekStartDay = document.weekStartDay,
                todayTitle = context.getString(R.string.widget_today_date, today.month, today.day),
                todayTime = todayTemplate.timeText(context),
                groupShifts = widgetGroupShifts(document, today, roster),
                theme = WidgetTheme.of(effectiveStyle, dark),
                fontScale = context.resources.configuration.fontScale,
                weekdays = context.resources.getStringArray(R.array.weekday_short),
                noSchedule = context.getString(R.string.no_schedule),
                workBadge = context.getString(R.string.holiday_work_badge),
                restBadge = context.getString(R.string.holiday_rest_badge),
                groupsToday = context.getString(R.string.widget_groups_today),
                emptyGroupMessage =
                    context.getString(
                        if (document.activeScheme() == null) R.string.no_plan
                        else R.string.no_group,
                    ),
            )
        }
    }
}

internal fun renderRosterWidget(
    context: Context,
    today: Ymd,
    month: Int,
    week: Ymd,
    size: SizeF,
    scale: Float,
    layout: WidgetLayout,
    inputs: WidgetRenderInputs,
): WidgetRendering {
    val bitmap =
        createBitmap(
            (size.width * scale).roundToInt().coerceAtLeast(1),
            (size.height * scale).roundToInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888,
        )
    val canvas = Canvas(bitmap).apply { scale(scale, scale) }
    val painter = WidgetPainter(canvas, inputs.theme, inputs.fontScale)
    painter.surface(
        x = 0f,
        y = 0f,
        width = size.width,
        height = size.height,
        radius = inputs.theme.cardCornerRadius,
        color = inputs.theme.cardSurface,
    )

    val monthly = layout.navigationKind == RosterWidgetKind.MONTH
    val compactWeek = layout == WidgetLayout.COMPACT_WEEK
    val groupShifts = if (layout.hasGroups) inputs.groupShifts else emptyList()
    val dates =
        widgetDates(
            kind = layout.navigationKind,
            referenceDate = if (compactWeek) today else week,
            month = month,
            weekStartDay = inputs.weekStartDay,
            weeks = layout.weeks,
        )
    val geometry = measureGrid(size, layout, dates.size / 7, groupShifts.size, painter)

    if (layout.hasHeader) {
        val headerWidth = (geometry.contentWidth - CONTROLS_WIDTH).coerceAtLeast(1f)
        painter.header(inputs.todayTitle, inputs.todayTime, headerWidth)
    }

    val monthDate = if (monthly) widgetMonthDate(month) else week
    val showMonthBackground = monthly || layout.weeks > 1
    val monthTitle =
        if (showMonthBackground) {
            context.getString(R.string.widget_month_title, monthDate.year, monthDate.month)
        } else {
            null
        }
    val dayCells = buildDayCells(dates, today, month, monthly, inputs)

    drawCalendarGrid(
        painter = painter,
        inputs = inputs,
        geometry = geometry,
        dayCells = dayCells,
        today = today,
        compactWeek = compactWeek,
        watermarkMonth = monthDate.month.takeIf { showMonthBackground },
    )
    if (layout.hasGroups) {
        drawFooter(painter, inputs, geometry, size.width, groupShifts)
    }

    val description =
        buildDescription(
            context = context,
            inputs = inputs,
            dayCells = dayCells,
            groupShifts = groupShifts,
            monthTitle = monthTitle,
            hasGroups = layout.hasGroups,
        )
    return WidgetRendering(bitmap, description, inputs.theme.actionColor.toArgb())
}

private fun measureGrid(
    size: SizeF,
    layout: WidgetLayout,
    rows: Int,
    groupCount: Int,
    painter: WidgetPainter,
): WidgetGridGeometry {
    val compactWeek = layout == WidgetLayout.COMPACT_WEEK
    val contentWidth = (size.width - HORIZONTAL_PADDING * 2f).coerceAtLeast(1f)
    val weekdayY = if (compactWeek) COMPACT_WEEKDAY_Y else REGULAR_WEEKDAY_Y
    val gridTop = if (compactWeek) COMPACT_GRID_TOP else REGULAR_GRID_TOP
    val bottomPadding =
        if (compactWeek || layout.hasGroups) COMPACT_BOTTOM_PADDING else REGULAR_BOTTOM_PADDING
    val gridSpace = (size.height - gridTop - bottomPadding).coerceAtLeast(1f)
    val footerGap = if (layout.hasGroups) FOOTER_GAP else 0f
    val footerSpace =
        if (layout.hasGroups) {
            minOf(painter.groupShiftsHeight(groupCount, contentWidth), gridSpace * MAX_FOOTER_RATIO)
        } else {
            0f
        }
    val cellWidth = (contentWidth / 7f).coerceAtLeast(1f)
    val cellHeight = ((gridSpace - footerSpace - footerGap) / rows).coerceAtLeast(1f)
    val footerTop = gridTop + rows * cellHeight + footerGap
    val footerHeight = (size.height - footerTop - bottomPadding).coerceAtLeast(1f)
    return WidgetGridGeometry(
        contentWidth = contentWidth,
        weekdayY = weekdayY,
        gridTop = gridTop,
        rows = rows,
        cellWidth = cellWidth,
        cellHeight = cellHeight,
        footerTop = footerTop,
        footerHeight = footerHeight,
    )
}

private fun buildDayCells(
    dates: List<Ymd>,
    today: Ymd,
    month: Int,
    monthly: Boolean,
    inputs: WidgetRenderInputs,
): List<WidgetDayCell> = dates.map { date ->
    val labels = inputs.labels.resolve(date)
    WidgetDayCell(
        date = date,
        template = inputs.roster.templateFor(date.epochDay),
        holiday = labels.holiday,
        detail = labels.detail,
        fade =
            if (monthly && date.widgetMonth() != month && date != today) OUTSIDE_MONTH_FADE else 1f,
    )
}

private fun drawCalendarGrid(
    painter: WidgetPainter,
    inputs: WidgetRenderInputs,
    geometry: WidgetGridGeometry,
    dayCells: List<WidgetDayCell>,
    today: Ymd,
    compactWeek: Boolean,
    watermarkMonth: Int?,
) {
    val weekdaySize = if (compactWeek) painter.footnote2Size else painter.footnote1Size
    repeat(7) { column ->
        painter.text(
            value = inputs.weekdays[Math.floorMod(inputs.weekStartDay + column, 7)],
            x = HORIZONTAL_PADDING + (column + 0.5f) * geometry.cellWidth,
            centerY = geometry.weekdayY,
            size = weekdaySize,
            color = inputs.theme.summary,
            maxWidth = geometry.cellWidth - 2f,
        )
    }
    val innerWidth = (geometry.cellWidth - CELL_INSET * 2f).coerceAtLeast(1f)
    val innerHeight = (geometry.cellHeight - CELL_INSET * 2f).coerceAtLeast(1f)
    // 先画月份水印，再画日期与班次胶囊，避免水印盖住前景文字。
    watermarkMonth?.let {
        painter.monthBackground(
            month = it,
            x = HORIZONTAL_PADDING,
            y = geometry.gridTop,
            width = geometry.contentWidth,
            height = geometry.rows * geometry.cellHeight,
        )
    }
    val hasAnyShift = dayCells.any { it.template != null }
    dayCells.forEachIndexed { index, day ->
        painter.dayContent(
            day = day,
            today = day.date == today,
            showDetail = !compactWeek,
            reserveShiftSlot = hasAnyShift,
            workBadge = inputs.workBadge,
            restBadge = inputs.restBadge,
            x = HORIZONTAL_PADDING + index % 7 * geometry.cellWidth + CELL_INSET,
            y = geometry.gridTop + index / 7 * geometry.cellHeight + CELL_INSET,
            width = innerWidth,
            height = innerHeight,
        )
    }
}

private fun drawFooter(
    painter: WidgetPainter,
    inputs: WidgetRenderInputs,
    geometry: WidgetGridGeometry,
    widgetWidth: Float,
    groupShifts: List<WidgetGroupShift>,
) {
    if (groupShifts.isEmpty()) {
        painter.text(
            value = inputs.emptyGroupMessage,
            x = widgetWidth / 2f,
            centerY = geometry.footerTop + geometry.footerHeight / 2f,
            size = painter.footnote1Size,
            color = inputs.theme.summary,
            maxWidth = geometry.contentWidth,
        )
    } else {
        painter.groupShifts(
            groups = groupShifts,
            noSchedule = inputs.noSchedule,
            x = HORIZONTAL_PADDING,
            y = geometry.footerTop,
            width = geometry.contentWidth,
            height = geometry.footerHeight,
        )
    }
}

private fun buildDescription(
    context: Context,
    inputs: WidgetRenderInputs,
    dayCells: List<WidgetDayCell>,
    groupShifts: List<WidgetGroupShift>,
    monthTitle: String?,
    hasGroups: Boolean,
): String = buildString {
    append(inputs.todayTitle).append(' ').append(inputs.todayTime)
    monthTitle?.let { append(' ').append(it) }
    dayCells.forEach { day ->
        append("; ")
            .append(context.getString(R.string.widget_today_date, day.date.month, day.date.day))
            .append(' ')
        appendShift(context, day.template, inputs.noSchedule)
        day.detail?.let { append(' ').append(it) }
        day.holiday?.let {
            append(' ').append(if (it.isMakeupWorkday) inputs.workBadge else inputs.restBadge)
        }
    }
    if (hasGroups) {
        if (groupShifts.isEmpty()) {
            append("; ").append(inputs.emptyGroupMessage)
        } else {
            append("; ").append(inputs.groupsToday)
            groupShifts.forEach {
                append("; ").append(it.group.name).append(' ')
                appendShift(context, it.template, inputs.noSchedule)
            }
        }
    }
}

private fun StringBuilder.appendShift(
    context: Context,
    template: ShiftTemplate?,
    noSchedule: String,
) {
    if (template == null) {
        append(noSchedule)
    } else {
        append(template.name).append(' ').append(template.timeText(context))
    }
}

private fun ShiftTemplate?.timeText(context: Context): String {
    if (this == null) return context.getString(R.string.no_schedule)
    if (isRest) return context.getString(R.string.shift_rest_time)
    val end = ShiftTemplate.format(endMinute)
    return "${ShiftTemplate.format(startMinute)}–${if (crossesMidnight()) context.getString(R.string.shift_next_day, end) else end}"
}

private fun ceilDiv(dividend: Int, divisor: Int): Int = (dividend + divisor - 1) / divisor

private class WidgetPainter(
    private val canvas: Canvas,
    private val theme: WidgetTheme,
    private val fontScale: Float,
) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val path = Path()
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val typography = defaultTextStyles()
    val footnote1Size = typography.footnote1.fontSize.value
    val footnote2Size = typography.footnote2.fontSize.value
    private val groupContentHeight = footnote2Size * 1.2f + CAPTION_FONT_SIZE * 1.2f + 2f

    fun surface(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        radius: Float,
        color: Color,
    ) {
        paint.color = color.toArgb()
        if (theme.uiStyle == UiStyle.COUI) {
            val shape =
                if (radius == CouiPageDefaults.shape.radius.value) CouiPageDefaults.shape
                else CouiShape(radius.dp)
            when (
                val outline =
                    shape.createOutline(Size(width, height), LayoutDirection.Ltr, unitDensity)
            ) {
                is Outline.Generic -> {
                    canvas.withTranslation(x, y) { drawPath(outline.path.asAndroidPath(), paint) }
                }
                is Outline.Rounded -> {
                    path.rewind()
                    path.addRoundRect(outline.roundRect)
                    canvas.withTranslation(x, y) { drawPath(path.asAndroidPath(), paint) }
                }
                is Outline.Rectangle -> {
                    canvas.drawRect(x, y, x + width, y + height, paint)
                }
            }
            return
        }
        path.rewind()
        path.addSquircleRect(
            width,
            height,
            radius,
            squircleEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
        )
        canvas.withTranslation(x, y) { drawPath(path.asAndroidPath(), paint) }
    }

    fun header(date: String, time: String, width: Float) {
        val dateSize = typography.title4.fontSize.value
        val headerScale = minOf(fontScale, HEADER_MAX_FONT_SCALE)
        val dateScale = fittedTextScale(date, dateSize, bold = true, baseScale = headerScale, width)
        val timeScale =
            fittedTextScale(time, footnote2Size, bold = false, baseScale = headerScale, width)
        text(
            value = date,
            x = HORIZONTAL_PADDING,
            centerY = HEADER_DATE_Y,
            size = dateSize,
            color = theme.onSurface,
            maxWidth = width,
            bold = true,
            centered = false,
            localScale = dateScale,
        )
        text(
            value = time,
            x = HORIZONTAL_PADDING,
            centerY = HEADER_TIME_Y,
            size = footnote2Size,
            color = theme.summary,
            maxWidth = width,
            centered = false,
            localScale = timeScale,
        )
    }

    fun monthBackground(month: Int, x: Float, y: Float, width: Float, height: Float) {
        val number = month.toString()
        val color = theme.onSurface.faded(MONTH_WATERMARK_ALPHA)
        val referenceSize = 100f
        configureText(referenceSize, color, bold = true, localScale = 1f)
        val metrics = textPaint.fontMetrics
        val lineHeight = (metrics.descent - metrics.ascent).coerceAtLeast(1f)
        val textWidth = textPaint.measureText(number).coerceAtLeast(1f)
        val size = referenceSize * minOf(width * 0.85f / textWidth, height * 0.95f / lineHeight)
        text(
            value = number,
            x = x + width / 2f,
            centerY = y + height / 2f,
            size = size,
            color = color,
            maxWidth = width,
            bold = true,
            localScale = 1f,
        )
    }

    fun text(
        value: String,
        x: Float,
        centerY: Float,
        size: Float,
        color: Color,
        maxWidth: Float,
        bold: Boolean = false,
        medium: Boolean = false,
        centered: Boolean = true,
        localScale: Float = fontScale,
    ) {
        configureText(size, color, bold, medium, localScale)
        val limit = maxWidth.coerceAtLeast(1f)
        val fitted =
            if (textPaint.measureText(value) <= limit) value
            else TextUtils.ellipsize(value, textPaint, limit, TextUtils.TruncateAt.END).toString()
        textPaint.textAlign = if (centered) Paint.Align.CENTER else Paint.Align.LEFT
        val baseline = centerY - (textPaint.fontMetrics.ascent + textPaint.fontMetrics.descent) / 2f
        canvas.drawText(fitted, x, baseline, textPaint)
    }

    private fun fittedTextScale(
        value: String,
        size: Float,
        bold: Boolean,
        baseScale: Float,
        maxWidth: Float,
    ): Float {
        configureText(size, theme.onSurface, bold = bold, localScale = baseScale)
        return baseScale * minOf(1f, maxWidth / textPaint.measureText(value).coerceAtLeast(1f))
    }

    private fun groupRows(count: Int, width: Float): Int {
        val capacity = (width / (32f * fontScale.coerceAtLeast(1f))).toInt().coerceAtLeast(1)
        return ceilDiv(count, capacity).coerceAtLeast(1)
    }

    fun groupShiftsHeight(count: Int, width: Float): Float =
        if (count == 0) 24f * fontScale
        else groupRows(count, width) * (groupContentHeight * fontScale + GROUP_ROW_EXTRA_HEIGHT)

    fun groupShifts(
        groups: List<WidgetGroupShift>,
        noSchedule: String,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
    ) {
        val rows = groupRows(groups.size, width)
        val columns = ceilDiv(groups.size, rows)
        val rowHeight =
            minOf(height / rows, groupContentHeight * fontScale + GROUP_ROW_EXTRA_HEIGHT)
        val fit =
            minOf(
                fontScale,
                ((rowHeight - GROUP_ROW_EXTRA_HEIGHT) / groupContentHeight).coerceAtLeast(0.1f),
            )
        val contentTop = y + (height - rows * rowHeight) / 2f
        groups.forEachIndexed { index, shift ->
            val row = index / columns
            val rowColumns = minOf(columns, groups.size - row * columns)
            val columnWidth = width / rowColumns
            val top = contentTop + row * rowHeight + (rowHeight - groupContentHeight * fit) / 2f
            val labelY = top + footnote2Size * 0.6f * fit
            val shiftY = top + (footnote2Size * 1.2f + 2f + CAPTION_FONT_SIZE * 0.6f) * fit
            val centerX = x + (index % columns + 0.5f) * columnWidth
            text(
                value = shift.group.name,
                x = centerX,
                centerY = labelY,
                size = footnote2Size,
                color = theme.onSurface,
                maxWidth = columnWidth - 4f,
                localScale = fit,
            )
            val shiftColor =
                shift.template?.let {
                    shiftPillTextColor(
                        ShiftPalette.color(it.colorArgb),
                        theme.onSurface,
                        theme.isDark,
                    )
                } ?: theme.summary
            text(
                value = shift.template?.name ?: noSchedule,
                x = centerX,
                centerY = shiftY,
                size = CAPTION_FONT_SIZE,
                color = shiftColor,
                maxWidth = columnWidth - 4f,
                localScale = fit,
            )
        }
    }

    fun dayContent(
        day: WidgetDayCell,
        today: Boolean,
        showDetail: Boolean,
        reserveShiftSlot: Boolean,
        workBadge: String,
        restBadge: String,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
    ) {
        val detail = day.detail.takeIf { showDetail }
        val hasShiftSlot = day.template != null || reserveShiftSlot
        val daySlotHeight = DAY_FONT_SIZE * 1.38f
        val dayToDetail = if (detail != null) 1f else 0f
        val detailHeight = if (detail != null) CAPTION_FONT_SIZE * 1.2f else 0f
        val toPillGap = if (hasShiftSlot) (if (detail != null) 2f else 3f) else 0f
        val pillBaseHeight = if (hasShiftSlot) SHIFT_PILL_FONT_SIZE * 1.15f + 3f else 0f
        val total = daySlotHeight + dayToDetail + detailHeight + toPillGap + pillBaseHeight
        val fitScale = minOf(fontScale, ((height - 3f) / total).coerceAtLeast(0.1f))
        var nextY = y + (height - total * fitScale) / 2f
        val centerX = x + width / 2f

        drawDayNumber(
            day = day.date.day,
            today = today,
            fade = day.fade,
            centerX = centerX,
            centerY = nextY + daySlotHeight * 0.5f * fitScale,
            radius = daySlotHeight * 0.5f * fitScale,
            maxWidth = width - 4f,
            scale = fitScale,
        )
        nextY += daySlotHeight * fitScale

        if (detail != null) {
            nextY += dayToDetail * fitScale
            text(
                value = detail,
                x = centerX,
                centerY = nextY + detailHeight * 0.5f * fitScale,
                size = CAPTION_FONT_SIZE,
                color = theme.summary.faded(day.fade),
                maxWidth = width - 3f,
                localScale = fitScale,
            )
            nextY += detailHeight * fitScale
        }

        day.template?.let { shift ->
            nextY += toPillGap * fitScale
            drawShiftPill(
                shift = shift,
                fade = day.fade,
                x = x,
                top = nextY,
                width = width,
                height = pillBaseHeight * fitScale,
                scale = fitScale,
            )
        }

        day.holiday?.let { holiday ->
            drawHolidayBadge(
                holiday = holiday,
                fade = day.fade,
                workBadge = workBadge,
                restBadge = restBadge,
                x = x,
                y = y,
                width = width,
                height = height,
            )
        }
    }

    private fun drawDayNumber(
        day: Int,
        today: Boolean,
        fade: Float,
        centerX: Float,
        centerY: Float,
        radius: Float,
        maxWidth: Float,
        scale: Float,
    ) {
        if (today) {
            paint.color = theme.primary.toArgb()
            canvas.drawCircle(centerX, centerY, radius, paint)
        }
        text(
            value = day.toString(),
            x = centerX,
            centerY = centerY,
            size = DAY_FONT_SIZE,
            color = if (today) theme.onPrimary else theme.onSurface.faded(fade),
            maxWidth = maxWidth,
            bold = today,
            medium = !today,
            localScale = scale,
        )
    }

    private fun drawShiftPill(
        shift: ShiftTemplate,
        fade: Float,
        x: Float,
        top: Float,
        width: Float,
        height: Float,
        scale: Float,
    ) {
        val shiftColor = ShiftPalette.color(shift.colorArgb)
        val pillWidth = (width - SHIFT_PILL_MARGIN_H * 2f).coerceAtLeast(1f)
        val pillLeft = x + (width - pillWidth) / 2f
        val pillRadius = minOf(SHIFT_PILL_RADIUS * scale, height / 2f)
        paint.color = shiftPillBackgroundColor(shiftColor, theme.isDark).faded(fade).toArgb()
        canvas.drawRoundRect(
            pillLeft,
            top,
            pillLeft + pillWidth,
            top + height,
            pillRadius,
            pillRadius,
            paint,
        )
        text(
            value = shift.name,
            x = x + width / 2f,
            centerY = top + height / 2f,
            size = SHIFT_PILL_FONT_SIZE,
            color = shiftPillTextColor(shiftColor, theme.onSurface, theme.isDark).faded(fade),
            maxWidth = (pillWidth - SHIFT_PILL_TEXT_PAD_H * 2f).coerceAtLeast(1f),
            medium = true,
            localScale = scale,
        )
    }

    private fun drawHolidayBadge(
        holiday: LegalHolidays.HolidayDay,
        fade: Float,
        workBadge: String,
        restBadge: String,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
    ) {
        val badgeSize = minOf(HOLIDAY_BADGE_MAX_SIZE, height * 0.30f, width * 0.34f)
        val badgeX = x + width - badgeSize - HOLIDAY_BADGE_INSET
        val badgeY = y + HOLIDAY_BADGE_INSET
        val backgroundColor =
            if (holiday.isMakeupWorkday) HolidayPalette.makeupBadge else HolidayPalette.restBadge
        val foregroundColor =
            if (holiday.isMakeupWorkday) HolidayPalette.makeupOnBadge
            else HolidayPalette.restOnBadge
        surface(
            x = badgeX,
            y = badgeY,
            width = badgeSize,
            height = badgeSize,
            radius = HOLIDAY_BADGE_RADIUS,
            color = backgroundColor.faded(fade),
        )
        text(
            value = if (holiday.isMakeupWorkday) workBadge else restBadge,
            x = badgeX + badgeSize / 2f,
            centerY = badgeY + badgeSize / 2f,
            size = CAPTION_FONT_SIZE,
            color = foregroundColor.faded(fade),
            maxWidth = badgeSize - 2f,
            bold = true,
            localScale = minOf(1f, badgeSize / HOLIDAY_BADGE_MAX_SIZE),
        )
    }

    private fun configureText(
        size: Float,
        color: Color,
        bold: Boolean,
        medium: Boolean = false,
        localScale: Float = fontScale,
    ) {
        textPaint.textSize = size * localScale
        textPaint.color = color.toArgb()
        textPaint.typeface =
            when {
                bold -> boldTypeface
                medium -> mediumTypeface
                else -> normalTypeface
            }
    }

    private companion object {
        val unitDensity = Density(1f)
        val boldTypeface: Typeface = Typeface.create("sans-serif", Typeface.BOLD)
        val mediumTypeface: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        val normalTypeface: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
}
