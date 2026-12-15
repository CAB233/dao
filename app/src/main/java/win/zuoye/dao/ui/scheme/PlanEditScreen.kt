package win.zuoye.dao.ui.scheme

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import java.util.Locale
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.Close
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Copy
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import win.zuoye.dao.R
import win.zuoye.dao.data.IdSource
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.PlanShare
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.SchemeGroup
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.data.defaultGroup
import win.zuoye.dao.data.usedIds
import win.zuoye.dao.data.withoutSchemes
import win.zuoye.dao.share.clipboardText
import win.zuoye.dao.ui.components.CornerFab
import win.zuoye.dao.ui.components.DialogActions
import win.zuoye.dao.ui.components.deviceCornerRadius
import win.zuoye.dao.ui.components.rememberFabVisible
import win.zuoye.dao.ui.components.rememberPlanImportActions
import win.zuoye.dao.ui.theme.LocalUiStyle

/** 未指派班次占位 id（Scheme.dayTemplateIds 不含 null）。 */
internal const val UNASSIGNED = 0L

internal fun formatYmd(ymd: Ymd): String =
    String.format(Locale.ROOT, "%d-%02d-%02d", ymd.year, ymd.month, ymd.day)

internal fun PlanDocument.createDefaultScheme(
    planName: String,
    groupName: String,
): Scheme {
    val now = System.currentTimeMillis()
    val newIds = IdSource(usedIds(), now)
    val schemeId = newIds.nextId()
    val groupId = newIds.nextId()
    return Scheme(
        id = schemeId,
        name = planName,
        cycleDays = 1,
        dayTemplateIds = persistentListOf(templates.firstOrNull()?.id ?: UNASSIGNED),
        createdAt = now,
        groups =
            persistentListOf(
                SchemeGroup(
                    id = groupId,
                    name = groupName,
                    anchorEpochDay = Ymd.today().epochDay,
                ),
            ),
        defaultGroupId = groupId,
    )
}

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
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiPlanEditScreen(
            doc = doc,
            onBack = onBack,
            onMutate = onMutate,
            onImportPlan = onImportPlan,
            showBackButton = showBackButton,
            backEnabled = backEnabled,
            onSelectionChange = onSelectionChange,
            onEditScheme = onEditScheme,
        )
        return
    }
    val context = LocalContext.current
    val defaultPlanName = stringResource(R.string.default_plan_name, doc.schemes.size + 1)
    val defaultGroupName = stringResource(R.string.default_group_name, 1)
    val activePlanRequired = stringResource(R.string.active_plan_required)
    val copySuffix = stringResource(R.string.plan_copy_suffix)
    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var showDeleteSelected by remember { mutableStateOf(false) }
    var shownDeleteCount by remember { mutableIntStateOf(0) }
    var showAddMenu by remember { mutableStateOf(false) }
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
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

    Scaffold(
        topBar = {
            TopAppBar(
                title =
                    if (selecting) {
                        pluralStringResource(
                            R.plurals.plans_selected,
                            selectedIds.size,
                            selectedIds.size,
                        )
                    } else {
                        stringResource(R.string.settings_plans)
                    },
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    if (selecting) {
                        IconButton(onClick = ::exitSelection) {
                            Icon(
                                MiuixIcons.Basic.Close,
                                contentDescription =
                                    stringResource(R.string.action_close_selection),
                            )
                        }
                    } else if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(
                                MiuixIcons.Regular.Back,
                                contentDescription = stringResource(R.string.action_back),
                            )
                        }
                    }
                },
                actions = {
                    if (selecting) {
                        IconButton(
                            onClick = {
                                val ids = selectedIds
                                onMutate { plan -> plan.duplicateSchemes(ids, copySuffix) }
                                exitSelection()
                            },
                            enabled = selectedIds.isNotEmpty(),
                        ) {
                            Icon(
                                MiuixIcons.Regular.Copy,
                                contentDescription = stringResource(R.string.action_copy),
                            )
                        }
                        IconButton(
                            onClick = {
                                shownDeleteCount = selectedIds.size
                                showDeleteSelected = true
                            },
                            enabled = selectedIds.isNotEmpty(),
                        ) {
                            Icon(
                                MiuixIcons.Regular.Delete,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = MiuixTheme.colorScheme.error,
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (!selecting) {
                CornerFab(visible = fabVisible, onClick = { showAddMenu = true }) {
                    Icon(
                        imageVector = MiuixIcons.Regular.Add,
                        contentDescription = stringResource(R.string.action_add_plan),
                        tint = MiuixTheme.colorScheme.onPrimary,
                    )
                }
            }
        },
        contentWindowInsets =
            WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize()
                .consumeWindowInsets(padding)
                .overScrollVertical()
                .scrollEndHaptic()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            state = listState,
            contentPadding = padding,
            overscrollEffect = null,
        ) {
            item { Spacer(Modifier.height(12.dp)) }
            if (sortedSchemes.isEmpty()) {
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
            items(sortedSchemes, key = { it.id }) { scheme ->
                SchemeCard(
                    scheme = scheme,
                    active = scheme.id == doc.activeSchemeId,
                    selecting = selecting,
                    selected = scheme.id in selectedIds,
                    onEnter = {
                        if (selecting) toggleSelection(scheme.id) else onEditScheme(scheme, false)
                    },
                    onToggleSelection = { toggleSelection(scheme.id) },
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
            item { Spacer(Modifier.height(24.dp).navigationBarsPadding()) }
        }

        OverlayDialog(
            cornerRadius = deviceCornerRadius(),
            show = showAddMenu,
            title = stringResource(R.string.add_plan_title),
            onDismissRequest = { showAddMenu = false },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    text = stringResource(R.string.create_manual),
                    onClick = {
                        showAddMenu = false
                        onEditScheme(
                            doc.createDefaultScheme(defaultPlanName, defaultGroupName),
                            true,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    text = stringResource(R.string.create_clipboard),
                    onClick = { planImport.importText(context.clipboardText()) },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    text = stringResource(R.string.create_qr),
                    onClick = { planImport.scan() },
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { showAddMenu = false },
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }

        OverlayDialog(
            cornerRadius = deviceCornerRadius(),
            show = showDeleteSelected,
            title =
                pluralStringResource(
                    R.plurals.delete_selected_plans_title,
                    shownDeleteCount,
                    shownDeleteCount,
                ),
            summary = stringResource(R.string.delete_irreversible),
            onDismissRequest = { showDeleteSelected = false },
        ) {
            DialogActions(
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
    }
}

internal fun PlanDocument.duplicateSchemes(ids: Set<Long>, copySuffix: String): PlanDocument {
    val newIds = IdSource(usedIds())
    val copies =
        schemes
            .filter { it.id in ids }
            .map { source ->
                val groupIds = source.groups.associate { it.id to newIds.nextId() }
                source.copy(
                    id = newIds.nextId(),
                    name = source.name + copySuffix,
                    // 连续复制多个方案时用递增时间戳拉开排序顺序
                    createdAt = newIds.nextId(),
                    groups =
                        source.groups
                            .map { group -> group.copy(id = groupIds.getValue(group.id)) }
                            .toImmutableList(),
                    defaultGroupId = groupIds[source.defaultGroupId] ?: source.defaultGroupId,
                )
            }
    return copy(schemes = (schemes + copies).toImmutableList())
}

@Composable
private fun SchemeCard(
    scheme: Scheme,
    active: Boolean,
    selecting: Boolean,
    selected: Boolean,
    onEnter: () -> Unit,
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
        onClick = { if (selecting) onToggleSelection() else onEnter() },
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
