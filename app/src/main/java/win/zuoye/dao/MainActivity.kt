package win.zuoye.dao

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.core.app.MultiWindowModeChangedInfo
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.itos.coui.layout.CouiPageDefaults
import java.io.File
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavEntryBuilder
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.navGraphicsTransition
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.PlanShare
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.ThemeMode
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.domain.ImportResult
import win.zuoye.dao.ui.about.AboutScreen
import win.zuoye.dao.ui.about.OpenSourceLicensesScreen
import win.zuoye.dao.ui.coui.CouiMainTabsShell
import win.zuoye.dao.ui.home.HomeScreen
import win.zuoye.dao.ui.onboarding.OnboardingScreen
import win.zuoye.dao.ui.scheme.PlanEditScreen
import win.zuoye.dao.ui.scheme.SchemeEditScreen
import win.zuoye.dao.ui.settings.SettingsScreen
import win.zuoye.dao.ui.share.SharePlanScreen
import win.zuoye.dao.ui.theme.AppTheme
import win.zuoye.dao.ui.theme.LocalMainBottomBarHostsTrailingAction
import win.zuoye.dao.ui.theme.LocalMainBottomBarPadding
import win.zuoye.dao.ui.theme.LocalMainBottomBarTrailingActions
import win.zuoye.dao.ui.theme.LocalPageBackdrop
import win.zuoye.dao.ui.theme.LocalTopAppBarCenterObstructionStart
import win.zuoye.dao.ui.theme.LocalTopBarStartInset
import win.zuoye.dao.ui.theme.LocalUiStyle
import win.zuoye.dao.ui.theme.MainBottomBarTrailingActions
import win.zuoye.dao.ui.theme.MiuixSymbolIcon
import win.zuoye.dao.ui.theme.optionalLayerBackdrop
import win.zuoye.dao.ui.theme.rememberPageLayerBackdrop
import win.zuoye.dao.ui.theme.rememberSymbolImageVector
import win.zuoye.dao.ui.update.UpdateDialog
import win.zuoye.dao.ui.update.UpdateInstallDialog
import win.zuoye.dao.update.AppUpdater
import win.zuoye.dao.update.UpdateDownloadState
import win.zuoye.dao.update.UpdateDownloadStore
import win.zuoye.dao.update.UpdateDownloadWorker
import win.zuoye.dao.update.UpdateInfo

@Serializable
private sealed interface AppRoute : NavKey {
    @Serializable data object Main : AppRoute

    @Serializable data object About : AppRoute

    @Serializable data object Licenses : AppRoute

    @Serializable data object SharePlan : AppRoute
}

@Serializable
private sealed interface EditorRoute : NavKey {
    @Serializable data object Tabs : EditorRoute

    @Serializable data class Edit(val scheme: Scheme, val autoFocusName: Boolean) : EditorRoute
}

class MainActivity : ComponentActivity() {

    /** 首帧数据是否读完；启动图据此决定什么时候撤下。 */
    @Volatile private var planReady = false
    private val installRequestState = mutableStateOf<File?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { !planReady }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        handleUpdateInstallIntent(intent)
        UpdateDownloadStore.restore(applicationContext)
        setContent {
            val mainViewModel: MainViewModel =
                viewModel(factory = MainViewModel.factory(applicationContext))
            val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
            val themeMode = uiState.document?.themeMode ?: ThemeMode.SYSTEM
            val uiStyle = uiState.document?.uiStyle ?: UiStyle.MIUIX
            val darkTheme =
                when (themeMode) {
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            AppTheme(themeMode = themeMode, uiStyle = uiStyle) {
                DaoApp(
                    mainViewModel = mainViewModel,
                    uiState = uiState,
                    requestedInstallApk = installRequestState.value,
                    onRequestInstallApk = { installRequestState.value = it },
                    onPlanReady = { planReady = true },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleUpdateInstallIntent(intent)
    }

    private fun handleUpdateInstallIntent(intent: Intent?) {
        if (intent?.action != UpdateDownloadWorker.ACTION_CONFIRM_UPDATE_INSTALL) return
        val path = intent.getStringExtra(UpdateDownloadWorker.EXTRA_APK_PATH) ?: return
        val updateDirectory =
            runCatching { File(cacheDir, "updates").canonicalFile }.getOrNull() ?: return
        val apk = runCatching { File(path).canonicalFile }.getOrNull() ?: return
        if (
            apk.parentFile == updateDirectory &&
                apk.isFile &&
                apk.extension.equals("apk", ignoreCase = true)
        ) {
            installRequestState.value = apk
        }
    }
}

@Composable
private fun DaoApp(
    mainViewModel: MainViewModel,
    uiState: MainUiState,
    requestedInstallApk: File?,
    onRequestInstallApk: (File?) -> Unit,
    onPlanReady: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val doc = uiState.document
    var baseTab by rememberSaveable { mutableStateOf(MainTab.Home) }
    val navBackStack = rememberNavBackStack<AppRoute>(AppRoute.Main)

    // 兜底：数据读取异常时也避免启动图一直停留
    LaunchedEffect(Unit) {
        delay(2_000.milliseconds)
        onPlanReady()
    }
    LaunchedEffect(doc != null) { if (doc != null) onPlanReady() }

    LaunchedEffect(uiState.corruptionBackup) {
        uiState.corruptionBackup?.let { backupName ->
            val message =
                if (backupName.isNotEmpty()) {
                    resources.getString(R.string.plan_data_recovered_with_backup, backupName)
                } else {
                    resources.getString(R.string.plan_data_recovered)
                }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            mainViewModel.acknowledgeCorruptionRecovery()
        }
    }

    LaunchedEffect(mainViewModel) {
        mainViewModel.events.collect { event ->
            when (event) {
                MainEvent.UpdateCheckFailed ->
                    Toast.makeText(context, R.string.update_check_failed, Toast.LENGTH_SHORT).show()
                is MainEvent.ImportFinished ->
                    Toast.makeText(
                            context,
                            event.result.localizedMessage(resources),
                            Toast.LENGTH_LONG,
                        )
                        .show()
            }
        }
    }

    val startUpdateDownload =
        rememberUpdateDownloadStarter(onStartDownload = mainViewModel::startUpdateDownload)

    fun navigateTo(route: AppRoute) {
        if (route == AppRoute.Main || route in navBackStack) return
        while (navBackStack.size > 1) navBackStack.removeLastOrNull()
        navBackStack.add(route)
    }

    fun popToMain() {
        while (navBackStack.size > 1) navBackStack.removeLastOrNull()
    }

    val rootNavigationContent: @Composable () -> Unit = {
        when {
            doc == null -> Box(Modifier.fillMaxSize())
            doc.activeScheme() == null && !doc.onboardingDone ->
                OnboardingScreen(
                    doc = doc,
                    onImportPlan = { mainViewModel.importPlan(it, completeOnboarding = true) },
                    onSaveDocument = mainViewModel::saveDocument,
                    onSkip = mainViewModel::skipOnboarding,
                )
            else -> {
                PageCardStack(backStack = navBackStack) {
                    entry<AppRoute.Main> {
                        MainTabs(
                            doc = doc,
                            current = baseTab,
                            isTopRoute = navBackStack.size == 1,
                            onSelectTab = { baseTab = it },
                            onSharePlan = { navigateTo(AppRoute.SharePlan) },
                            onOpenAbout = { navigateTo(AppRoute.About) },
                            onImportPlan = { mainViewModel.importPlan(it) },
                            onMutate = mainViewModel::mutate,
                            onUiStyleChange = mainViewModel::setUiStyle,
                            onDefaultGroupChange = mainViewModel::setDefaultGroup,
                            onSaveScheme = mainViewModel::saveScheme,
                            onDeleteScheme = mainViewModel::deleteScheme,
                            updateInfo = uiState.updateInfo,
                            showUpdateDialog = uiState.showUpdateDialog,
                            showUpdateInSettings = uiState.showUpdateInSettings,
                            onDismissUpdate = mainViewModel::dismissUpdate,
                            onStartUpdate = startUpdateDownload,
                            download = uiState.download,
                            onInstallDownloaded = { path -> onRequestInstallApk(File(path)) },
                        )
                    }
                    entry<AppRoute.About> {
                        LaunchedEffect(Unit) { mainViewModel.suppressUpdateDialog() }
                        AboutScreen(
                            onBack = ::popToMain,
                            onOpenLicenses = {
                                if (AppRoute.Licenses !in navBackStack) {
                                    navBackStack.add(AppRoute.Licenses)
                                }
                            },
                            updateInfo = uiState.updateInfo,
                            updateCheckInProgress = uiState.updateCheckInProgress,
                            updateChecked = uiState.updateChecked,
                            onCheckForUpdate = mainViewModel::checkForUpdateNow,
                        )
                    }
                    entry<AppRoute.Licenses> {
                        OpenSourceLicensesScreen(
                            onBack = {
                                if (navBackStack.lastOrNull() == AppRoute.Licenses) {
                                    navBackStack.removeLastOrNull()
                                }
                            },
                        )
                    }
                    entry<AppRoute.SharePlan> { SharePlanScreen(doc = doc, onBack = ::popToMain) }
                }
            }
        }
    }

    if (LocalUiStyle.current == UiStyle.COUI) {
        Box(Modifier.fillMaxSize()) {
            rootNavigationContent()
            UpdateInstallHost(
                requestedInstallApk = requestedInstallApk,
                onRequestInstallApk = onRequestInstallApk,
            )
        }
    } else {
        // Miuix 模式下根 Scaffold 提供常驻弹层宿主，覆盖首次引导和主界面两种状态；
        // Tier 2 pageBackdrop 包裹导航内容，UpdateInstallHost 与 Scaffold popupHost 均留在采样层之外。
        Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0)) { _ ->
            val pageBackdrop = rememberPageLayerBackdrop()
            CompositionLocalProvider(LocalPageBackdrop provides pageBackdrop) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().optionalLayerBackdrop(pageBackdrop)) {
                        rootNavigationContent()
                    }
                    UpdateInstallHost(
                        requestedInstallApk = requestedInstallApk,
                        onRequestInstallApk = onRequestInstallApk,
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberUpdateDownloadStarter(onStartDownload: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            onStartDownload()
            if (!granted) {
                Toast.makeText(
                        context,
                        R.string.update_notification_permission_required,
                        Toast.LENGTH_LONG,
                    )
                    .show()
            }
        }
    return {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
        ) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onStartDownload()
        }
    }
}

@Composable
private fun UpdateInstallHost(
    requestedInstallApk: File?,
    onRequestInstallApk: (File?) -> Unit,
) {
    val context = LocalContext.current
    var pendingPermissionInstall by remember { mutableStateOf<File?>(null) }
    var shownInstallApk by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(requestedInstallApk) {
        if (requestedInstallApk != null) shownInstallApk = requestedInstallApk
    }

    // 缺少通知权限时无法看到完成通知，冷启动时仅在已授权安装未知应用时补弹安装提示。
    LaunchedEffect(Unit) {
        val canInstall =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                context.packageManager.canRequestPackageInstalls()
        if (canInstall) {
            UpdateDownloadStore.pending(context)?.let(onRequestInstallApk)
        }
    }

    fun openInstaller(apk: File) {
        runCatching { AppUpdater.installApk(context, apk) }
            .onSuccess { UpdateDownloadStore.clear(context) }
            .onFailure {
                Toast.makeText(context, R.string.update_install_failed, Toast.LENGTH_LONG).show()
            }
    }

    val unknownSourcesLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            val apk = pendingPermissionInstall
            pendingPermissionInstall = null
            if (
                apk != null &&
                    (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                        context.packageManager.canRequestPackageInstalls())
            ) {
                openInstaller(apk)
            } else {
                Toast.makeText(
                        context,
                        R.string.update_install_permission_required,
                        Toast.LENGTH_LONG,
                    )
                    .show()
            }
        }

    fun requestInstall(apk: File) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
        ) {
            pendingPermissionInstall = apk
            Toast.makeText(context, R.string.update_install_permission_required, Toast.LENGTH_LONG)
                .show()
            runCatching {
                unknownSourcesLauncher.launch(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        "package:${context.packageName}".toUri(),
                    ),
                )
            }
                .onFailure {
                    pendingPermissionInstall = null
                    Toast.makeText(
                            context,
                            R.string.update_install_permission_required,
                            Toast.LENGTH_LONG,
                        )
                        .show()
                }
        } else {
            openInstaller(apk)
        }
    }

    UpdateInstallDialog(
        show = requestedInstallApk != null,
        onDismiss = {
            onRequestInstallApk(null)
            UpdateDownloadStore.clear(context)
        },
        onInstall = {
            val apk = shownInstallApk ?: return@UpdateInstallDialog
            onRequestInstallApk(null)
            requestInstall(apk)
        },
    )
}

@Composable
private fun MainTabs(
    doc: PlanDocument,
    current: MainTab,
    isTopRoute: Boolean,
    onSelectTab: (MainTab) -> Unit,
    onSharePlan: () -> Unit,
    onOpenAbout: () -> Unit,
    onImportPlan: (PlanShare) -> Unit,
    onMutate: (transform: (PlanDocument) -> PlanDocument) -> Unit,
    onUiStyleChange: (UiStyle) -> Unit,
    onDefaultGroupChange: (schemeId: Long, groupId: Long) -> Unit,
    onSaveScheme: (schemeId: Long, editedDocument: PlanDocument) -> Unit,
    onDeleteScheme: (schemeId: Long) -> Unit,
    updateInfo: UpdateInfo?,
    showUpdateDialog: Boolean,
    showUpdateInSettings: Boolean,
    onDismissUpdate: () -> Unit,
    onStartUpdate: () -> Unit,
    download: UpdateDownloadState,
    onInstallDownloaded: (String) -> Unit,
) {
    val tabs = MainTab.entries
    val pagerState = rememberPagerState(initialPage = current.ordinal) { tabs.size }
    val editorStack = rememberNavBackStack<EditorRoute>(EditorRoute.Tabs)
    var planSelectionActive by remember { mutableStateOf(false) }

    fun closeSchemeEditor() {
        if (editorStack.size > 1) editorStack.removeLastOrNull()
    }

    fun openSchemeEditor(scheme: Scheme, autoFocusName: Boolean) {
        if (editorStack.size == 1) editorStack.add(EditorRoute.Edit(scheme, autoFocusName))
    }

    LaunchedEffect(current) {
        if (pagerState.currentPage != current.ordinal) {
            pagerState.animateScrollToPage(
                page = current.ordinal,
                animationSpec = tween(durationMillis = 280, easing = EaseInOut),
            )
        }
    }
    LaunchedEffect(pagerState.settledPage) {
        tabs.getOrNull(pagerState.settledPage)?.let { tab -> if (tab != current) onSelectTab(tab) }
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled =
            isTopRoute && editorStack.size == 1 && current != MainTab.Home && !planSelectionActive,
        onBackCompleted = { onSelectTab(MainTab.Home) },
    )

    PageCardStack(backStack = editorStack) {
        entry<EditorRoute.Tabs> {
            val pagerContent: @Composable (Modifier) -> Unit = { pagerModifier ->
                HorizontalPager(
                    state = pagerState,
                    modifier = pagerModifier,
                    // 保持全部页签组合状态，避免切去设置页后日历位置重置
                    beyondViewportPageCount = tabs.size - 1,
                    overscrollEffect = null,
                    userScrollEnabled = editorStack.size == 1 && !planSelectionActive,
                ) { page ->
                    when (tabs[page]) {
                        MainTab.Home ->
                            HomeScreen(
                                doc = doc,
                                onSharePlan = onSharePlan,
                                onOpenPlan = {
                                    val activeScheme = doc.activeScheme()
                                    if (activeScheme == null) {
                                        onSelectTab(MainTab.Config)
                                    } else {
                                        openSchemeEditor(activeScheme, false)
                                    }
                                },
                                onDefaultGroupChange = onDefaultGroupChange,
                            )
                        MainTab.Config ->
                            PlanEditScreen(
                                doc = doc,
                                onBack = { onSelectTab(MainTab.Home) },
                                onImportPlan = onImportPlan,
                                onMutate = onMutate,
                                showBackButton = false,
                                backEnabled =
                                    isTopRoute &&
                                        editorStack.size == 1 &&
                                        pagerState.settledPage == page &&
                                        planSelectionActive,
                                onSelectionChange = { planSelectionActive = it },
                                onEditScheme = ::openSchemeEditor,
                            )
                        MainTab.Settings ->
                            SettingsScreen(
                                doc = doc,
                                updateInfo = updateInfo.takeIf { showUpdateInSettings },
                                download = download,
                                onInstallDownloaded = onInstallDownloaded,
                                onOpenAbout = onOpenAbout,
                                onDownloadUpdate = onStartUpdate,
                                onThemeModeChange = { themeMode ->
                                    onMutate { plan -> plan.copy(themeMode = themeMode) }
                                },
                                onUiStyleChange = onUiStyleChange,
                                onWeekStartDayChange = { weekStartDay ->
                                    onMutate { plan -> plan.copy(weekStartDay = weekStartDay) }
                                },
                                onCalendarViewModeChange = { mode ->
                                    onMutate { plan -> plan.copy(calendarViewMode = mode) }
                                },
                                onCheckUpdatesOnLaunchChange = { enabled ->
                                    onMutate { plan -> plan.copy(checkUpdatesOnLaunch = enabled) }
                                },
                                onUpdateChannelChange = { channel ->
                                    onMutate { plan -> plan.copy(updateChannel = channel) }
                                },
                            )
                    }
                }
            }

            if (LocalUiStyle.current == UiStyle.COUI) {
                CouiMainTabsShell(
                    selectedIndex = current.ordinal,
                    pagerState = pagerState,
                    selectionActive = planSelectionActive,
                    onSelectIndex = { index -> tabs.getOrNull(index)?.let(onSelectTab) },
                    overlayContent = {
                        UpdateDialog(
                            show = showUpdateDialog,
                            update = updateInfo,
                            onDismiss = onDismissUpdate,
                            onUpdate = onStartUpdate,
                        )
                    },
                ) {
                    pagerContent(Modifier.fillMaxSize())
                }
            } else {
                val navItems = rememberMainNavItems()
                val tabsBackdrop = rememberPageLayerBackdrop()
                val trailingActions = remember { MainBottomBarTrailingActions() }
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val useNavigationRail = maxWidth >= 600.dp
                    if (useNavigationRail) {
                        val railState = rememberGlassNavigationRailState(initialExpanded = false)
                        val topBarStartInset =
                            remember(railState) {
                                {
                                    lerp(
                                        railState.collapsedWidth + railState.collapsedStart,
                                        GlassNavigationRailDefaults.ExpandedWidth +
                                            GlassNavigationRailDefaults.Margin,
                                        railState.progress,
                                    )
                                }
                            }
                        Box(Modifier.fillMaxSize()) {
                            CompositionLocalProvider(
                                LocalMainBottomBarPadding provides 0.dp,
                                LocalMainBottomBarHostsTrailingAction provides false,
                                LocalMainBottomBarTrailingActions provides trailingActions,
                                LocalTopBarStartInset provides topBarStartInset,
                                LocalTopAppBarCenterObstructionStart provides
                                    railState.collapsedStart,
                            ) {
                                Box(Modifier.fillMaxSize().optionalLayerBackdrop(tabsBackdrop)) {
                                    pagerContent(Modifier.fillMaxSize())
                                }
                            }
                            GlassNavigationRail(
                                items = navItems,
                                selectedIndex = current.ordinal,
                                onSelect = { index ->
                                    if (!planSelectionActive) {
                                        tabs.getOrNull(index)?.let(onSelectTab)
                                    }
                                },
                                backdrop = tabsBackdrop,
                                state = railState,
                            )
                            UpdateDialog(
                                show = showUpdateDialog,
                                update = updateInfo,
                                onDismiss = onDismissUpdate,
                                onUpdate = onStartUpdate,
                            )
                        }
                    } else {
                        val consumedBottomInsets =
                            WindowInsets.systemBars
                                .union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Bottom)
                        val activeActionTab =
                            when {
                                planSelectionActive -> null
                                current == MainTab.Home && trailingActions.homeToday.visible ->
                                    MainTab.Home
                                current == MainTab.Config && trailingActions.planAdd.visible ->
                                    MainTab.Config
                                else -> null
                            }
                        var lastActionTab by remember { mutableStateOf(MainTab.Home) }
                        val displayedActionTab = activeActionTab ?: lastActionTab
                        SideEffect {
                            if (activeActionTab != null) {
                                lastActionTab = activeActionTab
                            }
                        }
                        val latestActiveActionTab by rememberUpdatedState(activeActionTab)
                        val latestDisplayedActionTab by rememberUpdatedState(displayedActionTab)
                        Scaffold(
                            popupHost = {},
                            bottomBar = {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    GlassNavigationBar(
                                        items = navItems,
                                        selectedIndex = current.ordinal,
                                        onSelect = { index ->
                                            if (!planSelectionActive) {
                                                tabs.getOrNull(index)?.let(onSelectTab)
                                            }
                                        },
                                        backdrop = tabsBackdrop,
                                        modifier =
                                            Modifier.widthIn(max = 420.dp)
                                                .padding(horizontal = 24.dp),
                                        visible = !planSelectionActive,
                                        trailingAction =
                                            if (activeActionTab != null) {
                                                {
                                                    GlassFloatingActionButton(
                                                        onClick = {
                                                            when (latestActiveActionTab) {
                                                                MainTab.Home ->
                                                                    if (
                                                                        trailingActions.homeToday
                                                                            .visible
                                                                    ) {
                                                                        trailingActions.homeToday
                                                                            .onClick()
                                                                    }
                                                                MainTab.Config ->
                                                                    if (
                                                                        trailingActions.planAdd
                                                                            .visible
                                                                    ) {
                                                                        trailingActions.planAdd
                                                                            .onClick()
                                                                    }
                                                                MainTab.Settings,
                                                                null -> Unit
                                                            }
                                                        },
                                                        backdrop = tabsBackdrop,
                                                        size = GlassNavigationBarDefaults.Height,
                                                        fill = MiuixTheme.colorScheme.primary,
                                                    ) {
                                                        AnimatedContent(
                                                            targetState = latestDisplayedActionTab,
                                                            transitionSpec = {
                                                                (fadeIn(tween(150)) +
                                                                        scaleIn(
                                                                            initialScale = 0.85f,
                                                                            animationSpec =
                                                                                tween(150),
                                                                        ))
                                                                    .togetherWith(
                                                                        fadeOut(tween(100)) +
                                                                            scaleOut(
                                                                                targetScale = 0.85f,
                                                                                animationSpec =
                                                                                    tween(100),
                                                                            ),
                                                                    )
                                                                    .using(
                                                                        SizeTransform(clip = false),
                                                                    )
                                                            },
                                                            contentAlignment = Alignment.Center,
                                                            label = "bottomBarTrailingAction",
                                                        ) { actionTab ->
                                                            when (actionTab) {
                                                                MainTab.Config ->
                                                                    MiuixSymbolIcon(
                                                                        symbol =
                                                                            MiuixIcons.Symbol.Add,
                                                                        contentDescription =
                                                                            stringResource(
                                                                                R.string
                                                                                    .action_add_plan,
                                                                            ),
                                                                        modifier =
                                                                            Modifier.size(28.dp),
                                                                        tint =
                                                                            MiuixTheme.colorScheme
                                                                                .onPrimary,
                                                                    )
                                                                MainTab.Home,
                                                                MainTab.Settings ->
                                                                    Text(
                                                                        text =
                                                                            stringResource(
                                                                                R.string
                                                                                    .today_short,
                                                                            ),
                                                                        style =
                                                                            MiuixTheme.textStyles
                                                                                .title3,
                                                                        color =
                                                                            MiuixTheme.colorScheme
                                                                                .onPrimary,
                                                                        maxLines = 1,
                                                                    )
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                null
                                            },
                                    )
                                }
                            },
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        ) { padding ->
                            CompositionLocalProvider(
                                LocalMainBottomBarPadding provides padding.calculateBottomPadding(),
                                LocalMainBottomBarHostsTrailingAction provides true,
                                LocalMainBottomBarTrailingActions provides trailingActions,
                            ) {
                                Box(
                                    Modifier.fillMaxSize()
                                        .optionalLayerBackdrop(tabsBackdrop)
                                        .consumeWindowInsets(consumedBottomInsets),
                                ) {
                                    pagerContent(Modifier.fillMaxSize())
                                }
                            }
                            UpdateDialog(
                                show = showUpdateDialog,
                                update = updateInfo,
                                onDismiss = onDismissUpdate,
                                onUpdate = onStartUpdate,
                            )
                        }
                    }
                }
            }
        }
        entry<EditorRoute.Edit> { route ->
            val editorScheme = route.scheme
            SchemeEditScreen(
                doc = doc,
                scheme = editorScheme,
                autoFocusName = route.autoFocusName,
                onBack = { closeSchemeEditor() },
                onSave = { editedDocument ->
                    onSaveScheme(editorScheme.id, editedDocument)
                    closeSchemeEditor()
                },
                onDelete = {
                    onDeleteScheme(editorScheme.id)
                    closeSchemeEditor()
                },
            )
        }
    }
}

private enum class MainTab {
    Home,
    Config,
    Settings,
}

private data class MainTabItem(val tab: MainTab, val symbol: VariableSymbol, val labelRes: Int)

private val MAIN_TAB_ITEMS =
    listOf(
        MainTabItem(MainTab.Home, MiuixIcons.Symbol.HomeScreen, R.string.nav_home),
        MainTabItem(MainTab.Config, MiuixIcons.Symbol.Edit, R.string.nav_config),
        MainTabItem(MainTab.Settings, MiuixIcons.Symbol.Settings, R.string.nav_settings),
    )

@Composable
private fun rememberMainNavItems(): List<GlassNavigationItem> {
    val homeLabel = stringResource(MAIN_TAB_ITEMS[0].labelRes)
    val configLabel = stringResource(MAIN_TAB_ITEMS[1].labelRes)
    val settingsLabel = stringResource(MAIN_TAB_ITEMS[2].labelRes)
    val homeIcon = rememberSymbolImageVector(MAIN_TAB_ITEMS[0].symbol)
    val configIcon = rememberSymbolImageVector(MAIN_TAB_ITEMS[1].symbol)
    val settingsIcon = rememberSymbolImageVector(MAIN_TAB_ITEMS[2].symbol)
    return remember(homeLabel, configLabel, settingsLabel, homeIcon, configIcon, settingsIcon) {
        listOf(
            GlassNavigationItem(icon = homeIcon, label = homeLabel),
            GlassNavigationItem(icon = configIcon, label = configLabel),
            GlassNavigationItem(icon = settingsIcon, label = settingsLabel),
        )
    }
}

@Composable
private fun rememberIsInMultiWindowMode(): Boolean {
    val context = LocalContext.current
    val activity = remember(context) { context.findComponentActivity() }
    var inMultiWindow by
        remember(activity) { mutableStateOf(activity?.isInMultiWindowMode == true) }
    DisposableEffect(activity) {
        if (activity == null) return@DisposableEffect onDispose {}
        val listener =
            Consumer<MultiWindowModeChangedInfo> { info ->
                inMultiWindow = info.isInMultiWindowMode
            }
        activity.addOnMultiWindowModeChangedListener(listener)
        inMultiWindow = activity.isInMultiWindowMode
        onDispose { activity.removeOnMultiWindowModeChangedListener(listener) }
    }
    return inMultiWindow
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? =
    when (this) {
        is ComponentActivity -> this
        is ContextWrapper -> baseContext.findComponentActivity()
        else -> null
    }

// 被覆盖页面留在原地，仅顶层页面随手势或转场平移。
private val CardTransition =
    navGraphicsTransition(dismissDirection = NavSwipeDirection.LeftToRight) { scope ->
        translationX = -scope.relativeDepth.coerceAtMost(0f) * scope.layoutSize.width
    }

@Composable
private fun PageCardStack(
    backStack: NavBackStack,
    modifier: Modifier = Modifier,
    entries: NavEntryBuilder.() -> Unit,
) {
    val backgroundColor =
        if (LocalUiStyle.current == UiStyle.COUI) {
            CouiPageDefaults.themeColors().background
        } else {
            MiuixTheme.colorScheme.surface
        }
    val inMultiWindow = rememberIsInMultiWindowMode()
    val systemCornerRadius = rememberNavSystemCornerRadius()
    NavDisplay(
        backStack = backStack,
        modifier = modifier.fillMaxSize().background(backgroundColor),
        onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
        transition = CardTransition,
        effects =
            NavDisplayEffects(
                cornerClipRadius = if (inMultiWindow) 0.dp else systemCornerRadius,
                backdropColor = backgroundColor,
            ),
        content = entries,
    )
}

private const val IMPORT_OMIT_MARKER = "\u0000"
private val IMPORT_OMIT_PATTERN = Regex("\u0000\\s*(?:、|and)\\s*")

private fun ImportResult.localizedMessage(resources: Resources): String {
    if (!changed && schemesSkipped > 0) return resources.getString(R.string.import_duplicate_only)
    if (!changed) return resources.getString(R.string.import_nothing)
    val shifts =
        if (templatesAdded > 0) {
            resources.getQuantityString(R.plurals.shift_count, templatesAdded, templatesAdded)
        } else {
            ""
        }
    val plans =
        if (schemesAdded > 0) {
            resources.getQuantityString(R.plurals.plan_count, schemesAdded, schemesAdded)
        } else {
            ""
        }
    // 仅导入单类内容时去掉模板里的占位分隔符，避免显示“0 个班次”或“0 个方案”
    val first = if (shifts.isNotEmpty() && plans.isNotEmpty()) shifts else IMPORT_OMIT_MARKER
    val second = if (shifts.isNotEmpty() && plans.isNotEmpty()) plans else shifts.ifEmpty { plans }
    val rawResult =
        if (schemesSkipped > 0) {
            val duplicates =
                resources.getQuantityString(
                    R.plurals.duplicate_plan_count,
                    schemesSkipped,
                    schemesSkipped,
                )
            resources.getString(R.string.import_success_skipped, first, second, duplicates)
        } else {
            resources.getString(R.string.import_success, first, second)
        }
    val result =
        if (first == IMPORT_OMIT_MARKER) {
            rawResult.replace(IMPORT_OMIT_PATTERN, "")
        } else {
            rawResult
        }
    return if (!activated && schemesAdded > 0) {
        result + resources.getString(R.string.import_switch_hint)
    } else {
        result
    }
}
