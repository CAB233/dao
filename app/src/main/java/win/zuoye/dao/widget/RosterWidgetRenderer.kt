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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.defaultTextStyles
import top.yukonga.miuix.kmp.theme.lightColorScheme
import win.zuoye.dao.R
import win.zuoye.dao.data.LegalHolidays
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.ThemeMode
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.domain.Roster
import win.zuoye.dao.ui.HolidayPalette
import win.zuoye.dao.ui.ShiftPalette
import win.zuoye.dao.ui.faded

internal data class WidgetRendering(
    val bitmap: Bitmap,
    val description: String,
    val actionColor: Int,
)

/** 与主页日历格一致的班次底色透明度。 */
private const val SHIFT_TINT_ALPHA = 0.22f
private const val OUTSIDE_MONTH_FADE = 0.35f
private const val HORIZONTAL_PADDING = 12f
private const val CONTROLS_WIDTH = 80f
private const val CELL_INSET = 1.5f
private const val DAY_CORNER_RADIUS = 8f
private const val CAPTION_FONT_SIZE = 9f
private const val FOOTER_GAP = 4f
private const val MAX_FOOTER_RATIO = 0.4f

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
    val bottomPadding: Float,
    val rows: Int,
    val cellWidth: Float,
    val cellHeight: Float,
    val footerTop: Float,
    val footerHeight: Float,
)

/** 单次更新中跨尺寸复用的输入数据。 */
internal class WidgetRenderInputs(
    val roster: Roster,
    val labels: WidgetDateLabels,
    val weekStartDay: Int,
    val todayTitle: String,
    val todayTime: String,
    val groupShifts: List<WidgetGroupShift>,
    val colors: Colors,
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
                colors = if (dark) darkColorScheme() else lightColorScheme(),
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

/** 使用 miuix 配色、字体尺度与圆角路径绘制小组件位图。 */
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
    val painter = WidgetPainter(canvas, inputs.colors, inputs.fontScale)
    painter.surface(
        0f,
        0f,
        size.width,
        size.height,
        CardDefaults.CornerRadius.value,
        inputs.colors.surfaceContainer,
    )

    val monthly = layout.navigationKind == RosterWidgetKind.MONTH
    val compactWeek = layout == WidgetLayout.COMPACT_WEEK
    val groupShifts = if (layout.hasGroups) inputs.groupShifts else emptyList()
    val dates =
        widgetDates(
            layout.navigationKind,
            if (compactWeek) today else week,
            month,
            inputs.weekStartDay,
            layout.weeks,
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
    return WidgetRendering(bitmap, description, inputs.colors.onSurfaceVariantActions.toArgb())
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
    val weekdayY = if (compactWeek) 14f else 57f
    val gridTop = if (compactWeek) 24f else 68f
    val bottomPadding = if (compactWeek || layout.hasGroups) 6f else 12f
    val gridSpace = (size.height - gridTop - bottomPadding).coerceAtLeast(1f)
    val footerGap = if (layout.hasGroups) FOOTER_GAP else 0f
    // 底部班组区最多占 40%，其余高度分配给日期网格。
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
        bottomPadding = bottomPadding,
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
            inputs.weekdays[Math.floorMod(inputs.weekStartDay + column, 7)],
            HORIZONTAL_PADDING + (column + 0.5f) * geometry.cellWidth,
            geometry.weekdayY,
            weekdaySize,
            inputs.colors.onSurfaceVariantSummary,
            geometry.cellWidth - 2f,
        )
    }
    val innerWidth = (geometry.cellWidth - CELL_INSET * 2f).coerceAtLeast(1f)
    val innerHeight = (geometry.cellHeight - CELL_INSET * 2f).coerceAtLeast(1f)
    // 绘制顺序：格底色 -> 月份水印 -> 日期与班次，保持前景文字清晰。
    dayCells.forEachIndexed { index, day ->
        painter.dayBackground(
            day.template,
            day.fade,
            cellLeft(index, geometry.cellWidth),
            cellTop(index, geometry.gridTop, geometry.cellHeight),
            innerWidth,
            innerHeight,
        )
    }
    watermarkMonth?.let {
        painter.monthBackground(
            it,
            HORIZONTAL_PADDING,
            geometry.gridTop,
            geometry.contentWidth,
            geometry.rows * geometry.cellHeight,
        )
    }
    dayCells.forEachIndexed { index, day ->
        painter.dayContent(
            date = day.date,
            template = day.template,
            // 紧凑单行模式隐藏农历/节日详情。
            detail = day.detail.takeUnless { compactWeek },
            holiday = day.holiday,
            today = day.date == today,
            fade = day.fade,
            workBadge = inputs.workBadge,
            restBadge = inputs.restBadge,
            x = cellLeft(index, geometry.cellWidth),
            y = cellTop(index, geometry.gridTop, geometry.cellHeight),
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
            inputs.emptyGroupMessage,
            widgetWidth / 2f,
            geometry.footerTop + geometry.footerHeight / 2f,
            painter.footnote1Size,
            inputs.colors.onSurfaceVariantSummary,
            geometry.contentWidth,
        )
    } else {
        painter.groupShifts(
            groupShifts,
            inputs.noSchedule,
            HORIZONTAL_PADDING,
            geometry.footerTop,
            geometry.contentWidth,
            geometry.footerHeight,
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

private fun cellLeft(index: Int, cellWidth: Float): Float =
    HORIZONTAL_PADDING + index % 7 * cellWidth + CELL_INSET

private fun cellTop(index: Int, gridTop: Float, cellHeight: Float): Float =
    gridTop + index / 7 * cellHeight + CELL_INSET

/** 班次文字色：与 onSurface 混色以保证小字号对比度。 */
private fun shiftInk(color: Color, onSurface: Color): Color = lerp(color, onSurface, 0.62f)

private fun ShiftTemplate?.timeText(context: Context): String {
    if (this == null) return context.getString(R.string.no_schedule)
    if (isRest) return context.getString(R.string.shift_rest_time)
    val end = ShiftTemplate.format(endMinute)
    return "${ShiftTemplate.format(startMinute)}–${if (crossesMidnight()) context.getString(R.string.shift_next_day, end) else end}"
}

private class WidgetPainter(
    private val canvas: Canvas,
    private val colors: Colors,
    private val fontScale: Float,
) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val typography = defaultTextStyles()
    val footnote1Size = typography.footnote1.fontSize.value
    val footnote2Size = typography.footnote2.fontSize.value
    private val groupLabelSize = footnote2Size
    private val groupContentHeight = groupLabelSize * 1.2f + CAPTION_FONT_SIZE * 1.2f + 2f

    fun surface(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        radius: Float,
        color: Color,
        stroke: Float = 0f,
    ) {
        path.rewind()
        path.addSquircleRect(
            width,
            height,
            radius,
            squircleEnabled = Build.VERSION.SDK_INT >= 33,
        )
        paint.color = color.toArgb()
        paint.style = if (stroke > 0f) Paint.Style.STROKE else Paint.Style.FILL
        paint.strokeWidth = stroke
        canvas.withTranslation(x, y) { drawPath(path.asAndroidPath(), paint) }
    }

    fun header(date: String, time: String, width: Float) {
        val dateSize = typography.title4.fontSize.value
        val timeSize = footnote2Size
        val headerScale = minOf(fontScale, 1.2f)
        configureText(dateSize, colors.onSurface, bold = true, localScale = headerScale)
        val dateScale =
            headerScale * minOf(1f, width / textPaint.measureText(date).coerceAtLeast(1f))
        configureText(
            timeSize,
            colors.onSurfaceVariantSummary,
            bold = false,
            localScale = headerScale,
        )
        val timeScale =
            headerScale * minOf(1f, width / textPaint.measureText(time).coerceAtLeast(1f))
        text(
            date,
            HORIZONTAL_PADDING,
            18f,
            dateSize,
            colors.onSurface,
            width,
            bold = true,
            centered = false,
            localScale = dateScale,
        )
        text(
            time,
            HORIZONTAL_PADDING,
            37f,
            timeSize,
            colors.onSurfaceVariantSummary,
            width,
            centered = false,
            localScale = timeScale,
        )
    }

    fun monthBackground(month: Int, x: Float, y: Float, width: Float, height: Float) {
        val number = month.toString()
        val color = colors.onSurface.faded(0.065f)
        val referenceSize = 100f
        configureText(referenceSize, color, bold = true, localScale = 1f)
        val metrics = textPaint.fontMetrics
        val lineHeight = (metrics.descent - metrics.ascent).coerceAtLeast(1f)
        val textWidth = textPaint.measureText(number).coerceAtLeast(1f)
        val size = referenceSize * minOf(width * 0.85f / textWidth, height * 0.95f / lineHeight)
        text(
            number,
            x + width / 2f,
            y + height / 2f,
            size,
            color,
            width,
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
        centered: Boolean = true,
        localScale: Float = fontScale,
    ) {
        configureText(size, color, bold, localScale)
        val limit = maxWidth.coerceAtLeast(1f)
        val fitted =
            if (textPaint.measureText(value) <= limit) value
            else TextUtils.ellipsize(value, textPaint, limit, TextUtils.TruncateAt.END).toString()
        textPaint.textAlign = if (centered) Paint.Align.CENTER else Paint.Align.LEFT
        val baseline = centerY - (textPaint.fontMetrics.ascent + textPaint.fontMetrics.descent) / 2f
        canvas.drawText(fitted, x, baseline, textPaint)
    }

    private fun groupRows(count: Int, width: Float): Int {
        val capacity = (width / (32f * fontScale.coerceAtLeast(1f))).toInt().coerceAtLeast(1)
        return ((count + capacity - 1) / capacity).coerceAtLeast(1)
    }

    fun groupShiftsHeight(count: Int, width: Float): Float =
        if (count == 0) 24f * fontScale
        else groupRows(count, width) * (groupContentHeight * fontScale + 4f)

    fun groupShifts(
        groups: List<WidgetGroupShift>,
        noSchedule: String,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
    ) {
        val rows = groupRows(groups.size, width)
        val columns = (groups.size + rows - 1) / rows
        val labelSize = groupLabelSize
        val contentHeight = groupContentHeight
        val rowHeight = minOf(height / rows, contentHeight * fontScale + 4f)
        val fit = minOf(fontScale, ((rowHeight - 4f) / contentHeight).coerceAtLeast(0.1f))
        val contentTop = y + (height - rows * rowHeight) / 2f
        groups.forEachIndexed { index, shift ->
            val row = index / columns
            val rowColumns = minOf(columns, groups.size - row * columns)
            val columnWidth = width / rowColumns
            val top = contentTop + row * rowHeight + (rowHeight - contentHeight * fit) / 2f
            val labelY = top + labelSize * 0.6f * fit
            val shiftY = top + (labelSize * 1.2f + 2f + CAPTION_FONT_SIZE * 0.6f) * fit
            val centerX = x + (index % columns + 0.5f) * columnWidth
            text(
                shift.group.name,
                centerX,
                labelY,
                labelSize,
                colors.onSurface,
                columnWidth - 4f,
                localScale = fit,
            )
            val shiftColor =
                shift.template?.let { shiftInk(ShiftPalette.color(it.colorArgb), colors.onSurface) }
                    ?: colors.onSurfaceVariantSummary
            text(
                shift.template?.name ?: noSchedule,
                centerX,
                shiftY,
                CAPTION_FONT_SIZE,
                shiftColor,
                columnWidth - 4f,
                localScale = fit,
            )
        }
    }

    fun dayBackground(
        template: ShiftTemplate?,
        fade: Float,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
    ) {
        val shift = template?.let { ShiftPalette.color(it.colorArgb) }
        val background =
            shift?.copy(alpha = SHIFT_TINT_ALPHA)?.compositeOver(colors.surfaceContainer)
                ?: colors.surfaceVariant
        surface(
            x,
            y,
            width,
            height,
            DAY_CORNER_RADIUS,
            background.faded(fade),
        )
    }

    fun dayContent(
        date: Ymd,
        template: ShiftTemplate?,
        detail: String?,
        holiday: LegalHolidays.HolidayDay?,
        today: Boolean,
        fade: Float,
        workBadge: String,
        restBadge: String,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
    ) {
        if (today) {
            surface(
                x + 1f,
                y + 1f,
                (width - 2f).coerceAtLeast(1f),
                (height - 2f).coerceAtLeast(1f),
                DAY_CORNER_RADIUS - 1f,
                colors.primary,
                2f,
            )
        }
        val lineCount = 1 + (if (template != null) 1 else 0) + (if (detail != null) 1 else 0)
        val daySize = typography.main.fontSize.value
        // 沿用主页 9sp 辅助字号，并按格高缩放防止六周视图截字。
        val total = daySize * 1.2f + (lineCount - 1) * (CAPTION_FONT_SIZE * 1.2f + 1f)
        val fitScale = minOf(fontScale, ((height - 6f) / total).coerceAtLeast(0.1f))
        var nextY = y + (height - total * fitScale) / 2f
        val dayColor = colors.onSurface.faded(fade)
        text(
            date.day.toString(),
            x + width / 2,
            nextY + daySize * 0.6f * fitScale,
            daySize,
            dayColor,
            width - 4f,
            today,
            localScale = fitScale,
        )
        nextY += (daySize * 1.2f + 1f) * fitScale
        template?.let {
            val nameColor = shiftInk(ShiftPalette.color(it.colorArgb), colors.onSurface).faded(fade)
            text(
                it.name,
                x + width / 2,
                nextY + CAPTION_FONT_SIZE * 0.6f * fitScale,
                CAPTION_FONT_SIZE,
                nameColor,
                width - 4f,
                localScale = fitScale,
            )
            nextY += (CAPTION_FONT_SIZE * 1.2f + 1f) * fitScale
        }
        detail?.let {
            text(
                it,
                x + width / 2,
                nextY + CAPTION_FONT_SIZE * 0.6f * fitScale,
                CAPTION_FONT_SIZE,
                colors.onSurfaceVariantSummary.faded(fade),
                width - 4f,
                localScale = fitScale,
            )
        }
        holiday?.let {
            val badgeSize = minOf(13f, height * 0.32f, width * 0.36f)
            val badgeX = x + width - badgeSize - 2f
            val badgeY = y + 2f
            val backgroundColor =
                if (it.isMakeupWorkday) HolidayPalette.makeupBadge else HolidayPalette.restBadge
            val foregroundColor =
                if (it.isMakeupWorkday) HolidayPalette.makeupOnBadge else HolidayPalette.restOnBadge
            surface(
                badgeX,
                badgeY,
                badgeSize,
                badgeSize,
                3f,
                backgroundColor.faded(fade),
            )
            text(
                if (it.isMakeupWorkday) workBadge else restBadge,
                badgeX + badgeSize / 2,
                badgeY + badgeSize / 2,
                CAPTION_FONT_SIZE,
                foregroundColor.faded(fade),
                badgeSize - 2f,
                bold = true,
                localScale = minOf(1f, badgeSize / 13f),
            )
        }
    }

    private fun configureText(
        size: Float,
        color: Color,
        bold: Boolean,
        localScale: Float = fontScale,
    ) {
        textPaint.textSize = size * localScale
        textPaint.color = color.toArgb()
        textPaint.typeface = if (bold) boldTypeface else normalTypeface
    }

    private companion object {
        val boldTypeface: Typeface = Typeface.create("sans-serif", Typeface.BOLD)
        val normalTypeface: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
}
