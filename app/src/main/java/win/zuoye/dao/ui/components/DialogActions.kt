package win.zuoye.dao.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import win.zuoye.dao.R

/** 尝试请求焦点；弹窗尚未挂载节点时静默忽略，避免崩溃。 */
internal fun FocusRequester.requestFocusSafely() {
    try {
        requestFocus()
    } catch (_: IllegalStateException) {}
}

/** 弹窗退场动画期间保留最后一次可见时的内容快照，避免关闭瞬间列表或文案闪烁。 */
@Composable
internal fun <T> rememberRetainedWhileHidden(visible: Boolean, value: T): T {
    var retained by remember { mutableStateOf(value) }
    LaunchedEffect(visible, value) { if (visible) retained = value }
    return if (visible) value else retained
}

@Composable
internal fun AffectedSchemesCard(
    schemeNames: ImmutableList<String>,
    destructive: Boolean,
    maxHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val containerColor =
        if (destructive) {
            MiuixTheme.colorScheme.errorContainer
        } else {
            MiuixTheme.colorScheme.tertiaryContainer
        }
    val contentColor =
        if (destructive) {
            MiuixTheme.colorScheme.error
        } else {
            MiuixTheme.colorScheme.primary
        }
    val titleColor = BasicComponentDefaults.titleColor(color = contentColor)
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(color = containerColor, contentColor = contentColor),
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .overScrollVertical()
                    .verticalScroll(rememberScrollState(), overscrollEffect = null),
        ) {
            schemeNames.forEachIndexed { index, schemeName ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    )
                }
                BasicComponent(
                    title = schemeName,
                    titleColor = titleColor,
                )
            }
        }
    }
}

@Composable
internal fun DialogActions(
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    active: Boolean = true,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassDialogButton(
            onClick = onDismiss,
            enabled = active,
            role = GlassDialogButtonRole.Normal,
            modifier = Modifier.weight(1f),
        ) {
            Text(text = stringResource(R.string.action_cancel), maxLines = 1)
        }
        GlassDialogButton(
            onClick = onConfirm,
            enabled = active && enabled,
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
