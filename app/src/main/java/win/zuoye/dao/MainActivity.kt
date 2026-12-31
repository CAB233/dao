package win.zuoye.dao

import android.Manifest
import android.app.ActivityManager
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
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.HomeFill
import top.yukonga.miuix.kmp.icon.symbol.NotesFill
import top.yukonga.miuix.kmp.icon.symbol.SettingsFill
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
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.springAnimateToPage
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.PlanShare
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.ThemeMode
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.domain.ImportResult
import win.zuoye.dao.share.findComponentActivity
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
import win.zuoye.dao.ui.theme.LocalMainTopBarTitleAlpha
import win.zuoye.dao.ui.theme.LocalMainWideScreen
import win.zuoye.dao.ui.theme.LocalPageBackdrop
import win.zuoye.dao.ui.theme.LocalTopAppBarCenterObstructionStart
import win.zuoye.dao.ui.theme.LocalTopBarStartInset
import win.zuoye.dao.ui.theme.LocalUiStyle
import win.zuoye.dao.ui.theme.MainBarActionStates
import win.zuoye.dao.ui.theme.MiuixSymbolIcon
import win.zuoye.dao.ui.theme.WideScreenBreakpoint
import win.zuoye.dao.ui.theme.optionalLayerBackdrop
import win.zuoye.dao.ui.theme.rememberPageLayerBackdrop
import win.zuoye.dao.ui.theme.rememberSymbolImageVector
import win.zuoye.dao.ui.theme.rememberTransparentLayerBackdrop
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
            AppTheme(themeMode = themeMode, uiStyle = uiStyle) {
                val surfaceColor =
                    if (LocalUiStyle.current == UiStyle.COUI) {
                        CouiPageDefaults.themeColors().background
                    } else {
                        MiuixTheme.colorScheme.surface
                    }
                val lightBars = surfaceColor.luminance() >= 0.5f
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = lightBars
                        isAppearanceLightNavigationBars = lightBars
                    }
                }
                LaunchedEffect(surfaceColor) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val argb = surfaceColor.toArgb()
                        setTaskDescription(
                            ActivityManager.TaskDescription.Builder()
                                .setPrimaryColor(argb)
                                .setBackgroundColor(argb)
                                .setStatusBarColor(argb)
                                .setNavigationBarColor(argb)
                                .build(),
                        )
                    }
                }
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
        val apk = AppUpdater.resolveCachedApk(this, path) ?: return
        if (apk.extension.equals("apk", ignoreCase = true)) {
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

    fun popToMain() {
        while (navBackStack.size > 1) navBackStack.removeLastOrNull()
    }

    fun navigateTo(route: AppRoute) {
        if (route == AppRoute.Main || route in navBackStack) return
        popToMain()
        navBackStack.add(route)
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
                            onBack = {
                                if (navBackStack.lastOrNull() == AppRoute.About) popToMain()
                            },
                            onOpenLicenses = {
                                if (
                                    navBackStack.lastOrNull() == AppRoute.About &&
                                        AppRoute.Licenses !in navBackStack
                                ) {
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
                    entry<AppRoute.SharePlan> {
                        SharePlanScreen(
                            doc = doc,
                            onBack = {
                                if (navBackStack.lastOrNull() == AppRoute.SharePlan) popToMain()
                            },
                        )
                    }
                }
            }
        }
    }

    val installHost: @Composable () -> Unit = {
        UpdateInstallHost(
            requestedInstallApk = requestedInstallApk,
            onRequestInstallApk = onRequestInstallApk,
        )
    }

    if (LocalUiStyle.current == UiStyle.COUI) {
        Box(Modifier.fillMaxSize()) {
            rootNavigationContent()
            installHost()
        }
    } else {
        // Miuix 模式下根 Scaffold 提供常驻弹层宿主，覆盖首次引导和主界面两种状态；
        // Tier 2 pageBackdrop 包裹不透明导航内容，UpdateInstallHost 与 Scaffold popupHost 均留在采样层之外。
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { _ ->
            val pageBackdrop = rememberTransparentLayerBackdrop()
            CompositionLocalProvider(LocalPageBackdrop provides pageBackdrop) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().optionalLayerBackdrop(pageBackdrop)) {
                        rootNavigationContent()
                    }
                    installHost()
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

    fun canInstallPackages(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    fun showPermissionToast() {
        Toast.makeText(context, R.string.update_install_permission_required, Toast.LENGTH_LONG)
            .show()
    }

    LaunchedEffect(requestedInstallApk) {
        if (requestedInstallApk != null) shownInstallApk = requestedInstallApk
    }

    // 缺少通知权限时无法看到完成通知，冷启动时仅在已授权安装未知应用时补弹安装提示。
    LaunchedEffect(Unit) {
        if (canInstallPackages()) {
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
            if (apk != null && canInstallPackages()) {
                openInstaller(apk)
            } else {
                showPermissionToast()
            }
        }

    fun requestInstall(apk: File) {
        if (!canInstallPackages()) {
            pendingPermissionInstall = apk
            showPermissionToast()
            runCatching {
                unknownSourcesLauncher.launch(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        "package:${context.packageName}".toUri(),
                    ),
                )
            }
                .onFailure { pendingPermissionInstall = null }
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

@Stable
private class MainTabNavigator(
    val state: PagerState,
    private val scope: CoroutineScope,
) {
    private var motion: Job? = null
    private var tapped by mutableStateOf<Int?>(null)

    val selectedPage: Int
        get() = tapped ?: state.currentPage

    fun select(index: Int, animate: Boolean = true) {
        if (index == tapped) return
        if (!state.isScrollInProgress && index == selectedPage) return
        motion?.cancel()
        tapped = index
        val job = scope.launch {
            if (animate) state.springAnimateToPage(index) else state.scrollToPage(index)
        }
        motion = job
        job.invokeOnCompletion {
            if (motion === job) {
                tapped = null
                motion = null
            }
        }
    }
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
    val scope = rememberCoroutineScope()
    val tabNav = remember(pagerState, scope) { MainTabNavigator(pagerState, scope) }
    val editorStack = rememberNavBackStack<EditorRoute>(EditorRoute.Tabs)
    var planSelectionActive by remember { mutableStateOf(false) }
    val swipeEnabled = editorStack.size == 1 && !planSelectionActive
    val selectedTab = tabs.getOrNull(tabNav.selectedPage) ?: current

    fun closeSchemeEditor() {
        if (editorStack.lastOrNull() is EditorRoute.Edit) editorStack.removeLastOrNull()
    }

    fun openSchemeEditor(scheme: Scheme, autoFocusName: Boolean) {
        if (editorStack.size == 1) editorStack.add(EditorRoute.Edit(scheme, autoFocusName))
    }

    LaunchedEffect(pagerState.settledPage) {
        tabs.getOrNull(pagerState.settledPage)?.let { tab -> if (tab != current) onSelectTab(tab) }
    }
    LaunchedEffect(pagerState, swipeEnabled) {
        if (
            !swipeEnabled &&
                (pagerState.isScrollInProgress || pagerState.currentPageOffsetFraction != 0f)
        ) {
            pagerState.requestScrollToPage(pagerState.currentPage)
        }
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled =
            isTopRoute &&
                editorStack.size == 1 &&
                selectedTab != MainTab.Home &&
                !planSelectionActive,
        onBackCompleted = { tabNav.select(MainTab.Home.ordinal) },
    )

    PageCardStack(backStack = editorStack) {
        entry<EditorRoute.Tabs> {
            val flingBehavior =
                PagerDefaults.flingBehavior(
                    state = pagerState,
                    snapAnimationSpec = PagerNavigationSpringSpec,
                )
            val pagerContent: @Composable (Modifier) -> Unit = { pagerModifier ->
                HorizontalPager(
                    state = pagerState,
                    modifier = pagerModifier,
                    // 保持全部页签组合状态，避免切去设置页后日历位置重置
                    beyondViewportPageCount = tabs.size - 1,
                    flingBehavior = flingBehavior,
                    overscrollEffect = null,
                    userScrollEnabled = swipeEnabled,
                ) { page ->
                    when (tabs[page]) {
                        MainTab.Home ->
                            HomeScreen(
                                doc = doc,
                                onSharePlan = onSharePlan,
                                onOpenPlan = {
                                    val activeScheme = doc.activeScheme()
                                    if (activeScheme == null) {
                                        tabNav.select(MainTab.Config.ordinal)
                                    } else {
                                        openSchemeEditor(activeScheme, false)
                                    }
                                },
                                onDefaultGroupChange = onDefaultGroupChange,
                            )
                        MainTab.Config ->
                            PlanEditScreen(
                                doc = doc,
                                onBack = { tabNav.select(MainTab.Home.ordinal) },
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
                                onUiStyleChange = { style ->
                                    onMutate { plan -> plan.copy(uiStyle = style) }
                                },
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

            val updateOverlay: @Composable () -> Unit = {
                UpdateDialog(
                    show = showUpdateDialog,
                    update = updateInfo,
                    onDismiss = onDismissUpdate,
                    onUpdate = onStartUpdate,
                )
            }

            if (LocalUiStyle.current == UiStyle.COUI) {
                CouiMainTabsShell(
                    selectedIndex = tabNav.selectedPage,
                    pagerState = pagerState,
                    selectionActive = planSelectionActive,
                    onSelectIndex = { index ->
                        if (!planSelectionActive && index in tabs.indices) {
                            tabNav.select(index)
                        }
                    },
                    overlayContent = updateOverlay,
                ) {
                    pagerContent(Modifier.fillMaxSize())
                }
            } else {
                MiuixMainTabsShell(
                    current = selectedTab,
                    selectionActive = planSelectionActive,
                    onSelectIndex = { index, animate ->
                        if (!planSelectionActive && index in tabs.indices) {
                            tabNav.select(index, animate = animate)
                        }
                    },
                    overlayContent = updateOverlay,
                ) {
                    pagerContent(Modifier.fillMaxSize())
                }
            }
        }
        entry<EditorRoute.Edit> { route ->
            val editorScheme = route.scheme
            SchemeEditScreen(
                doc = doc,
                scheme = editorScheme,
                autoFocusName = route.autoFocusName,
                onBack = ::closeSchemeEditor,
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

@Composable
private fun MiuixMainTabsShell(
    current: MainTab,
    selectionActive: Boolean,
    onSelectIndex: (index: Int, animate: Boolean) -> Unit,
    overlayContent: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val navItems = rememberMainNavItems()
    val trailingActions = remember { MainBarActionStates() }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= WideScreenBreakpoint) {
            val behindRailBackdrop = rememberTransparentLayerBackdrop()
            val railState = rememberGlassNavigationRailState(initialExpanded = false)
            val safeInsets =
                WindowInsets.systemBars
                    .union(WindowInsets.captionBar)
                    .union(WindowInsets.displayCutout)
            val alignedRailInsets =
                remember(safeInsets) {
                    safeInsets.union(WindowInsets(top = GlassNavigationRailDefaults.MinTopInset))
                }
            val railExpandedInset =
                GlassNavigationRailDefaults.ExpandedWidth + GlassNavigationRailDefaults.Margin
            val topBarStartInset =
                remember(railState) { { railExpandedInset * railState.progress } }
            val topBarTitleAlpha = remember(railState) { { railState.progress } }
            val centerObstructionStart =
                if (!railState.expanded && railState.collapsedWidth > 0.dp) {
                    railState.collapsedStart
                } else {
                    Dp.Unspecified
                }
            Box(Modifier.fillMaxSize()) {
                CompositionLocalProvider(
                    LocalMainBottomBarPadding provides 0.dp,
                    LocalMainBottomBarHostsTrailingAction provides false,
                    LocalMainBottomBarTrailingActions provides trailingActions,
                    LocalMainWideScreen provides true,
                    LocalMainTopBarTitleAlpha provides topBarTitleAlpha,
                    LocalTopBarStartInset provides topBarStartInset,
                    LocalTopAppBarCenterObstructionStart provides centerObstructionStart,
                ) {
                    Box(Modifier.fillMaxSize().optionalLayerBackdrop(behindRailBackdrop)) {
                        content()
                    }
                }
                GlassNavigationRail(
                    items = navItems,
                    selectedIndex = current.ordinal,
                    onSelect = { index -> onSelectIndex(index, !railState.expanded) },
                    backdrop = behindRailBackdrop,
                    state = railState,
                    modifier =
                        Modifier.windowInsetsPadding(
                            alignedRailInsets.exclude(
                                WindowInsets(bottom = GlassNavigationRailDefaults.Margin),
                            ),
                        ),
                    defaultWindowInsetsPadding = false,
                )
                overlayContent()
            }
        } else {
            val barsBackdrop = rememberPageLayerBackdrop()
            val consumedBottomInsets =
                WindowInsets.systemBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Bottom)
            val activeActionTab =
                when {
                    selectionActive -> null
                    current == MainTab.Home && trailingActions.homeToday.visible -> MainTab.Home
                    current == MainTab.Config && trailingActions.planAdd.visible -> MainTab.Config
                    else -> null
                }
            var lastActionTab by remember { mutableStateOf(MainTab.Home) }
            val displayedActionTab = activeActionTab ?: lastActionTab
            SideEffect { if (activeActionTab != null) lastActionTab = activeActionTab }
            val latestActiveActionTab by rememberUpdatedState(activeActionTab)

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
                            onSelect = { index -> onSelectIndex(index, true) },
                            backdrop = barsBackdrop,
                            modifier = Modifier.padding(horizontal = 24.dp),
                            visible = !selectionActive,
                            capsuleMaxWidth = GlassNavigationBarDefaults.maxWidth(navItems.size),
                            trailingAction =
                                if (activeActionTab != null) {
                                    {
                                        MainBottomBarTrailingFab(
                                            displayedTab = displayedActionTab,
                                            backdrop = barsBackdrop,
                                            onClick = {
                                                when (latestActiveActionTab) {
                                                    MainTab.Home ->
                                                        if (trailingActions.homeToday.visible) {
                                                            trailingActions.homeToday.onClick()
                                                        }
                                                    MainTab.Config ->
                                                        if (trailingActions.planAdd.visible) {
                                                            trailingActions.planAdd.onClick()
                                                        }
                                                    MainTab.Settings,
                                                    null -> Unit
                                                }
                                            },
                                        )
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
                    LocalMainWideScreen provides false,
                    LocalMainTopBarTitleAlpha provides { 1f },
                    LocalTopAppBarCenterObstructionStart provides Dp.Unspecified,
                ) {
                    Box(
                        Modifier.fillMaxSize()
                            .optionalLayerBackdrop(barsBackdrop)
                            .consumeWindowInsets(consumedBottomInsets),
                    ) {
                        content()
                    }
                }
                overlayContent()
            }
        }
    }
}

@Composable
private fun MainBottomBarTrailingFab(
    displayedTab: MainTab,
    backdrop: LayerBackdrop?,
    onClick: () -> Unit,
) {
    GlassFloatingActionButton(
        onClick = onClick,
        backdrop = backdrop,
        size = GlassNavigationBarDefaults.Height,
        fill = MiuixTheme.colorScheme.primary,
    ) {
        AnimatedContent(
            targetState = displayedTab,
            transitionSpec = {
                (fadeIn(tween(150)) + scaleIn(initialScale = 0.85f, animationSpec = tween(150)))
                    .togetherWith(
                        fadeOut(tween(100)) +
                            scaleOut(targetScale = 0.85f, animationSpec = tween(100)),
                    )
                    .using(SizeTransform(clip = false))
            },
            contentAlignment = Alignment.Center,
            label = "bottomBarTrailingAction",
        ) { actionTab ->
            when (actionTab) {
                MainTab.Config ->
                    MiuixSymbolIcon(
                        symbol = MiuixIcons.Symbol.Add,
                        contentDescription = stringResource(R.string.action_add_plan),
                        modifier = Modifier.size(28.dp),
                        tint = MiuixTheme.colorScheme.onPrimary,
                    )
                MainTab.Home,
                MainTab.Settings ->
                    Text(
                        text = stringResource(R.string.today_short),
                        style = MiuixTheme.textStyles.title3,
                        color = MiuixTheme.colorScheme.onPrimary,
                        maxLines = 1,
                    )
            }
        }
    }
}

private enum class MainTab(val symbol: VariableSymbol, val labelRes: Int) {
    Home(MiuixIcons.Symbol.HomeFill, R.string.nav_home),
    Config(MiuixIcons.Symbol.NotesFill, R.string.nav_config),
    Settings(MiuixIcons.Symbol.SettingsFill, R.string.nav_settings),
}

@Composable
private fun rememberMainNavItems(): List<GlassNavigationItem> {
    val entries = MainTab.entries
    val labels = entries.map { stringResource(it.labelRes) }
    val icons = entries.map { rememberSymbolImageVector(it.symbol) }
    return remember(labels, icons) {
        entries.indices.map { i -> GlassNavigationItem(icon = icons[i], label = labels[i]) }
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

// 被覆盖页面留在原地，仅顶层页面随手势或转场平移。
private val CardTransitionLtr =
    navGraphicsTransition(dismissDirection = NavSwipeDirection.LeftToRight) { scope ->
        translationX = -scope.relativeDepth.coerceAtMost(0f) * scope.layoutSize.width
    }

private val CardTransitionRtl =
    navGraphicsTransition(dismissDirection = NavSwipeDirection.RightToLeft) { scope ->
        translationX = scope.relativeDepth.coerceAtMost(0f) * scope.layoutSize.width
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
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val inMultiWindow = rememberIsInMultiWindowMode()
    val systemCornerRadius = rememberNavSystemCornerRadius()
    val cornerRadius = if (inMultiWindow) 0.dp else systemCornerRadius
    val effects =
        remember(cornerRadius, backgroundColor) {
            NavDisplayEffects(
                cornerClipRadius = cornerRadius,
                blockInputDuringTransition = true,
                backdropColor = backgroundColor,
            )
        }
    NavDisplay(
        backStack = backStack,
        modifier = modifier.fillMaxSize().background(backgroundColor),
        onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
        transition = if (isRtl) CardTransitionRtl else CardTransitionLtr,
        effects = effects,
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
