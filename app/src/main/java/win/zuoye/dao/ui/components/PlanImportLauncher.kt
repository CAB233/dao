package win.zuoye.dao.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import win.zuoye.dao.R
import win.zuoye.dao.data.PlanShare
import win.zuoye.dao.data.PlanShareCodec
import win.zuoye.dao.ui.scan.ScanContract

@Immutable
internal class PlanImportActions(
    val importText: (String?) -> Unit,
    val scan: () -> Unit,
)

/** 剪贴板文本与扫码结果共用同一套分享载荷解码与失败提示。 */
@Composable
internal fun rememberPlanImportActions(onImport: (PlanShare) -> Unit): PlanImportActions {
    val context = LocalContext.current
    val unrecognized = stringResource(R.string.import_unrecognized)
    val latestOnImport by rememberUpdatedState(onImport)
    val importText =
        remember(context, unrecognized) {
            { text: String? ->
                val payload = text?.let(PlanShareCodec::decode)
                if (payload == null) {
                    Toast.makeText(context, unrecognized, Toast.LENGTH_SHORT).show()
                } else {
                    latestOnImport(payload)
                }
            }
        }
    val scanLauncher =
        rememberLauncherForActivityResult(ScanContract()) { result -> result?.let(importText) }
    return remember(importText, scanLauncher) {
        PlanImportActions(importText = importText, scan = { scanLauncher.launch(Unit) })
    }
}
