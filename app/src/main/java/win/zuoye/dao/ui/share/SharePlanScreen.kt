package win.zuoye.dao.ui.share

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import win.zuoye.dao.R
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.PlanShareCodec
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.data.toShare
import win.zuoye.dao.share.ShareUtils
import win.zuoye.dao.share.encodeQrCode
import win.zuoye.dao.ui.theme.LocalUiStyle
import win.zuoye.dao.ui.theme.MiuixSymbolIcon
import win.zuoye.dao.ui.theme.optionalLayerBackdrop
import win.zuoye.dao.ui.theme.rememberPageLayerBackdrop

@Immutable
internal data class SharePlanState(
    val sortedSchemes: List<Scheme>,
    val selectedScheme: Scheme?,
    val payloadText: String?,
    val shareText: String?,
    val qrCode: ImageBitmap?,
)

@Composable
internal fun KeepFullScreenBrightness() {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    DisposableEffect(activity) {
        val window = activity?.window
        val previousBrightness = window?.attributes?.screenBrightness
        if (window != null) {
            window.attributes =
                window.attributes.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
                }
        }
        onDispose {
            if (window != null && previousBrightness != null) {
                window.attributes =
                    window.attributes.apply { screenBrightness = previousBrightness }
            }
        }
    }
}

@Composable
internal fun rememberSharePlanState(
    doc: PlanDocument,
    selectedSchemeId: Long?,
    shareSubject: String,
): SharePlanState {
    val selectedScheme =
        doc.schemes.firstOrNull { it.id == selectedSchemeId }
            ?: doc.activeScheme()
            ?: doc.schemes.firstOrNull()
    val sortedSchemes = remember(doc.schemes) { doc.schemes.sortedByDescending { it.createdAt } }
    val payload =
        remember(doc, selectedScheme?.id) {
            selectedScheme?.let { scheme -> doc.toShare(scheme.id) }
        }
    val payloadText =
        remember(payload) {
            payload?.let { runCatching { PlanShareCodec.encodePayload(it) }.getOrNull() }
        }
    val shareText =
        remember(payloadText, shareSubject) { payloadText?.let { "$shareSubject\n$it" } }
    val qrCode = remember(payloadText) { payloadText?.let(::encodeQrCode) }
    return remember(sortedSchemes, selectedScheme, payloadText, shareText, qrCode) {
        SharePlanState(
            sortedSchemes = sortedSchemes,
            selectedScheme = selectedScheme,
            payloadText = payloadText,
            shareText = shareText,
            qrCode = qrCode,
        )
    }
}

/** 分享配置：选择方案并生成二维码，或通过文本/系统分享导出。 */
@Composable
fun SharePlanScreen(
    doc: PlanDocument,
    onBack: () -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiSharePlanScreen(doc = doc, onBack = onBack)
        return
    }

    val context = LocalContext.current
    KeepFullScreenBrightness()
    val appName = stringResource(R.string.app_name)
    val copiedMessage = stringResource(R.string.copied_plan)
    val shareSubject = stringResource(R.string.share_subject, appName)
    var selectedSchemeId by rememberSaveable {
        mutableStateOf(doc.activeSchemeId ?: doc.schemes.firstOrNull()?.id)
    }
    val state = rememberSharePlanState(doc, selectedSchemeId, shareSubject)
    val selectedScheme = state.selectedScheme
    val sortedSchemes = state.sortedSchemes
    val payloadText = state.payloadText
    val shareText = state.shareText
    val qrCode = state.qrCode
    val scrollBehavior = MiuixScrollBehavior()
    val localBackdrop = rememberPageLayerBackdrop()
    Scaffold(
        popupHost = {},
        topBar = {
            GlassTopAppBar(
                title = stringResource(R.string.share_title),
                progressiveBlur = true,
                backdrop = localBackdrop,
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    GlassIconButton(onClick = onBack) {
                        MiuixSymbolIcon(
                            MiuixIcons.Symbol.Back,
                            contentDescription = stringResource(R.string.action_back),
                            modifier = Modifier.size(28.dp),
                        )
                    }
                },
            )
        },
        contentWindowInsets =
            WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { padding ->
        Box(Modifier.fillMaxSize().optionalLayerBackdrop(localBackdrop)) {
            LazyColumn(
                modifier =
                    Modifier.fillMaxSize()
                        .consumeWindowInsets(padding)
                        .overScrollVertical()
                        .scrollEndHaptic()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = padding,
                overscrollEffect = null,
            ) {
                if (doc.schemes.isEmpty()) {
                    item { Spacer(Modifier.height(24.dp)) }
                    item {
                        Text(
                            stringResource(R.string.share_empty),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                } else {
                    item { SmallTitle(text = stringResource(R.string.share_select_plan)) }
                    item {
                        Card(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            sortedSchemes.forEach { scheme ->
                                val selected = scheme.id == selectedScheme?.id
                                BasicComponent(
                                    title = scheme.name,
                                    summary =
                                        pluralStringResource(
                                            R.plurals.cycle_summary,
                                            scheme.cycleDays,
                                            scheme.cycleDays,
                                        ),
                                    endActions = {
                                        if (selected) {
                                            MiuixSymbolIcon(
                                                symbol = MiuixIcons.Symbol.Ok,
                                                contentDescription =
                                                    stringResource(R.string.selected_description),
                                                modifier = Modifier.size(20.dp),
                                                tint = MiuixTheme.colorScheme.primary,
                                            )
                                        }
                                    },
                                    onClick = { selectedSchemeId = scheme.id },
                                )
                            }
                        }
                    }
                    item { SmallTitle(text = stringResource(R.string.share_scan)) }
                    item {
                        Card(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                when {
                                    payloadText == null -> {
                                        Text(
                                            stringResource(R.string.share_incomplete),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                    qrCode != null -> {
                                        Box(
                                            Modifier.fillMaxWidth(0.72f)
                                                .aspectRatio(1f)
                                                .squircleSurface(
                                                    color = MiuixTheme.colorScheme.surface,
                                                    cornerRadius = 12.dp,
                                                )
                                                .padding(8.dp),
                                        ) {
                                            Image(
                                                bitmap = qrCode,
                                                contentDescription =
                                                    stringResource(R.string.qr_description),
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                    else -> {
                                        Text(
                                            stringResource(R.string.qr_too_large),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item { SmallTitle(text = stringResource(R.string.share_other_methods)) }
                    item {
                        Card(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            BasicComponent(
                                title = stringResource(R.string.copy_clipboard),
                                summary = stringResource(R.string.copy_clipboard_summary),
                                enabled = shareText != null,
                                onClick = {
                                    val text = shareText ?: return@BasicComponent
                                    context.copyToClipboard(text)
                                    Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT)
                                        .show()
                                },
                            )
                            BasicComponent(
                                title = stringResource(R.string.system_share),
                                summary = stringResource(R.string.system_share_summary),
                                enabled = shareText != null,
                                onClick = {
                                    val text = shareText ?: return@BasicComponent
                                    ShareUtils.shareText(
                                        context,
                                        shareSubject,
                                        text,
                                    )
                                },
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp).navigationBarsPadding()) }
            }
        }
    }
}

internal fun Context.copyToClipboard(text: String) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.share_clip_label), text))
}

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}
