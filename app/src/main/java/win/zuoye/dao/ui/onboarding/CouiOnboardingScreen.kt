package win.zuoye.dao.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ClipboardPaste
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.ScanQrCode
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.layout.Scaffold
import com.itos.coui.layout.rememberCouiImeInsets
import com.itos.coui.radiobutton.RadioButton
import com.itos.coui.scroll.couiVerticalScroll
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.TopAppBar
import win.zuoye.dao.R
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.PlanShare
import win.zuoye.dao.share.clipboardText
import win.zuoye.dao.ui.components.rememberPlanImportActions
import win.zuoye.dao.ui.coui.CouiIcon
import win.zuoye.dao.ui.coui.CouiTopBarTitle
import win.zuoye.dao.ui.coui.couiGroupPosition
import win.zuoye.dao.ui.coui.couiIconDividerIndent
import win.zuoye.dao.ui.coui.couiItemContentPadding
import win.zuoye.dao.ui.coui.couiItemMinHeight
import win.zuoye.dao.ui.scheme.SchemeEditScreen
import win.zuoye.dao.ui.scheme.createDefaultScheme

@Composable
internal fun CouiOnboardingScreen(
    doc: PlanDocument,
    onImportPlan: (PlanShare) -> Unit,
    onSaveDocument: (PlanDocument) -> Unit,
    onSkip: (() -> Unit)?,
) {
    val context = LocalContext.current
    val colors = CouiPageDefaults.themeColors()
    val defaultPlanName = stringResource(R.string.default_plan_name, doc.schemes.size + 1)
    val defaultGroupName = stringResource(R.string.default_group_name, 1)
    var createMethod by remember { mutableStateOf<CreateMethod?>(null) }
    var manualMode by remember { mutableStateOf(false) }
    val manualScheme =
        remember(doc, defaultPlanName, defaultGroupName) {
            doc.createDefaultScheme(defaultPlanName, defaultGroupName)
        }
    if (manualMode) {
        SchemeEditScreen(
            doc = doc,
            scheme = manualScheme,
            autoFocusName = true,
            onBack = { manualMode = false },
            onSave = { savedDocument ->
                onSaveDocument(
                    savedDocument.copy(
                        activeSchemeId = manualScheme.id,
                        onboardingDone = true,
                    ),
                )
            },
            onDelete = {},
            onboardingMode = true,
        )
        return
    }

    val planImport = rememberPlanImportActions(onImportPlan)
    val scrollState = rememberScrollState()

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
                TopAppBar(title = { CouiTopBarTitle(stringResource(R.string.onboarding_title)) })
            },
            bottomBar = {
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .background(colors.background)
                            .navigationBarsPadding()
                            .padding(
                                horizontal = CouiPageDefaults.horizontalMargin,
                                vertical = 12.dp,
                            ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (onSkip != null) {
                        Button(
                            modifier = Modifier.weight(1f),
                            onClick = onSkip,
                            backdrop = null,
                            style = CouiButtonStyle.Secondary,
                        ) {
                            Text(
                                text = stringResource(R.string.action_skip_configuration),
                                kind = CouiTextKind.Button,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            when (createMethod) {
                                CreateMethod.MANUAL -> manualMode = true
                                CreateMethod.CLIPBOARD ->
                                    planImport.importText(context.clipboardText())
                                CreateMethod.QR_CODE -> planImport.scan()
                                null -> Unit
                            }
                        },
                        enabled = createMethod != null,
                        backdrop = null,
                        style = CouiButtonStyle.Primary,
                    ) {
                        Text(
                            text = stringResource(R.string.action_next),
                            kind = CouiTextKind.Button,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
        ) { padding ->
            Column(
                modifier =
                    Modifier.fillMaxSize()
                        .couiVerticalScroll(scrollState)
                        .padding(padding)
                        .consumeWindowInsets(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CouiCreateMethodStep(
                    selected = createMethod,
                    onSelect = { createMethod = it },
                )
            }
        }
    }
}

@Composable
private fun CouiCreateMethodStep(
    selected: CreateMethod?,
    onSelect: (CreateMethod) -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    val methods = CreateMethod.entries

    Spacer(Modifier.height(20.dp))
    Text(
        text = stringResource(R.string.create_method_prompt),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
        kind = CouiTextKind.HomeTitle,
        color = colors.title,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(16.dp))
    Group(colors = colors) {
        Column(Modifier.selectableGroup()) {
            methods.forEachIndexed { index, method ->
                val isSelected = selected == method
                val position = couiGroupPosition(index, methods.size)
                val interactionSource = remember { MutableInteractionSource() }
                val methodIcon =
                    when (method) {
                        CreateMethod.MANUAL -> Lucide.Pencil
                        CreateMethod.CLIPBOARD -> Lucide.ClipboardPaste
                        CreateMethod.QR_CODE -> Lucide.ScanQrCode
                    }
                Item(
                    modifier =
                        Modifier.couiItemMinHeight(position)
                            .couiButtonFeedback(
                                dark = CouiTheme.isDark,
                                interactionSource = interactionSource,
                                enabled = true,
                                list = true,
                            )
                            .selectable(
                                selected = isSelected,
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.RadioButton,
                                onClick = { onSelect(method) },
                            ),
                    icon = {
                        CouiIcon(
                            imageVector = methodIcon,
                            contentDescription = null,
                            modifier = Modifier.size(CouiPageDefaults.iconSize),
                            tint = if (isSelected) colors.accent else colors.title,
                        )
                    },
                    summary = {
                        Text(
                            text = stringResource(method.summaryRes),
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                        )
                    },
                    trailing = { RadioButton(selected = isSelected, enabled = true) },
                    contentPadding = couiItemContentPadding(position),
                ) {
                    Text(
                        text = stringResource(method.titleRes),
                        kind = CouiTextKind.ItemTitle,
                        color = colors.title,
                    )
                }
                if (index < methods.lastIndex) {
                    Divider(startIndent = couiIconDividerIndent)
                }
            }
        }
    }
    Spacer(Modifier.height(24.dp))
}
