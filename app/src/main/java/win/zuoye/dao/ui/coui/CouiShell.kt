package win.zuoye.dao.ui.coui

import android.content.res.Configuration
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathIterator
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CalendarCheck
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Lucide
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Scaffold
import com.itos.coui.navigation.CouiNavigationBarAction
import com.itos.coui.navigation.CouiNavigationBarDefaults
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt
import win.zuoye.dao.R

private const val HOME_TAB_INDEX = 0
private const val CONFIG_TAB_INDEX = 1
private const val TODAY_GLYPH_VIEWPORT = 24f
private const val TODAY_GLYPH_TARGET_SIZE = 19.5f
private const val TODAY_GLYPH_SAMPLE_TEXT_SIZE = 100f
private const val CONIC_SUBDIVISION_DEPTH = 2

/** 单个主标签页在 COUI 底栏 `rightAction` 槽位上的可见性与点击回调状态。 */
@Stable
internal class CouiTabRightActionState {
    var visible by mutableStateOf(false)
    var onClick: () -> Unit = {}
}

/** 主页「今」与方案页「+」共享的 COUI 底栏右侧附件状态桥，由 `CouiMainTabsShell` 提供并由各子页更新。 */
@Stable
internal class CouiMainRightActionStates {
    val homeToday = CouiTabRightActionState()
    val planAdd = CouiTabRightActionState()
}

/** COUI 主框架底栏右侧附件状态容器；非空时由外层底栏读取并驱动 `NavigationBar.rightAction`。 */
internal val LocalCouiMainRightActions = compositionLocalOf<CouiMainRightActionStates?> { null }

/** 仅当紧凑屏 API 34+ `NavigationBar`（且 `CouiFloatingRenderer` 可用）实际托管底栏右侧附件时为 `true`。 */
internal val LocalCouiBottomBarHostsRightAction = compositionLocalOf { false }

/**
 * COUI 主框架容器：
 * - 紧凑宽度（< 600dp）：外层 COUI `Scaffold` 承载悬浮底栏（API 34+ 玻璃胶囊 `NavigationBar`， API 31–33 或 renderer
 *   失败回退纯色胶囊底栏），并通过 `LocalCouiBottomBarPadding` 把底栏高度透传给子页， 不裁剪 `HorizontalPager` 以保留毛玻璃正文采样。
 * - 宽屏（>= 600dp）：左侧 COUI 导航栏，`LocalCouiBottomBarPadding` 为 `0.dp`。
 */
@Composable
fun CouiMainTabsShell(
    selectedIndex: Int,
    pagerState: PagerState,
    selectionActive: Boolean,
    onSelectIndex: (Int) -> Unit,
    overlayContent: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val homeTitle = stringResource(R.string.nav_home)
    val configTitle = stringResource(R.string.nav_config)
    val settingsTitle = stringResource(R.string.nav_settings)
    val penOutlined = CouiIcons.Outlined.Pen
    val penFilled = CouiIcons.Filled.Pen
    val settingOutlined = CouiIcons.Outlined.Setting
    val settingFilled = CouiIcons.Filled.Setting
    val rightActionStates = remember { CouiMainRightActionStates() }

    val navItems =
        remember(
            homeTitle,
            configTitle,
            settingsTitle,
            penOutlined,
            penFilled,
            settingOutlined,
            settingFilled,
        ) {
            listOf(
                CouiNavigationItem(
                    title = homeTitle,
                    icon = Lucide.House,
                    selectedIcon = CouiHouseFilled,
                ),
                CouiNavigationItem(
                    title = configTitle,
                    icon = penOutlined,
                    selectedIcon = penFilled,
                ),
                CouiNavigationItem(
                    title = settingsTitle,
                    icon = settingOutlined,
                    selectedIcon = settingFilled,
                ),
            )
        }

    val colors = CouiPageDefaults.themeColors()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp
        if (useNavigationRail) {
            Row(Modifier.fillMaxSize().background(colors.background)) {
                CouiMainNavigationRail(
                    selectedIndex = selectedIndex,
                    items = navItems,
                    enabled = !selectionActive,
                    onSelect = onSelectIndex,
                )
                CompositionLocalProvider(
                    LocalCouiBottomBarPadding provides 0.dp,
                    LocalCouiBottomBarHostsRightAction provides false,
                    LocalCouiMainRightActions provides rightActionStates,
                ) {
                    Box(Modifier.weight(1f).fillMaxHeight()) { content() }
                }
            }
            overlayContent()
        } else {
            // NavigationBar 必须使用无参 CouiFloatingRenderer()（不可用 standalone()），且保持稳定组合位置
            val floatingRenderer =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    remember { runCatching { CouiFloatingRenderer() }.getOrNull() }
                } else {
                    null
                }
            val bottomBarHostsRightAction =
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                    floatingRenderer != null

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = colors.background,
                bottomBar = {
                    CouiMainBottomBar(
                        selectedIndex = selectedIndex,
                        pagerState = pagerState,
                        items = navItems,
                        visible = !selectionActive,
                        floatingRenderer = floatingRenderer,
                        rightActions = rightActionStates,
                        onSelect = onSelectIndex,
                    )
                },
            ) { outerPadding ->
                val consumedBottomInsets =
                    WindowInsets.systemBars
                        .union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Bottom)
                CompositionLocalProvider(
                    LocalCouiBottomBarPadding provides outerPadding.calculateBottomPadding(),
                    LocalCouiBottomBarHostsRightAction provides bottomBarHostsRightAction,
                    LocalCouiMainRightActions provides rightActionStates,
                ) {
                    Box(Modifier.fillMaxSize().consumeWindowInsets(consumedBottomInsets)) {
                        content()
                    }
                }
            }
            overlayContent()
        }
    }
}

@Composable
private fun CouiMainBottomBar(
    selectedIndex: Int,
    pagerState: PagerState,
    items: List<CouiNavigationItem>,
    visible: Boolean,
    floatingRenderer: CouiFloatingRenderer?,
    rightActions: CouiMainRightActionStates,
    onSelect: (Int) -> Unit,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && floatingRenderer != null) {
        val todayLabel = stringResource(R.string.today_short)
        val todayIcon = rememberTodayActionIcon(todayLabel)
        val addPlanLabel = stringResource(R.string.action_add_plan)
        val addPlanIcon = CouiIcons.Outlined.Add
        val activeActionTab =
            when {
                selectedIndex == HOME_TAB_INDEX && rightActions.homeToday.visible -> HOME_TAB_INDEX
                selectedIndex == CONFIG_TAB_INDEX && rightActions.planAdd.visible ->
                    CONFIG_TAB_INDEX
                else -> null
            }
        val rightActionVisible = activeActionTab != null
        var lastActionTab by remember { mutableIntStateOf(HOME_TAB_INDEX) }
        val displayedActionTab = activeActionTab ?: lastActionTab
        SideEffect {
            if (activeActionTab != null) {
                lastActionTab = activeActionTab
            }
        }
        val actionIcon = if (displayedActionTab == CONFIG_TAB_INDEX) addPlanIcon else todayIcon
        val actionDescription =
            if (displayedActionTab == CONFIG_TAB_INDEX) addPlanLabel else todayLabel

        // 保持 rightAction 实例常驻并锁定最近一次展示的图标，确保液态水滴收起动画期间不闪切图标
        NavigationBar(
            renderer = floatingRenderer,
            items = items,
            selectedIndex = pagerState.targetPage.coerceIn(items.indices),
            visible = visible,
            showSelectionIndicator = true,
            pagerState = pagerState,
            rightAction =
                CouiNavigationBarAction(
                    icon = actionIcon,
                    contentDescription = actionDescription,
                    onClick = {
                        if (rightActionVisible) {
                            when (selectedIndex) {
                                HOME_TAB_INDEX ->
                                    if (rightActions.homeToday.visible) {
                                        rightActions.homeToday.onClick()
                                    }
                                CONFIG_TAB_INDEX ->
                                    if (rightActions.planAdd.visible) {
                                        rightActions.planAdd.onClick()
                                    }
                            }
                        }
                    },
                    visible = rightActionVisible,
                    style = CouiNavigationBarDefaults.coloredActionStyle(),
                ),
            onSelection = onSelect,
        )
        return
    }

    CouiFallbackBottomBar(
        selectedIndex = selectedIndex,
        items = items,
        visible = visible,
        onSelect = onSelect,
    )
}

/** API 31–33 或 `CouiFloatingRenderer()` 创建失败时的同槽位纯色胶囊底栏降级实现。 */
@Composable
private fun CouiFallbackBottomBar(
    selectedIndex: Int,
    items: List<CouiNavigationItem>,
    visible: Boolean,
    onSelect: (Int) -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    val dark = CouiTheme.isDark
    val accent = CouiTheme.colorScheme.accent
    Box(
        modifier =
            Modifier.fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
        ) {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(60.dp)
                        .clip(CouiCapsuleShape)
                        .background(colors.card, CouiCapsuleShape)
                        .padding(horizontal = 8.dp)
                        .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    val interactionSource = remember { MutableInteractionSource() }
                    val itemColor = if (selected) accent else colors.summary
                    Column(
                        modifier =
                            Modifier.weight(1f)
                                .fillMaxHeight()
                                .padding(vertical = 4.dp)
                                .clip(CouiCapsuleShape)
                                .couiButtonFeedback(
                                    dark = dark,
                                    interactionSource = interactionSource,
                                    enabled = true,
                                    list = false,
                                )
                                .selectable(
                                    selected = selected,
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = { onSelect(index) },
                                ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CouiIcon(
                            imageVector = if (selected) item.selectedIcon else item.icon,
                            contentDescription = item.title,
                            modifier = Modifier.size(22.dp),
                            tint = itemColor,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.title,
                            kind = CouiTextKind.GroupFooter,
                            color = itemColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CouiMainNavigationRail(
    selectedIndex: Int,
    items: List<CouiNavigationItem>,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    val dark = CouiTheme.isDark
    val accent = CouiTheme.colorScheme.accent
    val itemShape = remember { CouiShape(16.dp) }

    Column(
        modifier =
            Modifier.width(84.dp)
                .fillMaxHeight()
                .background(colors.card)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 16.dp)
                .selectableGroup(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            val interactionSource = remember { MutableInteractionSource() }
            val itemColor =
                when {
                    !enabled -> colors.disabled
                    selected -> accent
                    else -> colors.summary
                }
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .clip(itemShape)
                        .background(
                            if (selected) accent.copy(alpha = if (dark) 0.16f else 0.10f)
                            else colors.card,
                            itemShape,
                        )
                        .couiButtonFeedback(
                            dark = dark,
                            interactionSource = interactionSource,
                            enabled = enabled,
                            list = false,
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            enabled = enabled,
                            role = Role.Tab,
                            onClick = { onSelect(index) },
                        )
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CouiIcon(
                    imageVector = if (selected) item.selectedIcon else item.icon,
                    contentDescription = item.title,
                    modifier = Modifier.size(22.dp),
                    tint = itemColor,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.title,
                    kind = CouiTextKind.GroupFooter,
                    color = itemColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 为 API 34+ `NavigationBar.rightAction` 生成「今」按钮图标：
 * - 单字符（如中文「今」）：通过 `Paint.getTextPath` + API 34 `Path.getPathIterator()` 转为居中缩放的 24×24
 *   `ImageVector`，保留系统字形质感并支持 `ColorFilter.tint` 染色；
 * - 多字符（如英文 "Today"）或字形路径为空时回退至 `Lucide.CalendarCheck`。
 */
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@Composable
private fun rememberTodayActionIcon(label: String): ImageVector {
    val configuration = LocalConfiguration.current
    val locales = configuration.locales
    val locale = if (locales.isEmpty) Locale.getDefault() else locales[0]
    val localeKey = locales.toLanguageTags()
    val fontWeightAdjustment =
        configuration.fontWeightAdjustment.takeIf {
            it != Configuration.FONT_WEIGHT_ADJUSTMENT_UNDEFINED
        } ?: 0
    return remember(label, localeKey, fontWeightAdjustment) {
        if (label.codePointCount(0, label.length) == 1) {
            buildGlyphImageVector(
                glyph = label,
                locale = locale,
                fontWeight = (500 + fontWeightAdjustment).coerceIn(100, 900),
            ) ?: Lucide.CalendarCheck
        } else {
            Lucide.CalendarCheck
        }
    }
}

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
private fun buildGlyphImageVector(
    glyph: String,
    locale: Locale,
    fontWeight: Int,
): ImageVector? {
    val paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, fontWeight, false)
            textSize = TODAY_GLYPH_SAMPLE_TEXT_SIZE
            textLocale = locale
        }
    val androidPath = Path()
    paint.getTextPath(glyph, 0, glyph.length, 0f, 0f, androidPath)

    val bounds = RectF()
    @Suppress("DEPRECATION") androidPath.computeBounds(bounds, true)
    if (bounds.isEmpty || bounds.width() <= 0f || bounds.height() <= 0f) return null

    val scale = TODAY_GLYPH_TARGET_SIZE / maxOf(bounds.width(), bounds.height())
    val dx = (TODAY_GLYPH_VIEWPORT - bounds.width() * scale) * 0.5f - bounds.left * scale
    val dy = (TODAY_GLYPH_VIEWPORT - bounds.height() * scale) * 0.5f - bounds.top * scale
    val matrix =
        Matrix().apply {
            postScale(scale, scale)
            postTranslate(dx, dy)
        }
    androidPath.transform(matrix)

    val pathBuilder = PathBuilder()
    val iterator = androidPath.getPathIterator()
    val points = FloatArray(8)
    while (iterator.hasNext()) {
        when (iterator.next(points, 0)) {
            PathIterator.VERB_MOVE -> pathBuilder.moveTo(points[0], points[1])
            PathIterator.VERB_LINE -> pathBuilder.lineTo(points[2], points[3])
            PathIterator.VERB_QUAD -> pathBuilder.quadTo(points[2], points[3], points[4], points[5])
            PathIterator.VERB_CONIC ->
                pathBuilder.appendConicAsQuads(
                    p0x = points[0],
                    p0y = points[1],
                    p1x = points[2],
                    p1y = points[3],
                    p2x = points[4],
                    p2y = points[5],
                    weight = points[6],
                    depth = CONIC_SUBDIVISION_DEPTH,
                )
            PathIterator.VERB_CUBIC ->
                pathBuilder.curveTo(
                    points[2],
                    points[3],
                    points[4],
                    points[5],
                    points[6],
                    points[7],
                )
            PathIterator.VERB_CLOSE -> pathBuilder.close()
            PathIterator.VERB_DONE -> break
        }
    }

    val nodes = pathBuilder.nodes
    if (nodes.isEmpty()) return null

    return ImageVector.Builder(
            name = "TodayGlyph",
            defaultWidth = TODAY_GLYPH_VIEWPORT.dp,
            defaultHeight = TODAY_GLYPH_VIEWPORT.dp,
            viewportWidth = TODAY_GLYPH_VIEWPORT,
            viewportHeight = TODAY_GLYPH_VIEWPORT,
        )
        .addPath(
            pathData = nodes,
            pathFillType = PathFillType.NonZero,
            fill = SolidColor(Color.White),
        )
        .build()
}

private fun PathBuilder.appendConicAsQuads(
    p0x: Float,
    p0y: Float,
    p1x: Float,
    p1y: Float,
    p2x: Float,
    p2y: Float,
    weight: Float,
    depth: Int,
) {
    if (!weight.isFinite() || weight <= 0f) {
        lineTo(p2x, p2y)
        return
    }
    if (depth <= 0 || abs(weight - 1f) < 0.01f) {
        quadTo(p1x, p1y, p2x, p2y)
        return
    }
    val denom = 1f + weight
    val q0x = (p0x + weight * p1x) / denom
    val q0y = (p0y + weight * p1y) / denom
    val q1x = (weight * p1x + p2x) / denom
    val q1y = (weight * p1y + p2y) / denom
    val mx = (q0x + q1x) * 0.5f
    val my = (q0y + q1y) * 0.5f
    val nextWeight = sqrt((1f + weight) * 0.5f)
    appendConicAsQuads(p0x, p0y, q0x, q0y, mx, my, nextWeight, depth - 1)
    appendConicAsQuads(mx, my, q1x, q1y, p2x, p2y, nextWeight, depth - 1)
}

/**
 * 与 `Lucide.House` 外轮廓严格对齐的实心选中态主页图标（24×24 视口，`EvenOdd` 镂空门洞）， 视觉体量匹配 `CouiIcons.Filled.Pen` 与
 * `CouiIcons.Filled.Setting`。
 */
private val CouiHouseFilled: ImageVector by lazy {
    ImageVector.Builder(
            name = "CouiHouseFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        )
        .apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                // 外轮廓：沿 Lucide.House (r = 2, stroke = 2) 向外平行扩展 0.75px，确保选中/未选中无位移跳动
                moveTo(2.25f, 10f)
                arcTo(
                    2.75f,
                    2.75f,
                    0f,
                    isMoreThanHalf = false,
                    isPositiveArc = true,
                    3.2103f,
                    7.912f,
                )
                lineTo(10.2103f, 1.912f)
                arcTo(
                    2.75f,
                    2.75f,
                    0f,
                    isMoreThanHalf = false,
                    isPositiveArc = true,
                    13.7897f,
                    1.912f,
                )
                lineTo(20.7897f, 7.912f)
                arcTo(2.75f, 2.75f, 0f, isMoreThanHalf = false, isPositiveArc = true, 21.75f, 10f)
                verticalLineTo(19f)
                arcTo(2.75f, 2.75f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19f, 21.75f)
                horizontalLineTo(5f)
                arcTo(2.75f, 2.75f, 0f, isMoreThanHalf = false, isPositiveArc = true, 2.25f, 19f)
                close()
                // 居中圆角门洞镂空，底部留出 2.25px 实心底座，与 Lucide.House 门洞比例一致
                moveTo(11f, 12.5f)
                horizontalLineTo(13f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 14.5f, 14f)
                verticalLineTo(18.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 13.5f, 19.5f)
                horizontalLineTo(10.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 9.5f, 18.5f)
                verticalLineTo(14f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 11f, 12.5f)
                close()
            }
        }
        .build()
}
