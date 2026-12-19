package win.zuoye.dao.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import win.zuoye.dao.R
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.PlanShare
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.share.clipboardText
import win.zuoye.dao.ui.components.rememberPlanImportActions
import win.zuoye.dao.ui.scheme.SchemeEditScreen
import win.zuoye.dao.ui.scheme.createDefaultScheme
import win.zuoye.dao.ui.theme.LocalUiStyle
import win.zuoye.dao.ui.theme.optionalLayerBackdrop
import win.zuoye.dao.ui.theme.rememberPageLayerBackdrop

internal enum class CreateMethod(val titleRes: Int, val summaryRes: Int) {
    MANUAL(R.string.create_manual, R.string.create_manual_summary),
    CLIPBOARD(R.string.create_clipboard, R.string.create_clipboard_summary),
    QR_CODE(R.string.create_qr, R.string.create_qr_summary),
}

@Composable
fun OnboardingScreen(
    doc: PlanDocument,
    onImportPlan: (PlanShare) -> Unit,
    onSaveDocument: (PlanDocument) -> Unit,
    onSkip: (() -> Unit)?,
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiOnboardingScreen(
            doc = doc,
            onImportPlan = onImportPlan,
            onSaveDocument = onSaveDocument,
            onSkip = onSkip,
        )
        return
    }
    val context = LocalContext.current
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
    val scrollBehavior = MiuixScrollBehavior()
    val localBackdrop = rememberPageLayerBackdrop()

    Scaffold(
        popupHost = {},
        topBar = {
            GlassTopAppBar(
                title = stringResource(R.string.onboarding_title),
                progressiveBlur = true,
                backdrop = localBackdrop,
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            Row(
                Modifier.fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onSkip != null) {
                    TextButton(
                        text = stringResource(R.string.action_skip_configuration),
                        onClick = onSkip,
                        colors =
                            ButtonDefaults.textButtonColors(
                                textColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            ),
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        when (createMethod) {
                            CreateMethod.MANUAL -> manualMode = true
                            CreateMethod.CLIPBOARD -> planImport.importText(context.clipboardText())
                            CreateMethod.QR_CODE -> planImport.scan()
                            null -> Unit
                        }
                    },
                    enabled = createMethod != null,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.action_next))
                }
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Box(Modifier.fillMaxSize().optionalLayerBackdrop(localBackdrop)) {
            Column(
                Modifier.fillMaxSize()
                    .consumeWindowInsets(padding)
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(rememberScrollState(), overscrollEffect = null)
                    .padding(padding)
                    .imePadding(),
            ) {
                CreateMethodStep(selected = createMethod, onSelect = { createMethod = it })
            }
        }
    }
}

@Composable
private fun CreateMethodStep(
    selected: CreateMethod?,
    onSelect: (CreateMethod) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.create_method_prompt),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            style = MiuixTheme.textStyles.title2,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        CreateMethod.entries.forEach { method ->
            val isSelected = selected == method
            Card(
                onClick = { onSelect(method) },
                modifier =
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp),
                colors =
                    CardDefaults.defaultColors(
                        color =
                            if (isSelected) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.surfaceContainer
                            },
                        contentColor =
                            if (isSelected) {
                                MiuixTheme.colorScheme.onPrimary
                            } else {
                                MiuixTheme.colorScheme.onSurface
                            },
                    ),
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp)) {
                    Text(
                        text = stringResource(method.titleRes),
                        style = MiuixTheme.textStyles.main,
                        fontWeight = FontWeight.SemiBold,
                        color =
                            if (isSelected) {
                                MiuixTheme.colorScheme.onPrimary
                            } else {
                                MiuixTheme.colorScheme.onSurface
                            },
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(method.summaryRes),
                        style = MiuixTheme.textStyles.footnote1,
                        color =
                            if (isSelected) {
                                MiuixTheme.colorScheme.onPrimary
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            },
                    )
                }
            }
        }
    }
}
