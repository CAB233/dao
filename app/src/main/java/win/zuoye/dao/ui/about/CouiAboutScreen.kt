package win.zuoye.dao.ui.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Scaffold
import com.itos.coui.scroll.rememberCouiOverscrollEffect
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.LargeTopAppBar
import com.itos.coui.topappbar.TopAppBar
import com.mikepenz.aboutlibraries.entity.Library
import win.zuoye.dao.R
import win.zuoye.dao.ui.coui.CouiGroupPosition
import win.zuoye.dao.ui.coui.CouiNavigationItemRow
import win.zuoye.dao.ui.coui.CouiTopBarIconButton
import win.zuoye.dao.ui.coui.CouiTopBarTitle
import win.zuoye.dao.ui.theme.ContentMaxWidth
import win.zuoye.dao.update.UpdateInfo

@Composable
internal fun CouiAboutScreen(
    onBack: () -> Unit,
    onOpenLicenses: () -> Unit,
    updateInfo: UpdateInfo?,
    updateCheckInProgress: Boolean,
    updateChecked: Boolean,
    onCheckForUpdate: () -> Unit,
) {
    val context = LocalContext.current
    val versionName = remember(context) { context.appVersionName() }
    val colors = CouiPageDefaults.themeColors()
    val heroScroll = rememberAboutHeroScrollState()
    val overscrollEffect = rememberCouiOverscrollEffect()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    CouiTopBarTitle(
                        text = stringResource(R.string.about_title),
                        modifier = Modifier.graphicsLayer { alpha = heroScroll.collapseProgress },
                    )
                },
                navigationIcon = {
                    CouiTopBarIconButton(onClick = onBack) {
                        CouiIcon(
                            imageVector = CouiIcons.Outlined.Back,
                            contentDescription = stringResource(R.string.action_back),
                            modifier = Modifier.size(CouiPageDefaults.iconSize),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            CouiAboutHero(
                versionName = versionName,
                scrollProgress = { heroScroll.scrollProgress },
                modifier =
                    Modifier.widthIn(max = ContentMaxWidth)
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(top = padding.calculateTopPadding()),
            )
            LazyColumn(
                modifier =
                    Modifier.widthIn(max = ContentMaxWidth)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .consumeWindowInsets(padding),
                state = heroScroll.listState,
                contentPadding = padding,
                overscrollEffect = overscrollEffect,
            ) {
                item(key = "heroSpacer") {
                    Spacer(
                        Modifier.fillMaxWidth().height(AboutHeroHeight).onSizeChanged {
                            heroScroll.heroHeightPx = it.height
                        },
                    )
                }
                item(key = "about_content") {
                    Column(Modifier.fillParentMaxHeight()) {
                        Spacer(Modifier.height(12.dp))
                        Group(colors = colors) {
                            CouiNavigationItemRow(
                                title = stringResource(R.string.about_source),
                                summary = stringResource(R.string.about_source_summary),
                                onClick = { context.openRepository() },
                                position = CouiGroupPosition.First,
                            )
                            Divider()
                            CouiNavigationItemRow(
                                title = stringResource(R.string.about_licenses),
                                summary = stringResource(R.string.about_licenses_summary),
                                onClick = onOpenLicenses,
                                position = CouiGroupPosition.Middle,
                            )
                            Divider()
                            CouiNavigationItemRow(
                                title = stringResource(R.string.about_check_update),
                                summary =
                                    updateCheckSummary(
                                        updateInfo = updateInfo,
                                        updateCheckInProgress = updateCheckInProgress,
                                        updateChecked = updateChecked,
                                    ),
                                onClick = onCheckForUpdate,
                                position = CouiGroupPosition.Last,
                            )
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CouiAboutHero(
    versionName: String,
    scrollProgress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val colors = CouiPageDefaults.themeColors()
    Column(
        modifier = modifier.height(AboutHeroHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.size(156.dp).aboutHeroFadeScale(scrollProgress, 0.35f),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.app_name),
            kind = CouiTextKind.HomeTitle,
            color = colors.title,
            modifier = Modifier.aboutHeroFadeScale(scrollProgress, 0.20f),
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = stringResource(R.string.version_text, versionName),
            kind = CouiTextKind.ItemSummary,
            color = colors.summary,
            modifier = Modifier.aboutHeroFadeScale(scrollProgress, 0.05f),
        )
    }
}

@Composable
internal fun CouiOpenSourceLicensesScreen(onBack: () -> Unit) {
    val libraries = rememberOpenSourceLibraries()
    val colors = CouiPageDefaults.themeColors()
    val listState = rememberLazyListState()
    val scrollBehavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(listState)
    val density = LocalDensity.current
    val overscrollEffect = rememberCouiOverscrollEffect()

    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colors.background,
        topBar = {
            LargeTopAppBar(
                title = { CouiTopBarTitle(stringResource(R.string.about_licenses)) },
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    CouiTopBarIconButton(onClick = onBack) {
                        CouiIcon(
                            imageVector = CouiIcons.Outlined.Back,
                            contentDescription = stringResource(R.string.action_back),
                            modifier = Modifier.size(CouiPageDefaults.iconSize),
                        )
                    }
                },
            )
        },
    ) { insets ->
        val contentPadding =
            remember(scrollBehavior.state, insets, density) {
                scrollBehavior.state.contentPadding(insets, density)
            }
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                modifier =
                    Modifier.widthIn(max = ContentMaxWidth)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .consumeWindowInsets(insets),
                state = listState,
                contentPadding = contentPadding,
                overscrollEffect = overscrollEffect,
            ) {
                items(libraries, key = { it.uniqueId }) { library ->
                    Group(colors = colors) { CouiLicenseItemContent(library) }
                }
                item(key = "bottom_spacer") { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun CouiLicenseItemContent(library: Library) {
    val colors = CouiPageDefaults.themeColors()
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .padding(
                    horizontal = CouiPageDefaults.rowPadding,
                    vertical = CouiPageDefaults.contentPadding,
                ),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = library.name,
                modifier = Modifier.weight(1f),
                kind = CouiTextKind.ItemTitle,
                color = colors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            library.artifactVersion
                ?.takeIf { it.isNotBlank() }
                ?.let { version ->
                    Text(
                        text = version,
                        modifier = Modifier.padding(start = 12.dp),
                        kind = CouiTextKind.ItemValue,
                        color = colors.summary,
                        maxLines = 1,
                    )
                }
        }
        Text(
            text = library.authorSummary(),
            kind = CouiTextKind.ItemSummary,
            color = colors.summary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = library.licenseNames().ifBlank { stringResource(R.string.unknown_license) },
            kind = CouiTextKind.ItemSummary,
            color = colors.summary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
