package win.zuoye.dao.ui.share

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Share2
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.layout.Scaffold
import com.itos.coui.radiobutton.RadioButton
import com.itos.coui.scroll.rememberCouiOverscrollEffect
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.TopAppBar
import win.zuoye.dao.R
import win.zuoye.dao.ui.coui.CouiGroupPosition
import win.zuoye.dao.ui.coui.CouiLeadingIcon
import win.zuoye.dao.ui.coui.CouiNavigationItemRow
import win.zuoye.dao.ui.coui.CouiTopBarIconButton
import win.zuoye.dao.ui.coui.CouiTopBarTitle
import win.zuoye.dao.ui.coui.couiGroupPosition
import win.zuoye.dao.ui.coui.couiIconDividerIndent
import win.zuoye.dao.ui.coui.couiItemContentPadding
import win.zuoye.dao.ui.coui.couiItemMinHeight
import win.zuoye.dao.ui.theme.ContentMaxWidth

@Composable
internal fun CouiSharePlanScreen(
    isEmpty: Boolean,
    state: SharePlanState,
    onBack: () -> Unit,
    onSelectScheme: (Long) -> Unit,
    onCopyClipboard: () -> Unit,
    onSystemShare: () -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    val dark = CouiTheme.isDark
    val overscrollEffect = rememberCouiOverscrollEffect()
    val shareEnabled = state.shareText != null

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { CouiTopBarTitle(stringResource(R.string.share_title)) },
                navigationIcon = {
                    CouiTopBarIconButton(onClick = onBack) {
                        CouiIcon(
                            imageVector = CouiIcons.Outlined.Back,
                            contentDescription = stringResource(R.string.action_back),
                            modifier = Modifier.size(CouiPageDefaults.iconSize),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                modifier =
                    Modifier.widthIn(max = ContentMaxWidth)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .consumeWindowInsets(padding),
                contentPadding = padding,
                overscrollEffect = overscrollEffect,
            ) {
                if (isEmpty) {
                    item(key = "empty_spacer") { Spacer(Modifier.height(24.dp)) }
                    item(key = "empty_message") {
                        Text(
                            text = stringResource(R.string.share_empty),
                            modifier = Modifier.padding(horizontal = 24.dp),
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                        )
                    }
                } else {
                    item(key = "select_plan") {
                        Group(
                            title = stringResource(R.string.share_select_plan),
                            colors = colors,
                        ) {
                            Column(Modifier.selectableGroup()) {
                                state.sortedSchemes.forEachIndexed { index, scheme ->
                                    val selected = scheme.id == state.selectedScheme?.id
                                    val position =
                                        couiGroupPosition(index, state.sortedSchemes.size)
                                    val interactionSource = remember { MutableInteractionSource() }
                                    Item(
                                        modifier =
                                            Modifier.couiItemMinHeight(position)
                                                .couiButtonFeedback(
                                                    dark = dark,
                                                    interactionSource = interactionSource,
                                                    enabled = true,
                                                    list = true,
                                                )
                                                .selectable(
                                                    selected = selected,
                                                    interactionSource = interactionSource,
                                                    indication = null,
                                                    role = Role.RadioButton,
                                                    onClick = { onSelectScheme(scheme.id) },
                                                ),
                                        summary = {
                                            Text(
                                                text =
                                                    pluralStringResource(
                                                        R.plurals.cycle_summary,
                                                        scheme.cycleDays,
                                                        scheme.cycleDays,
                                                    ),
                                                kind = CouiTextKind.ItemSummary,
                                                color = colors.summary,
                                            )
                                        },
                                        trailing = { RadioButton(selected = selected) },
                                        contentPadding = couiItemContentPadding(position),
                                    ) {
                                        Text(
                                            text = scheme.name,
                                            kind = CouiTextKind.ItemTitle,
                                            color = colors.title,
                                        )
                                    }
                                    if (index < state.sortedSchemes.lastIndex) {
                                        Divider()
                                    }
                                }
                            }
                        }
                    }

                    item(key = "qr_code") {
                        Group(
                            title = stringResource(R.string.share_scan),
                            colors = colors,
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                when {
                                    state.payloadText == null -> {
                                        Text(
                                            text = stringResource(R.string.share_incomplete),
                                            kind = CouiTextKind.ItemSummary,
                                            color = colors.summary,
                                        )
                                    }
                                    state.qrCode != null -> {
                                        val qrShape = remember { CouiShape(16.dp) }
                                        Box(
                                            modifier =
                                                Modifier.fillMaxWidth(0.72f)
                                                    .aspectRatio(1f)
                                                    .clip(qrShape)
                                                    .background(Color.White, qrShape)
                                                    .padding(12.dp),
                                        ) {
                                            Image(
                                                bitmap = state.qrCode,
                                                contentDescription =
                                                    stringResource(R.string.qr_description),
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                    else -> {
                                        Text(
                                            text = stringResource(R.string.qr_too_large),
                                            kind = CouiTextKind.ItemSummary,
                                            color = colors.summary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "other_methods") {
                        Group(
                            title = stringResource(R.string.share_other_methods),
                            colors = colors,
                        ) {
                            CouiNavigationItemRow(
                                title = stringResource(R.string.copy_clipboard),
                                summary = stringResource(R.string.copy_clipboard_summary),
                                icon = {
                                    CouiLeadingIcon(
                                        Lucide.Copy,
                                        enabled = shareEnabled,
                                    )
                                },
                                enabled = shareEnabled,
                                onClick = onCopyClipboard,
                                position = CouiGroupPosition.First,
                            )
                            Divider(startIndent = couiIconDividerIndent)
                            CouiNavigationItemRow(
                                title = stringResource(R.string.system_share),
                                summary = stringResource(R.string.system_share_summary),
                                icon = {
                                    CouiLeadingIcon(
                                        Lucide.Share2,
                                        enabled = shareEnabled,
                                    )
                                },
                                enabled = shareEnabled,
                                onClick = onSystemShare,
                                position = CouiGroupPosition.Last,
                            )
                        }
                    }
                }

                item(key = "bottom_spacer") { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}
