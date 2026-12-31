package win.zuoye.dao.ui.scheme

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.GripVertical
import com.composables.icons.lucide.Lucide
import kotlinx.collections.immutable.ImmutableList
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Close
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.rememberSquircleShape
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import win.zuoye.dao.R
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.SchemeGroup
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.data.defaultGroup
import win.zuoye.dao.ui.components.CornerFab
import win.zuoye.dao.ui.components.DialogActions
import win.zuoye.dao.ui.components.rememberRetainedWhileHidden
import win.zuoye.dao.ui.components.requestFocusSafely
import win.zuoye.dao.ui.theme.ContentMaxWidth
import win.zuoye.dao.ui.theme.LocalPageBackdrop
import win.zuoye.dao.ui.theme.LocalUiStyle
import win.zuoye.dao.ui.theme.MiuixSymbolIcon
import win.zuoye.dao.ui.theme.optionalLayerBackdrop
import win.zuoye.dao.ui.theme.rememberOverscrollTopBarSync
import win.zuoye.dao.ui.theme.rememberPageLayerBackdrop

private val SchemeCardModifier =
    Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)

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
    val controller =
        rememberSchemeEditController(
            doc = doc,
            scheme = scheme,
            autoFocusName = autoFocusName,
            onboardingMode = onboardingMode,
            onBack = onBack,
            onSave = onSave,
            onDelete = onDelete,
        )

    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiSchemeEditScreen(
            controller = controller,
            onBack = onBack,
            onboardingMode = onboardingMode,
        )
        return
    }

    val layoutDirection = LocalLayoutDirection.current
    val localBackdrop = rememberPageLayerBackdrop()
    var isReorderingGroups by remember { mutableStateOf(false) }
    val scrollBehavior = MiuixScrollBehavior(canScroll = { !isReorderingGroups })
    val onOverscroll = rememberOverscrollTopBarSync(scrollBehavior)
    val dialogState = controller.dialogState
    val draftDocument = controller.draftDocument
    val draftScheme = controller.draftScheme

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        popupHost = {},
        topBar = {
            SchemeEditTopBar(
                onboardingMode = onboardingMode,
                canSave = controller.canSave,
                isContentScrolled = controller.contentScrollState.value > 0,
                backdrop = localBackdrop,
                scrollBehavior = scrollBehavior,
                onBack = onBack,
                onSave = controller::saveAndExit,
            )
        },
        bottomBar = {
            if (onboardingMode) {
                SchemeEditOnboardingBar(
                    tabIndex = controller.tabIndex,
                    canContinue = controller.canContinueOnboarding,
                    onPrevious = controller::previousOnboardingStep,
                    onNext = controller::nextOnboardingStep,
                )
            }
        },
        floatingActionButton = {
            if (controller.tabIndex == 0) {
                CornerFab(
                    visible = controller.fabVisible,
                    onClick = { dialogState.openTemplateEditor() },
                    backdrop = localBackdrop,
                ) {
                    MiuixSymbolIcon(
                        symbol = MiuixIcons.Symbol.Add,
                        contentDescription = stringResource(R.string.action_add_shift),
                        modifier = Modifier.size(28.dp),
                        tint = MiuixTheme.colorScheme.onPrimary,
                    )
                }
            }
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize()
                .optionalLayerBackdrop(localBackdrop)
                .imePadding()
                .clearFocusOnOutsideTap(
                    isFocused = { controller.nameFieldFocused },
                    targetBounds = { controller.nameFieldBounds },
                ),
        ) {
            Column(
                Modifier.widthIn(max = ContentMaxWidth)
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
                    state = controller.nameState,
                    labelText = stringResource(R.string.plan_name),
                    modifier =
                        Modifier.fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 16.dp)
                            .focusRequester(controller.nameFocusRequester)
                            .onFocusChanged { controller.nameFieldFocused = it.isFocused }
                            .onGloballyPositioned {
                                controller.nameFieldBounds = it.boundsInWindow()
                            },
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
                        selectedIndex = controller.tabIndex,
                        onSelect = { controller.tabIndex = it },
                        backdrop = null,
                        height = 50.dp,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))

                Column(
                    Modifier.weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned {
                            controller.contentViewportBounds = it.boundsInWindow()
                        }
                        .overScrollVertical(onOffsetChanged = onOverscroll)
                        .scrollEndHaptic()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .verticalScroll(controller.contentScrollState, overscrollEffect = null),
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
                                scrollState = controller.contentScrollState,
                                viewportBounds = controller.contentViewportBounds,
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
                                onMoveGroup = controller::moveGroup,
                                onReorderingChange = { isReorderingGroups = it },
                            )
                    }

                    if (!controller.isNewScheme) {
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
                    Spacer(Modifier.height(24.dp + padding.calculateBottomPadding()))
                }
            }
        }

        SchemeEditDialogs(controller = controller)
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
    isContentScrolled: Boolean,
    backdrop: Backdrop?,
    scrollBehavior: ScrollBehavior,
    onBack: () -> Unit,
    onSave: () -> Unit,
) {
    if (onboardingMode) {
        GlassTopAppBar(
            title = stringResource(R.string.onboarding_title),
            expandable = true,
            isContentScrolled = isContentScrolled,
            progressiveBlur = backdrop != null,
            backdrop = backdrop,
            scrollBehavior = scrollBehavior,
        )
    } else {
        GlassTopAppBar(
            title = stringResource(R.string.plan_edit_title),
            expandable = false,
            isContentScrolled = isContentScrolled,
            progressiveBlur = backdrop != null,
            backdrop = backdrop,
            scrollBehavior = scrollBehavior,
            navigationIcon = {
                GlassIconButton(onClick = onBack) {
                    MiuixSymbolIcon(
                        symbol = MiuixIcons.Symbol.Close,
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
private fun SchemeEditDialogs(controller: SchemeEditController) {
    val state = controller.dialogState

    NumberInputDialog(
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

    GroupEditorDialog(
        show = state.showGroupEditor,
        name = state.groupNameDraft,
        onNameChange = { state.groupNameDraft = it },
        anchorEpochDay = state.groupAnchorEpochDay,
        anchorHoldDown = state.showGroupAnchorDialog,
        onOpenAnchor = { state.showGroupAnchorDialog = true },
        onDismiss = { state.showGroupEditor = false },
        onConfirm = controller::saveGroup,
    )

    NumberInputDialog(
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

    GlassDialog(
        show = state.showDeleteScheme,
        backdrop = LocalPageBackdrop.current,
        title = stringResource(R.string.delete_plan_title, controller.draftScheme.name),
        summary = stringResource(R.string.delete_irreversible),
        onDismissRequest = { state.showDeleteScheme = false },
    ) {
        DialogActions(
            confirmText = stringResource(R.string.action_delete),
            active = state.showDeleteScheme,
            destructive = true,
            onDismiss = { state.showDeleteScheme = false },
            onConfirm = controller::confirmDeleteScheme,
        )
    }
}

@Composable
private fun rememberSyncedTextFieldState(
    show: Boolean,
    value: String,
    onValueChange: (String) -> Unit,
): TextFieldState {
    val state = rememberTextFieldState(initialText = value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    LaunchedEffect(show) {
        if (show && state.text.toString() != value) {
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { latestOnValueChange(it) }
    }
    return state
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
    val nameState = rememberSyncedTextFieldState(show, name, onNameChange)
    val nameText = nameState.text.toString()
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(show) {
        if (show) {
            focusRequester.requestFocusSafely()
        }
    }

    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = stringResource(R.string.group_edit),
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth()) {
            GlassTextField(
                state = nameState,
                readOnly = !show,
                label = stringResource(R.string.group_name),
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                ArrowPreference(
                    title = stringResource(R.string.group_anchor),
                    enabled = show,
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
                active = show,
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
        Card(SchemeCardModifier) {
            ArrowPreference(
                title = stringResource(R.string.cycle_days),
                endActions = {
                    Text(
                        text = cycleDaysText(scheme.cycleDays),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                },
                holdDownState = cycleHoldDown,
                onClick = onOpenCycle,
            )
        }

        if (scheme.dayTemplateIds.isNotEmpty()) {
            Card(SchemeCardModifier) {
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
    onReorderingChange: (Boolean) -> Unit,
) {
    val canReorder = groups.size > 1
    val reorderState =
        rememberGroupReorderState(
            groups = groups,
            scrollState = scrollState,
            viewportBounds = viewportBounds,
            onMove = onMoveGroup,
        )
    val isDragging = reorderState.draggingId != null
    LaunchedEffect(isDragging) { onReorderingChange(isDragging) }
    val elevatedBackground = MiuixTheme.colorScheme.surfaceContainerHigh
    val elevatedShape = rememberSquircleShape(RoundedCornerShape(12.dp))

    Column(Modifier.fillMaxWidth()) {
        Card(SchemeCardModifier) {
            ArrowPreference(
                title = stringResource(R.string.group_count),
                endActions = {
                    Text(
                        text = groupCountText(groups.size),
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

        Card(
            Modifier.fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = if (canReorder) 6.dp else 12.dp),
        ) {
            groups.forEachIndexed { index, group ->
                key(group.id) {
                    Box(
                        modifier =
                            Modifier.fillMaxWidth()
                                .groupReorderRow(
                                    state = reorderState,
                                    groupId = group.id,
                                    index = index,
                                    groupCount = groups.size,
                                    enabled = canReorder,
                                    elevatedBackground = elevatedBackground,
                                    elevatedShape = elevatedShape,
                                    onMove = onMoveGroup,
                                ),
                    ) {
                        ArrowPreference(
                            title = group.name,
                            startAction =
                                if (canReorder) {
                                    {
                                        Icon(
                                            imageVector = Lucide.GripVertical,
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = 6.dp).size(20.dp),
                                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                } else {
                                    null
                                },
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

        if (canReorder) {
            Text(
                text = stringResource(R.string.group_reorder_hint),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 28.dp).padding(bottom = 12.dp),
            )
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
    val displayGroups = rememberRetainedWhileHidden(show, groups)
    val displayCurrentId = rememberRetainedWhileHidden(show, currentId)

    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = stringResource(R.string.select_default_group),
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .weight(1f, fill = false)
                        .selectableGroup()
                        .overScrollVertical()
                        .verticalScroll(rememberScrollState(), overscrollEffect = null),
            ) {
                displayGroups.forEach { group ->
                    GlassDialogOptionRow(
                        text = group.name,
                        selected = group.id == displayCurrentId,
                        onClick = { if (show) onSelect(group.id) },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            GlassDialogButton(
                onClick = onDismiss,
                enabled = show,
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
    var month by rememberSaveable(anchor.epochDay) { mutableIntStateOf(anchor.month) }
    var day by rememberSaveable(anchor.epochDay) { mutableIntStateOf(anchor.day) }
    var wasShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(show, anchor.epochDay) {
        if (show && !wasShown) {
            month = anchor.month
            day = anchor.day
        }
        wasShown = show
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
                    modifier = Modifier.weight(1f),
                )
                NumberPicker(
                    value = day.coerceIn(1, maxDay),
                    onValueChange = { day = it },
                    range = 1..maxDay,
                    wrapAround = true,
                    label = { it.toString() },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
            DialogActions(
                confirmText = stringResource(R.string.action_confirm),
                active = show,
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
    val valueState = rememberSyncedTextFieldState(show, value, onValueChange)
    val currentText = valueState.text.toString()
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(show) {
        if (show) {
            focusRequester.requestFocusSafely()
        }
    }

    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = title,
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth()) {
            GlassTextField(
                state = valueState,
                readOnly = !show,
                label = label,
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                inputTransformation = {
                    val original = asCharSequence().toString()
                    val filtered = original.filter { it.isDigit() }.take(Scheme.MAX_COUNT_DIGITS)
                    if (filtered != original) replace(0, length, filtered)
                },
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
            Spacer(Modifier.height(12.dp))
            DialogActions(
                confirmText = stringResource(R.string.action_confirm),
                active = show,
                enabled = isValidPositiveTwoDigitCount(currentText),
                onDismiss = onDismiss,
                onConfirm = {
                    onValueChange(currentText)
                    onConfirm()
                },
            )
        }
    }
}
