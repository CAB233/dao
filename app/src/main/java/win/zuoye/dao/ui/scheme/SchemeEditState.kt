package win.zuoye.dao.ui.scheme

import android.content.res.Resources
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toPersistentList
import win.zuoye.dao.R
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.SchemeGroup
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.data.defaultGroup
import win.zuoye.dao.data.idSource
import win.zuoye.dao.data.primaryAnchorEpochDay
import win.zuoye.dao.ui.components.TemplateEditorDialog
import win.zuoye.dao.ui.components.rememberFabVisible

internal fun isValidPositiveTwoDigitCount(text: String): Boolean =
    text.toIntOrNull()?.let { it in Scheme.VALID_COUNT_RANGE } == true

@Composable
internal fun rememberAffectedOtherSchemes(
    doc: PlanDocument,
    currentSchemeId: Long,
): ImmutableMap<Long, ImmutableList<String>> {
    val unnamedPlan = stringResource(R.string.plan_unnamed)
    return remember(doc.templates, doc.schemes, currentSchemeId, unnamedPlan) {
        val otherSchemes =
            doc.schemes
                .filter { it.id != currentSchemeId }
                .map { scheme ->
                    scheme.name.trim().ifEmpty { unnamedPlan } to scheme.dayTemplateIds.toSet()
                }
        doc.templates
            .associate { template ->
                val otherNames =
                    otherSchemes
                        .filter { (_, ids) -> template.id in ids }
                        .map { (name, _) -> name }
                        .toImmutableList()
                template.id to otherNames
            }
            .toImmutableMap()
    }
}

@Composable
internal fun cycleDaysText(cycleDays: Int): String =
    cycleDays
        .takeIf { it in Scheme.VALID_COUNT_RANGE }
        ?.let { pluralStringResource(R.plurals.days_count, it, it) }
        ?: stringResource(R.string.status_not_set)

@Composable
internal fun groupCountText(count: Int): String =
    count
        .takeIf { it in Scheme.VALID_COUNT_RANGE }
        ?.let { pluralStringResource(R.plurals.groups_count, it, it) }
        ?: stringResource(R.string.status_not_set)

@Stable
internal class SchemeEditDialogState(
    cycleDraftState: MutableState<String>,
    groupCountDraftState: MutableState<String>,
    editingGroupIndexState: MutableIntState,
    groupNameDraftState: MutableState<String>,
    groupAnchorEpochDayState: MutableLongState,
) {
    var showCycleDialog by mutableStateOf(false)
    var cycleDraft by cycleDraftState
    var showGroupCountDialog by mutableStateOf(false)
    var groupCountDraft by groupCountDraftState
    var showDefaultGroupDialog by mutableStateOf(false)
    var showGroupEditor by mutableStateOf(false)
    var showGroupAnchorDialog by mutableStateOf(false)
    var editingGroupIndex by editingGroupIndexState
    var groupNameDraft by groupNameDraftState
    var groupAnchorEpochDay by groupAnchorEpochDayState
    var showTemplateEditor by mutableStateOf(false)
    var editingTemplate by mutableStateOf<ShiftTemplate?>(null)
    var deleteTemplate by mutableStateOf<ShiftTemplate?>(null)
    // 弹层关闭动画期间保留上次打开的数据，避免内容闪空
    var shownDeleteTemplate by mutableStateOf<ShiftTemplate?>(null)
    var showDeleteScheme by mutableStateOf(false)
    var pickingDay by mutableIntStateOf(-1)
    var shownPickDay by mutableIntStateOf(-1)

    fun openCycleDialog(currentDays: Int) {
        cycleDraft = currentDays.toString()
        showCycleDialog = true
    }

    fun openGroupCountDialog(currentCount: Int) {
        groupCountDraft = currentCount.toString()
        showGroupCountDialog = true
    }

    fun openGroupEditor(index: Int, group: SchemeGroup) {
        editingGroupIndex = index
        groupNameDraft = group.name
        groupAnchorEpochDay = group.anchorEpochDay
        showGroupEditor = true
    }

    fun openTemplateEditor(template: ShiftTemplate? = null) {
        editingTemplate = template
        showTemplateEditor = true
    }

    fun openPickDay(day: Int) {
        shownPickDay = day
        pickingDay = day
    }

    fun openDeleteTemplate(template: ShiftTemplate) {
        shownDeleteTemplate = template
        deleteTemplate = template
    }
}

@Composable
internal fun rememberSchemeEditDialogState(scheme: Scheme): SchemeEditDialogState {
    val cycleDraftState =
        rememberSaveable(scheme.id) { mutableStateOf(scheme.cycleDays.toString()) }
    val groupCountDraftState =
        rememberSaveable(scheme.id) { mutableStateOf(scheme.groups.size.toString()) }
    val editingGroupIndexState = rememberSaveable(scheme.id) { mutableIntStateOf(-1) }
    val groupNameDraftState = rememberSaveable(scheme.id) { mutableStateOf("") }
    val groupAnchorEpochDayState =
        rememberSaveable(scheme.id) {
            mutableLongStateOf(scheme.primaryAnchorEpochDay() ?: Ymd.today().epochDay)
        }
    return remember(scheme.id) {
        SchemeEditDialogState(
            cycleDraftState = cycleDraftState,
            groupCountDraftState = groupCountDraftState,
            editingGroupIndexState = editingGroupIndexState,
            groupNameDraftState = groupNameDraftState,
            groupAnchorEpochDayState = groupAnchorEpochDayState,
        )
    }
}

@Stable
internal class SchemeEditController(
    val schemeId: Long,
    val isNewScheme: Boolean,
    initialDraft: PlanDocument,
    tabIndexState: MutableIntState,
    val dialogState: SchemeEditDialogState,
    val nameState: TextFieldState,
    val nameFocusRequester: FocusRequester,
    val contentScrollState: ScrollState,
    var resources: Resources,
) {
    var draftDocument by mutableStateOf(initialDraft)
        private set

    var tabIndex by tabIndexState
    var nameFieldFocused by mutableStateOf(false)
    var nameFieldBounds by mutableStateOf(Rect.Zero)
    var contentViewportBounds by mutableStateOf(Rect.Zero)
    var fabVisible by mutableStateOf(true)
    var onBack: () -> Unit = {}
    var onSave: (PlanDocument) -> Unit = {}
    var onDelete: () -> Unit = {}

    val draftScheme: Scheme
        get() = draftDocument.schemes.first { it.id == schemeId }

    val canSave: Boolean
        get() = nameState.text.isNotBlank()

    val canContinueOnboarding: Boolean
        get() =
            when (tabIndex) {
                0 -> draftDocument.templates.isNotEmpty()
                1 ->
                    draftScheme.cycleDays in Scheme.VALID_COUNT_RANGE &&
                        draftScheme.dayTemplateIds.size == draftScheme.cycleDays &&
                        draftScheme.dayTemplateIds.all { id ->
                            draftDocument.templates.any { it.id == id }
                        }
                else ->
                    canSave && draftScheme.groups.isNotEmpty() && draftScheme.defaultGroup() != null
            }

    fun updateScheme(transform: (Scheme) -> Scheme) {
        draftDocument =
            draftDocument.copy(
                schemes =
                    draftDocument.schemes
                        .map { if (it.id == schemeId) transform(it) else it }
                        .toImmutableList(),
            )
    }

    fun syncName(input: String) {
        updateScheme { current ->
            if (current.name == input) current else current.copy(name = input)
        }
    }

    fun saveAndExit() {
        val normalizedName = nameState.text.toString().trim()
        if (normalizedName.isEmpty()) return
        val savedDocument =
            if (normalizedName == draftScheme.name) {
                draftDocument
            } else {
                draftDocument.copy(
                    schemes =
                        draftDocument.schemes
                            .map { if (it.id == schemeId) it.copy(name = normalizedName) else it }
                            .toImmutableList(),
                )
            }
        onSave(savedDocument)
    }

    fun previousOnboardingStep() {
        if (tabIndex > 0) tabIndex-- else onBack()
    }

    fun nextOnboardingStep() {
        if (tabIndex < 2) tabIndex++ else saveAndExit()
    }

    fun updateCycle(input: String) {
        val days = input.toIntOrNull()?.takeIf { it in Scheme.VALID_COUNT_RANGE } ?: return
        updateScheme { current ->
            current.copy(
                cycleDays = days,
                dayTemplateIds =
                    List(days) { index -> current.dayTemplateIds.getOrNull(index) ?: UNASSIGNED }
                        .toImmutableList(),
            )
        }
    }

    fun updateGroupCount(input: String) {
        val count = input.toIntOrNull()?.takeIf { it in Scheme.VALID_COUNT_RANGE } ?: return
        updateScheme { current ->
            val existing = current.groups
            val newIds = draftDocument.idSource()
            val next =
                List(count) { index ->
                        existing.getOrNull(index)
                            ?: SchemeGroup(
                                id = newIds.nextId(),
                                name = resources.getString(R.string.default_group_name, index + 1),
                                anchorEpochDay =
                                    existing.firstOrNull()?.anchorEpochDay ?: Ymd.today().epochDay,
                            )
                    }
                    .toImmutableList()
            val defaultGroupId =
                next.firstOrNull { it.id == current.defaultGroupId }?.id ?: next.first().id
            current.copy(groups = next, defaultGroupId = defaultGroupId)
        }
    }

    fun selectDefaultGroup(groupId: Long) {
        updateScheme { current ->
            if (current.groups.none { it.id == groupId }) current
            else current.copy(defaultGroupId = groupId)
        }
        dialogState.showDefaultGroupDialog = false
    }

    fun moveGroup(fromIndex: Int, toIndex: Int) {
        updateScheme { current ->
            val groups = current.groups
            if (
                fromIndex == toIndex || fromIndex !in groups.indices || toIndex !in groups.indices
            ) {
                return@updateScheme current
            }
            val reordered = groups.toMutableList()
            reordered.add(toIndex, reordered.removeAt(fromIndex))
            current.copy(groups = reordered.toImmutableList())
        }
    }

    fun saveGroup() {
        val index = dialogState.editingGroupIndex
        val name = dialogState.groupNameDraft.trim()
        if (index < 0 || name.isEmpty()) return
        updateScheme { current ->
            current.copy(
                groups =
                    current.groups
                        .mapIndexed { groupIndex, group ->
                            if (groupIndex == index) {
                                group.copy(
                                    name = name,
                                    anchorEpochDay = dialogState.groupAnchorEpochDay,
                                )
                            } else {
                                group
                            }
                        }
                        .toImmutableList(),
            )
        }
        dialogState.showGroupEditor = false
    }

    fun saveTemplate(name: String, start: Int, end: Int, color: Int, isRest: Boolean) {
        val editing = dialogState.editingTemplate
        draftDocument =
            if (editing == null) {
                val newId = draftDocument.idSource().nextId()
                draftDocument.copy(
                    templates =
                        draftDocument.templates
                            .toPersistentList()
                            .adding(
                                ShiftTemplate(
                                    id = newId,
                                    name = name,
                                    startMinute = start,
                                    endMinute = end,
                                    colorArgb = color,
                                    isRest = isRest,
                                ),
                            ),
                )
            } else {
                draftDocument.copy(
                    templates =
                        draftDocument.templates
                            .map {
                                if (it.id == editing.id) {
                                    it.copy(
                                        name = name,
                                        startMinute = start,
                                        endMinute = end,
                                        colorArgb = color,
                                        isRest = isRest,
                                    )
                                } else {
                                    it
                                }
                            }
                            .toImmutableList(),
                )
            }
        dialogState.showTemplateEditor = false
    }

    fun pickDayTemplate(day: Int, templateId: Long) {
        updateScheme { current ->
            current.copy(
                dayTemplateIds =
                    current.dayTemplateIds
                        .mapIndexed { index, id -> if (index == day) templateId else id }
                        .toImmutableList(),
            )
        }
        dialogState.pickingDay = -1
    }

    fun deleteTemplate(template: ShiftTemplate) {
        draftDocument =
            draftDocument.copy(
                templates =
                    draftDocument.templates.filterNot { it.id == template.id }.toImmutableList(),
            )
        dialogState.deleteTemplate = null
    }

    fun confirmDeleteScheme() {
        dialogState.showDeleteScheme = false
        onDelete()
    }
}

@Composable
internal fun rememberSchemeEditController(
    doc: PlanDocument,
    scheme: Scheme,
    autoFocusName: Boolean,
    onboardingMode: Boolean,
    onBack: () -> Unit,
    onSave: (PlanDocument) -> Unit,
    onDelete: () -> Unit,
): SchemeEditController {
    val resources = LocalResources.current
    val isNewScheme = remember(scheme.id) { doc.schemes.none { it.id == scheme.id } }
    val initialDraft =
        remember(scheme.id) {
            if (isNewScheme) doc.copy(schemes = doc.schemes.toPersistentList().adding(scheme))
            else doc
        }
    val tabIndexState = rememberSaveable(scheme.id) { mutableIntStateOf(0) }
    val dialogState = rememberSchemeEditDialogState(scheme)
    val nameState = remember(scheme.id) { TextFieldState(initialText = scheme.name) }
    val nameFocusRequester = remember { FocusRequester() }
    val contentScrollState = rememberScrollState()
    val fabVisible = rememberFabVisible { contentScrollState.value }

    val controller =
        remember(scheme.id) {
            SchemeEditController(
                schemeId = scheme.id,
                isNewScheme = isNewScheme,
                initialDraft = initialDraft,
                tabIndexState = tabIndexState,
                dialogState = dialogState,
                nameState = nameState,
                nameFocusRequester = nameFocusRequester,
                contentScrollState = contentScrollState,
                resources = resources,
            )
        }
    controller.resources = resources
    controller.fabVisible = fabVisible
    controller.onBack = onBack
    controller.onSave = onSave
    controller.onDelete = onDelete

    LaunchedEffect(scheme.id, autoFocusName) {
        if (autoFocusName) nameFocusRequester.requestFocus()
    }
    LaunchedEffect(nameState) {
        snapshotFlow { nameState.text.toString() }.collect(controller::syncName)
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = onboardingMode,
        onBackCompleted = controller::previousOnboardingStep,
    )

    return controller
}

@Composable
internal fun SharedSchemeEditDialogs(controller: SchemeEditController) {
    val state = controller.dialogState
    val draftDocument = controller.draftDocument
    val draftScheme = controller.draftScheme
    val affectedOtherSchemesByTemplate =
        rememberAffectedOtherSchemes(draftDocument, controller.schemeId)

    DefaultGroupDialog(
        groups = draftScheme.groups,
        currentId = draftScheme.defaultGroup()?.id,
        show = state.showDefaultGroupDialog,
        onSelect = controller::selectDefaultGroup,
        onDismiss = { state.showDefaultGroupDialog = false },
    )

    AnchorDialog(
        anchor = Ymd.fromEpochDay(state.groupAnchorEpochDay),
        title = stringResource(R.string.group_anchor),
        show = state.showGroupAnchorDialog,
        onDismiss = { state.showGroupAnchorDialog = false },
        onConfirm = { date ->
            state.groupAnchorEpochDay = date.epochDay
            state.showGroupAnchorDialog = false
        },
    )

    TemplateEditorDialog(
        show = state.showTemplateEditor,
        existing = state.editingTemplate,
        usedColors = draftDocument.templates.map { it.colorArgb },
        affectedOtherSchemes =
            state.editingTemplate?.let { affectedOtherSchemesByTemplate[it.id] }
                ?: persistentListOf(),
        onDismiss = { state.showTemplateEditor = false },
        onSave = controller::saveTemplate,
    )

    if (state.shownPickDay >= 0) {
        val day = state.shownPickDay
        TemplatePickDialog(
            templates = draftDocument.templates,
            currentId = draftScheme.dayTemplateIds.getOrNull(day),
            show = state.pickingDay >= 0,
            onPick = { templateId -> controller.pickDayTemplate(day, templateId) },
            onDismiss = { state.pickingDay = -1 },
        )
    }

    state.shownDeleteTemplate?.let { template ->
        DeleteTemplateDialog(
            template = template,
            otherSchemeNames = affectedOtherSchemesByTemplate[template.id] ?: persistentListOf(),
            show = state.deleteTemplate != null,
            onDismiss = { state.deleteTemplate = null },
            onConfirm = { controller.deleteTemplate(template) },
        )
    }
}
