package win.zuoye.dao.ui.scheme

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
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
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.checkbox.Checkbox
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.Dialog
import com.itos.coui.effect.couiButtonFeedback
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
import win.zuoye.dao.data.PlanShare
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.defaultGroup
import win.zuoye.dao.data.withoutSchemes
import win.zuoye.dao.share.clipboardText
import win.zuoye.dao.ui.components.rememberFabVisible
import win.zuoye.dao.ui.components.rememberPlanImportActions
import win.zuoye.dao.ui.coui.CouiConfirmDialog
import win.zuoye.dao.ui.coui.CouiCornerFab
import win.zuoye.dao.ui.coui.CouiIcon
import win.zuoye.dao.ui.coui.CouiTopBarIconButton
import win.zuoye.dao.ui.coui.CouiTopBarTitle
import win.zuoye.dao.ui.coui.LocalCouiBottomBarHostsRightAction
import win.zuoye.dao.ui.coui.LocalCouiBottomBarPadding
import win.zuoye.dao.ui.coui.LocalCouiMainRightActions
import win.zuoye.dao.ui.coui.couiDialogPlacement
import win.zuoye.dao.ui.coui.couiErrorColor
import win.zuoye.dao.ui.coui.plusBottom
import win.zuoye.dao.ui.coui.rememberCouiDialogMaterial

@Composable
internal fun CouiPlanEditScreen(
    doc: PlanDocument,
    onBack: () -> Unit,
    onMutate: (transform: (PlanDocument) -> PlanDocument) -> Unit,
    onImportPlan: (PlanShare) -> Unit,
    showBackButton: Boolean = true,
    backEnabled: Boolean = true,
    onSelectionChange: (Boolean) -> Unit = {},
    onEditScheme: (scheme: Scheme, autoFocusName: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val colors = CouiPageDefaults.themeColors()
    val errorColor = couiErrorColor()
    val defaultPlanName = stringResource(R.string.default_plan_name, doc.schemes.size + 1)
    val defaultGroupName = stringResource(R.string.default_group_name, 1)
    val activePlanRequired = stringResource(R.string.active_plan_required)
    val copySuffix = stringResource(R.string.plan_copy_suffix)
    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var showDeleteSelected by remember { mutableStateOf(false) }
    var shownDeleteCount by remember { mutableIntStateOf(0) }
    var showAddMenu by remember { mutableStateOf(false) }
    val scrollBehavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior { !selecting }
    val listState = rememberLazyListState()
    val overscrollEffect = rememberCouiOverscrollEffect()
    val fabVisible = rememberFabVisible {
        listState.firstVisibleItemIndex * 1_000_000 + listState.firstVisibleItemScrollOffset
    }
    val sortedSchemes = remember(doc.schemes) { doc.schemes.sortedByDescending { it.createdAt } }

    DisposableEffect(Unit) { onDispose { onSelectionChange(false) } }

    fun exitSelection() {
        selecting = false
        selectedIds = emptySet()
        onSelectionChange(false)
    }

    fun toggleSelection(id: Long) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    val planImport = rememberPlanImportActions { payload ->
        showAddMenu = false
        onImportPlan(payload)
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = backEnabled,
        onBackCompleted = { if (selecting) exitSelection() else onBack() },
    )

    val bottomBarPadding = LocalCouiBottomBarPadding.current
    val showAddAction = !selecting && fabVisible
    val onAddClick = remember { { showAddMenu = true } }
    val planAddAction = LocalCouiMainRightActions.current?.planAdd
    val bottomBarHostsRightAction = LocalCouiBottomBarHostsRightAction.current

    LaunchedEffect(planAddAction, showAddAction, onAddClick) {
        planAddAction?.let { controller ->
            controller.visible = showAddAction
            controller.onClick = onAddClick
        }
    }
    DisposableEffect(planAddAction) {
        onDispose {
            planAddAction?.let { controller ->
                controller.visible = false
                controller.onClick = {}
            }
        }
    }

    Scaffold(
        modifier =
            Modifier.fillMaxSize()
                .then(
                    if (!selecting) {
                        Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                    } else {
                        Modifier
                    },
                ),
        containerColor = colors.background,
        topBar = {
            if (selecting) {
                TopAppBar(
                    title = {
                        CouiTopBarTitle(
                            pluralStringResource(
                                R.plurals.plans_selected,
                                selectedIds.size,
                                selectedIds.size,
                            ),
                        )
                    },
                    navigationIcon = {
                        CouiTopBarIconButton(onClick = ::exitSelection) {
                            CouiIcon(
                                imageVector = Lucide.X,
                                contentDescription =
                                    stringResource(R.string.action_close_selection),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    },
                    actions = {
                        val hasSelection = selectedIds.isNotEmpty()
                        CouiTopBarIconButton(
                            onClick = {
                                val ids = selectedIds
                                onMutate { plan -> plan.duplicateSchemes(ids, copySuffix) }
                                exitSelection()
                            },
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
                            onClick = {
                                shownDeleteCount = selectedIds.size
                                showDeleteSelected = true
                            },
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
                                    modifier = Modifier.size(24.dp),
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
                    visible = showAddAction,
                    onClick = onAddClick,
                ) {
                    CouiIcon(
                        imageVector = CouiIcons.Outlined.Add,
                        contentDescription = stringResource(R.string.action_add_plan),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        },
    ) { insets ->
        val contentPadding =
            if (selecting) {
                insets.plusBottom(bottomBarPadding)
            } else {
                remember(scrollBehavior.state, insets, density) {
                        scrollBehavior.state.contentPadding(insets, density)
                    }
                    .plusBottom(bottomBarPadding)
            }

        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(insets),
            state = listState,
            contentPadding = contentPadding,
            overscrollEffect = overscrollEffect,
        ) {
            item { Spacer(Modifier.height(8.dp)) }
            if (sortedSchemes.isEmpty()) {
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
            items(sortedSchemes, key = { it.id }) { scheme ->
                CouiSchemeCard(
                    scheme = scheme,
                    active = scheme.id == doc.activeSchemeId,
                    selecting = selecting,
                    selected = scheme.id in selectedIds,
                    onEnter = {
                        if (selecting) toggleSelection(scheme.id) else onEditScheme(scheme, false)
                    },
                    onLongPress = {
                        selecting = true
                        selectedIds = selectedIds + scheme.id
                        onSelectionChange(true)
                    },
                    onToggleActive = { checked ->
                        if (checked) {
                            onMutate { plan -> plan.copy(activeSchemeId = scheme.id) }
                        } else {
                            Toast.makeText(context, activePlanRequired, Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }
            item { Spacer(Modifier.height(84.dp)) }
        }
    }

    val dialogMaterial = rememberCouiDialogMaterial()
    Dialog(
        visible = showAddMenu,
        onDismissRequest = { showAddMenu = false },
        title = stringResource(R.string.add_plan_title),
        placement = couiDialogPlacement(),
        actionRows =
            listOf(
                listOf(
                    CouiDialogAction(
                        text = stringResource(R.string.create_manual),
                        onClick = {
                            showAddMenu = false
                            onEditScheme(
                                doc.createDefaultScheme(defaultPlanName, defaultGroupName),
                                true,
                            )
                        },
                        style = CouiButtonStyle.Secondary,
                    ),
                ),
                listOf(
                    CouiDialogAction(
                        text = stringResource(R.string.create_clipboard),
                        onClick = { planImport.importText(context.clipboardText()) },
                        style = CouiButtonStyle.Secondary,
                    ),
                ),
                listOf(
                    CouiDialogAction(
                        text = stringResource(R.string.create_qr),
                        onClick = { planImport.scan() },
                        style = CouiButtonStyle.Secondary,
                    ),
                ),
                listOf(
                    CouiDialogAction(
                        text = stringResource(R.string.action_cancel),
                        onClick = { showAddMenu = false },
                        style = CouiButtonStyle.Primary,
                    ),
                ),
            ),
        material = dialogMaterial.material,
        backdrop = dialogMaterial.backdrop,
        content = {},
    )

    CouiConfirmDialog(
        visible = showDeleteSelected,
        title =
            pluralStringResource(
                R.plurals.delete_selected_plans_title,
                shownDeleteCount,
                shownDeleteCount,
            ),
        message = stringResource(R.string.delete_irreversible),
        confirmText = stringResource(R.string.action_delete),
        destructive = true,
        onDismiss = { showDeleteSelected = false },
        onConfirm = {
            // 先捕获选中集合，避免 exitSelection 清空后异步更新读空
            val ids = selectedIds
            showDeleteSelected = false
            onMutate { plan -> plan.withoutSchemes(ids) }
            exitSelection()
        },
    )
}

@Composable
private fun CouiSchemeCard(
    scheme: Scheme,
    active: Boolean,
    selecting: Boolean,
    selected: Boolean,
    onEnter: () -> Unit,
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
                        onClick = onEnter,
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
                    vertical = 16.dp,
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
