package win.zuoye.dao.ui.scheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import win.zuoye.dao.R
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.PlanShare
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.data.defaultGroup
import win.zuoye.dao.ui.components.CornerFab
import win.zuoye.dao.ui.components.DialogActions
import win.zuoye.dao.ui.theme.BindMainBarAction
import win.zuoye.dao.ui.theme.ContentMaxWidth
import win.zuoye.dao.ui.theme.LocalMainBottomBarHostsTrailingAction
import win.zuoye.dao.ui.theme.LocalMainBottomBarPadding
import win.zuoye.dao.ui.theme.LocalMainBottomBarTrailingActions
import win.zuoye.dao.ui.theme.LocalPageBackdrop
import win.zuoye.dao.ui.theme.LocalTopAppBarCenterObstructionStart
import win.zuoye.dao.ui.theme.LocalTopBarStartInset
import win.zuoye.dao.ui.theme.LocalUiStyle
import win.zuoye.dao.ui.theme.MiuixSymbolIcon
import win.zuoye.dao.ui.theme.optionalLayerBackdrop
import win.zuoye.dao.ui.theme.rememberPageLayerBackdrop
import win.zuoye.dao.ui.theme.topBarStartInset

/** 未指派班次占位 id（Scheme.dayTemplateIds 不含 null）。 */
internal const val UNASSIGNED = 0L

internal fun formatYmd(ymd: Ymd): String =
    String.format(Locale.ROOT, "%d-%02d-%02d", ymd.year, ymd.month, ymd.day)

@Composable
fun PlanEditScreen(
    doc: PlanDocument,
    onBack: () -> Unit,
    onMutate: (transform: (PlanDocument) -> PlanDocument) -> Unit,
    onImportPlan: (PlanShare) -> Unit,
    showBackButton: Boolean = true,
    backEnabled: Boolean = true,
    onSelectionChange: (Boolean) -> Unit = {},
    onEditScheme: (scheme: Scheme, autoFocusName: Boolean) -> Unit,
) {
    val controller =
        rememberPlanEditController(
            doc = doc,
            backEnabled = backEnabled,
            onBack = onBack,
            onMutate = onMutate,
            onImportPlan = onImportPlan,
            onSelectionChange = onSelectionChange,
            onEditScheme = onEditScheme,
        )

    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiPlanEditScreen(
            doc = doc,
            controller = controller,
            onBack = onBack,
            showBackButton = showBackButton,
        )
        return
    }

    val layoutDirection = LocalLayoutDirection.current
    val localBackdrop = rememberPageLayerBackdrop()
    val pageBackdrop = LocalPageBackdrop.current
    val bottomBarPadding = LocalMainBottomBarPadding.current
    val topBarStartInset = LocalTopBarStartInset.current
    val centerObstructionStart = LocalTopAppBarCenterObstructionStart.current
    val scrollBehavior = MiuixScrollBehavior()
    val bottomBarHostsTrailingAction = LocalMainBottomBarHostsTrailingAction.current

    BindMainBarAction(
        action = LocalMainBottomBarTrailingActions.current?.planAdd,
        visible = controller.showAddAction,
        onClick = controller.onAddClick,
    )

    Scaffold(
        popupHost = {},
        topBar = {
            GlassTopAppBar(
                title =
                    if (controller.selecting) {
                        pluralStringResource(
                            R.plurals.plans_selected,
                            controller.selectedIds.size,
                            controller.selectedIds.size,
                        )
                    } else {
                        stringResource(R.string.settings_plans)
                    },
                progressiveBlur = true,
                backdrop = localBackdrop,
                scrollBehavior = scrollBehavior,
                centerObstructionStart = centerObstructionStart,
                contentModifier = Modifier.topBarStartInset(topBarStartInset),
                navigationIcon = {
                    if (controller.selecting) {
                        GlassIconButton(onClick = controller::exitSelection) {
                            MiuixSymbolIcon(
                                symbol = MiuixIcons.Symbol.Close1,
                                contentDescription =
                                    stringResource(R.string.action_close_selection),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    } else if (showBackButton) {
                        GlassIconButton(onClick = onBack) {
                            MiuixSymbolIcon(
                                symbol = MiuixIcons.Symbol.Back,
                                contentDescription = stringResource(R.string.action_back),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                },
                actions = {
                    if (controller.selecting) {
                        val hasSelection = controller.hasSelection
                        GlassIconButton(
                            onClick = controller::duplicateSelected,
                            modifier = Modifier.semantics { if (!hasSelection) disabled() },
                        ) {
                            MiuixSymbolIcon(
                                symbol = MiuixIcons.Symbol.Copy,
                                contentDescription = stringResource(R.string.action_copy),
                                modifier = Modifier.size(28.dp),
                                tint =
                                    if (hasSelection) MiuixTheme.colorScheme.onSurface
                                    else MiuixTheme.colorScheme.disabledOnSurface,
                            )
                        }
                        GlassIconButton(
                            onClick = controller::openDeleteSelected,
                            modifier = Modifier.semantics { if (!hasSelection) disabled() },
                        ) {
                            MiuixSymbolIcon(
                                symbol = MiuixIcons.Symbol.Delete,
                                contentDescription = stringResource(R.string.action_delete),
                                modifier = Modifier.size(28.dp),
                                tint =
                                    if (hasSelection) MiuixTheme.colorScheme.error
                                    else MiuixTheme.colorScheme.disabledOnSurface,
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (!bottomBarHostsTrailingAction) {
                CornerFab(
                    visible = controller.showAddAction,
                    onClick = controller.onAddClick,
                    backdrop = localBackdrop,
                    extraBottomPadding = bottomBarPadding,
                ) {
                    MiuixSymbolIcon(
                        symbol = MiuixIcons.Symbol.Add,
                        contentDescription = stringResource(R.string.action_add_plan),
                        modifier = Modifier.size(28.dp),
                        tint = MiuixTheme.colorScheme.onPrimary,
                    )
                }
            }
        },
        contentWindowInsets =
            WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { padding ->
        Box(Modifier.fillMaxSize().optionalLayerBackdrop(localBackdrop)) {
            LazyColumn(
                Modifier.topBarStartInset(topBarStartInset)
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxSize()
                    .align(Alignment.TopCenter)
                    .consumeWindowInsets(padding)
                    .overScrollVertical()
                    .scrollEndHaptic()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                state = controller.listState,
                contentPadding =
                    PaddingValues(
                        start = padding.calculateStartPadding(layoutDirection),
                        top = padding.calculateTopPadding(),
                        end = padding.calculateEndPadding(layoutDirection),
                        bottom = padding.calculateBottomPadding() + bottomBarPadding,
                    ),
                overscrollEffect = null,
            ) {
                item { Spacer(Modifier.height(12.dp)) }
                if (controller.sortedSchemes.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillParentMaxHeight(0.8f).fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.empty_plans),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
                items(controller.sortedSchemes, key = { it.id }) { scheme ->
                    SchemeCard(
                        scheme = scheme,
                        active = scheme.id == doc.activeSchemeId,
                        selecting = controller.selecting,
                        selected = scheme.id in controller.selectedIds,
                        onClick = { controller.openScheme(scheme) },
                        onToggleSelection = { controller.toggleSelection(scheme.id) },
                        onLongPress = { controller.enterSelection(scheme.id) },
                        onToggleActive = { checked -> controller.toggleActive(scheme.id, checked) },
                    )
                }
                item { Spacer(Modifier.height(24.dp).navigationBarsPadding()) }
            }
        }

        GlassDialog(
            show = controller.showAddMenu,
            backdrop = pageBackdrop,
            title = stringResource(R.string.add_plan_title),
            onDismissRequest = { controller.showAddMenu = false },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassDialogButton(
                    onClick = controller::createManualScheme,
                    role = GlassDialogButtonRole.Normal,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.create_manual), maxLines = 1)
                }
                GlassDialogButton(
                    onClick = controller::importFromClipboard,
                    role = GlassDialogButtonRole.Normal,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.create_clipboard), maxLines = 1)
                }
                GlassDialogButton(
                    onClick = controller::importFromQr,
                    role = GlassDialogButtonRole.Normal,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.create_qr), maxLines = 1)
                }
                GlassDialogButton(
                    onClick = { controller.showAddMenu = false },
                    role = GlassDialogButtonRole.Primary,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.action_cancel), maxLines = 1)
                }
            }
        }

        GlassDialog(
            show = controller.showDeleteSelected,
            backdrop = pageBackdrop,
            title =
                pluralStringResource(
                    R.plurals.delete_selected_plans_title,
                    controller.shownDeleteCount,
                    controller.shownDeleteCount,
                ),
            summary = stringResource(R.string.delete_irreversible),
            onDismissRequest = { controller.showDeleteSelected = false },
        ) {
            DialogActions(
                confirmText = stringResource(R.string.action_delete),
                destructive = true,
                onDismiss = { controller.showDeleteSelected = false },
                onConfirm = controller::confirmDeleteSelected,
            )
        }
    }
}

@Composable
private fun SchemeCard(
    scheme: Scheme,
    active: Boolean,
    selecting: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onToggleSelection: () -> Unit,
    onLongPress: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
) {
    val nameColor =
        if (active) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.disabledOnSurface
    val summaryColor =
        if (active) {
            MiuixTheme.colorScheme.onSurfaceVariantSummary
        } else {
            MiuixTheme.colorScheme.disabledOnSurface
        }
    val defaultGroupName = scheme.defaultGroup()?.name ?: stringResource(R.string.status_not_set)

    Card(
        onClick = onClick,
        onLongPress = onLongPress,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 18.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = scheme.name,
                        style = MiuixTheme.textStyles.title4,
                        fontWeight = FontWeight.SemiBold,
                        color = nameColor,
                    )
                    if (active) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.plan_active),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.primary,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.current_default_group, defaultGroupName),
                    style = MiuixTheme.textStyles.body2,
                    color = summaryColor,
                )
            }
            if (!selecting) {
                Switch(checked = active, onCheckedChange = onToggleActive)
            } else {
                Checkbox(
                    state = if (selected) ToggleableState.On else ToggleableState.Off,
                    onClick = onToggleSelection,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
    }
}
