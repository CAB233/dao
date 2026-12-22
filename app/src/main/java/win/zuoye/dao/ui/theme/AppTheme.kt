package win.zuoye.dao.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.theme.CouiTheme
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import win.zuoye.dao.data.ThemeMode
import win.zuoye.dao.data.UiStyle

val LocalUiStyle = staticCompositionLocalOf { UiStyle.MIUIX }

/** 紧凑屏/宽屏导航栏与居中弹窗断点。 */
internal val WideScreenBreakpoint = 600.dp

/** 首页单栏/双栏断点。 */
internal val TwoPaneBreakpoint = 720.dp

/** 宽屏单列正文最大宽度。 */
internal val ContentMaxWidth = 720.dp

/** 首页双栏右侧排班详情栏最大宽度。 */
internal val SummaryPaneMaxWidth = 420.dp

/** COUI-Kit 要求 Android 12（API 31）及以上设备；低版本始终保持 Miuix。 */
fun isCouiSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

fun resolveUiStyle(requested: UiStyle): UiStyle =
    if (requested == UiStyle.COUI && isCouiSupported()) UiStyle.COUI else UiStyle.MIUIX

@Composable
fun AppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    uiStyle: UiStyle = UiStyle.MIUIX,
    content: @Composable () -> Unit,
) {
    val effectiveStyle = resolveUiStyle(uiStyle)
    CompositionLocalProvider(LocalUiStyle provides effectiveStyle) {
        if (effectiveStyle == UiStyle.COUI) {
            val darkTheme =
                when (themeMode) {
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                }
            CouiThemeRoot(darkTheme = darkTheme, content = content)
        } else {
            val controller =
                remember(themeMode) {
                    ThemeController(
                        colorSchemeMode =
                            when (themeMode) {
                                ThemeMode.LIGHT -> ColorSchemeMode.Light
                                ThemeMode.DARK -> ColorSchemeMode.Dark
                                ThemeMode.SYSTEM -> ColorSchemeMode.System
                            },
                    )
                }
            MiuixTheme(controller = controller, content = content)
        }
    }
}

@Composable
private fun CouiThemeRoot(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    CouiTheme(darkTheme = darkTheme) {
        val pageBackground = CouiPageDefaults.themeColors().background
        ProvideCouiMenuBackdrop(isolateContent = false) { windowSource ->
            Box(Modifier.fillMaxSize().then(windowSource).background(pageBackground)) { content() }
        }
    }
}
