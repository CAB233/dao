package win.zuoye.dao.update

import android.content.Context
import androidx.core.content.edit
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 应用内更新下载状态。 */
sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState

    data class Running(val progress: Int?) : UpdateDownloadState

    data class Succeeded(val apkPath: String) : UpdateDownloadState

    data object Failed : UpdateDownloadState
}

/** 维护下载状态与待安装的更新包路径（路径持久化以便冷启动恢复）。 */
object UpdateDownloadStore {
    private const val PREFS = "update_download"
    private const val KEY_APK_PATH = "apk_path"

    private val _state = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val state: StateFlow<UpdateDownloadState> = _state.asStateFlow()

    fun running(progress: Int?) {
        _state.value = UpdateDownloadState.Running(progress)
    }

    fun record(context: Context, apk: File) {
        prefs(context).edit { putString(KEY_APK_PATH, apk.absolutePath) }
        _state.value = UpdateDownloadState.Succeeded(apk.absolutePath)
    }

    fun failed() {
        _state.value = UpdateDownloadState.Failed
    }

    /** 取出尚未安装的更新包；文件不存在时清理记录。 */
    fun pending(context: Context): File? {
        val path = prefs(context).getString(KEY_APK_PATH, null) ?: return null
        val apk = File(path)
        if (!apk.exists()) {
            clear(context)
            return null
        }
        return apk
    }

    /** 空闲时从磁盘恢复待安装状态，避免覆盖正在进行的下载。 */
    fun restore(context: Context) {
        if (_state.value !is UpdateDownloadState.Idle) return
        pending(context)?.let { _state.value = UpdateDownloadState.Succeeded(it.absolutePath) }
    }

    fun clear(context: Context) {
        prefs(context).edit { remove(KEY_APK_PATH) }
        if (_state.value is UpdateDownloadState.Succeeded) {
            _state.value = UpdateDownloadState.Idle
        }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
