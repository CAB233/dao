package win.zuoye.dao.ui.scheme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.theme.MiuixTheme
import win.zuoye.dao.R
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.ui.ShiftPalette
import win.zuoye.dao.ui.components.DialogActions
import win.zuoye.dao.ui.components.localizedTimeRangeText
import win.zuoye.dao.ui.components.rememberHoldDownSource
import win.zuoye.dao.ui.theme.LocalPageBackdrop
import win.zuoye.dao.ui.theme.LocalUiStyle
import win.zuoye.dao.ui.theme.MiuixSymbolIcon

@Composable
internal fun TemplatesStep(
    templates: ImmutableList<ShiftTemplate>,
    onAdd: (() -> Unit)?,
    onEdit: (ShiftTemplate) -> Unit,
    onDelete: (ShiftTemplate) -> Unit,
    title: String?,
    showEditAction: Boolean = true,
    addHoldDown: Boolean = false,
    editHoldDown: (ShiftTemplate) -> Boolean = { false },
    deleteHoldDown: (ShiftTemplate) -> Boolean = { false },
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiTemplatesStep(
            templates = templates,
            onAdd = onAdd,
            onEdit = onEdit,
            onDelete = onDelete,
            title = title,
            showEditAction = showEditAction,
            addHoldDown = addHoldDown,
            editHoldDown = editHoldDown,
            deleteHoldDown = deleteHoldDown,
        )
        return
    }
    Column(Modifier.fillMaxWidth()) {
        if (title != null) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SmallTitle(text = title, modifier = Modifier.weight(1f))
                if (onAdd != null) {
                    IconButton(onClick = onAdd, holdDownState = addHoldDown) {
                        MiuixSymbolIcon(
                            symbol = MiuixIcons.Symbol.Add,
                            contentDescription = stringResource(R.string.action_add_shift),
                        )
                    }
                }
            }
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
                        .let { modifier ->
                            if (showEditAction) {
                                modifier
                            } else {
                                modifier.clickable(
                                    interactionSource = editInteractionSource,
                                    indication = LocalIndication.current,
                                    onClick = { onEdit(template) },
                                )
                            }
                        }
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
                    if (showEditAction) {
                        IconButton(
                            onClick = { onEdit(template) },
                            holdDownState = editHoldDown(template),
                        ) {
                            MiuixSymbolIcon(
                                symbol = MiuixIcons.Symbol.Edit,
                                contentDescription = stringResource(R.string.action_edit),
                            )
                        }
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
}

@Composable
internal fun AssignmentRow(
    day: Int,
    template: ShiftTemplate?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    holdDownState: Boolean = false,
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiAssignmentRow(
            day = day,
            template = template,
            onClick = onClick,
            modifier = modifier,
            holdDownState = holdDownState,
        )
        return
    }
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
    // 退出动画期间保留上次展示的班次列表和选中项，避免内容闪空
    val lastTemplates = remember { mutableStateOf(templates) }
    val lastCurrentId = remember { mutableStateOf(currentId) }
    val displayTemplates = if (show) templates else lastTemplates.value
    val displayCurrentId = if (show) currentId else lastCurrentId.value
    LaunchedEffect(show, templates, currentId) {
        if (show) {
            lastTemplates.value = templates
            lastCurrentId.value = currentId
        }
    }
    GlassDialog(
        show = show,
        backdrop = pageBackdrop,
        title = stringResource(R.string.select_shift),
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
                displayTemplates.forEach { template ->
                    val selected = template.id == displayCurrentId
                    Row(
                        modifier =
                            Modifier.fillMaxWidth()
                                .clickable(onClick = { onPick(template.id) })
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(14.dp)
                                .background(
                                    ShiftPalette.color(template.colorArgb),
                                    CircleShape,
                                ),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = template.name,
                                style = MiuixTheme.textStyles.body1,
                                color =
                                    if (selected) MiuixTheme.colorScheme.primary
                                    else MiuixTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = template.localizedTimeRangeText(),
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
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

@Composable
internal fun DeleteTemplateDialog(
    template: ShiftTemplate,
    inUse: Boolean = false,
    show: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiDeleteTemplateDialog(
            template = template,
            inUse = inUse,
            show = show,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
        )
        return
    }
    GlassDialog(
        show = show,
        backdrop = LocalPageBackdrop.current,
        title = stringResource(R.string.delete_shift_title, template.name),
        summary =
            stringResource(
                if (inUse) R.string.delete_shift_in_use else R.string.delete_irreversible,
            ),
        onDismissRequest = onDismiss,
    ) {
        DialogActions(
            confirmText = stringResource(R.string.action_delete),
            destructive = true,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
        )
    }
}
