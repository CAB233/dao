package win.zuoye.dao.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.utils.getRoundedCorner

/** 设备屏幕圆角为 0 时返回 null，回退到 miuix 默认弹窗圆角。 */
@Composable internal fun deviceCornerRadius(): Dp? = getRoundedCorner().takeIf { it > 0.dp }
