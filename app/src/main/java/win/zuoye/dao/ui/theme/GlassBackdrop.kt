package win.zuoye.dao.ui.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 根 Scaffold 提供的页面级 Backdrop（Tier 2），供悬浮弹窗、下拉菜单等覆盖层采样整个页面且不自采样。 */
val LocalPageBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** 紧凑宽度下悬浮 GlassNavigationBar 占用的底部高度（已包含系统导航栏 inset）；宽屏或二级页为 0.dp。 */
val LocalMainBottomBarPadding = compositionLocalOf { 0.dp }

/** 在既有 [PaddingValues] 的底部叠加额外高度（如紧凑屏悬浮底栏占高）；[extra] 为 0 时直接返回原值。 */
@Composable
fun PaddingValues.plusBottom(extra: Dp): PaddingValues {
    if (extra == 0.dp) return this
    val layoutDirection = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(layoutDirection),
        top = calculateTopPadding(),
        end = calculateEndPadding(layoutDirection),
        bottom = calculateBottomPadding() + extra,
    )
}

/** 单个主标签页在悬浮底栏右侧动作槽位上的可见性与点击回调状态（Miuix 与 COUI 共用）。 */
@Stable
class MainTabActionState {
    var visible by mutableStateOf(false)
    var onClick: () -> Unit = {}
}

/** 主页「今」与方案页「+」共享的悬浮底栏右侧动作状态容器。 */
@Stable
class MainBarActionStates {
    val homeToday = MainTabActionState()
    val planAdd = MainTabActionState()
}

/** 将子页动作状态同步到外层悬浮底栏右侧槽位，离屏时自动重置。 */
@Composable
fun BindMainBarAction(
    action: MainTabActionState?,
    visible: Boolean,
    onClick: () -> Unit,
) {
    LaunchedEffect(action, visible, onClick) {
        action?.let {
            it.visible = visible
            it.onClick = onClick
        }
    }
    DisposableEffect(action) {
        onDispose {
            action?.let {
                it.visible = false
                it.onClick = {}
            }
        }
    }
}

/** Miuix 主框架底栏右侧动作状态桥；非空时由外层 `GlassNavigationBar` 读取并驱动 `trailingAction`。 */
val LocalMainBottomBarTrailingActions = compositionLocalOf<MainBarActionStates?> { null }

/** 仅当紧凑屏（`< 600.dp`）`GlassNavigationBar` 实际托管底栏右侧动作时为 `true`；宽屏导航栏为 `false`。 */
val LocalMainBottomBarHostsTrailingAction = compositionLocalOf { false }

/** 当前主框架是否处于宽屏侧栏模式（宽屏下主标签页顶栏保持紧凑不展开）。 */
val LocalMainWideScreen = compositionLocalOf { false }

/** 宽屏侧栏收起/展开时驱动主标签页顶栏标题透明度的 lambda；紧凑屏恒为 `1f`。 */
val LocalMainTopBarTitleAlpha = staticCompositionLocalOf<() -> Float> { { 1f } }

/**
 * 宽屏 GlassNavigationRail 展开态对应的起始避让距离（以 lambda 形式传递，仅在 layout 阶段读取， 避免 `railState.progress`
 * 在组合阶段逐帧触发重组；收起态为 `0.dp`）。
 */
val LocalTopBarStartInset = staticCompositionLocalOf<() -> Dp> { { 0.dp } }

/** 宽屏收起态 GlassNavigationRail 的左侧避让位置，用于 `GlassTopAppBar(centerObstructionStart = ...)`。 */
val LocalTopAppBarCenterObstructionStart = compositionLocalOf { Dp.Unspecified }

/** 在布局阶段读取侧栏起始避让宽度并右移内容，避免侧栏展开进度触发重组。 */
fun Modifier.topBarStartInset(startInset: () -> Dp): Modifier = layout { measurable, constraints ->
    val insetPx = startInset().roundToPx().coerceAtLeast(0)
    val innerMaxWidth =
        if (constraints.hasBoundedWidth) {
            (constraints.maxWidth - insetPx).coerceAtLeast(0)
        } else {
            constraints.maxWidth
        }
    val innerMinWidth =
        if (constraints.hasBoundedWidth) {
            (constraints.minWidth - insetPx).coerceAtMost(innerMaxWidth).coerceAtLeast(0)
        } else {
            constraints.minWidth
        }
    val placeable =
        measurable.measure(constraints.copy(minWidth = innerMinWidth, maxWidth = innerMaxWidth))
    val layoutWidth =
        if (constraints.hasBoundedWidth) {
            (placeable.width + insetPx).coerceIn(constraints.minWidth, constraints.maxWidth)
        } else {
            placeable.width + insetPx
        }
    layout(width = layoutWidth, height = placeable.height) { placeable.placeRelative(insetPx, 0) }
}

/** 创建内容级 [LayerBackdrop]；在不支持实时模糊的设备上返回 `null`。必须传不透明 [backgroundColor]。 */
@Composable
fun rememberPageLayerBackdrop(
    backgroundColor: Color = MiuixTheme.colorScheme.surface,
): LayerBackdrop? {
    if (!isRuntimeShaderSupported()) return null
    return rememberLayerBackdrop(backgroundColor = backgroundColor)
}

/** 创建包住完整不透明页面的 [LayerBackdrop]（如根页与侧栏底层），不额外重复绘制底色。 */
@Composable
fun rememberTransparentLayerBackdrop(): LayerBackdrop? {
    if (!isRuntimeShaderSupported()) return null
    return rememberLayerBackdrop()
}

/** 仅在 [backdrop] 非空时挂载 `Modifier.layerBackdrop(backdrop)`；必须加在 inset/padding 之前。 */
fun Modifier.optionalLayerBackdrop(backdrop: LayerBackdrop?): Modifier =
    if (backdrop != null) this.layerBackdrop(backdrop) else this

/** 将 `overScrollVertical` 回弹位移同步到 `TopAppBarState.overscrollOffset`，使顶栏平滑跟随回弹。 */
@Composable
fun rememberOverscrollTopBarSync(scrollBehavior: ScrollBehavior): (Float) -> Unit {
    val barState = scrollBehavior.state
    return remember(barState) { { barState.overscrollOffset = it } }
}

/** OS4 二级页标准玻璃返回按钮：使用 `ChevronBackward`（28dp）并在 RTL 下自动镜像。 */
@Composable
fun GlassBackButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val layoutDirection = LocalLayoutDirection.current
    GlassIconButton(onClick = onClick, modifier = modifier) {
        MiuixSymbolIcon(
            symbol = MiuixIcons.Symbol.ChevronBackward,
            contentDescription = contentDescription,
            modifier =
                Modifier.size(28.dp).graphicsLayer {
                    scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                },
        )
    }
}

/** 渲染 Miuix VariableSymbol 图标；默认继承 `LocalContentColor.current`，避免 `Symbol` 默认 `Unspecified` 变黑。 */
@Composable
fun MiuixSymbolIcon(
    symbol: VariableSymbol,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    weight: Float = symbol.defaultWeight,
    tint: Color = LocalContentColor.current,
) {
    Symbol(
        symbol = symbol,
        contentDescription = contentDescription,
        modifier = modifier,
        weight = weight,
        tint = tint,
    )
}

/** 将 [VariableSymbol] 缓存为 [ImageVector]，用于 `GlassNavigationItem` 等只接受 `ImageVector` 的 API。 */
@Composable
fun rememberSymbolImageVector(
    symbol: VariableSymbol,
    weight: Float = symbol.defaultWeight,
    defaultSize: Dp = 24.dp,
): ImageVector = remember(symbol, weight, defaultSize) { symbol.toImageVector(weight, defaultSize) }
