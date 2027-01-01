package win.zuoye.dao.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import top.yukonga.miuix.kmp.basic.ColorPalette
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import win.zuoye.dao.R
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.ui.ShiftPalette
import win.zuoye.dao.ui.theme.LocalPageBackdrop
import win.zuoye.dao.ui.theme.LocalUiStyle

internal const val DEFAULT_SHIFT_START_MINUTE = 8 * 60
internal const val DEFAULT_SHIFT_END_MINUTE = 15 * 60

internal fun formatTwoDigits(value: Int): String = String.format(Locale.ROOT, "%02d", value)

@Composable
internal fun formatShiftEndTime(startMinute: Int, endMinute: Int): String {
    val end = ShiftTemplate.format(endMinute)
    return if (endMinute <= startMinute) stringResource(R.string.shift_next_day, end) else end
}

@Composable
internal fun TemplateEditorDialog(
    show: Boolean,
    existing: ShiftTemplate?,
    usedColors: List<Int>,
    affectedOtherSchemes: ImmutableList<String> = persistentListOf(),
    onSave:
        (name: String, startMinute: Int, endMinute: Int, colorArgb: Int, isRest: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiTemplateEditorDialog(
            show = show,
            existing = existing,
            usedColors = usedColors,
            affectedOtherSchemes = affectedOtherSchemes,
            onSave = onSave,
            onDismiss = onDismiss,
        )
        return
    }
    val defaultRestName = stringResource(R.string.shift_rest)
    val displayIsEdit = rememberRetainedWhileHidden(show, existing != null)
    val displayAffectedOtherSchemes = rememberRetainedWhileHidden(show, affectedOtherSchemes)
    val nameFocusRequester = remember { FocusRequester() }

    val nameState = rememberTextFieldState(initialText = existing?.name ?: "")
    var startMinute by
        rememberSaveable(existing?.id) {
            mutableIntStateOf(existing?.startMinute ?: DEFAULT_SHIFT_START_MINUTE)
        }
    var endMinute by
        rememberSaveable(existing?.id) {
            mutableIntStateOf(existing?.endMinute ?: DEFAULT_SHIFT_END_MINUTE)
        }
    var color by
        rememberSaveable(existing?.id) {
            mutableIntStateOf(existing?.colorArgb ?: ShiftPalette.pickUnusedColor(usedColors))
        }
    var isRest by rememberSaveable(existing?.id) { mutableStateOf(existing?.isRest == true) }
    var editingEnd by rememberSaveable(existing?.id) { mutableStateOf(false) }
    var showTimeDialog by rememberSaveable(existing?.id) { mutableStateOf(false) }
    var showColorDialog by rememberSaveable(existing?.id) { mutableStateOf(false) }
    var wasShown by rememberSaveable { mutableStateOf(false) }

    // 常驻组合以保留退出动画；仅在从关闭重新打开时按现有值或默认新建态重置草稿（配置变更重建不覆盖草稿）
    LaunchedEffect(show, existing?.id) {
        if (show && !wasShown) {
            nameState.setTextAndPlaceCursorAtEnd(existing?.name ?: "")
            startMinute = existing?.startMinute ?: DEFAULT_SHIFT_START_MINUTE
            endMinute = existing?.endMinute ?: DEFAULT_SHIFT_END_MINUTE
            color = existing?.colorArgb ?: ShiftPalette.pickUnusedColor(usedColors)
            isRest = existing?.isRest == true
            editingEnd = false
            showTimeDialog = false
            showColorDialog = false
        }
        wasShown = show
        if (show) {
            nameFocusRequester.requestFocusSafely()
        }
    }

    val nameText = nameState.text.toString()

    val showAffectedSchemes = displayIsEdit && displayAffectedOtherSchemes.isNotEmpty()
    val summary =
        stringResource(
            if (showAffectedSchemes) R.string.shift_edit_affected_others
            else R.string.shift_editor_summary,
        )

    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        title =
            stringResource(
                if (displayIsEdit) R.string.shift_edit_title else R.string.shift_add_title,
            ),
        summary = summary,
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.heightIn(max = 500.dp)) {
            Column(
                Modifier.weight(1f, fill = false)
                    .overScrollVertical()
                    .verticalScroll(rememberScrollState(), overscrollEffect = null),
            ) {
                if (showAffectedSchemes) {
                    AffectedSchemesCard(
                        schemeNames = displayAffectedOtherSchemes,
                        destructive = false,
                        maxHeight = 124.dp,
                    )
                    Spacer(Modifier.height(12.dp))
                }
                GlassTextField(
                    state = nameState,
                    readOnly = !show,
                    label = stringResource(R.string.shift_name),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    trailingIcon = {
                        IconButton(
                            onClick = { if (show) showColorDialog = true },
                            enabled = show,
                        ) {
                            Box(
                                Modifier.size(24.dp)
                                    .background(ShiftPalette.color(color), CircleShape),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().focusRequester(nameFocusRequester),
                )
                Spacer(Modifier.height(12.dp))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    SwitchPreference(
                        title = stringResource(R.string.shift_rest),
                        checked = isRest,
                        onCheckedChange = { if (show) isRest = it },
                    )
                    AnimatedVisibility(
                        visible = !isRest,
                        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
                    ) {
                        Column {
                            TemplateTimeRow(
                                title = stringResource(R.string.shift_start_time),
                                time = ShiftTemplate.format(startMinute),
                                enabled = show && !isRest,
                                holdDown = showTimeDialog && !editingEnd,
                                onClick = {
                                    editingEnd = false
                                    showTimeDialog = true
                                },
                            )
                            TemplateTimeRow(
                                title = stringResource(R.string.shift_end_time),
                                time = formatShiftEndTime(startMinute, endMinute),
                                enabled = show && !isRest,
                                holdDown = showTimeDialog && editingEnd,
                                onClick = {
                                    editingEnd = true
                                    showTimeDialog = true
                                },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            DialogActions(
                confirmText = stringResource(R.string.action_save),
                active = show,
                enabled = isRest || nameText.isNotBlank(),
                onDismiss = onDismiss,
                onConfirm = {
                    onSave(
                        nameText.trim().ifBlank { defaultRestName },
                        if (isRest) 0 else startMinute,
                        if (isRest) 0 else endMinute,
                        color,
                        isRest,
                    )
                },
            )
        }
    }

    ShiftTimeDialog(
        show = show && !isRest && showTimeDialog,
        title =
            stringResource(if (editingEnd) R.string.shift_end_time else R.string.shift_start_time),
        currentMinute = if (editingEnd) endMinute else startMinute,
        onDismiss = { showTimeDialog = false },
        onConfirm = {
            if (editingEnd) endMinute = it else startMinute = it
            showTimeDialog = false
        },
    )
    ColorDialog(
        show = show && showColorDialog,
        current = color,
        onDismiss = { showColorDialog = false },
        onConfirm = {
            color = it
            showColorDialog = false
        },
    )
}

@Composable
private fun TemplateTimeRow(
    title: String,
    time: String,
    enabled: Boolean,
    holdDown: Boolean,
    onClick: () -> Unit,
) {
    ArrowPreference(
        title = title,
        enabled = enabled,
        holdDownState = holdDown,
        onClick = onClick,
        endActions = { Text(text = time, color = MiuixTheme.colorScheme.onSurfaceVariantSummary) },
    )
}

@Composable
private fun TimePicker(
    currentMinute: Int,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        NumberPicker(
            value = currentMinute / 60,
            onValueChange = onHourChange,
            range = 0..23,
            wrapAround = true,
            label = ::formatTwoDigits,
            modifier = Modifier.weight(1f),
        )
        Text(":", color = MiuixTheme.colorScheme.onSurface)
        NumberPicker(
            value = currentMinute % 60,
            onValueChange = onMinuteChange,
            range = 0..59,
            wrapAround = true,
            label = ::formatTwoDigits,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ShiftTimeDialog(
    show: Boolean,
    title: String,
    currentMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var draft by rememberSaveable(currentMinute) { mutableIntStateOf(currentMinute) }
    var wasShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(show, currentMinute) {
        if (show && !wasShown) draft = currentMinute
        wasShown = show
    }
    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = title,
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth()) {
            TimePicker(
                currentMinute = draft,
                onHourChange = { draft = it * 60 + draft % 60 },
                onMinuteChange = { draft = draft / 60 * 60 + it },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            DialogActions(
                confirmText = stringResource(R.string.action_confirm),
                active = show,
                onDismiss = onDismiss,
                onConfirm = { onConfirm(draft) },
            )
        }
    }
}

@Composable
private fun ColorDialog(
    show: Boolean,
    current: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var draftArgb by rememberSaveable(current) { mutableIntStateOf(current) }
    var wasShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(show, current) {
        if (show && !wasShown) draftArgb = current
        wasShown = show
    }
    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = stringResource(R.string.color_select),
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.heightIn(max = 500.dp)) {
            Column(
                Modifier.weight(1f, fill = false)
                    .overScrollVertical()
                    .verticalScroll(rememberScrollState(), overscrollEffect = null),
            ) {
                ColorPalette(
                    color = Color(draftArgb),
                    onColorChanged = { draftArgb = it.toArgb() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(16.dp))
            DialogActions(
                confirmText = stringResource(R.string.action_confirm),
                active = show,
                onDismiss = onDismiss,
                // 班次色画在日历浅底上，收成不透明避免与底色混合失真
                onConfirm = { onConfirm(Color(draftArgb).copy(alpha = 1f).toArgb()) },
            )
        }
    }
}
