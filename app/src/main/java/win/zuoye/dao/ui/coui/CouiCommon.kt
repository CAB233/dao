package win.zuoye.dao.ui.coui

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.CouiDialogMaterial
import com.itos.coui.dialog.CouiDialogPlacement
import com.itos.coui.dialog.Dialog
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.effect.couiFabFeedback
import com.itos.coui.floatingactionbutton.CouiFabDefaults
import com.itos.coui.floatingactionbutton.Fab
import com.itos.coui.icons.CouiIcons
import com.itos.coui.input.CouiHapticFeedback
import com.itos.coui.input.performCouiHapticFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Item
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.motion.couiScaleVisibility
import com.itos.coui.motion.rememberCouiScaleVisibility
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.itos.coui.theme.LocalCouiTextStyle
import com.itos.coui.topappbar.TopAppBarButton
import kotlinx.collections.immutable.ImmutableList
import win.zuoye.dao.R
import win.zuoye.dao.ui.theme.WideScreenBreakpoint

/** 紧凑宽度下 COUI 悬浮底栏占用的底部高度。 标签页列表加在底部 contentPadding，FAB 叠在底部偏移上，从而让正文滚入底栏下方参与毛玻璃采样。 */
val LocalCouiBottomBarPadding = compositionLocalOf { 0.dp }

/** ColorOS 语义破坏/错误红（COUI 未内置 error token）。 */
fun couiErrorColor(dark: Boolean): Color = if (dark) Color(0xFFFF5A5F) else Color(0xFFEA3447)

@Composable fun couiErrorColor(): Color = couiErrorColor(CouiTheme.isDark)

/** 带前导图标的 Group 行分隔线起始缩进（与标题文字左缘对齐）。 */
val couiIconDividerIndent: Dp
    get() = CouiPageDefaults.rowPadding + CouiPageDefaults.iconSize + CouiPageDefaults.iconSpacing

/** COUI 矢量图标渲染器，默认跟随 `LocalCouiContentColor`；传 `Color.Unspecified` 保留原色。 */
@Composable
fun CouiIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalCouiContentColor.current.takeOrElse { CouiTheme.colorScheme.onSurface },
) {
    Image(
        painter = rememberVectorPainter(imageVector),
        contentDescription = contentDescription,
        modifier = modifier,
        colorFilter = if (tint != Color.Unspecified) ColorFilter.tint(tint) else null,
    )
}

@Composable
fun CouiLeadingIcon(
    imageVector: ImageVector,
    enabled: Boolean = true,
) {
    val colors = CouiPageDefaults.themeColors()
    CouiIcon(
        imageVector = imageVector,
        contentDescription = null,
        modifier = Modifier.size(CouiPageDefaults.iconSize),
        tint = if (enabled) colors.title else colors.disabled,
    )
}

/** 顶栏标题槽文本，直接继承 `LocalCouiTextStyle.current`（适配 `TopAppBar` 与 `LargeTopAppBar` 的展开/收起过渡）。 */
@Composable
fun CouiTopBarTitle(
    text: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = LocalCouiTextStyle.current,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun rememberStandaloneFloatingRenderer(): CouiFloatingRenderer? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        remember { runCatching { CouiFloatingRenderer.standalone() }.getOrNull() }
    } else {
        null
    }

/** 顶栏图标按钮：API 34+ 且独立 renderer 可用时使用 COUI `TopAppBarButton`，否则回退到 40dp 圆形按钮。 */
@Composable
fun CouiTopBarIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    rememberStandaloneFloatingRenderer()?.let { renderer ->
        TopAppBarButton(
            modifier = modifier,
            onClick = onClick,
            enabled = enabled,
            renderer = renderer,
            content = content,
        )
        return
    }
    val colors = CouiPageDefaults.themeColors()
    val interactionSource = remember { MutableInteractionSource() }
    val contentColor = if (enabled) colors.title else colors.disabled
    Box(
        modifier =
            modifier
                .size(40.dp)
                .clip(CircleShape)
                .couiButtonFeedback(
                    dark = CouiTheme.isDark,
                    interactionSource = interactionSource,
                    enabled = enabled,
                    list = false,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalCouiContentColor provides contentColor) {
            Row(verticalAlignment = Alignment.CenterVertically, content = content)
        }
    }
}

/**
 * COUI 右下角悬浮按钮（供 COUI `Scaffold.floatingActionButton` 的 `BoxScope` 调用）。
 * - 使用 `rememberCouiScaleVisibility` 保留缩放淡出动画。
 * - API 34+ 且独立 renderer 可用时使用 COUI `Fab`，否则回退到 54dp 圆形强调按钮。
 */
@Composable
fun BoxScope.CouiCornerFab(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    extraBottomPadding: Dp = LocalCouiBottomBarPadding.current,
    content: @Composable () -> Unit,
) {
    val motion = rememberCouiScaleVisibility(visible)
    if (!motion.isPresent) return

    val fabModifier =
        modifier
            .align(Alignment.BottomEnd)
            .padding(
                end = CouiPageDefaults.horizontalMargin,
                bottom = CouiPageDefaults.horizontalMargin + extraBottomPadding,
            )
            .couiScaleVisibility(motion)

    rememberStandaloneFloatingRenderer()?.let { renderer ->
        Fab(
            modifier = fabModifier,
            renderer = renderer,
            onClick = { if (visible) onClick() },
            content = content,
        )
        return
    }

    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier =
            fabModifier
                .size(54.dp)
                .clip(CircleShape)
                .background(CouiTheme.colorScheme.controlAccent, CircleShape)
                .couiFabFeedback(dark = CouiTheme.isDark, interactionSource = interactionSource)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = visible,
                    role = Role.Button,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalCouiContentColor provides CouiFabDefaults.contentColor) {
            content()
        }
    }
}

@Immutable
data class CouiDialogMaterialState(
    val material: CouiDialogMaterial?,
    val backdrop: CouiBackdrop?,
)

/** API 33+ 且存在窗口源时返回弹窗模糊材质与 backdrop；低版本或无源返回 null 以安全降级纯色表面。 */
@Composable
fun rememberCouiDialogMaterial(): CouiDialogMaterialState {
    val backdrop = rememberCouiWindowBackdrop()
    val dark = CouiTheme.isDark
    val material =
        if (CouiDialogDefaults.isMaterialSupported() && backdrop != null) {
            CouiDialogDefaults.material(dark)
        } else {
            null
        }
    return remember(material, backdrop) { CouiDialogMaterialState(material, backdrop) }
}

/** 宽屏窗口（>= 600dp，与 COUI 侧栏断点一致）使用居中弹窗，紧凑屏沿用底部弹窗。 */
@Composable
fun couiDialogPlacement(): CouiDialogPlacement =
    if (LocalConfiguration.current.screenWidthDp.dp >= WideScreenBreakpoint) {
        CouiDialogPlacement.Center
    } else {
        CouiDialogPlacement.Bottom
    }

/** 通用 COUI 确认/提示弹窗（常驻组合，禁止外包 `if (visible)`）。 `destructive = true` 时确认按钮使用错误红主操作色。 */
@Composable
fun CouiConfirmDialog(
    visible: Boolean,
    title: String,
    onDismiss: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    message: String? = null,
    dismissText: String? = stringResource(R.string.action_cancel),
    confirmEnabled: Boolean = true,
    destructive: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val dialogMaterial = rememberCouiDialogMaterial()
    val errorColor = couiErrorColor()
    Dialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = title,
        message = message,
        placement = couiDialogPlacement(),
        confirmAction =
            CouiDialogAction(
                text = confirmText,
                onClick = onConfirm,
                enabled = confirmEnabled,
                style = CouiButtonStyle.Primary,
                colors =
                    if (destructive) CouiDialogDefaults.primaryActionColors(errorColor) else null,
            ),
        dismissAction = dismissText?.let { CouiDialogAction(text = it, onClick = onDismiss) },
        material = dialogMaterial.material,
        backdrop = dialogMaterial.backdrop,
        content = content ?: {},
    )
}

/**
 * Group 内条目的位置：用于严格遵守 COUI 多项分组首尾各加 `2.dp` 内边距与最小高度的规范 （单项 Group 不加，且 2.dp 必须并入
 * `Item.contentPadding` 与 `defaultMinSize` 而非外层 Spacer）。
 */
enum class CouiGroupPosition {
    Single,
    First,
    Middle,
    Last,
}

fun couiGroupPosition(index: Int, count: Int): CouiGroupPosition =
    when {
        count <= 1 -> CouiGroupPosition.Single
        index == 0 -> CouiGroupPosition.First
        index == count - 1 -> CouiGroupPosition.Last
        else -> CouiGroupPosition.Middle
    }

fun couiItemContentPadding(position: CouiGroupPosition): PaddingValues =
    PaddingValues(
        start = CouiPageDefaults.rowPadding,
        end = CouiPageDefaults.rowPadding,
        top =
            CouiPageDefaults.contentPadding +
                if (position == CouiGroupPosition.First) 2.dp else 0.dp,
        bottom =
            CouiPageDefaults.contentPadding +
                if (position == CouiGroupPosition.Last) 2.dp else 0.dp,
    )

fun Modifier.couiItemMinHeight(position: CouiGroupPosition): Modifier =
    if (position == CouiGroupPosition.First || position == CouiGroupPosition.Last) {
        defaultMinSize(minHeight = CouiPageDefaults.rowMinHeight + 2.dp)
    } else {
        this
    }

private fun couiSummarySlot(
    summary: String?,
    enabled: Boolean,
    summaryColor: Color,
    disabledColor: Color,
): (@Composable () -> Unit)? = summary?.let {
    {
        Text(
            text = it,
            kind = CouiTextKind.ItemSummary,
            color = if (enabled) summaryColor else disabledColor,
        )
    }
}

/**
 * 整行开关设置项：严格按 COUI 规范共享 `MutableInteractionSource`、触觉反馈、 整行 `toggleable(Role.Switch)` 与尾部
 * `Switch(onCheckedChange = null, onDragCheckedChange = ...)`。
 */
@Composable
fun CouiSwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    position: CouiGroupPosition = CouiGroupPosition.Single,
) {
    val colors = CouiPageDefaults.themeColors()
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }

    Item(
        modifier =
            modifier
                .couiItemMinHeight(position)
                .couiButtonFeedback(
                    dark = CouiTheme.isDark,
                    interactionSource = interactionSource,
                    enabled = enabled,
                    list = true,
                )
                .toggleable(
                    value = checked,
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = { target ->
                        view.performCouiHapticFeedback(CouiHapticFeedback.Switch)
                        onCheckedChange(target)
                    },
                ),
        icon = icon,
        summary = couiSummarySlot(summary, enabled, colors.summary, colors.disabled),
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = null,
                onDragCheckedChange = onCheckedChange,
                interactionSource = interactionSource,
                enabled = enabled,
            )
        },
        enabled = enabled,
        contentPadding = couiItemContentPadding(position),
    ) {
        Text(
            text = title,
            kind = CouiTextKind.ItemTitle,
            color = if (enabled) colors.title else colors.disabled,
        )
    }
}

/**
 * 设置行下拉菜单项：使用 `rememberCouiMenuAnchor` 按行宽与触点弹出， 展开期通过 `hoverLocked = expanded` 持续高亮，尾部显示当前值与
 * `CouiIcons.Outlined.Popup`。
 */
@Composable
fun CouiMenuItemRow(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    position: CouiGroupPosition = CouiGroupPosition.Single,
) {
    val colors = CouiPageDefaults.themeColors()
    val anchor = rememberCouiMenuAnchor()
    val interactionSource = remember { MutableInteractionSource() }
    var expanded by remember { mutableStateOf(false) }
    val selectedText = items.getOrNull(selectedIndex).orEmpty()
    val menuItems =
        remember(items, selectedIndex) {
            items.mapIndexed { index, label ->
                CouiMenuItem(
                    value = index,
                    text = label,
                    selected = index == selectedIndex,
                )
            }
        }

    Box(modifier) {
        Item(
            modifier =
                Modifier.couiItemMinHeight(position)
                    .couiMenuAnchor(anchor)
                    .couiButtonFeedback(
                        dark = CouiTheme.isDark,
                        interactionSource = interactionSource,
                        enabled = enabled,
                        list = true,
                        hoverLocked = expanded,
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = enabled,
                        role = Role.Button,
                        onClick = { anchor.open { expanded = true } },
                    ),
            icon = icon,
            summary = couiSummarySlot(summary, enabled, colors.summary, colors.disabled),
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedText.isNotEmpty()) {
                        Text(
                            text = selectedText,
                            kind = CouiTextKind.ItemValue,
                            color = if (enabled) colors.summary else colors.disabled,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    CouiIcon(
                        imageVector = CouiIcons.Outlined.Popup,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (enabled) colors.summary else colors.disabled,
                    )
                }
            },
            enabled = enabled,
            contentPadding = couiItemContentPadding(position),
        ) {
            Text(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = if (enabled) colors.title else colors.disabled,
            )
        }
        Menu(
            anchor = anchor,
            expanded = expanded,
            onDismissRequest = { expanded = false },
            items = menuItems,
            onItemClick = { item ->
                expanded = false
                onSelectedIndexChange(item.value)
            },
            showSelectionCheckmark = true,
        )
    }
}

@Composable
fun CouiNavigationItemRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    value: String? = null,
    icon: (@Composable () -> Unit)? = null,
    showArrow: Boolean = true,
    enabled: Boolean = true,
    hoverLocked: Boolean = false,
    titleColor: Color = Color.Unspecified,
    position: CouiGroupPosition = CouiGroupPosition.Single,
) {
    val colors = CouiPageDefaults.themeColors()
    val resolvedTitleColor =
        when {
            !enabled -> colors.disabled
            titleColor != Color.Unspecified -> titleColor
            else -> colors.title
        }
    val interactionSource = remember { MutableInteractionSource() }

    Item(
        modifier =
            modifier
                .couiItemMinHeight(position)
                .couiButtonFeedback(
                    dark = CouiTheme.isDark,
                    interactionSource = interactionSource,
                    enabled = enabled,
                    list = true,
                    hoverLocked = hoverLocked,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ),
        icon = icon,
        summary = couiSummarySlot(summary, enabled, colors.summary, colors.disabled),
        trailing =
            if (value != null || showArrow) {
                {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (value != null) {
                            Text(
                                text = value,
                                kind = CouiTextKind.ItemValue,
                                color = if (enabled) colors.summary else colors.disabled,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (showArrow) Spacer(Modifier.width(4.dp))
                        }
                        if (showArrow) {
                            CouiIcon(
                                imageVector = CouiIcons.Outlined.Next,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (enabled) colors.summary else colors.disabled,
                            )
                        }
                    }
                }
            } else {
                {}
            },
        enabled = enabled,
        contentPadding = couiItemContentPadding(position),
    ) {
        Text(
            text = title,
            kind = CouiTextKind.ItemTitle,
            color = resolvedTitleColor,
        )
    }
}

@Composable
fun CouiAffectedSchemesGroup(
    schemeNames: ImmutableList<String>,
    destructive: Boolean,
    modifier: Modifier = Modifier,
    maxHeight: Dp = Dp.Unspecified,
) {
    val highlightColor = if (destructive) couiErrorColor() else CouiTheme.colorScheme.accent
    val cardColor =
        lerp(
            CouiTheme.colorScheme.container,
            highlightColor,
            if (CouiTheme.isDark) 0.18f else 0.10f,
        )

    val rows: @Composable () -> Unit = {
        schemeNames.forEachIndexed { index, schemeName ->
            if (index > 0) {
                Divider()
            }
            val position = couiGroupPosition(index, schemeNames.size)
            Item(
                modifier = Modifier.couiItemMinHeight(position),
                contentPadding = couiItemContentPadding(position),
            ) {
                Text(
                    text = schemeName,
                    kind = CouiTextKind.ItemTitle,
                    color = highlightColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    // 不直接复用 Group：Group 内部始终叠加 padding(top = CouiPageDefaults.groupSpacing)，
    // 在 Dialog 的 message(bottom = 16.dp) 下方会形成 32.dp 双倍间距。
    Column(
        modifier =
            modifier
                .padding(horizontal = CouiPageDefaults.horizontalMargin)
                .fillMaxWidth()
                .clip(CouiPageDefaults.shape)
                .background(cardColor),
    ) {
        if (maxHeight != Dp.Unspecified) {
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(max = maxHeight)
                        .verticalScroll(rememberScrollState()),
            ) {
                rows()
            }
        } else {
            rows()
        }
    }
}

@Composable
fun PaddingValues.plusBottom(extra: Dp): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(layoutDirection),
        top = calculateTopPadding(),
        end = calculateEndPadding(layoutDirection),
        bottom = calculateBottomPadding() + extra,
    )
}
