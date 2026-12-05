package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.NewsCategory
import com.example.data.model.UserRole
import com.example.notifications.NotificationHelper
import com.example.ui.components.ArticleDetailSheet
import com.example.ui.components.NotificationsSheet
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.BulletinScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.viewmodel.HaberViewModel

enum class MainTab(val route: String) {
    FEED("feed"),
    BULLETINS("bulletins"),
    ADMIN("admin"),
    PROFILE("profile")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppShell(
    viewModel: HaberViewModel,
    darkThemeOverride: Boolean?
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val filteredArticles by viewModel.filteredArticles.collectAsStateWithLifecycle()
    val allArticles by viewModel.articles.collectAsStateWithLifecycle()
    val agencies by viewModel.agencies.collectAsStateWithLifecycle()
    val filterRules by viewModel.filterRules.collectAsStateWithLifecycle()
    val bulletins by viewModel.bulletins.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedAgencyCode by viewModel.selectedAgencyCode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val showBookmarksOnly by viewModel.showBookmarksOnly.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val scanReports by viewModel.scanReports.collectAsStateWithLifecycle()
    val selectedArticle by viewModel.selectedArticle.collectAsStateWithLifecycle()
    val isSummarizing by viewModel.isSummarizingArticle.collectAsStateWithLifecycle()
    val selectedBulletin by viewModel.selectedBulletin.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.FEED) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || NotificationHelper.hasNotificationPermission(context)
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotificationPermission = true
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // BackHandler returns secondary tabs to FEED cleanly
    BackHandler(enabled = currentTab != MainTab.FEED) {
        currentTab = MainTab.FEED
    }

    val user = currentUser
    val userRole = UserRole.fromRaw(user?.role)
    val tabs = remember(userRole) {
        if (userRole.canAccessAdminPanel()) {
            listOf(MainTab.FEED, MainTab.BULLETINS, MainTab.ADMIN, MainTab.PROFILE)
        } else {
            listOf(MainTab.FEED, MainTab.BULLETINS, MainTab.PROFILE)
        }
    }

    LaunchedEffect(tabs) {
        if (currentTab !in tabs) {
            currentTab = MainTab.FEED
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "HaberAI",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (currentTab) {
                                    MainTab.FEED -> "• Akış"
                                    MainTab.BULLETINS -> "• Bültenler"
                                    MainTab.ADMIN -> "• Yönetim"
                                    MainTab.PROFILE -> "• Üyelik"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showNotificationsSheet = true },
                            modifier = Modifier.testTag("open_notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge { Text("$unreadCount") }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = stringResource(R.string.cd_notifications)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        tabs.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail {
                        tabs.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                        when (currentTab) {
                            MainTab.FEED -> FeedScreen(
                                articles = filteredArticles,
                                agencies = agencies,
                                selectedCategory = selectedCategory,
                                selectedAgencyCode = selectedAgencyCode,
                                searchQuery = searchQuery,
                                showBookmarksOnly = showBookmarksOnly,
                                isScanning = isScanning,
                                onSelectCategory = viewModel::selectCategory,
                                onSelectAgency = viewModel::selectAgencyCode,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onToggleBookmarksOnly = viewModel::toggleBookmarksOnly,
                                onScanNow = viewModel::scanAgenciesNow,
                                onOpenArticle = viewModel::openArticle,
                                onToggleBookmark = viewModel::toggleBookmark
                            )

                            MainTab.BULLETINS -> BulletinScreen(
                                bulletins = bulletins,
                                currentUser = user,
                                selectedBulletin = selectedBulletin,
                                onToggleDailySubscription = { enabled ->
                                    if (user != null) {
                                        val cats = user.subscribedCategories.split(",")
                                            .mapNotNull { raw -> NewsCategory.entries.firstOrNull { it.name == raw.trim() } }
                                            .toSet()
                                        viewModel.updatePreferences(
                                            user,
                                            cats,
                                            enabled,
                                            user.breakingAlertsEnabled,
                                            user.bulletinSchedule
                                        )
                                    }
                                },
                                onOpenBulletin = viewModel::openBulletin,
                                onCloseBulletin = viewModel::closeBulletin,
                                onShareBulletin = { bulletin ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, bulletin.title)
                                        putExtra(Intent.EXTRA_TEXT, "${bulletin.title}\n\n${bulletin.aiDigestBody}")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Bülteni Paylaş"))
                                }
                            )

                            MainTab.ADMIN -> if (user != null) {
                                AdminScreen(
                                    currentUser = user,
                                    articles = allArticles,
                                    agencies = agencies,
                                    filterRules = filterRules,
                                    bulletins = bulletins,
                                    allUsers = allUsers,
                                    scanReports = scanReports,
                                    isScanning = isScanning,
                                    onScanAll = viewModel::scanAgenciesNow,
                                    onToggleAgency = viewModel::toggleAgencyEnabled,
                                    onAddAgency = viewModel::addAgency,
                                    onDeleteAgency = viewModel::deleteAgency,
                                    onAddFilterRule = viewModel::addFilterRule,
                                    onToggleFilterRule = viewModel::toggleFilterRule,
                                    onDeleteFilterRule = viewModel::deleteFilterRule,
                                    onPublishBulletin = viewModel::publishBulletin,
                                    onDeleteBulletin = viewModel::deleteBulletin,
                                    onSendBroadcast = viewModel::sendInstantBroadcast,
                                    onUpdateUserRole = viewModel::updateUserRole,
                                    onToggleUserActive = viewModel::toggleUserActive
                                )
                            }

                            MainTab.PROFILE -> if (user != null) {
                                ProfileScreen(
                                    user = user,
                                    hasNotificationPermission = hasNotificationPermission,
                                    darkThemeOverride = darkThemeOverride,
                                    onRequestNotificationPermission = requestNotificationPermission,
                                    onUpdatePreferences = { cats, daily, breaking, schedule ->
                                        viewModel.updatePreferences(user, cats, daily, breaking, schedule)
                                    },
                                    onSetDarkThemeOverride = viewModel::setDarkThemeOverride,
                                    onSignOut = viewModel::signOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val activeArticle = selectedArticle
    if (activeArticle != null) {
        ArticleDetailSheet(
            article = activeArticle,
            isSummarizing = isSummarizing,
            onDismiss = viewModel::closeArticle,
            onRegenerateSummary = { viewModel.regenerateSummary(activeArticle) },
            onToggleBookmark = { viewModel.toggleBookmark(activeArticle) },
            onOpenUrl = { url ->
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    context.startActivity(intent)
                } catch (_: Exception) {
                }
            },
            onShareArticle = { article ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, article.title)
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "${article.title} (${article.agencyName})\n\n${article.aiSummary}\n\n${article.sourceUrl}"
                    )
                }
                context.startActivity(Intent.createChooser(shareIntent, "Haberi Paylaş"))
            }
        )
    }

    if (showNotificationsSheet) {
        NotificationsSheet(
            notifications = notifications,
            hasSystemPermission = hasNotificationPermission,
            onRequestPermission = requestNotificationPermission,
            onMarkRead = viewModel::markNotificationRead,
            onMarkAllRead = viewModel::markAllNotificationsRead,
            onSendTestAlert = {
                viewModel.sendInstantBroadcast(
                    title = "Anlık Haber Uyarısı • Yapay Zeka",
                    message = "Ulusal ajans tarayıcısı eğitim ve yapay zeka akışlarında yeni eşleşme tespit etti.",
                    category = NewsCategory.YAPAY_ZEKA
                )
            },
            onDismiss = { showNotificationsSheet = false }
        )
    }
}

@Composable
private fun tabLabel(tab: MainTab): String = when (tab) {
    MainTab.FEED -> stringResource(R.string.nav_feed)
    MainTab.BULLETINS -> stringResource(R.string.nav_bulletins)
    MainTab.ADMIN -> stringResource(R.string.nav_admin)
    MainTab.PROFILE -> stringResource(R.string.nav_profile)
}

private fun tabIcon(tab: MainTab, selected: Boolean) = when (tab) {
    MainTab.FEED -> if (selected) Icons.Filled.RssFeed else Icons.Outlined.RssFeed
    MainTab.BULLETINS -> if (selected) Icons.Filled.Newspaper else Icons.Outlined.Newspaper
    MainTab.ADMIN -> if (selected) Icons.Filled.AdminPanelSettings else Icons.Outlined.AdminPanelSettings
    MainTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
}
