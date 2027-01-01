package win.zuoye.dao.ui.scheme

import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.GripVertical
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.Dialog
import com.itos.coui.dialog.SingleChoiceDialog
import com.itos.coui.icon.Icon as CouiIcon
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
import win.zuoye.dao.R
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.SchemeGroup
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.data.defaultGroup
import win.zuoye.dao.ui.components.rememberRetainedWhileHidden
import win.zuoye.dao.ui.coui.CouiConfirmDialog
import win.zuoye.dao.ui.coui.CouiCornerFab
import win.zuoye.dao.ui.coui.CouiGroupPosition
import win.zuoye.dao.ui.coui.CouiNavigationItemRow
import win.zuoye.dao.ui.coui.CouiTopBarIconButton
import win.zuoye.dao.ui.coui.CouiTopBarTitle
import win.zuoye.dao.ui.coui.couiDialogPlacement
import win.zuoye.dao.ui.coui.couiErrorColor
import win.zuoye.dao.ui.coui.couiGroupPosition
import win.zuoye.dao.ui.coui.couiIconDividerIndent
import win.zuoye.dao.ui.coui.rememberCouiDialogMaterial
import win.zuoye.dao.ui.theme.ContentMaxWidth

@Composable
internal fun CouiSchemeEditScreen(
    controller: SchemeEditController,
    onBack: () -> Unit,
    onboardingMode: Boolean = false,
) {
    val colors = CouiPageDefaults.themeColors()
    val layoutDirection = LocalLayoutDirection.current
    val overscrollEffect = rememberCouiOverscrollEffect()
    val dialogState = controller.dialogState
    val draftDocument = controller.draftDocument
    val draftScheme = controller.draftScheme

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
                    canSave = controller.canSave,
                    onBack = onBack,
                    onSave = controller::saveAndExit,
                )
            },
            bottomBar = {
                if (onboardingMode) {
                    CouiSchemeEditOnboardingBar(
                        tabIndex = controller.tabIndex,
                        canContinue = controller.canContinueOnboarding,
                        onPrevious = controller::previousOnboardingStep,
                        onNext = controller::nextOnboardingStep,
                    )
                }
            },
            floatingActionButton = {
                CouiCornerFab(
                    visible = controller.tabIndex == 0 && controller.fabVisible,
                    onClick = { dialogState.openTemplateEditor() },
                    extraBottomPadding = 0.dp,
                ) {
                    CouiIcon(
                        imageVector = CouiIcons.Outlined.Add,
                        contentDescription = stringResource(R.string.action_add_shift),
                        modifier = Modifier.size(CouiPageDefaults.iconSize),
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
                        isFocused = { controller.nameFieldFocused },
                        targetBounds = { controller.nameFieldBounds },
                    ),
            ) {
                Column(
                    Modifier.widthIn(max = ContentMaxWidth)
                        .fillMaxSize()
                        .align(Alignment.TopCenter),
                ) {
                    CouiLabeledNameRow(
                        state = controller.nameState,
                        labelText = stringResource(R.string.plan_name),
                        focusRequester = controller.nameFocusRequester,
                        onFocusChanged = { controller.nameFieldFocused = it },
                        onBoundsChanged = { controller.nameFieldBounds = it },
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
                            selectedIndex = controller.tabIndex,
                            onSelected = { controller.tabIndex = it },
                        )
                    }

                    Column(
                        Modifier.weight(1f)
                            .fillMaxWidth()
                            .onGloballyPositioned {
                                controller.contentViewportBounds = it.boundsInWindow()
                            }
                            .couiVerticalScroll(
                                state = controller.contentScrollState,
                                overscrollEffect = overscrollEffect,
                            ),
                    ) {
                        when (controller.tabIndex) {
                            0 ->
                                TemplatesStep(
                                    templates = draftDocument.templates,
                                    onEdit = { dialogState.openTemplateEditor(it) },
                                    onDelete = { dialogState.openDeleteTemplate(it) },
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
                                    scrollState = controller.contentScrollState,
                                    viewportBounds = controller.contentViewportBounds,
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
                                    onMoveGroup = controller::moveGroup,
                                )
                        }

                        if (!controller.isNewScheme) {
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

        CouiSchemeEditDialogs(controller = controller)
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
                value = cycleDaysText(scheme.cycleDays),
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
    scrollState: ScrollState,
    viewportBounds: Rect,
    groupCountHoldDown: Boolean,
    onOpenGroupCount: () -> Unit,
    defaultGroup: SchemeGroup?,
    defaultGroupHoldDown: Boolean,
    onOpenDefaultGroup: () -> Unit,
    editingGroupIndex: Int,
    groupEditorShown: Boolean,
    onOpenGroup: (Int) -> Unit,
    onMoveGroup: (Int, Int) -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    val canReorder = groups.size > 1
    val reorderState =
        rememberGroupReorderState(
            groups = groups,
            scrollState = scrollState,
            viewportBounds = viewportBounds,
            onMove = onMoveGroup,
        )

    Column(Modifier.fillMaxWidth()) {
        Group {
            CouiNavigationItemRow(
                title = stringResource(R.string.group_count),
                value = groupCountText(groups.size),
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
            Group(
                footer = if (canReorder) stringResource(R.string.group_reorder_hint) else null,
            ) {
                groups.forEachIndexed { index, group ->
                    key(group.id) {
                        val isElevated = reorderState.isElevated(group.id)
                        Column(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .groupReorderRow(
                                        state = reorderState,
                                        groupId = group.id,
                                        index = index,
                                        groupCount = groups.size,
                                        enabled = canReorder,
                                        elevatedBackground = colors.card,
                                        elevatedShape = CouiPageDefaults.shape,
                                        onMove = onMoveGroup,
                                    ),
                        ) {
                            if (index > 0) {
                                Box(Modifier.alpha(if (isElevated) 0f else 1f)) {
                                    Divider(startIndent = couiIconDividerIndent)
                                }
                            }
                            CouiNavigationItemRow(
                                title = group.name,
                                value = formatYmd(Ymd.fromEpochDay(group.anchorEpochDay)),
                                icon =
                                    if (canReorder) {
                                        {
                                            Box(
                                                modifier = Modifier.size(CouiPageDefaults.iconSize),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                CouiIcon(
                                                    imageVector = Lucide.GripVertical,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp),
                                                    tint = colors.summary,
                                                )
                                            }
                                        }
                                    } else {
                                        null
                                    },
                                hoverLocked = groupEditorShown && editingGroupIndex == index,
                                position = couiGroupPosition(index, groups.size),
                                onClick = { onOpenGroup(index) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CouiSchemeEditDialogs(controller: SchemeEditController) {
    val state = controller.dialogState

    CouiNumberInputDialog(
        show = state.showGroupCountDialog,
        title = stringResource(R.string.group_count),
        label = stringResource(R.string.group_count_label),
        value = state.groupCountDraft,
        onValueChange = { state.groupCountDraft = it },
        onDismiss = { state.showGroupCountDialog = false },
        onConfirm = {
            controller.updateGroupCount(state.groupCountDraft)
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
        onConfirm = controller::saveGroup,
    )

    CouiNumberInputDialog(
        show = state.showCycleDialog,
        title = stringResource(R.string.cycle_days),
        label = stringResource(R.string.cycle_days_label),
        value = state.cycleDraft,
        onValueChange = { state.cycleDraft = it },
        onDismiss = { state.showCycleDialog = false },
        onConfirm = {
            controller.updateCycle(state.cycleDraft)
            state.showCycleDialog = false
        },
    )

    SharedSchemeEditDialogs(controller)

    CouiConfirmDialog(
        visible = state.showDeleteScheme,
        title = stringResource(R.string.delete_plan_title, controller.draftScheme.name),
        message = stringResource(R.string.delete_irreversible),
        confirmText = stringResource(R.string.action_delete),
        destructive = true,
        onDismiss = { state.showDeleteScheme = false },
        onConfirm = controller::confirmDeleteScheme,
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
            contentPadding =
                PaddingValues(
                    top = CouiTextFieldDefaults.titledContentPadding.calculateTopPadding(),
                    bottom = CouiTextFieldDefaults.titledContentPadding.calculateBottomPadding(),
                ),
            modifier =
                Modifier.fillMaxWidth().padding(horizontal = CouiDialogDefaults.contentPadding),
        )
        Group(
            modifier = Modifier.padding(bottom = CouiDialogDefaults.messageBottom),
            colors = insetGroupColors,
        ) {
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
                enabled = isValidPositiveTwoDigitCount(value),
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
            onValueChange = { input ->
                onValueChange(input.filter { it.isDigit() }.take(Scheme.MAX_COUNT_DIGITS))
            },
            title = label,
            placeholder = label,
            clearable = true,
            clearContentDescription = stringResource(R.string.action_clear),
            minLines = 1,
            maxLines = 1,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            contentPadding =
                PaddingValues(
                    top = CouiTextFieldDefaults.titledContentPadding.calculateTopPadding(),
                    bottom = CouiTextFieldDefaults.titledContentPadding.calculateBottomPadding(),
                ),
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = CouiDialogDefaults.contentPadding)
                    .padding(bottom = CouiDialogDefaults.messageBottom),
        )
    }
}

@Composable
internal fun CouiDefaultGroupDialog(
    groups: ImmutableList<SchemeGroup>,
    currentId: Long?,
    show: Boolean,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val displayGroups = rememberRetainedWhileHidden(show, groups)
    val displayCurrentId = rememberRetainedWhileHidden(show, currentId)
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

/** 仅滚动月/日两列，年份沿用现有基准日期。 */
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
