package win.zuoye.dao.ui.scheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.Dialog
import com.itos.coui.dialog.SingleChoiceDialog
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Scaffold
import com.itos.coui.layout.rememberCouiImeInsets
import com.itos.coui.picker.CouiPickerDefaults
import com.itos.coui.picker.WheelPicker
import com.itos.coui.picker.couiPickerSelectionLines
import com.itos.coui.scroll.couiVerticalScroll
import com.itos.coui.scroll.rememberCouiOverscrollEffect
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.textfield.CouiTextFieldDefaults
import com.itos.coui.textfield.UnderlinedTextField
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.TopAppBar
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import win.zuoye.dao.R
import win.zuoye.dao.data.IdSource
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.SchemeGroup
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.data.defaultGroup
import win.zuoye.dao.data.usedIds
import win.zuoye.dao.ui.components.TemplateEditorDialog
import win.zuoye.dao.ui.components.rememberFabVisible
import win.zuoye.dao.ui.coui.CouiConfirmDialog
import win.zuoye.dao.ui.coui.CouiCornerFab
import win.zuoye.dao.ui.coui.CouiGroupPosition
import win.zuoye.dao.ui.coui.CouiIcon
import win.zuoye.dao.ui.coui.CouiNavigationItemRow
import win.zuoye.dao.ui.coui.CouiTopBarIconButton
import win.zuoye.dao.ui.coui.CouiTopBarTitle
import win.zuoye.dao.ui.coui.couiDialogPlacement
import win.zuoye.dao.ui.coui.couiErrorColor
import win.zuoye.dao.ui.coui.couiGroupPosition
import win.zuoye.dao.ui.coui.rememberCouiDialogMaterial

@Composable
internal fun CouiSchemeEditScreen(
    doc: PlanDocument,
    scheme: Scheme,
    autoFocusName: Boolean,
    onBack: () -> Unit,
    onSave: (PlanDocument) -> Unit,
    onDelete: () -> Unit,
    onboardingMode: Boolean = false,
) {
    val resources = LocalResources.current
    val colors = CouiPageDefaults.themeColors()
    val layoutDirection = LocalLayoutDirection.current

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
    val overscrollEffect = rememberCouiOverscrollEffect()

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

    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(rememberCouiImeInsets()),
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            topBar = {
                CouiSchemeEditTopBar(
                    onboardingMode = onboardingMode,
                    canSave = nameState.text.isNotBlank(),
                    onBack = onBack,
                    onSave = ::saveAndExit,
                )
            },
            bottomBar = {
                if (onboardingMode) {
                    CouiSchemeEditOnboardingBar(
                        tabIndex = tabIndex,
                        canContinue = canContinueOnboarding,
                        onPrevious = { if (tabIndex > 0) tabIndex-- else onBack() },
                        onNext = { if (tabIndex < 2) tabIndex++ else saveAndExit() },
                    )
                }
            },
            floatingActionButton = {
                CouiCornerFab(
                    visible = tabIndex == 0 && fabVisible,
                    onClick = { dialogState.openTemplateEditor() },
                    extraBottomPadding = 0.dp,
                ) {
                    CouiIcon(
                        imageVector = CouiIcons.Outlined.Add,
                        contentDescription = stringResource(R.string.action_add_shift),
                        modifier = Modifier.size(24.dp),
                    )
                }
            },
        ) { padding ->
            Box(
                Modifier.fillMaxSize()
                    .padding(
                        start = padding.calculateStartPadding(layoutDirection),
                        top = padding.calculateTopPadding(),
                        end = padding.calculateEndPadding(layoutDirection),
                    )
                    .consumeWindowInsets(padding)
                    .clearFocusOnOutsideTap(
                        isFocused = { nameFieldFocused },
                        targetBounds = { nameFieldBounds },
                    ),
            ) {
                Column(Modifier.widthIn(max = 760.dp).fillMaxSize().align(Alignment.TopCenter)) {
                    CouiLabeledNameRow(
                        state = nameState,
                        labelText = stringResource(R.string.plan_name),
                        focusRequester = nameFocusRequester,
                        onFocusChanged = { nameFieldFocused = it },
                        onBoundsChanged = { nameFieldBounds = it },
                    )

                    if (!onboardingMode) {
                        Spacer(Modifier.height(CouiPageDefaults.groupSpacing))
                        SegmentedControl(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .padding(horizontal = CouiPageDefaults.horizontalMargin),
                            labels =
                                listOf(
                                    stringResource(R.string.plan_tab_templates),
                                    stringResource(R.string.plan_tab_schedule),
                                    stringResource(R.string.plan_tab_groups),
                                ),
                            selectedIndex = tabIndex,
                            onSelected = { tabIndex = it },
                        )
                    }

                    Column(
                        Modifier.weight(1f)
                            .fillMaxWidth()
                            .couiVerticalScroll(
                                state = contentScrollState,
                                overscrollEffect = overscrollEffect,
                            ),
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
                                CouiScheduleSettingsTab(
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
                                CouiGroupSettingsTab(
                                    groups = draftScheme.groups,
                                    groupCountHoldDown = dialogState.showGroupCountDialog,
                                    onOpenGroupCount = {
                                        dialogState.openGroupCountDialog(draftScheme.groups.size)
                                    },
                                    defaultGroup = draftScheme.defaultGroup(),
                                    defaultGroupHoldDown = dialogState.showDefaultGroupDialog,
                                    onOpenDefaultGroup = {
                                        dialogState.showDefaultGroupDialog = true
                                    },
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
                            Group {
                                CouiNavigationItemRow(
                                    title = stringResource(R.string.plan_delete),
                                    summary = stringResource(R.string.delete_irreversible),
                                    titleColor = couiErrorColor(),
                                    showArrow = false,
                                    hoverLocked = dialogState.showDeleteScheme,
                                    onClick = { dialogState.showDeleteScheme = true },
                                )
                            }
                        }
                        Spacer(Modifier.height(padding.calculateBottomPadding() + 24.dp))
                    }
                }
            }
        }

        CouiSchemeEditDialogs(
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

@Composable
private fun CouiSchemeEditTopBar(
    onboardingMode: Boolean,
    canSave: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
) {
    if (onboardingMode) {
        TopAppBar(title = { CouiTopBarTitle(stringResource(R.string.onboarding_title)) })
    } else {
        TopAppBar(
            title = { CouiTopBarTitle(stringResource(R.string.plan_edit_title)) },
            navigationIcon = {
                CouiTopBarIconButton(onClick = onBack) {
                    CouiIcon(
                        imageVector = Lucide.X,
                        contentDescription = stringResource(R.string.action_cancel),
                        modifier = Modifier.size(22.dp),
                    )
                }
            },
            actions = {
                CouiTopBarIconButton(enabled = canSave, onClick = onSave) {
                    CouiIcon(
                        imageVector = Lucide.Check,
                        contentDescription = stringResource(R.string.action_save),
                        modifier = Modifier.size(22.dp),
                    )
                }
            },
        )
    }
}

@Composable
private fun CouiSchemeEditOnboardingBar(
    tabIndex: Int,
    canContinue: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .background(colors.background)
                .navigationBarsPadding()
                .padding(horizontal = CouiPageDefaults.horizontalMargin, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(
            modifier = Modifier.weight(1f),
            onClick = onPrevious,
            style = CouiButtonStyle.Secondary,
        ) {
            Text(
                text = stringResource(R.string.action_previous),
                kind = CouiTextKind.Button,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Button(
            modifier = Modifier.weight(1f),
            onClick = onNext,
            enabled = canContinue,
            style = CouiButtonStyle.Primary,
        ) {
            Text(
                text =
                    stringResource(
                        if (tabIndex == 2) R.string.action_done else R.string.action_next,
                    ),
                kind = CouiTextKind.Button,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CouiLabeledNameRow(
    state: TextFieldState,
    labelText: String,
    focusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    onBoundsChanged: (Rect) -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    Group(modifier = Modifier.onGloballyPositioned { onBoundsChanged(it.boundsInWindow()) }) {
        BasicTextField(
            state = state,
            modifier =
                Modifier.fillMaxWidth().focusRequester(focusRequester).onFocusChanged {
                    onFocusChanged(it.isFocused)
                },
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle =
                CouiTextFieldDefaults.textStyle()
                    .copy(color = colors.title, textAlign = TextAlign.End),
            cursorBrush = SolidColor(CouiTheme.colorScheme.accent),
            decorator = { innerTextField ->
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .defaultMinSize(minHeight = CouiPageDefaults.rowMinHeight)
                            .padding(
                                horizontal = CouiPageDefaults.rowPadding,
                                vertical = CouiPageDefaults.contentPadding,
                            ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = labelText,
                        kind = CouiTextKind.ItemTitle,
                        color = colors.title,
                    )
                    Box(Modifier.weight(1f), propagateMinConstraints = true) { innerTextField() }
                }
            },
        )
    }
}

@Composable
private fun CouiScheduleSettingsTab(
    doc: PlanDocument,
    scheme: Scheme,
    cycleHoldDown: Boolean,
    onOpenCycle: () -> Unit,
    onPickDay: (Int) -> Unit,
    pickingDay: Int,
) {
    val templatesById = remember(doc.templates) { doc.templates.associateBy { it.id } }
    Column(Modifier.fillMaxWidth()) {
        Group {
            CouiNavigationItemRow(
                title = stringResource(R.string.cycle_days),
                value =
                    scheme.cycleDays
                        .takeIf { it in 1..99 }
                        ?.let { pluralStringResource(R.plurals.days_count, it, it) }
                        ?: stringResource(R.string.status_not_set),
                hoverLocked = cycleHoldDown,
                onClick = onOpenCycle,
            )
        }

        if (scheme.dayTemplateIds.isNotEmpty()) {
            Group {
                scheme.dayTemplateIds.forEachIndexed { day, templateId ->
                    if (day > 0) Divider()
                    CouiAssignmentRow(
                        day = day,
                        template = templatesById[templateId],
                        onClick = { onPickDay(day) },
                        holdDownState = pickingDay == day,
                        position = couiGroupPosition(day, scheme.dayTemplateIds.size),
                    )
                }
            }
        }
    }
}

@Composable
private fun CouiGroupSettingsTab(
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
        Group {
            CouiNavigationItemRow(
                title = stringResource(R.string.group_count),
                value =
                    groups.size
                        .takeIf { it in 1..99 }
                        ?.let { pluralStringResource(R.plurals.groups_count, it, it) }
                        ?: stringResource(R.string.status_not_set),
                hoverLocked = groupCountHoldDown,
                position = CouiGroupPosition.First,
                onClick = onOpenGroupCount,
            )
            Divider()
            CouiNavigationItemRow(
                title = stringResource(R.string.default_group),
                value = defaultGroup?.name ?: stringResource(R.string.status_not_set),
                hoverLocked = defaultGroupHoldDown,
                position = CouiGroupPosition.Last,
                onClick = onOpenDefaultGroup,
            )
        }

        if (groups.isNotEmpty()) {
            Group {
                groups.forEachIndexed { index, group ->
                    if (index > 0) Divider()
                    CouiNavigationItemRow(
                        title = group.name,
                        value = formatYmd(Ymd.fromEpochDay(group.anchorEpochDay)),
                        hoverLocked = groupEditorShown && editingGroupIndex == index,
                        position = couiGroupPosition(index, groups.size),
                        onClick = { onOpenGroup(index) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CouiSchemeEditDialogs(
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
    CouiNumberInputDialog(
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

    CouiGroupEditorDialog(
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

    CouiNumberInputDialog(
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

    val shownDay = state.shownPickDay
    TemplatePickDialog(
        templates = draftDocument.templates,
        currentId = if (shownDay >= 0) draftScheme.dayTemplateIds.getOrNull(shownDay) else null,
        show = state.pickingDay >= 0,
        onPick = { templateId -> if (shownDay >= 0) onPickDayTemplate(shownDay, templateId) },
        onDismiss = { state.pickingDay = -1 },
    )

    val shownDeleteTemplate = state.shownDeleteTemplate
    val deleteInUse =
        shownDeleteTemplate != null &&
            draftDocument.schemes.any { shownDeleteTemplate.id in it.dayTemplateIds }
    CouiConfirmDialog(
        visible = state.deleteTemplate != null && shownDeleteTemplate != null,
        title =
            shownDeleteTemplate?.let { stringResource(R.string.delete_shift_title, it.name) }
                ?: stringResource(R.string.action_delete),
        message =
            stringResource(
                if (deleteInUse) R.string.delete_shift_in_use else R.string.delete_irreversible,
            ),
        confirmText = stringResource(R.string.action_delete),
        destructive = true,
        onDismiss = { state.deleteTemplate = null },
        onConfirm = { shownDeleteTemplate?.let(onDeleteTemplate) },
    )

    CouiConfirmDialog(
        visible = state.showDeleteScheme,
        title = stringResource(R.string.delete_plan_title, draftScheme.name),
        message = stringResource(R.string.delete_irreversible),
        confirmText = stringResource(R.string.action_delete),
        destructive = true,
        onDismiss = { state.showDeleteScheme = false },
        onConfirm = onDeleteScheme,
    )
}

@Composable
private fun CouiGroupEditorDialog(
    show: Boolean,
    name: String,
    onNameChange: (String) -> Unit,
    anchorEpochDay: Long,
    anchorHoldDown: Boolean,
    onOpenAnchor: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val dialogMaterial = rememberCouiDialogMaterial()
    val insetGroupColors =
        CouiPageDefaults.themeColors().copy(card = CouiTheme.colorScheme.container)

    Dialog(
        visible = show,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.group_edit),
        placement = couiDialogPlacement(),
        confirmAction =
            CouiDialogAction(
                text = stringResource(R.string.action_confirm),
                onClick = onConfirm,
                enabled = name.isNotBlank(),
                style = CouiButtonStyle.Primary,
            ),
        dismissAction =
            CouiDialogAction(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
            ),
        material = dialogMaterial.material,
        backdrop = dialogMaterial.backdrop,
    ) {
        UnderlinedTextField(
            value = name,
            onValueChange = onNameChange,
            title = stringResource(R.string.group_name),
            placeholder = stringResource(R.string.group_name),
            clearable = true,
            clearContentDescription = stringResource(R.string.action_clear),
            minLines = 1,
            maxLines = 1,
            contentPadding = PaddingValues(top = 10.dp, bottom = 11.dp),
            modifier =
                Modifier.fillMaxWidth().padding(horizontal = CouiDialogDefaults.contentPadding),
        )
        Group(colors = insetGroupColors) {
            CouiNavigationItemRow(
                title = stringResource(R.string.group_anchor),
                value = formatYmd(Ymd.fromEpochDay(anchorEpochDay)),
                hoverLocked = anchorHoldDown,
                onClick = onOpenAnchor,
            )
        }
    }
}

@Composable
private fun CouiNumberInputDialog(
    show: Boolean,
    title: String,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val dialogMaterial = rememberCouiDialogMaterial()
    Dialog(
        visible = show,
        onDismissRequest = onDismiss,
        title = title,
        placement = couiDialogPlacement(),
        confirmAction =
            CouiDialogAction(
                text = stringResource(R.string.action_confirm),
                onClick = onConfirm,
                enabled = value.toIntOrNull()?.let { it in 1..99 } == true,
                style = CouiButtonStyle.Primary,
            ),
        dismissAction =
            CouiDialogAction(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
            ),
        material = dialogMaterial.material,
        backdrop = dialogMaterial.backdrop,
    ) {
        UnderlinedTextField(
            value = value,
            onValueChange = { input -> onValueChange(input.filter { it.isDigit() }.take(2)) },
            title = label,
            placeholder = label,
            clearable = true,
            clearContentDescription = stringResource(R.string.action_clear),
            minLines = 1,
            maxLines = 1,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            contentPadding = PaddingValues(top = 10.dp, bottom = 11.dp),
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding)
                    .padding(bottom = 18.dp),
        )
    }
}

/** COUI 默认班组单选弹窗（仅显示班组名称与选中标记，退场期间保留内容快照）。 */
@Composable
internal fun CouiDefaultGroupDialog(
    groups: ImmutableList<SchemeGroup>,
    currentId: Long?,
    show: Boolean,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var snapshotGroups by remember { mutableStateOf(groups) }
    var snapshotCurrentId by remember { mutableStateOf(currentId) }
    LaunchedEffect(show, groups, currentId) {
        if (show) {
            snapshotGroups = groups
            snapshotCurrentId = currentId
        }
    }
    val displayGroups = if (show) groups else snapshotGroups
    val displayCurrentId = if (show) currentId else snapshotCurrentId
    val items =
        remember(displayGroups) {
            displayGroups.map { group -> CouiSingleChoiceItem(value = group.id, text = group.name) }
        }

    SingleChoiceDialog(
        visible = show && displayGroups.isNotEmpty(),
        title = stringResource(R.string.select_default_group),
        items = items,
        selectedValue = displayCurrentId,
        onItemSelected = onSelect,
        onDismissRequest = onDismiss,
        placement = couiDialogPlacement(),
        actionRows =
            listOf(
                listOf(
                    CouiDialogAction(
                        text = stringResource(R.string.action_cancel),
                        onClick = onDismiss,
                    ),
                ),
            ),
    )
}

/** COUI 基准日期弹窗：仅滚动月/日两列，年份沿用现有基准日期，表头固定不滚动。 */
@Composable
internal fun CouiAnchorDialog(
    anchor: Ymd,
    title: String? = null,
    show: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Ymd) -> Unit,
) {
    val dialogMaterial = rememberCouiDialogMaterial()
    val colors = CouiPageDefaults.themeColors()
    val monthLabel = stringResource(R.string.month_label)
    val dayLabel = stringResource(R.string.day_label)

    val yearState = remember { mutableIntStateOf(anchor.year) }
    val monthState = remember { mutableIntStateOf(anchor.month) }
    val dayState = remember { mutableIntStateOf(anchor.day) }
    LaunchedEffect(show, anchor) {
        if (show) {
            yearState.intValue = anchor.year
            monthState.intValue = anchor.month
            dayState.intValue = anchor.day
        }
    }
    val maxDay = Ymd.daysInMonth(yearState.intValue, monthState.intValue)

    Dialog(
        visible = show,
        onDismissRequest = onDismiss,
        title = title ?: stringResource(R.string.start_date),
        placement = couiDialogPlacement(),
        confirmAction =
            CouiDialogAction(
                text = stringResource(R.string.action_confirm),
                onClick = {
                    val safeDay = dayState.intValue.coerceIn(1, maxDay)
                    onConfirm(Ymd(yearState.intValue, monthState.intValue, safeDay))
                },
                style = CouiButtonStyle.Primary,
            ),
        dismissAction =
            CouiDialogAction(
                text = stringResource(R.string.action_cancel),
                onClick = onDismiss,
            ),
        material = dialogMaterial.material,
        backdrop = dialogMaterial.backdrop,
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth().padding(horizontal = CouiDialogDefaults.contentPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = monthLabel,
                modifier = Modifier.weight(1f),
                kind = CouiTextKind.ItemSummary,
                color = colors.summary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = dayLabel,
                modifier = Modifier.weight(1f),
                kind = CouiTextKind.ItemSummary,
                color = colors.summary,
                textAlign = TextAlign.Center,
            )
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(horizontal = CouiDialogDefaults.contentPadding)
                        .couiPickerSelectionLines(CouiTheme.colorScheme.outlineVariant)
                        .padding(vertical = CouiPickerDefaults.padding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WheelPicker(
                    modifier = Modifier.weight(1f),
                    value = monthState.intValue,
                    onValueChange = { nextMonth ->
                        monthState.intValue = nextMonth
                        val nextMaxDay = Ymd.daysInMonth(yearState.intValue, nextMonth)
                        if (dayState.intValue > nextMaxDay) {
                            dayState.intValue = nextMaxDay
                        }
                    },
                    valueRange = 1..12,
                    label = monthLabel,
                    wrap = true,
                    formatter = { it.toString() },
                )
                WheelPicker(
                    modifier = Modifier.weight(1f),
                    value = dayState.intValue.coerceIn(1, maxDay),
                    onValueChange = { nextDay -> dayState.intValue = nextDay },
                    valueRange = 1..maxDay,
                    label = dayLabel,
                    wrap = true,
                    formatter = { it.toString() },
                )
            }
        }
    }
}
