package win.zuoye.dao.ui.scheme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.preference.RadioButtonLocation
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import win.zuoye.dao.R
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.ui.ShiftPalette
import win.zuoye.dao.ui.components.AffectedSchemesCard
import win.zuoye.dao.ui.components.DialogActions
import win.zuoye.dao.ui.components.localizedTimeRangeText
import win.zuoye.dao.ui.components.rememberHoldDownSource
import win.zuoye.dao.ui.components.rememberRetainedWhileHidden
import win.zuoye.dao.ui.theme.LocalPageBackdrop
import win.zuoye.dao.ui.theme.LocalUiStyle
import win.zuoye.dao.ui.theme.MiuixSymbolIcon

@Composable
internal fun TemplatesStep(
    templates: ImmutableList<ShiftTemplate>,
    onEdit: (ShiftTemplate) -> Unit,
    onDelete: (ShiftTemplate) -> Unit,
    editHoldDown: (ShiftTemplate) -> Boolean = { false },
    deleteHoldDown: (ShiftTemplate) -> Boolean = { false },
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiTemplatesStep(
            templates = templates,
            onEdit = onEdit,
            onDelete = onDelete,
            editHoldDown = editHoldDown,
            deleteHoldDown = deleteHoldDown,
        )
        return
    }
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
        if (templates.isEmpty()) {
            Text(
                stringResource(R.string.empty_shifts),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            )
        }
        templates.forEach { template ->
            val editInteractionSource = rememberHoldDownSource(editHoldDown(template))
            Row(
                Modifier.fillMaxWidth()
                    .clickable(
                        interactionSource = editInteractionSource,
                        indication = LocalIndication.current,
                        onClick = { onEdit(template) },
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(14.dp)
                        .background(ShiftPalette.color(template.colorArgb), CircleShape),
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(template.name, style = MiuixTheme.textStyles.body1)
                    Text(
                        template.localizedTimeRangeText(),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                IconButton(
                    onClick = { onDelete(template) },
                    holdDownState = deleteHoldDown(template),
                ) {
                    MiuixSymbolIcon(
                        symbol = MiuixIcons.Symbol.Delete,
                        contentDescription = stringResource(R.string.action_delete),
                    )
                }
            }
        }
    }
}

@Composable
internal fun AssignmentRow(
    day: Int,
    template: ShiftTemplate?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    holdDownState: Boolean = false,
) {
    val interactionSource = rememberHoldDownSource(holdDownState)
    Row(
        modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.cycle_day, day + 1),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.weight(1f))
        if (template == null) {
            Text(
                stringResource(R.string.tap_to_select),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        } else {
            Box(
                Modifier.size(12.dp)
                    .background(ShiftPalette.color(template.colorArgb), CircleShape),
            )
            Spacer(Modifier.width(8.dp))
            Text(template.name, style = MiuixTheme.textStyles.body2)
            Spacer(Modifier.width(6.dp))
            Text(
                template.localizedTimeRangeText(),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
internal fun GlassDialogOptionRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    RadioButtonPreference(
        title = text,
        summary = summary,
        selected = selected,
        onClick = onClick,
        startAction = leading,
        radioButtonLocation = RadioButtonLocation.End,
        insideMargin = PaddingValues(horizontal = 4.dp, vertical = 12.dp),
        modifier = modifier.squircleClip(GlassPopupDefaults.ItemPressRadius),
    )
}

@Composable
internal fun TemplatePickDialog(
    templates: ImmutableList<ShiftTemplate>,
    currentId: Long?,
    show: Boolean,
    onPick: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiTemplatePickDialog(
            templates = templates,
            currentId = currentId,
            show = show,
            onPick = onPick,
            onDismiss = onDismiss,
        )
        return
    }
    val pageBackdrop = LocalPageBackdrop.current
    if (templates.isEmpty()) {
        GlassDialog(
            show = show,
            backdrop = pageBackdrop,
            title = stringResource(R.string.select_shift),
            onDismissRequest = onDismiss,
        ) {
            Text(
                stringResource(R.string.select_shift_empty),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        return
    }
    val displayTemplates = rememberRetainedWhileHidden(show, templates)
    val displayCurrentId = rememberRetainedWhileHidden(show, currentId)
    GlassDialog(
        show = show,
        backdrop = pageBackdrop,
        title = stringResource(R.string.select_shift),
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
            ) {
                displayTemplates.forEach { template ->
                    GlassDialogOptionRow(
                        text = template.name,
                        summary = template.localizedTimeRangeText(),
                        selected = template.id == displayCurrentId,
                        onClick = { onPick(template.id) },
                        leading = {
                            Box(
                                Modifier.size(14.dp)
                                    .background(
                                        ShiftPalette.color(template.colorArgb),
                                        CircleShape,
                                    ),
                            )
                        },
                    )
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

@Composable
internal fun DeleteTemplateDialog(
    template: ShiftTemplate,
    otherSchemeNames: ImmutableList<String>,
    show: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiDeleteTemplateDialog(
            template = template,
            otherSchemeNames = otherSchemeNames,
            show = show,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
        )
        return
    }
    val displayOtherSchemeNames = rememberRetainedWhileHidden(show, otherSchemeNames)
    val hasOtherSchemes = displayOtherSchemeNames.isNotEmpty()
    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = stringResource(R.string.delete_shift_title, template.name),
        summary =
            stringResource(
                if (hasOtherSchemes) R.string.delete_shift_other_schemes
                else R.string.delete_irreversible,
            ),
        onDismissRequest = onDismiss,
    ) {
        if (hasOtherSchemes) {
            Column(Modifier.fillMaxWidth()) {
                AffectedSchemesCard(
                    schemeNames = displayOtherSchemeNames,
                    destructive = true,
                    maxHeight = 180.dp,
                )
                Spacer(Modifier.height(16.dp))
                DialogActions(
                    confirmText = stringResource(R.string.action_delete),
                    destructive = true,
                    onDismiss = onDismiss,
                    onConfirm = onConfirm,
                )
            }
        } else {
            DialogActions(
                confirmText = stringResource(R.string.action_delete),
                destructive = true,
                onDismiss = onDismiss,
                onConfirm = onConfirm,
            )
        }
    }
}
