package win.zuoye.dao.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.picker.CouiPickerDefaults
import com.itos.coui.picker.WheelPicker
import com.itos.coui.picker.couiPickerSelectionLines
import com.itos.coui.shape.CouiShape
import com.itos.coui.slider.CouiSliderDefaults
import com.itos.coui.slider.Slider
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.textfield.CouiTextFieldDefaults
import com.itos.coui.textfield.UnderlinedTextField
import com.itos.coui.theme.CouiTheme
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import win.zuoye.dao.R
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.ui.DarkInk
import win.zuoye.dao.ui.ShiftPalette
import win.zuoye.dao.ui.coui.CouiAffectedSchemesGroup
import win.zuoye.dao.ui.coui.CouiGroupPosition
import win.zuoye.dao.ui.coui.CouiNavigationItemRow
import win.zuoye.dao.ui.coui.CouiSwitchItem
import win.zuoye.dao.ui.coui.couiDialogPlacement
import win.zuoye.dao.ui.coui.rememberCouiDialogMaterial

@Composable
internal fun CouiTemplateEditorDialog(
    show: Boolean,
    existing: ShiftTemplate?,
    usedColors: List<Int>,
    affectedOtherSchemes: ImmutableList<String> = persistentListOf(),
    onSave:
        (name: String, startMinute: Int, endMinute: Int, colorArgb: Int, isRest: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val defaultRestName = stringResource(R.string.shift_rest)
    val dialogMaterial = rememberCouiDialogMaterial()
    val insetGroupColors =
        CouiPageDefaults.themeColors().copy(card = CouiTheme.colorScheme.container)

    // 关闭动画期间保留标题、编辑态与跨方案影响提示，避免退场闪空或文案突变
    val displayIsEdit = rememberRetainedWhileHidden(show, existing != null)
    val displayAffectedOtherSchemes = rememberRetainedWhileHidden(show, affectedOtherSchemes)
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var startMinute by remember {
        mutableIntStateOf(existing?.startMinute ?: DEFAULT_SHIFT_START_MINUTE)
    }
    var endMinute by remember {
        mutableIntStateOf(existing?.endMinute ?: DEFAULT_SHIFT_END_MINUTE)
    }
    var color by remember {
        mutableIntStateOf(existing?.colorArgb ?: ShiftPalette.pickUnusedColor(usedColors))
    }
    var isRest by remember { mutableStateOf(existing?.isRest == true) }
    var editingEnd by remember { mutableStateOf(false) }
    var shownEditingEnd by remember { mutableStateOf(false) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var showColorDialog by remember { mutableStateOf(false) }

    LaunchedEffect(show, existing) {
        if (show) {
            name = existing?.name ?: ""
            startMinute = existing?.startMinute ?: DEFAULT_SHIFT_START_MINUTE
            endMinute = existing?.endMinute ?: DEFAULT_SHIFT_END_MINUTE
            color = existing?.colorArgb ?: ShiftPalette.pickUnusedColor(usedColors)
            isRest = existing?.isRest == true
            editingEnd = false
            showTimeDialog = false
            showColorDialog = false
        }
    }

    val showAffectedSchemes = displayIsEdit && displayAffectedOtherSchemes.isNotEmpty()
    val message =
        stringResource(
            if (showAffectedSchemes) R.string.shift_edit_affected_others
            else R.string.shift_editor_summary,
        )

    Dialog(
        visible = show,
        onDismissRequest = onDismiss,
        title =
            stringResource(
                if (displayIsEdit) R.string.shift_edit_title else R.string.shift_add_title,
            ),
        message = message,
        placement = couiDialogPlacement(),
        confirmAction =
            CouiDialogAction(
                text = stringResource(R.string.action_save),
                onClick = {
                    onSave(
                        name.trim().ifBlank { defaultRestName },
                        if (isRest) 0 else startMinute,
                        if (isRest) 0 else endMinute,
                        color,
                        isRest,
                    )
                },
                enabled = isRest || name.isNotBlank(),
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
        if (showAffectedSchemes) {
            CouiAffectedSchemesGroup(
                schemeNames = displayAffectedOtherSchemes,
                destructive = false,
                modifier =
                    Modifier.padding(
                        bottom =
                            (CouiDialogDefaults.messageBottom -
                                    CouiTextFieldDefaults.titledContentPadding
                                        .calculateTopPadding())
                                .coerceAtLeast(0.dp),
                    ),
                maxHeight = 148.dp,
            )
        }
        UnderlinedTextField(
            value = name,
            onValueChange = { name = it },
            title = stringResource(R.string.shift_name),
            placeholder = stringResource(R.string.shift_name),
            clearable = true,
            clearContentDescription = stringResource(R.string.action_clear),
            minLines = 1,
            maxLines = 1,
            trailing = {
                CouiColorDotButton(
                    colorArgb = color,
                    onClick = { showColorDialog = true },
                )
            },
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
            CouiSwitchItem(
                title = stringResource(R.string.shift_rest),
                checked = isRest,
                onCheckedChange = { isRest = it },
                position = if (isRest) CouiGroupPosition.Single else CouiGroupPosition.First,
            )
            AnimatedVisibility(
                visible = !isRest,
                enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
            ) {
                Column {
                    Divider()
                    CouiNavigationItemRow(
                        title = stringResource(R.string.shift_start_time),
                        value = ShiftTemplate.format(startMinute),
                        enabled = !isRest,
                        hoverLocked = showTimeDialog && !editingEnd,
                        position = CouiGroupPosition.Middle,
                        onClick = {
                            editingEnd = false
                            shownEditingEnd = false
                            showTimeDialog = true
                        },
                    )
                    Divider()
                    CouiNavigationItemRow(
                        title = stringResource(R.string.shift_end_time),
                        value = formatShiftEndTime(startMinute, endMinute),
                        enabled = !isRest,
                        hoverLocked = showTimeDialog && editingEnd,
                        position = CouiGroupPosition.Last,
                        onClick = {
                            editingEnd = true
                            shownEditingEnd = true
                            showTimeDialog = true
                        },
                    )
                }
            }
        }
    }

    CouiShiftTimeDialog(
        show = show && !isRest && showTimeDialog,
        title =
            stringResource(
                if (shownEditingEnd) R.string.shift_end_time else R.string.shift_start_time,
            ),
        currentMinute = if (editingEnd) endMinute else startMinute,
        onDismiss = { showTimeDialog = false },
        onConfirm = {
            if (editingEnd) endMinute = it else startMinute = it
            showTimeDialog = false
        },
    )

    CouiColorDialog(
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
private fun CouiColorDotButton(
    colorArgb: Int,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val selectColorLabel = stringResource(R.string.color_select)
    Box(
        modifier =
            Modifier.size(36.dp)
                .clip(CircleShape)
                .couiButtonFeedback(
                    dark = CouiTheme.isDark,
                    interactionSource = interactionSource,
                    enabled = true,
                    list = false,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = selectColorLabel,
                    onClick = onClick,
                )
                .semantics { contentDescription = selectColorLabel },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier.size(CouiPageDefaults.iconSize)
                    .background(ShiftPalette.color(colorArgb), CircleShape)
                    .border(1.dp, CouiTheme.colorScheme.outlineVariant, CircleShape),
        )
    }
}

@Composable
private fun CouiShiftTimeDialog(
    show: Boolean,
    title: String,
    currentMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val dialogMaterial = rememberCouiDialogMaterial()
    val colors = CouiPageDefaults.themeColors()
    val draftMinutes = remember {
        mutableIntStateOf(currentMinute.coerceIn(0, ShiftTemplate.MAX_MINUTE_OF_DAY))
    }
    val hourLabel = stringResource(R.string.hour_label)
    val minuteLabel = stringResource(R.string.minute_label)

    LaunchedEffect(show, currentMinute) {
        if (show) draftMinutes.intValue = currentMinute.coerceIn(0, ShiftTemplate.MAX_MINUTE_OF_DAY)
    }

    Dialog(
        visible = show,
        onDismissRequest = onDismiss,
        title = title,
        placement = couiDialogPlacement(),
        confirmAction =
            CouiDialogAction(
                text = stringResource(R.string.action_confirm),
                onClick = { onConfirm(draftMinutes.intValue) },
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
                text = hourLabel,
                modifier = Modifier.weight(1f),
                kind = CouiTextKind.ItemSummary,
                color = colors.summary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = minuteLabel,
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
                    value = draftMinutes.intValue / 60,
                    onValueChange = { hour ->
                        draftMinutes.intValue = hour * 60 + draftMinutes.intValue % 60
                    },
                    valueRange = 0..23,
                    label = hourLabel,
                    wrap = true,
                    formatter = ::formatTwoDigits,
                )
                WheelPicker(
                    modifier = Modifier.weight(1f),
                    value = draftMinutes.intValue % 60,
                    onValueChange = { minute ->
                        draftMinutes.intValue = (draftMinutes.intValue / 60) * 60 + minute
                    },
                    valueRange = 0..59,
                    label = minuteLabel,
                    wrap = true,
                    repeatIntervalMillis = 100L,
                    formatter = ::formatTwoDigits,
                )
            }
        }
    }
}

@Composable
private fun CouiColorDialog(
    show: Boolean,
    current: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val dialogMaterial = rememberCouiDialogMaterial()
    val colors = CouiPageDefaults.themeColors()
    val dark = CouiTheme.isDark

    var hue by remember { mutableFloatStateOf(0f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var brightness by remember { mutableFloatStateOf(1f) }
    var exactArgb by remember { mutableStateOf<Int?>(null) }

    fun loadFromArgb(argb: Int) {
        val opaque = argb or (0xFF shl 24)
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(opaque, hsv)
        hue = hsv[0].coerceIn(0f, 360f)
        saturation = hsv[1].coerceIn(0f, 1f)
        brightness = hsv[2].coerceIn(0f, 1f)
        exactArgb = opaque
    }

    LaunchedEffect(show, current) { if (show) loadFromArgb(current) }

    val selectedArgb =
        exactArgb ?: AndroidColor.HSVToColor(0xFF, floatArrayOf(hue, saturation, brightness))
    val selectedColor = Color(selectedArgb)
    val previewShape = remember { CouiShape(12.dp) }
    val hexText =
        remember(selectedArgb) { String.format(Locale.ROOT, "#%06X", selectedArgb and 0xFFFFFF) }
    val presetRows = remember { ShiftPalette.presets.chunked(6) }

    Dialog(
        visible = show,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.color_select),
        placement = couiDialogPlacement(),
        confirmAction =
            CouiDialogAction(
                text = stringResource(R.string.action_confirm),
                onClick = { onConfirm(selectedArgb) },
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
        Column(
            modifier =
                Modifier.fillMaxWidth().padding(horizontal = CouiDialogDefaults.contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier.size(40.dp)
                            .clip(previewShape)
                            .background(selectedColor, previewShape)
                            .border(1.dp, CouiTheme.colorScheme.outlineVariant, previewShape),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.color_selected),
                        kind = CouiTextKind.ItemTitle,
                        color = colors.title,
                    )
                    Text(
                        text = hexText,
                        kind = CouiTextKind.ItemSummary,
                        color = colors.summary,
                    )
                }
            }

            Text(
                text = stringResource(R.string.color_presets),
                kind = CouiTextKind.ItemSummary,
                color = colors.summary,
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                presetRows.forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        rowPresets.forEach { presetArgb ->
                            val presetColor = ShiftPalette.color(presetArgb)
                            val isSelected = presetArgb == selectedArgb
                            val checkTint =
                                if (presetColor.luminance() > 0.55f) DarkInk else Color.White
                            val interactionSource = remember { MutableInteractionSource() }
                            Box(
                                modifier =
                                    Modifier.size(34.dp)
                                        .clip(CircleShape)
                                        .background(presetColor, CircleShape)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color =
                                                if (isSelected) colors.title
                                                else CouiTheme.colorScheme.outlineVariant,
                                            shape = CircleShape,
                                        )
                                        .couiButtonFeedback(
                                            dark = dark,
                                            interactionSource = interactionSource,
                                            enabled = true,
                                            list = false,
                                        )
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = null,
                                            role = Role.Button,
                                            onClick = { loadFromArgb(presetArgb) },
                                        ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    CouiIcon(
                                        imageVector = Lucide.Check,
                                        contentDescription =
                                            stringResource(R.string.selected_description),
                                        modifier = Modifier.size(18.dp),
                                        tint = checkTint,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            CouiColorSliderRow(
                label = stringResource(R.string.color_hue),
                valueText = "${hue.roundToInt()}°",
                value = hue,
                valueRange = 0f..360f,
                accentColor = selectedColor,
                onValueChange = {
                    exactArgb = null
                    hue = it
                },
            )
            CouiColorSliderRow(
                label = stringResource(R.string.color_saturation),
                valueText = "${(saturation * 100f).roundToInt()}%",
                value = saturation,
                valueRange = 0f..1f,
                accentColor = selectedColor,
                onValueChange = {
                    exactArgb = null
                    saturation = it
                },
            )
            CouiColorSliderRow(
                label = stringResource(R.string.color_brightness),
                valueText = "${(brightness * 100f).roundToInt()}%",
                value = brightness,
                valueRange = 0f..1f,
                accentColor = selectedColor,
                onValueChange = {
                    exactArgb = null
                    brightness = it
                },
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun CouiColorSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    val dark = CouiTheme.isDark
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                kind = CouiTextKind.ItemSummary,
                color = colors.title,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                kind = CouiTextKind.ItemSummary,
                color = colors.summary,
            )
        }
        Spacer(Modifier.height(4.dp))
        Slider(
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = CouiSliderDefaults.colors(primary = accentColor, dark = dark),
            dark = dark,
        )
    }
}
