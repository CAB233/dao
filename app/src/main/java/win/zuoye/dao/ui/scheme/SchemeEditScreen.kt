package win.zuoye.dao.ui.scheme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTextFieldDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import win.zuoye.dao.R
import win.zuoye.dao.data.IdSource
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.SchemeGroup
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.data.defaultGroup
import win.zuoye.dao.data.primaryAnchorEpochDay
import win.zuoye.dao.data.usedIds
import win.zuoye.dao.ui.components.CornerFab
import win.zuoye.dao.ui.components.DialogActions
import win.zuoye.dao.ui.components.TemplateEditorDialog
import win.zuoye.dao.ui.components.rememberFabVisible
import win.zuoye.dao.ui.theme.LocalPageBackdrop
import win.zuoye.dao.ui.theme.LocalUiStyle
import win.zuoye.dao.ui.theme.MiuixSymbolIcon
import win.zuoye.dao.ui.theme.optionalLayerBackdrop
import win.zuoye.dao.ui.theme.rememberPageLayerBackdrop

private val PICKER_ITEM_HEIGHT = 48.dp

@Composable
fun SchemeEditScreen(
    doc: PlanDocument,
    scheme: Scheme,
    autoFocusName: Boolean,
    onBack: () -> Unit,
    onSave: (PlanDocument) -> Unit,
    onDelete: () -> Unit,
    onboardingMode: Boolean = false,
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiSchemeEditScreen(
            doc = doc,
            scheme = scheme,
            autoFocusName = autoFocusName,
            onBack = onBack,
            onSave = onSave,
            onDelete = onDelete,
            onboardingMode = onboardingMode,
        )
        return
    }
    val resources = LocalResources.current
    val layoutDirection = LocalLayoutDirection.current
    val localBackdrop = rememberPageLayerBackdrop()
    val isNewScheme = remember(scheme.id) { doc.schemes.none { it.id == scheme.id } }
    val initialDraft =
        remember(scheme.id) {
            if (isNewScheme) doc.copy(schemes = doc.schemes.toPersistentList().adding(scheme))
            else doc
        }
    var draftDocument by remember(scheme.id) { mutableStateOf(initialDraft) }
    val draftScheme = draftDocument.schemes.first { it.id == scheme.id }

    var tabIndex by rememberSaveable(scheme.id) { mutableIntStateOf(0) }
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = onboardingMode,
        onBackCompleted = { if (tabIndex > 0) tabIndex-- else onBack() },
    )

    val dialogState = rememberSchemeEditDialogState(scheme)
    val nameState = remember(scheme.id) { TextFieldState(initialText = draftScheme.name) }
    val nameFocusRequester = remember { FocusRequester() }
    var nameFieldFocused by remember { mutableStateOf(false) }
    var nameFieldBounds by remember { mutableStateOf(Rect.Zero) }
    LaunchedEffect(scheme.id, autoFocusName) {
        if (autoFocusName) nameFocusRequester.requestFocus()
    }

    val contentScrollState = rememberScrollState()
    val fabVisible = rememberFabVisible { contentScrollState.value }
    val scrollBehavior = MiuixScrollBehavior()

    fun updateScheme(transform: (Scheme) -> Scheme) {
        draftDocument =
            draftDocument.copy(
                schemes =
                    draftDocument.schemes
                        .map { if (it.id == draftScheme.id) transform(it) else it }
                        .toImmutableList(),
            )
    }

    LaunchedEffect(nameState) {
        snapshotFlow { nameState.text.toString() }
            .collect { input ->
                updateScheme { current ->
                    if (current.name == input) current else current.copy(name = input)
                }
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
                            .map {
                                if (it.id == draftScheme.id) it.copy(name = normalizedName) else it
                            }
                            .toImmutableList(),
                )
            }
        onSave(savedDocument)
    }

    fun updateCycle(input: String) {
        val days = input.toIntOrNull()?.takeIf { it in 1..99 } ?: return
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
        val count = input.toIntOrNull()?.takeIf { it in 1..99 } ?: return
        updateScheme { current ->
            val existing = current.groups
            val newIds = IdSource(draftDocument.usedIds())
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

    fun saveGroup() {
        val index = dialogState.editingGroupIndex
        val name = dialogState.groupNameDraft.trim()
        if (index < 0 || name.isEmpty()) return
        updateScheme { current ->
            val next =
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
                    .toImmutableList()
            val defaultGroupId =
                next.firstOrNull { it.id == current.defaultGroupId }?.id ?: next.first().id
            current.copy(groups = next, defaultGroupId = defaultGroupId)
        }
        dialogState.showGroupEditor = false
    }

    fun saveTemplate(name: String, start: Int, end: Int, color: Int, isRest: Boolean) {
        val editing = dialogState.editingTemplate
        draftDocument =
            if (editing == null) {
                val newId = IdSource(draftDocument.usedIds()).nextId()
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

    val canContinueOnboarding =
        when (tabIndex) {
            0 -> draftDocument.templates.isNotEmpty()
            1 ->
                draftScheme.cycleDays in 1..99 &&
                    draftScheme.dayTemplateIds.size == draftScheme.cycleDays &&
                    draftScheme.dayTemplateIds.all { id ->
                        draftDocument.templates.any { it.id == id }
                    }
            else ->
                nameState.text.isNotBlank() &&
                    draftScheme.groups.isNotEmpty() &&
                    draftScheme.defaultGroup() != null
        }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        popupHost = {},
        topBar = {
            SchemeEditTopBar(
                onboardingMode = onboardingMode,
                canSave = nameState.text.isNotBlank(),
                backdrop = localBackdrop,
                scrollBehavior = scrollBehavior,
                onBack = onBack,
                onSave = ::saveAndExit,
            )
        },
        bottomBar = {
            if (onboardingMode) {
                SchemeEditOnboardingBar(
                    tabIndex = tabIndex,
                    canContinue = canContinueOnboarding,
                    onPrevious = { if (tabIndex > 0) tabIndex-- else onBack() },
                    onNext = { if (tabIndex < 2) tabIndex++ else saveAndExit() },
                )
            }
        },
        floatingActionButton = {
            if (tabIndex == 0) {
                CornerFab(
                    visible = fabVisible,
                    onClick = { dialogState.openTemplateEditor() },
                    backdrop = localBackdrop,
                ) {
                    MiuixSymbolIcon(
                        symbol = MiuixIcons.Symbol.Add,
                        contentDescription = stringResource(R.string.action_add_shift),
                        tint = MiuixTheme.colorScheme.onPrimary,
                    )
                }
            }
        },
        contentWindowInsets =
            WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { padding ->
        Box(
            Modifier.fillMaxSize()
                .optionalLayerBackdrop(localBackdrop)
                .imePadding()
                .clearFocusOnOutsideTap(
                    isFocused = { nameFieldFocused },
                    targetBounds = { nameFieldBounds },
                ),
        ) {
            Column(
                Modifier.widthIn(max = 760.dp)
                    .fillMaxSize()
                    .align(Alignment.TopCenter)
                    .padding(
                        start = padding.calculateStartPadding(layoutDirection),
                        top = padding.calculateTopPadding(),
                        end = padding.calculateEndPadding(layoutDirection),
                    )
                    .consumeWindowInsets(padding),
            ) {
                LabeledTextField(
                    state = nameState,
                    labelText = stringResource(R.string.plan_name),
                    modifier =
                        Modifier.fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 16.dp)
                            .focusRequester(nameFocusRequester)
                            .onFocusChanged { nameFieldFocused = it.isFocused }
                            .onGloballyPositioned { nameFieldBounds = it.boundsInWindow() },
                )

                if (!onboardingMode) {
                    val tabs =
                        listOf(
                            stringResource(R.string.plan_tab_templates),
                            stringResource(R.string.plan_tab_schedule),
                            stringResource(R.string.plan_tab_groups),
                        )
                    // 固定页签下方无内容穿过，传入 backdrop = null 避免采样外层 localBackdrop 导致自采样
                    GlassTabRow(
                        tabs = tabs,
                        selectedIndex = tabIndex,
                        onSelect = { tabIndex = it },
                        backdrop = null,
                        height = 50.dp,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))

                Column(
                    Modifier.weight(1f)
                        .fillMaxWidth()
                        .overScrollVertical()
                        .scrollEndHaptic()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .verticalScroll(contentScrollState, overscrollEffect = null),
                ) {
                    when (tabIndex) {
                        0 ->
                            TemplatesStep(
                                templates = draftDocument.templates,
                                onAdd = null,
                                title = null,
                                onEdit = { dialogState.openTemplateEditor(it) },
                                onDelete = { dialogState.openDeleteTemplate(it) },
                                showEditAction = false,
                                editHoldDown = {
                                    dialogState.showTemplateEditor &&
                                        dialogState.editingTemplate?.id == it.id
                                },
                                deleteHoldDown = { dialogState.deleteTemplate?.id == it.id },
                            )
                        1 ->
                            ScheduleSettingsTab(
                                doc = draftDocument,
                                scheme = draftScheme,
                                cycleHoldDown = dialogState.showCycleDialog,
                                onOpenCycle = {
                                    dialogState.openCycleDialog(draftScheme.cycleDays)
                                },
                                onPickDay = { dialogState.openPickDay(it) },
                                pickingDay = dialogState.pickingDay,
                            )
                        else ->
                            GroupSettingsTab(
                                groups = draftScheme.groups,
                                groupCountHoldDown = dialogState.showGroupCountDialog,
                                onOpenGroupCount = {
                                    dialogState.openGroupCountDialog(draftScheme.groups.size)
                                },
                                defaultGroup = draftScheme.defaultGroup(),
                                defaultGroupHoldDown = dialogState.showDefaultGroupDialog,
                                onOpenDefaultGroup = { dialogState.showDefaultGroupDialog = true },
                                editingGroupIndex = dialogState.editingGroupIndex,
                                groupEditorShown = dialogState.showGroupEditor,
                                onOpenGroup = { index ->
                                    draftScheme.groups.getOrNull(index)?.let {
                                        dialogState.openGroupEditor(index, it)
                                    }
                                },
                            )
                    }

                    if (!isNewScheme) {
                        Card(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(top = 4.dp, bottom = 12.dp),
                        ) {
                            BasicComponent(
                                title = stringResource(R.string.plan_delete),
                                summary = stringResource(R.string.delete_irreversible),
                                titleColor =
                                    BasicComponentDefaults.titleColor(
                                        color = MiuixTheme.colorScheme.error,
                                    ),
                                holdDownState = dialogState.showDeleteScheme,
                                onClick = { dialogState.showDeleteScheme = true },
                            )
                        }
                    }
                    Spacer(
                        Modifier.height(24.dp + padding.calculateBottomPadding()).let {
                            if (onboardingMode) it else it.navigationBarsPadding()
                        },
                    )
                }
            }
        }

        SchemeEditDialogs(
            draftDocument = draftDocument,
            draftScheme = draftScheme,
            state = dialogState,
            onUpdateCycle = ::updateCycle,
            onUpdateGroupCount = ::updateGroupCount,
            onSelectDefaultGroup = { groupId ->
                updateScheme { current ->
                    if (current.groups.none { it.id == groupId }) current
                    else current.copy(defaultGroupId = groupId)
                }
                dialogState.showDefaultGroupDialog = false
            },
            onSaveGroup = ::saveGroup,
            onSaveTemplate = ::saveTemplate,
            onPickDayTemplate = { day, templateId ->
                updateScheme { current ->
                    current.copy(
                        dayTemplateIds =
                            current.dayTemplateIds
                                .mapIndexed { index, id -> if (index == day) templateId else id }
                                .toImmutableList(),
                    )
                }
                dialogState.pickingDay = -1
            },
            onDeleteTemplate = { template ->
                draftDocument =
                    draftDocument.copy(
                        templates =
                            draftDocument.templates
                                .filterNot { it.id == template.id }
                                .toImmutableList(),
                    )
                dialogState.deleteTemplate = null
            },
            onDeleteScheme = {
                dialogState.showDeleteScheme = false
                onDelete()
            },
        )
    }
}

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

@Composable
internal fun Modifier.clearFocusOnOutsideTap(
    isFocused: () -> Boolean,
    targetBounds: () -> Rect,
): Modifier {
    val focusManager = LocalFocusManager.current
    var containerCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentIsFocused by rememberUpdatedState(isFocused)
    val currentTargetBounds by rememberUpdatedState(targetBounds)
    return onGloballyPositioned { containerCoordinates = it }
        .pointerInput(focusManager) {
            awaitEachGesture {
                val down =
                    awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                val windowPosition = containerCoordinates?.localToWindow(down.position)
                if (
                    currentIsFocused() &&
                        windowPosition != null &&
                        !currentTargetBounds().contains(windowPosition)
                ) {
                    focusManager.clearFocus()
                }
            }
        }
}

@Composable
private fun SchemeEditTopBar(
    onboardingMode: Boolean,
    canSave: Boolean,
    backdrop: Backdrop?,
    scrollBehavior: ScrollBehavior,
    onBack: () -> Unit,
    onSave: () -> Unit,
) {
    if (onboardingMode) {
        GlassTopAppBar(
            title = stringResource(R.string.onboarding_title),
            expandable = true,
            progressiveBlur = true,
            backdrop = backdrop,
            scrollBehavior = scrollBehavior,
        )
    } else {
        GlassTopAppBar(
            title = stringResource(R.string.plan_edit_title),
            expandable = false,
            progressiveBlur = true,
            backdrop = backdrop,
            scrollBehavior = scrollBehavior,
            navigationIcon = {
                GlassIconButton(onClick = onBack) {
                    MiuixSymbolIcon(
                        symbol = MiuixIcons.Symbol.Close1,
                        contentDescription = stringResource(R.string.action_cancel),
                        modifier = Modifier.size(28.dp),
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                }
            },
            actions = {
                GlassIconButton(
                    onClick = { if (canSave) onSave() },
                    modifier = Modifier.semantics { if (!canSave) disabled() },
                ) {
                    MiuixSymbolIcon(
                        symbol = MiuixIcons.Symbol.Ok,
                        contentDescription = stringResource(R.string.action_save),
                        modifier = Modifier.size(28.dp),
                        tint =
                            if (canSave) MiuixTheme.colorScheme.onSurface
                            else MiuixTheme.colorScheme.disabledOnSurface,
                    )
                }
            },
        )
    }
}

@Composable
private fun SchemeEditOnboardingBar(
    tabIndex: Int,
    canContinue: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextButton(
            text = stringResource(R.string.action_previous),
            onClick = onPrevious,
            modifier = Modifier.weight(1f),
        )
        Button(
            onClick = onNext,
            enabled = canContinue,
            colors = ButtonDefaults.buttonColorsPrimary(),
            modifier = Modifier.weight(1f),
        ) {
            Text(stringResource(if (tabIndex == 2) R.string.action_done else R.string.action_next))
        }
    }
}

@Composable
private fun SchemeEditDialogs(
    draftDocument: PlanDocument,
    draftScheme: Scheme,
    state: SchemeEditDialogState,
    onUpdateCycle: (String) -> Unit,
    onUpdateGroupCount: (String) -> Unit,
    onSelectDefaultGroup: (Long) -> Unit,
    onSaveGroup: () -> Unit,
    onSaveTemplate:
        (name: String, startMinute: Int, endMinute: Int, colorArgb: Int, isRest: Boolean) -> Unit,
    onPickDayTemplate: (day: Int, templateId: Long) -> Unit,
    onDeleteTemplate: (ShiftTemplate) -> Unit,
    onDeleteScheme: () -> Unit,
) {
    NumberInputDialog(
        show = state.showGroupCountDialog,
        title = stringResource(R.string.group_count),
        label = stringResource(R.string.group_count_label),
        value = state.groupCountDraft,
        onValueChange = { state.groupCountDraft = it },
        onDismiss = { state.showGroupCountDialog = false },
        onConfirm = {
            onUpdateGroupCount(state.groupCountDraft)
            state.showGroupCountDialog = false
        },
    )

    GroupEditorDialog(
        show = state.showGroupEditor,
        name = state.groupNameDraft,
        onNameChange = { state.groupNameDraft = it },
        anchorEpochDay = state.groupAnchorEpochDay,
        anchorHoldDown = state.showGroupAnchorDialog,
        onOpenAnchor = { state.showGroupAnchorDialog = true },
        onDismiss = { state.showGroupEditor = false },
        onConfirm = onSaveGroup,
    )

    DefaultGroupDialog(
        groups = draftScheme.groups,
        currentId = draftScheme.defaultGroup()?.id,
        show = state.showDefaultGroupDialog,
        onSelect = onSelectDefaultGroup,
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

    NumberInputDialog(
        show = state.showCycleDialog,
        title = stringResource(R.string.cycle_days),
        label = stringResource(R.string.cycle_days_label),
        value = state.cycleDraft,
        onValueChange = { state.cycleDraft = it },
        onDismiss = { state.showCycleDialog = false },
        onConfirm = {
            onUpdateCycle(state.cycleDraft)
            state.showCycleDialog = false
        },
    )

    TemplateEditorDialog(
        show = state.showTemplateEditor,
        existing = state.editingTemplate,
        usedColors = draftDocument.templates.map { it.colorArgb },
        onDismiss = { state.showTemplateEditor = false },
        onSave = onSaveTemplate,
    )

    if (state.shownPickDay >= 0) {
        val day = state.shownPickDay
        TemplatePickDialog(
            templates = draftDocument.templates,
            currentId = draftScheme.dayTemplateIds.getOrNull(day),
            show = state.pickingDay >= 0,
            onPick = { templateId -> onPickDayTemplate(day, templateId) },
            onDismiss = { state.pickingDay = -1 },
        )
    }

    state.shownDeleteTemplate?.let { template ->
        DeleteTemplateDialog(
            template = template,
            inUse = draftDocument.schemes.any { template.id in it.dayTemplateIds },
            show = state.deleteTemplate != null,
            onDismiss = { state.deleteTemplate = null },
            onConfirm = { onDeleteTemplate(template) },
        )
    }

    GlassDialog(
        show = state.showDeleteScheme,
        backdrop = LocalPageBackdrop.current,
        title = stringResource(R.string.delete_plan_title, draftScheme.name),
        summary = stringResource(R.string.delete_irreversible),
        onDismissRequest = { state.showDeleteScheme = false },
    ) {
        DialogActions(
            confirmText = stringResource(R.string.action_delete),
            destructive = true,
            onDismiss = { state.showDeleteScheme = false },
            onConfirm = onDeleteScheme,
        )
    }
}

@Composable
private fun GroupEditorDialog(
    show: Boolean,
    name: String,
    onNameChange: (String) -> Unit,
    anchorEpochDay: Long,
    anchorHoldDown: Boolean,
    onOpenAnchor: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val nameState = rememberTextFieldState(initialText = name)
    LaunchedEffect(show) {
        if (show && nameState.text.toString() != name) {
            nameState.setTextAndPlaceCursorAtEnd(name)
        }
    }
    LaunchedEffect(nameState) {
        snapshotFlow { nameState.text.toString() }.collect { onNameChange(it) }
    }
    val nameText = nameState.text.toString()

    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = stringResource(R.string.group_edit),
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth()) {
            GlassTextField(
                state = nameState,
                label = stringResource(R.string.group_name),
                lineLimits = TextFieldLineLimits.SingleLine,
                colors =
                    GlassTextFieldDefaults.textFieldColors(
                        backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
                    ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Card(Modifier.fillMaxWidth()) {
                ArrowPreference(
                    title = stringResource(R.string.group_anchor),
                    endActions = {
                        Text(
                            text = formatYmd(Ymd.fromEpochDay(anchorEpochDay)),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    },
                    holdDownState = anchorHoldDown,
                    onClick = onOpenAnchor,
                )
            }
            Spacer(Modifier.height(12.dp))
            DialogActions(
                confirmText = stringResource(R.string.action_confirm),
                enabled = nameText.isNotBlank(),
                onDismiss = onDismiss,
                onConfirm = {
                    onNameChange(nameText)
                    onConfirm()
                },
            )
        }
    }
}

@Composable
private fun LabeledTextField(
    state: TextFieldState,
    labelText: String,
    modifier: Modifier = Modifier,
) {
    BasicTextField(
        state = state,
        modifier = modifier,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle =
            MiuixTheme.textStyles.main.copy(
                color = MiuixTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
            ),
        cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
        decorator = { innerTextField ->
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .squircleBackground(
                            color = MiuixTheme.colorScheme.surfaceContainer,
                            cornerRadius = TextFieldDefaults.CornerRadius,
                        )
                        .padding(
                            horizontal = TextFieldDefaults.InsideMargin.width,
                            vertical = TextFieldDefaults.InsideMargin.height,
                        ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = labelText,
                    color = MiuixTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Start,
                )
                Box(Modifier.weight(1f), propagateMinConstraints = true) { innerTextField() }
            }
        },
    )
}

@Composable
private fun ScheduleSettingsTab(
    doc: PlanDocument,
    scheme: Scheme,
    cycleHoldDown: Boolean,
    onOpenCycle: () -> Unit,
    onPickDay: (Int) -> Unit,
    pickingDay: Int,
) {
    val templatesById = remember(doc.templates) { doc.templates.associateBy { it.id } }
    Column(Modifier.fillMaxWidth()) {
        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
            ArrowPreference(
                title = stringResource(R.string.cycle_days),
                endActions = {
                    Text(
                        text =
                            scheme.cycleDays
                                .takeIf { it in 1..99 }
                                ?.let { pluralStringResource(R.plurals.days_count, it, it) }
                                ?: stringResource(R.string.status_not_set),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                },
                holdDownState = cycleHoldDown,
                onClick = onOpenCycle,
            )
        }

        if (scheme.dayTemplateIds.isNotEmpty()) {
            Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
                scheme.dayTemplateIds.forEachIndexed { day, templateId ->
                    AssignmentRow(
                        day = day,
                        template = templatesById[templateId],
                        onClick = { onPickDay(day) },
                        holdDownState = pickingDay == day,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupSettingsTab(
    groups: ImmutableList<SchemeGroup>,
    groupCountHoldDown: Boolean,
    onOpenGroupCount: () -> Unit,
    defaultGroup: SchemeGroup?,
    defaultGroupHoldDown: Boolean,
    onOpenDefaultGroup: () -> Unit,
    editingGroupIndex: Int,
    groupEditorShown: Boolean,
    onOpenGroup: (Int) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
            ArrowPreference(
                title = stringResource(R.string.group_count),
                endActions = {
                    Text(
                        text =
                            groups.size
                                .takeIf { it in 1..99 }
                                ?.let { pluralStringResource(R.plurals.groups_count, it, it) }
                                ?: stringResource(R.string.status_not_set),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                },
                holdDownState = groupCountHoldDown,
                onClick = onOpenGroupCount,
            )
            ArrowPreference(
                title = stringResource(R.string.default_group),
                endActions = {
                    Text(
                        text = defaultGroup?.name ?: stringResource(R.string.status_not_set),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                },
                holdDownState = defaultGroupHoldDown,
                onClick = onOpenDefaultGroup,
            )
        }

        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
            groups.forEachIndexed { index, group ->
                ArrowPreference(
                    title = group.name,
                    endActions = {
                        Text(
                            text = formatYmd(Ymd.fromEpochDay(group.anchorEpochDay)),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    },
                    holdDownState = groupEditorShown && editingGroupIndex == index,
                    onClick = { onOpenGroup(index) },
                )
            }
        }
    }
}

@Composable
internal fun DefaultGroupDialog(
    groups: ImmutableList<SchemeGroup>,
    currentId: Long?,
    show: Boolean,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiDefaultGroupDialog(
            groups = groups,
            currentId = currentId,
            show = show,
            onSelect = onSelect,
            onDismiss = onDismiss,
        )
        return
    }
    // 退出动画期间保留上次展示的列表和选中项，避免内容闪空
    val lastGroups = remember { mutableStateOf(groups) }
    val lastCurrentId = remember { mutableStateOf(currentId) }
    val displayGroups = if (show) groups else lastGroups.value
    val displayCurrentId = if (show) currentId else lastCurrentId.value
    LaunchedEffect(show, groups, currentId) {
        if (show) {
            lastGroups.value = groups
            lastCurrentId.value = currentId
        }
    }

    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = stringResource(R.string.select_default_group),
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
            Card(
                modifier =
                    Modifier.fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                colors =
                    CardDefaults.defaultColors(
                        color = MiuixTheme.colorScheme.surfaceContainer,
                        contentColor = MiuixTheme.colorScheme.onSurface,
                    ),
            ) {
                displayGroups.forEach { group ->
                    val selected = group.id == displayCurrentId
                    Row(
                        modifier =
                            Modifier.fillMaxWidth()
                                .clickable(onClick = { onSelect(group.id) })
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = group.name,
                            style = MiuixTheme.textStyles.body1,
                            color =
                                if (selected) MiuixTheme.colorScheme.primary
                                else MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Spacer(Modifier.width(12.dp))
                            MiuixSymbolIcon(
                                symbol = MiuixIcons.Symbol.Ok,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MiuixTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            GlassDialogButton(
                onClick = onDismiss,
                role = GlassDialogButtonRole.Normal,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.action_cancel), maxLines = 1)
            }
        }
    }
}

/** 仅滚动月/日，年份沿用当前基准日期。 */
@Composable
internal fun AnchorDialog(
    anchor: Ymd,
    title: String? = null,
    show: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Ymd) -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiAnchorDialog(
            anchor = anchor,
            title = title,
            show = show,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
        )
        return
    }
    var month by remember(anchor) { mutableIntStateOf(anchor.month) }
    var day by remember(anchor) { mutableIntStateOf(anchor.day) }
    LaunchedEffect(show, anchor) {
        if (show) {
            month = anchor.month
            day = anchor.day
        }
    }
    val maxDay = Ymd.daysInMonth(anchor.year, month)

    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = title ?: stringResource(R.string.start_date),
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.month_label),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Text(
                    text = stringResource(R.string.day_label),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                NumberPicker(
                    value = month,
                    onValueChange = { month = it },
                    range = 1..12,
                    wrapAround = true,
                    label = { it.toString() },
                    itemHeight = PICKER_ITEM_HEIGHT,
                    modifier = Modifier.weight(1f),
                )
                NumberPicker(
                    value = day.coerceIn(1, maxDay),
                    onValueChange = { day = it },
                    range = 1..maxDay,
                    wrapAround = true,
                    label = { it.toString() },
                    itemHeight = PICKER_ITEM_HEIGHT,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
            DialogActions(
                confirmText = stringResource(R.string.action_confirm),
                onDismiss = onDismiss,
                onConfirm = { onConfirm(Ymd(anchor.year, month, day.coerceIn(1, maxDay))) },
            )
        }
    }
}

@Composable
private fun NumberInputDialog(
    show: Boolean,
    title: String,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val valueState = rememberTextFieldState(initialText = value)
    LaunchedEffect(show) {
        if (show && valueState.text.toString() != value) {
            valueState.setTextAndPlaceCursorAtEnd(value)
        }
    }
    LaunchedEffect(valueState) {
        snapshotFlow { valueState.text.toString() }.collect { onValueChange(it) }
    }
    val currentText = valueState.text.toString()

    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = title,
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth()) {
            GlassTextField(
                state = valueState,
                label = label,
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                inputTransformation = {
                    val original = asCharSequence().toString()
                    val filtered = original.filter { it.isDigit() }.take(2)
                    if (filtered != original) replace(0, length, filtered)
                },
                insideMargin = DpSize(TextFieldDefaults.InsideMargin.width, 26.dp),
                colors =
                    GlassTextFieldDefaults.textFieldColors(
                        backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
                    ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            DialogActions(
                confirmText = stringResource(R.string.action_confirm),
                enabled = currentText.toIntOrNull()?.let { it in 1..99 } == true,
                onDismiss = onDismiss,
                onConfirm = {
                    onValueChange(currentText)
                    onConfirm()
                },
            )
        }
    }
}
