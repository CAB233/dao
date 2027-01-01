package win.zuoye.dao.ui.scheme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.SingleChoiceDialog
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import kotlinx.collections.immutable.ImmutableList
import win.zuoye.dao.R
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.ui.ShiftPalette
import win.zuoye.dao.ui.components.localizedTimeRangeText
import win.zuoye.dao.ui.components.rememberRetainedWhileHidden
import win.zuoye.dao.ui.coui.CouiAffectedSchemesGroup
import win.zuoye.dao.ui.coui.CouiConfirmDialog
import win.zuoye.dao.ui.coui.CouiGroupPosition
import win.zuoye.dao.ui.coui.couiDialogPlacement
import win.zuoye.dao.ui.coui.couiGroupPosition
import win.zuoye.dao.ui.coui.couiIconDividerIndent
import win.zuoye.dao.ui.coui.couiItemContentPadding
import win.zuoye.dao.ui.coui.couiItemMinHeight

@Composable
internal fun CouiTemplatesStep(
    templates: ImmutableList<ShiftTemplate>,
    onEdit: (ShiftTemplate) -> Unit,
    onDelete: (ShiftTemplate) -> Unit,
    editHoldDown: (ShiftTemplate) -> Boolean = { false },
    deleteHoldDown: (ShiftTemplate) -> Boolean = { false },
) {
    val colors = CouiPageDefaults.themeColors()
    val dark = CouiTheme.isDark

    Group {
        if (templates.isEmpty()) {
            Text(
                text = stringResource(R.string.empty_shifts),
                kind = CouiTextKind.ItemSummary,
                color = colors.summary,
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(
                            horizontal = CouiPageDefaults.rowPadding,
                            vertical = CouiPageDefaults.contentPadding,
                        ),
            )
        } else {
            templates.forEachIndexed { index, template ->
                if (index > 0) {
                    Divider(startIndent = couiIconDividerIndent)
                }
                val position = couiGroupPosition(index, templates.size)
                val rowInteraction = remember { MutableInteractionSource() }
                Item(
                    modifier =
                        Modifier.couiItemMinHeight(position)
                            .couiButtonFeedback(
                                dark = dark,
                                interactionSource = rowInteraction,
                                enabled = true,
                                list = true,
                                hoverLocked = editHoldDown(template),
                            )
                            .clickable(
                                interactionSource = rowInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = { onEdit(template) },
                            ),
                    icon = {
                        Box(
                            modifier = Modifier.size(CouiPageDefaults.iconSize),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.size(14.dp)
                                    .background(
                                        ShiftPalette.color(template.colorArgb),
                                        CircleShape,
                                    ),
                            )
                        }
                    },
                    summary = {
                        Text(
                            text = template.localizedTimeRangeText(),
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailing = {
                        CouiRowActionIconButton(
                            imageVector = Lucide.Trash2,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = colors.summary,
                            hoverLocked = deleteHoldDown(template),
                            onClick = { onDelete(template) },
                        )
                    },
                    contentPadding = couiItemContentPadding(position),
                ) {
                    Text(
                        text = template.name,
                        kind = CouiTextKind.ItemTitle,
                        color = colors.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun CouiRowActionIconButton(
    imageVector: ImageVector,
    contentDescription: String,
    tint: Color,
    hoverLocked: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier =
            Modifier.size(36.dp)
                .clip(CircleShape)
                .couiButtonFeedback(
                    dark = CouiTheme.isDark,
                    interactionSource = interactionSource,
                    enabled = true,
                    list = false,
                    hoverLocked = hoverLocked,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        CouiIcon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            modifier = Modifier.size(20.dp),
            tint = tint,
        )
    }
}

@Composable
internal fun CouiAssignmentRow(
    day: Int,
    template: ShiftTemplate?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    holdDownState: Boolean = false,
    position: CouiGroupPosition = CouiGroupPosition.Single,
) {
    val colors = CouiPageDefaults.themeColors()
    val interactionSource = remember { MutableInteractionSource() }

    Item(
        modifier =
            modifier
                .couiItemMinHeight(position)
                .couiButtonFeedback(
                    dark = CouiTheme.isDark,
                    interactionSource = interactionSource,
                    enabled = true,
                    list = true,
                    hoverLocked = holdDownState,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (template == null) {
                    Text(
                        text = stringResource(R.string.tap_to_select),
                        kind = CouiTextKind.ItemValue,
                        color = colors.summary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Box(
                        Modifier.size(12.dp)
                            .background(ShiftPalette.color(template.colorArgb), CircleShape),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = template.name,
                        kind = CouiTextKind.ItemValue,
                        color = colors.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = template.localizedTimeRangeText(),
                        kind = CouiTextKind.ItemSummary,
                        color = colors.summary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(4.dp))
                CouiIcon(
                    imageVector = CouiIcons.Outlined.Next,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = colors.summary,
                )
            }
        },
        contentPadding = couiItemContentPadding(position),
    ) {
        Text(
            text = stringResource(R.string.cycle_day, day + 1),
            kind = CouiTextKind.ItemTitle,
            color = colors.title,
        )
    }
}

@Composable
internal fun CouiTemplatePickDialog(
    templates: ImmutableList<ShiftTemplate>,
    currentId: Long?,
    show: Boolean,
    onPick: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val displayTemplates = rememberRetainedWhileHidden(show, templates)
    val displayCurrentId = rememberRetainedWhileHidden(show, currentId)

    CouiConfirmDialog(
        visible = show && displayTemplates.isEmpty(),
        title = stringResource(R.string.select_shift),
        message = stringResource(R.string.select_shift_empty),
        confirmText = stringResource(R.string.action_confirm),
        dismissText = null,
        onDismiss = onDismiss,
        onConfirm = onDismiss,
    )

    val localizedRanges = displayTemplates.map { it.localizedTimeRangeText() }
    val items =
        remember(displayTemplates, localizedRanges) {
            displayTemplates.mapIndexed { index, template ->
                CouiSingleChoiceItem(
                    value = template.id,
                    text = "${template.name}  ${localizedRanges[index]}",
                    icon = {
                        Box(
                            modifier = Modifier.size(20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.size(14.dp)
                                    .background(
                                        ShiftPalette.color(template.colorArgb),
                                        CircleShape,
                                    ),
                            )
                        }
                    },
                )
            }
        }
    SingleChoiceDialog(
        visible = show && displayTemplates.isNotEmpty(),
        title = stringResource(R.string.select_shift),
        items = items,
        selectedValue = displayCurrentId,
        onItemSelected = onPick,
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

@Composable
internal fun CouiDeleteTemplateDialog(
    template: ShiftTemplate,
    otherSchemeNames: ImmutableList<String>,
    show: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val displayOtherSchemeNames = rememberRetainedWhileHidden(show, otherSchemeNames)
    val hasOtherSchemes = displayOtherSchemeNames.isNotEmpty()
    CouiConfirmDialog(
        visible = show,
        title = stringResource(R.string.delete_shift_title, template.name),
        message =
            stringResource(
                if (hasOtherSchemes) R.string.delete_shift_other_schemes
                else R.string.delete_irreversible,
            ),
        confirmText = stringResource(R.string.action_delete),
        destructive = true,
        onDismiss = onDismiss,
        onConfirm = onConfirm,
        content =
            if (hasOtherSchemes) {
                {
                    CouiAffectedSchemesGroup(
                        schemeNames = displayOtherSchemeNames,
                        destructive = true,
                        modifier = Modifier.padding(bottom = CouiDialogDefaults.messageBottom),
                    )
                }
            } else {
                null
            },
    )
}
