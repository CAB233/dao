package win.zuoye.dao.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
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

/** 单个主标签页在 Miuix 悬浮底栏 `trailingAction` 槽位上的可见性与点击回调状态。 */
@Stable
class MainTabTrailingActionState {
    var visible by mutableStateOf(false)
    var onClick: () -> Unit = {}
}

/** 主页「今」与方案页「+」共享的 Miuix 悬浮底栏右侧动作状态容器；由 `MainTabs` 提供并由各标签页更新。 */
@Stable
class MainBottomBarTrailingActions {
    val homeToday = MainTabTrailingActionState()
    val planAdd = MainTabTrailingActionState()
}

/** Miuix 主框架底栏右侧动作状态桥；非空时由外层 `GlassNavigationBar` 读取并驱动 `trailingAction`。 */
val LocalMainBottomBarTrailingActions = compositionLocalOf<MainBottomBarTrailingActions?> { null }

/** 仅当紧凑屏（`< 600.dp`）`GlassNavigationBar` 实际托管底栏右侧动作时为 `true`；宽屏导航栏为 `false`。 */
val LocalMainBottomBarHostsTrailingAction = compositionLocalOf { false }

/**
 * 宽屏 GlassNavigationRail 覆盖层对应的顶栏起始避让距离（以 lambda 形式传递，仅在 layout/draw 阶段读取， 避免 `railState.progress`
 * 在组合阶段逐帧触发重组）。
 */
val LocalTopBarStartInset = staticCompositionLocalOf<() -> Dp> { { 0.dp } }

/** 宽屏收起态 GlassNavigationRail 的左侧避让位置，用于 `GlassTopAppBar(centerObstructionStart = ...)`。 */
val LocalTopAppBarCenterObstructionStart = compositionLocalOf { Dp.Unspecified }

/** 仅在支持运行时着色器（Android 13 / API 33+）的设备上启用 Glass 实时模糊。 */
fun isGlassBlurActive(): Boolean = isRuntimeShaderSupported()

/**
 * 创建页面级或内容级 [LayerBackdrop]；在不支持实时模糊的设备上返回 `null`， 让 Glass 组件自动回退至纯色/非模糊外观。
 *
 * 必须传不透明 [backgroundColor]（Miuix 0.9.5-rc06 起 `rememberLayerBackdrop` 已移除 `onDraw`）。
 */
@Composable
fun rememberPageLayerBackdrop(
    backgroundColor: Color = MiuixTheme.colorScheme.surface,
): LayerBackdrop? {
    if (!isGlassBlurActive()) return null
    return rememberLayerBackdrop(backgroundColor = backgroundColor)
}

/** 仅在 [backdrop] 非空时挂载 `Modifier.layerBackdrop(backdrop)`；必须加在 inset/padding 之前。 */
fun Modifier.optionalLayerBackdrop(backdrop: LayerBackdrop?): Modifier =
    if (backdrop != null) this.layerBackdrop(backdrop) else this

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
