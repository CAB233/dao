package win.zuoye.dao.ui.scheme

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import win.zuoye.dao.R
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.PlanShare
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.SchemeGroup
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.data.idSource
import win.zuoye.dao.data.withoutSchemes
import win.zuoye.dao.share.clipboardText
import win.zuoye.dao.ui.components.PlanImportActions
import win.zuoye.dao.ui.components.rememberFabVisible
import win.zuoye.dao.ui.components.rememberPlanImportActions

@Stable
internal class PlanEditController(
    val listState: LazyListState,
    private val context: Context,
) {
    var selecting by mutableStateOf(false)
        private set

    var selectedIds by mutableStateOf(emptySet<Long>())
        private set

    var showDeleteSelected by mutableStateOf(false)
    var shownDeleteCount by mutableIntStateOf(0)
        private set

    var showAddMenu by mutableStateOf(false)

    var doc by mutableStateOf(PlanDocument())
    var sortedSchemes by mutableStateOf<List<Scheme>>(emptyList())
    var fabVisible by mutableStateOf(true)
    var defaultPlanName by mutableStateOf("")
    var defaultGroupName by mutableStateOf("")
    var activePlanRequired by mutableStateOf("")
    var copySuffix by mutableStateOf("")
    var onMutate: ((PlanDocument) -> PlanDocument) -> Unit = {}
    var onSelectionChange: (Boolean) -> Unit = {}
    var onEditScheme: (scheme: Scheme, autoFocusName: Boolean) -> Unit = { _, _ -> }
    lateinit var planImport: PlanImportActions

    val showAddAction: Boolean
        get() = !selecting && fabVisible

    val hasSelection: Boolean
        get() = selectedIds.isNotEmpty()

    val onAddClick: () -> Unit = { showAddMenu = true }

    fun enterSelection(id: Long) {
        selecting = true
        selectedIds = selectedIds + id
        onSelectionChange(true)
    }

    fun exitSelection() {
        selecting = false
        selectedIds = emptySet()
        onSelectionChange(false)
    }

    fun toggleSelection(id: Long) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    fun openScheme(scheme: Scheme) {
        if (selecting) toggleSelection(scheme.id) else onEditScheme(scheme, false)
    }

    fun duplicateSelected() {
        if (!hasSelection) return
        val ids = selectedIds
        val suffix = copySuffix
        onMutate { plan -> plan.duplicateSchemes(ids, suffix) }
        exitSelection()
    }

    fun openDeleteSelected() {
        if (!hasSelection) return
        shownDeleteCount = selectedIds.size
        showDeleteSelected = true
    }

    fun confirmDeleteSelected() {
        // 先捕获选中集合，避免 exitSelection 清空后异步更新读空
        val ids = selectedIds
        showDeleteSelected = false
        onMutate { plan -> plan.withoutSchemes(ids) }
        exitSelection()
    }

    fun toggleActive(schemeId: Long, checked: Boolean) {
        if (checked) {
            onMutate { plan -> plan.copy(activeSchemeId = schemeId) }
        } else {
            Toast.makeText(context, activePlanRequired, Toast.LENGTH_SHORT).show()
        }
    }

    fun createManualScheme() {
        showAddMenu = false
        onEditScheme(doc.createDefaultScheme(defaultPlanName, defaultGroupName), true)
    }

    fun importFromClipboard() {
        planImport.importText(context.clipboardText())
    }

    fun importFromQr() {
        planImport.scan()
    }
}

@Composable
internal fun rememberPlanEditController(
    doc: PlanDocument,
    backEnabled: Boolean,
    onBack: () -> Unit,
    onMutate: ((PlanDocument) -> PlanDocument) -> Unit,
    onImportPlan: (PlanShare) -> Unit,
    onSelectionChange: (Boolean) -> Unit,
    onEditScheme: (scheme: Scheme, autoFocusName: Boolean) -> Unit,
): PlanEditController {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val fabVisible = rememberFabVisible {
        listState.firstVisibleItemIndex * 1_000_000 + listState.firstVisibleItemScrollOffset
    }
    val sortedSchemes = remember(doc.schemes) { doc.schemes.sortedByDescending { it.createdAt } }
    val defaultPlanName = stringResource(R.string.default_plan_name, doc.schemes.size + 1)
    val defaultGroupName = stringResource(R.string.default_group_name, 1)
    val activePlanRequired = stringResource(R.string.active_plan_required)
    val copySuffix = stringResource(R.string.plan_copy_suffix)

    val controller = remember(listState, context) { PlanEditController(listState, context) }
    val planImport = rememberPlanImportActions { payload ->
        controller.showAddMenu = false
        onImportPlan(payload)
    }

    controller.doc = doc
    controller.sortedSchemes = sortedSchemes
    controller.fabVisible = fabVisible
    controller.defaultPlanName = defaultPlanName
    controller.defaultGroupName = defaultGroupName
    controller.activePlanRequired = activePlanRequired
    controller.copySuffix = copySuffix
    controller.onMutate = onMutate
    controller.onSelectionChange = onSelectionChange
    controller.onEditScheme = onEditScheme
    controller.planImport = planImport

    DisposableEffect(Unit) { onDispose { controller.onSelectionChange(false) } }

    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = backEnabled,
        onBackCompleted = { if (controller.selecting) controller.exitSelection() else onBack() },
    )

    return controller
}

internal fun PlanDocument.createDefaultScheme(
    planName: String,
    groupName: String,
): Scheme {
    val now = System.currentTimeMillis()
    val newIds = idSource(now)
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

internal fun PlanDocument.duplicateSchemes(ids: Set<Long>, copySuffix: String): PlanDocument {
    val newIds = idSource()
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
