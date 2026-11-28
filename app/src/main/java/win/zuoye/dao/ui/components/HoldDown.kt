package win.zuoye.dao.ui.components

// miuix-lint:allow HoldDownInteraction 仍在 miuix 0.9.4 公开提供，用于自定义 clickable 行的按住高亮
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import top.yukonga.miuix.kmp.interfaces.HoldDownInteraction

/** 为自定义 clickable 行同步 Miuix 按住高亮态；自带 holdDownState 参数的组件直接传参即可。 */
@Composable
internal fun rememberHoldDownSource(holdDownState: Boolean): MutableInteractionSource {
    val interactionSource = remember { MutableInteractionSource() }
    val active = remember { mutableStateOf<HoldDownInteraction.HoldDown?>(null) }

    LaunchedEffect(holdDownState, interactionSource) {
        suspend fun release() {
            active.value?.let { current ->
                interactionSource.emit(HoldDownInteraction.Release(current))
                active.value = null
            }
        }
        if (holdDownState) {
            release()
            val interaction = HoldDownInteraction.HoldDown()
            active.value = interaction
            interactionSource.emit(interaction)
        } else {
            release()
        }
    }

    // 节点离屏时释放未结束的按住态，避免高亮残留
    DisposableEffect(interactionSource) {
        onDispose {
            active.value?.let { current ->
                interactionSource.tryEmit(HoldDownInteraction.Release(current))
            }
            active.value = null
        }
    }
    return interactionSource
}
