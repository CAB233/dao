package win.zuoye.dao.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import win.zuoye.dao.R

/** 弹窗退场动画期间保留最后一次可见时的内容快照，避免关闭瞬间列表或文案闪烁。 */
@Composable
internal fun <T> rememberRetainedWhileHidden(visible: Boolean, value: T): T {
    var retained by remember { mutableStateOf(value) }
    LaunchedEffect(visible, value) { if (visible) retained = value }
    return if (visible) value else retained
}

@Composable
internal fun DialogActions(
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassDialogButton(
            onClick = onDismiss,
            role = GlassDialogButtonRole.Normal,
            modifier = Modifier.weight(1f),
        ) {
            Text(text = stringResource(R.string.action_cancel), maxLines = 1)
        }
        GlassDialogButton(
            onClick = onConfirm,
            enabled = enabled,
            role =
                if (destructive) {
                    GlassDialogButtonRole.Destructive
                } else {
                    GlassDialogButtonRole.Primary
                },
            modifier = Modifier.weight(1f),
        ) {
            Text(text = confirmText, maxLines = 1)
        }
    }
}
