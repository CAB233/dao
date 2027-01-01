package win.zuoye.dao.ui.scheme

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.checkbox.Checkbox
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.Dialog
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.layout.Scaffold
import com.itos.coui.scroll.rememberCouiOverscrollEffect
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.LargeTopAppBar
import com.itos.coui.topappbar.TopAppBar
import win.zuoye.dao.R
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.defaultGroup
import win.zuoye.dao.ui.coui.CouiConfirmDialog
import win.zuoye.dao.ui.coui.CouiCornerFab
import win.zuoye.dao.ui.coui.CouiTopBarIconButton
import win.zuoye.dao.ui.coui.CouiTopBarTitle
import win.zuoye.dao.ui.coui.LocalCouiBottomBarHostsRightAction
import win.zuoye.dao.ui.coui.LocalCouiBottomBarPadding
import win.zuoye.dao.ui.coui.LocalCouiMainRightActions
import win.zuoye.dao.ui.coui.couiDialogPlacement
import win.zuoye.dao.ui.coui.couiErrorColor
import win.zuoye.dao.ui.coui.plusBottom
import win.zuoye.dao.ui.coui.rememberCouiDialogMaterial
import win.zuoye.dao.ui.theme.BindMainBarAction
import win.zuoye.dao.ui.theme.ContentMaxWidth

@Composable
internal fun CouiPlanEditScreen(
    doc: PlanDocument,
    controller: PlanEditController,
    onBack: () -> Unit,
    showBackButton: Boolean = true,
) {
    val density = LocalDensity.current
    val colors = CouiPageDefaults.themeColors()
    val errorColor = couiErrorColor()
    val scrollBehavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior {
        !controller.selecting
    }
    val overscrollEffect = rememberCouiOverscrollEffect()
    val bottomBarPadding = LocalCouiBottomBarPadding.current
    val bottomBarHostsRightAction = LocalCouiBottomBarHostsRightAction.current

    BindMainBarAction(
        action = LocalCouiMainRightActions.current?.planAdd,
        visible = controller.showAddAction,
        onClick = controller.onAddClick,
    )

    Scaffold(
        modifier =
            Modifier.fillMaxSize()
                .clipToBounds()
                .then(
                    if (!controller.selecting) {
                        Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                    } else {
                        Modifier
                    },
                ),
        containerColor = colors.background,
        topBar = {
            if (controller.selecting) {
                TopAppBar(
                    title = {
                        CouiTopBarTitle(
                            pluralStringResource(
                                R.plurals.plans_selected,
                                controller.selectedIds.size,
                                controller.selectedIds.size,
                            ),
                        )
                    },
                    navigationIcon = {
                        CouiTopBarIconButton(onClick = controller::exitSelection) {
                            CouiIcon(
                                imageVector = Lucide.X,
                                contentDescription =
                                    stringResource(R.string.action_close_selection),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    },
                    actions = {
                        val hasSelection = controller.hasSelection
                        CouiTopBarIconButton(
                            onClick = controller::duplicateSelected,
                            enabled = hasSelection,
                        ) {
                            CouiIcon(
                                imageVector = Lucide.Copy,
                                contentDescription = stringResource(R.string.action_copy),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        CouiTopBarIconButton(
                            onClick = controller::openDeleteSelected,
                            enabled = hasSelection,
                        ) {
                            CouiIcon(
                                imageVector = Lucide.Trash2,
                                contentDescription = stringResource(R.string.action_delete),
                                modifier = Modifier.size(22.dp),
                                tint = if (hasSelection) errorColor else colors.disabled,
                            )
                        }
                    },
                )
            } else {
                LargeTopAppBar(
                    title = { CouiTopBarTitle(stringResource(R.string.settings_plans)) },
                    navigationIcon = {
                        if (showBackButton) {
                            CouiTopBarIconButton(onClick = onBack) {
                                CouiIcon(
                                    imageVector = CouiIcons.Outlined.Back,
                                    contentDescription = stringResource(R.string.action_back),
                                    modifier = Modifier.size(CouiPageDefaults.iconSize),
                                )
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        floatingActionButton = {
            if (!bottomBarHostsRightAction) {
                CouiCornerFab(
                    visible = controller.showAddAction,
                    onClick = controller.onAddClick,
                ) {
                    CouiIcon(
                        imageVector = CouiIcons.Outlined.Add,
                        contentDescription = stringResource(R.string.action_add_plan),
                        modifier = Modifier.size(CouiPageDefaults.iconSize),
                    )
                }
            }
        },
    ) { insets ->
        val contentPadding =
            if (controller.selecting) {
                insets.plusBottom(bottomBarPadding)
            } else {
                remember(scrollBehavior.state, insets, density) {
                        scrollBehavior.state.contentPadding(insets, density)
                    }
                    .plusBottom(bottomBarPadding)
            }

        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                modifier =
                    Modifier.widthIn(max = ContentMaxWidth)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .consumeWindowInsets(insets),
                state = controller.listState,
                contentPadding = contentPadding,
                overscrollEffect = overscrollEffect,
            ) {
                item { Spacer(Modifier.height(8.dp)) }
                if (controller.sortedSchemes.isEmpty()) {
                    item {
                        Box(
                            modifier =
                                Modifier.fillParentMaxHeight(0.75f)
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.empty_plans),
                                kind = CouiTextKind.ItemSummary,
                                color = colors.summary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                items(controller.sortedSchemes, key = { it.id }) { scheme ->
                    CouiSchemeCard(
                        scheme = scheme,
                        active = scheme.id == doc.activeSchemeId,
                        selecting = controller.selecting,
                        selected = scheme.id in controller.selectedIds,
                        onClick = { controller.openScheme(scheme) },
                        onLongPress = { controller.enterSelection(scheme.id) },
                        onToggleActive = { checked -> controller.toggleActive(scheme.id, checked) },
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    val dialogMaterial = rememberCouiDialogMaterial()
    Dialog(
        visible = controller.showAddMenu,
        onDismissRequest = { controller.showAddMenu = false },
        title = stringResource(R.string.add_plan_title),
        placement = couiDialogPlacement(),
        actionRows =
            listOf(
                listOf(
                    CouiDialogAction(
                        text = stringResource(R.string.create_manual),
                        onClick = controller::createManualScheme,
                        style = CouiButtonStyle.Secondary,
                    ),
                ),
                listOf(
                    CouiDialogAction(
                        text = stringResource(R.string.create_clipboard),
                        onClick = controller::importFromClipboard,
                        style = CouiButtonStyle.Secondary,
                    ),
                ),
                listOf(
                    CouiDialogAction(
                        text = stringResource(R.string.create_qr),
                        onClick = controller::importFromQr,
                        style = CouiButtonStyle.Secondary,
                    ),
                ),
                listOf(
                    CouiDialogAction(
                        text = stringResource(R.string.action_cancel),
                        onClick = { controller.showAddMenu = false },
                    ),
                ),
            ),
        material = dialogMaterial.material,
        backdrop = dialogMaterial.backdrop,
        content = {},
    )

    CouiConfirmDialog(
        visible = controller.showDeleteSelected,
        title =
            pluralStringResource(
                R.plurals.delete_selected_plans_title,
                controller.shownDeleteCount,
                controller.shownDeleteCount,
            ),
        message = stringResource(R.string.delete_irreversible),
        confirmText = stringResource(R.string.action_delete),
        destructive = true,
        onDismiss = { controller.showDeleteSelected = false },
        onConfirm = controller::confirmDeleteSelected,
    )
}

@Composable
private fun CouiSchemeCard(
    scheme: Scheme,
    active: Boolean,
    selecting: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    val nameColor = if (active) colors.title else colors.disabled
    val summaryColor = if (active) colors.summary else colors.disabled
    val defaultGroupName = scheme.defaultGroup()?.name ?: stringResource(R.string.status_not_set)
    val interactionSource = remember { MutableInteractionSource() }

    Group(colors = colors) {
        Item(
            modifier =
                Modifier.couiButtonFeedback(
                        dark = CouiTheme.isDark,
                        interactionSource = interactionSource,
                        enabled = true,
                        list = true,
                    )
                    .semantics {
                        if (selecting) {
                            toggleableState = ToggleableState(selected)
                        }
                    }
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = if (selecting) Role.Checkbox else Role.Button,
                        onClick = onClick,
                        onLongClick = if (!selecting) onLongPress else null,
                    ),
            icon =
                if (selecting) {
                    { Checkbox(checked = selected, enabled = true) }
                } else {
                    null
                },
            summary = {
                Text(
                    text = stringResource(R.string.current_default_group, defaultGroupName),
                    kind = CouiTextKind.ItemSummary,
                    color = summaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailing = {
                if (!selecting) {
                    Switch(
                        checked = active,
                        onCheckedChange = onToggleActive,
                    )
                }
            },
            contentPadding =
                PaddingValues(
                    horizontal = CouiPageDefaults.rowPadding,
                    vertical = CouiPageDefaults.rowPadding,
                ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = scheme.name,
                    kind = CouiTextKind.ItemTitle,
                    color = nameColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (active) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.plan_active),
                        kind = CouiTextKind.GroupFooter,
                        color = colors.accent,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
