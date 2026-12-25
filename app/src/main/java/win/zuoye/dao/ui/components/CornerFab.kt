package win.zuoye.dao.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 右下角圆形玻璃悬浮按钮：尺寸与悬浮底栏一致（[GlassNavigationBarDefaults.Height]），显隐统一用淡入缩放； 外边距放在 AnimatedVisibility
 * 之外，保证缩放动画以圆心为中心。
 *
 * 标签页内调用时请传入页面局部 [backdrop] 与 `extraBottomPadding = LocalMainBottomBarPadding.current` 以避开悬浮底栏。
 */
@Composable
internal fun CornerFab(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    extraBottomPadding: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    Box(modifier.padding(end = 8.dp, bottom = 12.dp + extraBottomPadding)) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut() + scaleOut(targetScale = 0.8f),
        ) {
            GlassFloatingActionButton(
                onClick = onClick,
                backdrop = backdrop,
                size = GlassNavigationBarDefaults.Height,
                fill = MiuixTheme.colorScheme.primary,
            ) {
                content()
            }
        }
    }
}
