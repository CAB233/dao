package win.zuoye.dao.share

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import win.zuoye.dao.R

/** 读取剪贴板第一段文本，供分享载荷导入。 */
internal fun Context.clipboardText(): String =
    (getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)
        ?.primaryClip
        ?.takeIf { it.itemCount > 0 }
        ?.getItemAt(0)
        ?.coerceToText(this)
        ?.toString()
        .orEmpty()

object ShareUtils {
    fun shareText(context: Context, subject: String, text: String) {
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
        val chooser = Intent.createChooser(intent, context.getString(R.string.share_chooser_title))
        if (!context.isActivityContext()) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}

private tailrec fun Context.isActivityContext(): Boolean =
    when (this) {
        is Activity -> true
        is ContextWrapper -> baseContext.isActivityContext()
        else -> false
    }
