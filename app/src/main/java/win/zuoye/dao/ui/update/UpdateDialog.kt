package win.zuoye.dao.ui.update

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import win.zuoye.dao.R
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.ui.components.DialogActions
import win.zuoye.dao.ui.components.rememberRetainedWhileHidden
import win.zuoye.dao.ui.coui.CouiConfirmDialog
import win.zuoye.dao.ui.theme.LocalPageBackdrop
import win.zuoye.dao.ui.theme.LocalUiStyle
import win.zuoye.dao.update.UpdateInfo

@Composable
fun UpdateDialog(
    show: Boolean,
    update: UpdateInfo?,
    onDismiss: () -> Unit,
    onUpdate: () -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiConfirmDialog(
            visible = show && update != null,
            title = stringResource(R.string.update_available_title),
            message =
                update?.let { stringResource(R.string.update_available_message, it.versionName) },
            confirmText = stringResource(R.string.action_update),
            onDismiss = onDismiss,
            onConfirm = onUpdate,
        )
        return
    }
    val displayUpdate = rememberRetainedWhileHidden(show && update != null, update)
    GlassDialog(
        backdrop = LocalPageBackdrop.current,
        show = show && update != null,
        title = stringResource(R.string.update_available_title),
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth()) {
            if (displayUpdate != null) {
                Text(stringResource(R.string.update_available_message, displayUpdate.versionName))
                Spacer(Modifier.height(16.dp))
                DialogActions(
                    confirmText = stringResource(R.string.action_update),
                    active = show && update != null,
                    onDismiss = onDismiss,
                    onConfirm = onUpdate,
                )
            }
        }
    }
}

@Composable
fun UpdateInstallDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onInstall: () -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiConfirmDialog(
            visible = show,
            title = stringResource(R.string.update_install_confirm_title),
            message = stringResource(R.string.update_install_confirm_message),
            confirmText = stringResource(R.string.update_install_confirm_title),
            onDismiss = onDismiss,
            onConfirm = onInstall,
        )
        return
    }
    GlassDialog(
        backdrop = LocalPageBackdrop.current,
        show = show,
        title = stringResource(R.string.update_install_confirm_title),
        summary = stringResource(R.string.update_install_confirm_message),
        onDismissRequest = onDismiss,
    ) {
        DialogActions(
            confirmText = stringResource(R.string.update_install_confirm_title),
            active = show,
            onDismiss = onDismiss,
            onConfirm = onInstall,
        )
    }
}
