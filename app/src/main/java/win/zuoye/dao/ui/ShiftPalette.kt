package win.zuoye.dao.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** 节假日角标数据色（休=放假日绿、班=调休上班橙），与主题色无关 */
object HolidayPalette {
    // miuix-lint:allow 节假日角标固定数据色，与主题色无关
    val restBadge = Color(0xFF34A853)
    // miuix-lint:allow 绿底角标前景固定白色，保证对比度
    val restOnBadge = Color.White
    // miuix-lint:allow 节假日角标固定数据色，与主题色无关
    val makeupBadge = Color(0xFFF9A825)
    // miuix-lint:allow 橙底角标前景固定深墨色，保证对比度
    val makeupOnBadge = Color(0xFF1C1B1F)
}

@Immutable internal data class StatusCardTone(val background: Color, val icon: Color)

/** Miuix 默认调色板没有状态语义色，成对定义状态卡的浅/深色背景与图标强调色。 */
internal object StatusCardPalette {
    // miuix-lint:allow Miuix 缺少状态绿语义色，成对定义浅色状态卡底色与强调色
    private val activeLight = StatusCardTone(Color(0xFFDFFAE4), Color(0xFF36D167))
    // miuix-lint:allow Miuix 缺少状态绿语义色，成对定义深色状态卡底色与强调色
    private val activeDark = StatusCardTone(Color(0xFF1A3825), Color(0xFF36D167))
    // miuix-lint:allow 未配置状态卡使用固定低饱和红底与红色图标，与成功态成对保持对比度
    private val inactiveLight = StatusCardTone(Color(0xFFFAEEEE), Color(0xFFD13636))
    // miuix-lint:allow 未配置状态卡使用固定低饱和红底与红色图标，与成功态成对保持对比度
    private val inactiveDark = StatusCardTone(Color(0xFF381A1A), Color(0xFFD13636))

    fun tone(active: Boolean, dark: Boolean): StatusCardTone =
        when {
            active && dark -> activeDark
            active -> activeLight
            dark -> inactiveDark
            else -> inactiveLight
        }
}

/** 班次颜色预设色板（数据色，独立于主题色）。 */
object ShiftPalette {
    val presets: List<Int> =
        listOf(
            0xFFE53935.toInt(), // 红
            0xFFFB8C00.toInt(), // 橙
            0xFFFDD835.toInt(), // 黄
            0xFF43A047.toInt(), // 绿
            0xFF00ACC1.toInt(), // 青
            0xFF1E88E5.toInt(), // 蓝
            0xFF3949AB.toInt(), // 靛
            0xFF8E24AA.toInt(), // 紫
            0xFFD81B60.toInt(), // 粉
            0xFF6D4C41.toInt(), // 棕
            0xFF546E7A.toInt(), // 蓝灰
            0xFF7CB342.toInt(), // 草绿
        )

    fun color(argb: Int): Color = Color(argb)
}

/** 透明度整体乘一个系数（替代 Modifier.alpha，省掉一格一个离屏图层）；日历与桌面小组件共用。 */
internal fun Color.faded(f: Float): Color = copy(alpha = alpha * f)

private const val SHIFT_PILL_TINT_ALPHA_LIGHT = 0.18f
private const val SHIFT_PILL_TINT_ALPHA_DARK = 0.26f

/** 班次小胶囊淡底色；主页日历与桌面小组件共用。 */
internal fun shiftPillBackgroundColor(shiftColor: Color, isDark: Boolean): Color =
    shiftColor.copy(
        alpha = if (isDark) SHIFT_PILL_TINT_ALPHA_DARK else SHIFT_PILL_TINT_ALPHA_LIGHT,
    )

/** 班次小胶囊文字色：按明暗主题与色相亮度自适应混色以保证对比度；主页日历与桌面小组件共用。 */
internal fun shiftPillTextColor(shiftColor: Color, onSurface: Color, isDark: Boolean): Color {
    val lum = shiftColor.luminance()
    val blend =
        if (isDark) {
            if (lum < 0.08f) 0.65f else 0.45f
        } else {
            if (lum > 0.5f) 0.62f else 0.48f
        }
    return lerp(shiftColor, onSurface, blend)
}
