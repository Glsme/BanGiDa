package com.hsj.bangida.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import com.hsj.bangida.ui.adaptive.LocalFoldInfo
import com.hsj.bangida.ui.adaptive.LocalWindowWidth
import com.hsj.bangida.ui.adaptive.WindowWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hsj.bangida.domain.model.Category
import com.hsj.bangida.domain.model.DiaryEntry
import com.hsj.bangida.ui.alarm.AlarmScreen
import com.hsj.bangida.ui.common.appContainer
import com.hsj.bangida.ui.common.appViewModel
import com.hsj.bangida.ui.home.CalendarMath
import com.hsj.bangida.ui.home.HomeScreen
import com.hsj.bangida.ui.search.SearchScreen
import com.hsj.bangida.ui.setting.BlockedUsersScreen
import com.hsj.bangida.ui.setting.LicensesScreen
import com.hsj.bangida.ui.setting.SettingScreen
import com.hsj.bangida.ui.story.StoryScreen
import com.hsj.bangida.ui.story.StoryViewModel
import com.hsj.bangida.ui.story.WriteStoryScreen
import com.hsj.bangida.ui.theme.BanGiDaTheme
import com.hsj.bangida.ui.walkthrough.WalkThroughDialog
import com.hsj.bangida.ui.write.WriteScreen
import kotlinx.coroutines.launch

enum class MainTab(val title: String, val icon: ImageVector) {
    HOME("홈", Icons.Filled.CalendarMonth),
    SEARCH("검색", Icons.Filled.Search),
    STORY("스토리", Icons.Filled.Pets),
    SETTING("설정", Icons.Filled.Settings),
}

private object Routes {
    const val MAIN = "main"
    const val WRITE = "write/{category}?id={id}&date={date}"
    const val ALARM = "alarm?id={id}"
    const val WRITE_STORY = "writeStory"
    const val BLOCKED = "blocked"
    const val LICENSES = "licenses"

    fun write(category: Category, id: String? = null, dateMillis: Long = System.currentTimeMillis()) =
        "write/${category.raw}?date=$dateMillis" + (id?.let { "&id=$it" } ?: "")

    fun alarm(id: String? = null) = "alarm" + (id?.let { "?id=$it" } ?: "")
}

/**
 * 앱 최상위 화면. [storyOpenRequest]가 바뀔 때마다(댓글 알림을 눌러 들어온 경우) 스토리 탭을 연다.
 */
@Composable
fun BanGiDaApp(storyOpenRequest: Int) {
    val navController = rememberNavController()
    val container = appContainer()
    // 탭을 옮겨도 피드와 스크롤 위치를 유지하고, 글을 공유한 뒤 새로고침할 수 있도록 Activity 범위로 둔다.
    val storyViewModel = appViewModel { StoryViewModel(it) }
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var showWalkthrough by remember { mutableStateOf(container.preferences.getPetName() == null) }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(showWalkthrough) {
        if (!showWalkthrough && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !container.notificationRepository.isAuthorized()) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(storyOpenRequest) {
        if (storyOpenRequest > 0) {
            navController.popBackStack(Routes.MAIN, inclusive = false)
            selectedTab = MainTab.STORY
        }
    }

    fun openEntry(entry: DiaryEntry) {
        navController.navigate(
            if (entry.category == Category.ALARM) Routes.alarm(entry.id)
            else Routes.write(entry.category, entry.id, entry.date),
        )
    }

    NavHost(navController, startDestination = Routes.MAIN) {
        composable(Routes.MAIN) {
            MainTabs(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                navController = navController,
                storyViewModel = storyViewModel,
                onOpenEntry = ::openEntry,
                onDataChanged = { showWalkthrough = container.preferences.getPetName() == null },
            )
        }
        composable(
            Routes.WRITE,
            arguments = listOf(
                navArgument("category") { type = NavType.IntType },
                navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("date") { type = NavType.LongType; defaultValue = 0L },
            ),
        ) { entry ->
            val args = entry.arguments
            WriteScreen(
                category = Category.fromRaw(args?.getInt("category") ?: 0),
                editingId = args?.getString("id"),
                initialDate = args?.getLong("date")?.takeIf { it > 0 } ?: System.currentTimeMillis(),
                onDone = { navController.popBackStack() },
            )
        }
        composable(
            Routes.ALARM,
            arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) { entry ->
            AlarmScreen(editingId = entry.arguments?.getString("id"), onDone = { navController.popBackStack() })
        }
        composable(Routes.WRITE_STORY) {
            WriteStoryScreen(
                onClose = { navController.popBackStack() },
                onShared = {
                    navController.popBackStack()
                    storyViewModel.refresh()
                },
            )
        }
        composable(Routes.BLOCKED) {
            BlockedUsersScreen(onBack = {
                navController.popBackStack()
                // 차단 해제한 사용자의 글이 다시 보이도록 한다.
                storyViewModel.refresh()
            })
        }
        composable(Routes.LICENSES) { LicensesScreen(onBack = { navController.popBackStack() }) }
    }

    if (showWalkthrough) {
        WalkThroughDialog(
            title = "반려동물의 이름을 알려주세요.",
            dismissible = false,
            onSave = { name ->
                container.preferences.setPetName(name)
                container.preferences.setFirstLaunchCompleted(true)
                container.appScope.launch { runCatching { container.updateNicknameUseCase(name) } }
                showWalkthrough = false
            },
        )
    }
}

@Composable
private fun MainTabs(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    navController: NavHostController,
    storyViewModel: StoryViewModel,
    onOpenEntry: (DiaryEntry) -> Unit,
    onDataChanged: () -> Unit,
) {
    val colors = BanGiDaTheme.colors
    val fold = LocalFoldInfo.current
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.background)) {
        // 펼친 폴드·태블릿에서는 왼쪽 레일, 폰·커버 화면·테이블탑 자세에서는 하단 탭.
        val useRail = maxWidth >= WindowWidth.MEDIUM && fold?.isTabletop != true
        val windowWidth = maxWidth
        val content: @Composable (Modifier) -> Unit = { modifier ->
            Box(modifier) {
                // 탭 화면들이 레일을 뺀 너비가 아니라 창 전체 너비로 화면 구성을 정하게 한다.
                CompositionLocalProvider(LocalWindowWidth provides windowWidth) {
                    MainTabContent(selectedTab, navController, storyViewModel, onOpenEntry, onDataChanged)
                }
            }
        }
        if (useRail) {
            Row(Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = colors.tabBar,
                    modifier = Modifier.fillMaxHeight(),
                    windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
                ) {
                    Spacer(Modifier.weight(1f))
                    MainTab.entries.forEach { tab ->
                        NavigationRailItem(
                            selected = tab == selectedTab,
                            onClick = { onSelectTab(tab) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.title) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = Color.Red,
                                selectedTextColor = Color.Red,
                                indicatorColor = Color.Transparent,
                                unselectedIconColor = colors.tint.copy(alpha = 0.6f),
                                unselectedTextColor = colors.tint.copy(alpha = 0.6f),
                            ),
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
                content(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom)),
                )
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                // 하단 인셋은 NavigationBar가 처리한다.
                content(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
                )
                NavigationBar(containerColor = colors.tabBar) {
                    MainTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == selectedTab,
                            onClick = { onSelectTab(tab) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.title) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.Red,
                                selectedTextColor = Color.Red,
                                indicatorColor = Color.Transparent,
                                unselectedIconColor = colors.tint.copy(alpha = 0.6f),
                                unselectedTextColor = colors.tint.copy(alpha = 0.6f),
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MainTabContent(
    selectedTab: MainTab,
    navController: NavHostController,
    storyViewModel: StoryViewModel,
    onOpenEntry: (DiaryEntry) -> Unit,
    onDataChanged: () -> Unit,
) {
    when (selectedTab) {
        MainTab.HOME -> HomeScreen(
            onWrite = { category, date ->
                navController.navigate(
                    if (category == Category.ALARM) Routes.alarm()
                    else Routes.write(category, dateMillis = CalendarMath.toMillis(date)),
                )
            },
            onOpen = onOpenEntry,
        )
        MainTab.SEARCH -> SearchScreen(onOpen = onOpenEntry)
        MainTab.STORY -> StoryScreen(storyViewModel, onWriteStory = { navController.navigate(Routes.WRITE_STORY) })
        MainTab.SETTING -> SettingScreen(
            onOpenBlockedUsers = { navController.navigate(Routes.BLOCKED) },
            onOpenLicenses = { navController.navigate(Routes.LICENSES) },
            onDataReset = onDataChanged,
            onDataRestored = onDataChanged,
        )
    }
}
