package win.zuoye.dao.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import win.zuoye.dao.R

/** 玻璃弹窗底部「取消 + 确定」按钮行；删除类操作把 [destructive] 置 true 使用错误色角色。 */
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
