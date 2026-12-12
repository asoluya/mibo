package com.mibo.app.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.Manifest
import androidx.compose.runtime.DisposableEffect
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mibo.app.notify.NotifyPollService
import android.graphics.Color as AndroidColor
import android.webkit.CookieManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.SingletonImageLoader
import com.mibo.app.App
import com.mibo.app.data.Account
import com.mibo.app.data.BottomBarCategory
import com.mibo.app.data.BottomBarItem
import com.mibo.app.data.FeedTabSelection
import com.mibo.app.data.FollowGroup
import com.mibo.app.data.ProbeLog
import com.mibo.app.data.UpdateCloudShareCode
import com.mibo.app.data.UpdateQuarkShareCode
import com.mibo.app.data.Updater
import com.mibo.app.data.openCloudShareUpdate
import com.mibo.app.data.openQuarkShareUpdate
import com.mibo.app.data.feedTabOptions
import com.mibo.app.ui.AppBarSurface
import com.mibo.app.ui.LocalBackdrop
import com.mibo.app.ui.openExternalUrl
import com.mibo.app.ui.MiboIcons
import com.mibo.app.ui.NavState
import com.mibo.app.ui.PinnedBarDensity
import com.mibo.app.ui.FloatingBottomBar
import com.mibo.app.ui.Route
import com.mibo.app.ui.bottomBarItemIcon
import com.mibo.app.ui.blurEffectsEnabled
import com.mibo.app.ui.components.BackIconButton
import com.mibo.app.ui.components.EmptyState
import com.mibo.app.ui.components.ConfirmDialog
import com.mibo.app.ui.components.SectionTitle
import com.mibo.app.ui.components.navBottomPadding
import com.mibo.app.ui.glassBarContentTop
import com.mibo.app.ui.isDarkTheme
import com.mibo.app.ui.layerBackdropIf
import com.mibo.app.ui.pageContainerColor
import com.mibo.app.ui.pinnedHeight
import com.mibo.app.ui.rememberListScrollFraction
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ExpandLess
import top.yukonga.miuix.kmp.icon.extended.Undo
import top.yukonga.miuix.kmp.layout.DialogDefaults
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 设置页分组定义，用于在「我」一级页面展示分组目录，并跳转到对应的二级设置页。
 */
enum class SettingsGroup(val title: String, val summary: String) {
    Display("显示交互", "深色模式、强调色、字号、手势与「我」页布局"),
    Feed("浏览设置", "主页分栏与昵称标识"),
    Other("应用相关", "检查更新、清理缓存、关于与账号退出"),
}

@Stable
private class SettingsUiState(context: Context) {
    val version: String = Updater.currentVersion(context)
    val guest: Boolean = App.repo.guest

    var darkMode by mutableIntStateOf(App.settings.darkMode)
    var fontScale by mutableFloatStateOf(App.settings.fontScale)
    var autoCheckUpdate by mutableStateOf(App.settings.autoCheckUpdate)
    var checkUpdateOnStartup by mutableStateOf(App.settings.checkUpdateOnStartup)
    var acceptPrerelease by mutableStateOf(App.settings.acceptPrerelease)
    var barGlassAlpha by mutableFloatStateOf(App.settings.barGlassOpacity)
    var hdrGlassHighlight by mutableStateOf(App.settings.hdrGlassHighlight)
    var systemGlassExperimental by mutableStateOf(App.settings.systemGlassExperimental)
    var interfaceStyle by mutableIntStateOf(App.settings.interfaceStyle)
    var barOffsetX by mutableFloatStateOf(App.settings.barOffsetX)
    var barOffsetY by mutableFloatStateOf(App.settings.barOffsetY)
    var expandAutoClose by mutableStateOf(App.settings.expandAutoClose)
    var hideBarsOnScroll by mutableStateOf(App.settings.hideBarsOnScroll)
    var inAppBrowser by mutableStateOf(App.settings.inAppBrowser)
    var predictiveBack by mutableStateOf(App.settings.predictiveBack)
    var message by mutableStateOf("")
    var feedFarLeftTab by mutableStateOf(App.settings.feedFarLeftTab)
    var feedLeftTab by mutableStateOf(App.settings.feedLeftTab)
    var feedRightTab by mutableStateOf(App.settings.feedRightTab)
    var feedFarRightTab by mutableStateOf(App.settings.feedFarRightTab)
    var feedGroups by mutableStateOf<List<FollowGroup>>(emptyList())
    var pickFeedFarLeft by mutableStateOf(false)
    var pickFeedLeft by mutableStateOf(false)
    var pickFeedRight by mutableStateOf(false)
    var pickFeedFarRight by mutableStateOf(false)
    var pickBottomBar by mutableStateOf(false)
}

@Composable
private fun rememberSettingsUiState(): SettingsUiState {
    val context = LocalContext.current
    val state = remember { SettingsUiState(context) }
    // 关注分组是账号里的数据：只在真的要选栏位内容时才去网页版拉一次，拉不到就只列内置流。
    LaunchedEffect(state.pickFeedFarLeft, state.pickFeedLeft, state.pickFeedRight, state.pickFeedFarRight) {
        if (state.guest || !(state.pickFeedFarLeft || state.pickFeedLeft || state.pickFeedRight || state.pickFeedFarRight)) {
            return@LaunchedEffect
        }
        runCatching { App.repo.followGroups() }.onSuccess { state.feedGroups = it }
    }
    return state
}

@Composable
fun SettingsScreen(nav: NavState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = rememberSettingsUiState()

    SettingsScaffold(
        nav = nav,
        title = "设置",
        state = state,
    ) {
        displaySettingsItems(nav = nav, state = state, showHeader = true)
        feedSettingsItems(nav = nav, state = state, showHeader = true)
        otherSettingsItems(nav = nav, state = state, context = context, scope = scope, showHeader = true)

        item {
            Text(
                "基于 m.weibo.cn Web API 的第三方微博客户端。\n仅用于个人学习与研究。",
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            )
        }
    }
}

/**
 * 分组二级设置页：从「我」一级页面点进具体设置分组时使用，复用同一套设置项与弹窗。
 */
@Composable
fun SettingsGroupScreen(nav: NavState, group: SettingsGroup) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = rememberSettingsUiState()

    SettingsScaffold(
        nav = nav,
        title = group.title,
        state = state,
    ) {
        when (group) {
            SettingsGroup.Display -> displaySettingsItems(nav = nav, state = state, showHeader = false)
            SettingsGroup.Feed -> feedSettingsItems(nav = nav, state = state, showHeader = false)
            SettingsGroup.Other -> otherSettingsItems(nav = nav, state = state, context = context, scope = scope, showHeader = false)
        }
    }
}

@Composable
private fun SettingsScaffold(
    nav: NavState,
    title: String,
    state: SettingsUiState,
    content: LazyListScope.() -> Unit,
) {
    val pageColor = pageContainerColor()
    // 顶栏玻璃要有东西可采样：把列表录进 backdrop，顶栏浮在上面做渐变模糊。
    val backdrop = rememberLayerBackdrop()
    val topBarHeight = pinnedHeight(TopAppBarDefaults.SmallTopAppBarCenterHeight)
    val listState = rememberLazyListState()

    Box(Modifier.fillMaxSize().background(pageColor)) {
        Box(Modifier.fillMaxSize().layerBackdropIf(blurEffectsEnabled(), backdrop).background(pageColor)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().scrollEndHaptic(),
                // 列表铺到屏幕最底，滚到末页时卡片从系统导航条下方穿过（沉浸），
                // 末项靠 contentPadding 抬到导航条之上，不会被挡住。
                contentPadding = PaddingValues(
                    start = 12.dp,
                    top = glassBarContentTop(topBarHeight, 10.dp),
                    end = 12.dp,
                    bottom = 24.dp + navBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content,
            )
        }

        CompositionLocalProvider(
            LocalBackdrop provides if (blurEffectsEnabled()) backdrop else null,
        ) {
            PinnedBarDensity {
                AppBarSurface(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                    containerColor = pageColor,
                    scrollFraction = rememberListScrollFraction(listState),
                ) {
                    SmallTopAppBar(
                        title = title,
                        color = Color.Transparent,
                        navigationIcon = { BackIconButton { nav.pop() } },
                    )
                }
            }
        }
    }

    SettingsDialogs(nav = nav, state = state)
}

private fun LazyListScope.displaySettingsItems(
    nav: NavState,
    state: SettingsUiState,
    showHeader: Boolean,
) {
    if (showHeader) {
        item { SectionTitle("显示交互", topPadding = 4.dp) }
    }
    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = CardDefaults.CornerRadius,
            insideMargin = PaddingValues(0.dp),
        ) {
            ArrowPreference(
                title = "深色模式",
                modifier = Modifier.testTag("settings_dark"),
                summary = when (state.darkMode) {
                    1 -> "浅色"
                    2 -> "深色"
                    else -> "跟随系统"
                },
                onClick = { state.darkMode = App.settings.cycleDarkMode() },
            )
            SliderPreference(
                value = state.fontScale,
                // 拖动时只动本地状态（滑块和百分比）：字号是全局密度，逐帧应用会让整棵界面
                // 每帧按新字号重排，必然卡顿。松手时一次性应用到全局。
                onValueChange = { state.fontScale = it },
                onValueChangeFinished = { App.settings.applyFontScale(state.fontScale) },
                title = "字号",
                summary = "全局字体缩放，100% 为标准大小",
                valueText = "${(state.fontScale * 100).toInt()}%",
                valueRange = 0.8f..1.2f,
                modifier = Modifier.testTag("settings_font"),
            )
            ArrowPreference(
                title = "界面风格",
                summary = when (state.interfaceStyle) {
                    1 -> "HyperOS"
                    2 -> "ColorOS"
                    3 -> "OriginOS"
                    else -> "跟随"
                } + " · 顶栏与底栏玻璃材质，点击切换",
                onClick = { state.interfaceStyle = App.settings.cycleInterfaceStyle() },
                modifier = Modifier.testTag("settings_interface_style"),
            )
            SliderPreference(
                value = state.barGlassAlpha,
                onValueChange = {
                    state.barGlassAlpha = it
                    App.settings.applyBarGlassAlpha(it)
                },
                title = "顶栏与底栏透明度",
                summary = "背景不透明度倍率（Alaw 同款），42% 为默认，越低越透",
                valueText = "${(state.barGlassAlpha * 100).toInt()}%",
                valueRange = 0f..2.5f,
                modifier = Modifier.testTag("settings_bar_glass_alpha"),
            )
            SwitchPreference(
                checked = state.hdrGlassHighlight,
                onCheckedChange = {
                    state.hdrGlassHighlight = it
                    App.settings.applyHdrGlassHighlight(it)
                },
                title = "HDR 玻璃高光",
                summary = "顶栏与底栏的玻璃框边微微发亮（HDR 屏有效）",
                modifier = Modifier.testTag("settings_hdr_glass_highlight"),
            )
            SwitchPreference(
                checked = state.systemGlassExperimental,
                onCheckedChange = {
                    state.systemGlassExperimental = it
                    App.settings.applySystemGlassExperimental(it)
                },
                title = "系统柔光玻璃（实验）",
                summary = "底栏改用小米系统柔光玻璃材质，非小米或失败自动回退",
                modifier = Modifier.testTag("settings_system_glass_experimental"),
            )
            ArrowPreference(
                title = "柔光玻璃调节",
                summary = "系统柔光玻璃常用参数与模糊半径，拖动实时生效",
                onClick = { nav.push(Route.GlassTuning) },
                modifier = Modifier.testTag("settings_glass_tuning"),
            )
            ArrowPreference(
                title = "底栏调节",
                summary = "左右 ${App.settings.barOffsetX.toInt()}dp · 上下 ${App.settings.barOffsetY.toInt()}dp · 大小 ${(App.settings.barScale * 100).toInt()}%，点开对着底栏调",
                onClick = { nav.push(Route.BarPosition) },
                modifier = Modifier.testTag("settings_bar_position"),
            )
            ArrowPreference(
                title = "底栏自定义",
                summary = "横 ${BottomBarItem.summary(App.settings.bottomBarHorizontal)}" +
                    " · 竖 ${BottomBarItem.summary(App.settings.bottomBarVertical)}",
                onClick = { state.pickBottomBar = true },
                modifier = Modifier.testTag("settings_bottom_bar_customize"),
            )
            SwitchPreference(
                checked = state.expandAutoClose,
                onCheckedChange = {
                    state.expandAutoClose = it
                    App.settings.applyExpandAutoClose(it)
                },
                title = "展开按钮自动关闭",
                summary = "底栏按钮展开后，点任意其他地方自动收起",
                modifier = Modifier.testTag("settings_expand_auto_close"),
            )
            SwitchPreference(
                checked = state.hideBarsOnScroll,
                onCheckedChange = {
                    state.hideBarsOnScroll = it
                    App.settings.applyHideBarsOnScroll(it)
                },
                title = "滑动时隐藏顶栏和底栏",
                summary = "向下滑动浏览时自动收起顶栏与底栏，向上滑动恢复",
                modifier = Modifier.testTag("settings_hide_bars_on_scroll"),
            )
            SwitchPreference(
                checked = state.predictiveBack,
                onCheckedChange = {
                    state.predictiveBack = it
                    App.settings.applyPredictiveBack(it)
                },
                title = "预测性返回手势",
                summary = "关闭后返回不再跟手预览，按普通返回处理",
                modifier = Modifier.testTag("settings_predictive_back"),
            )
            SwitchPreference(
                checked = state.inAppBrowser,
                onCheckedChange = {
                    state.inAppBrowser = it
                    App.settings.applyInAppBrowser(it)
                },
                title = "使用内置浏览器打开外部网页",
                summary = "关闭后点击外部链接将直接调用系统浏览器打开",
                modifier = Modifier.testTag("settings_in_app_browser"),
            )
        }
    }
}

private fun LazyListScope.feedSettingsItems(
    nav: NavState,
    state: SettingsUiState,
    showHeader: Boolean,
) {
    if (showHeader) {
        item { SectionTitle("浏览设置") }
    }
    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = CardDefaults.CornerRadius,
            insideMargin = PaddingValues(0.dp),
        ) {
            ArrowPreference(
                title = "顶栏拓展（最左栏）",
                modifier = Modifier.testTag("settings_feed_far_left_tab"),
                summary = state.feedFarLeftTab.label,
                onClick = { state.pickFeedFarLeft = true },
            )
            ArrowPreference(
                title = "微博左侧栏",
                modifier = Modifier.testTag("settings_feed_left_tab"),
                summary = state.feedLeftTab.label,
                onClick = { state.pickFeedLeft = true },
            )
            ArrowPreference(
                title = "微博右侧栏",
                modifier = Modifier.testTag("settings_feed_right_tab"),
                summary = state.feedRightTab.label,
                onClick = { state.pickFeedRight = true },
            )
            ArrowPreference(
                title = "顶栏拓展（最右栏）",
                modifier = Modifier.testTag("settings_feed_far_right_tab"),
                summary = state.feedFarRightTab.label,
                onClick = { state.pickFeedFarRight = true },
            )
            SwitchPreference(
                checked = App.settings.monitorNewPosts,
                onCheckedChange = { App.settings.applyMonitorNewPosts(it) },
                title = "监测新帖",
                summary = "前台时按下方间隔检测关注流，有新微博时自动刷新",
                modifier = Modifier.testTag("settings_monitor_new_posts"),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("监测间隔")
                    Text(
                        "监测新帖的检测间隔，单位秒（5–3600），默认 20",
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                var monitorIntervalText by remember {
                    mutableStateOf(App.settings.monitorIntervalSeconds.toString())
                }
                TextField(
                    value = monitorIntervalText,
                    onValueChange = { input ->
                        monitorIntervalText = input.filter { it.isDigit() }.take(5)
                    },
                    modifier = Modifier
                        .width(96.dp)
                        .onFocusChanged { focus ->
                            if (!focus.isFocused) {
                                monitorIntervalText.trim().toIntOrNull()?.let {
                                    App.settings.applyMonitorIntervalSeconds(it)
                                }
                                monitorIntervalText = App.settings.monitorIntervalSeconds.toString()
                            }
                        }
                        .testTag("settings_monitor_interval_seconds"),
                    label = "秒",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    maxLines = 1,
                    minLines = 1,
                )
            }
            SwitchPreference(
                checked = App.settings.reverseBrowse,
                onCheckedChange = { App.settings.applyReverseBrowse(it) },
                title = "逆序浏览",
                summary = "刷新后停在上次读到的位置，新微博按时间从旧到新接着读；开启时监测新帖不自动刷新",
                modifier = Modifier.testTag("settings_reverse_browse"),
            )
            SwitchPreference(
                checked = App.settings.livePhotoAutoPlay,
                onCheckedChange = { App.settings.applyLivePhotoAutoPlay(it) },
                title = "实况图自动播放",
                summary = "进入或滑动到实况图时自动播放一次，结束后仅支持长按重播",
                modifier = Modifier.testTag("settings_live_photo_auto_play"),
            )
            SwitchPreference(
                checked = App.settings.livePhotoSound,
                onCheckedChange = { App.settings.applyLivePhotoSound(it) },
                title = "实况图播放声音",
                summary = "播放实况图时同步播放附带的视频声音",
                modifier = Modifier.testTag("settings_live_photo_sound"),
            )
            SwitchPreference(
                checked = App.settings.likeConfirm,
                onCheckedChange = { App.settings.applyLikeConfirm(it) },
                title = "点赞前确认",
                summary = "点赞时先弹柔光玻璃确认框，防误触",
                modifier = Modifier.testTag("settings_like_confirm"),
            )
            SwitchPreference(
                checked = App.settings.favoriteConfirm,
                onCheckedChange = { App.settings.applyFavoriteConfirm(it) },
                title = "收藏前确认",
                summary = "收藏时先弹柔光玻璃确认框，防误触",
                modifier = Modifier.testTag("settings_favorite_confirm"),
            )
            SwitchPreference(
                checked = App.settings.searchHideHotSearch,
                onCheckedChange = { App.settings.applySearchHideHotSearch(it) },
                title = "搜索隐藏热搜",
                summary = "打开后搜索页只显示搜索框与搜索历史，不再显示热搜榜",
                modifier = Modifier.testTag("settings_search_hide_hot_search"),
            )
            ArrowPreference(
                title = "屏蔽的博主",
                summary = if (App.blockedAuthors.isEmpty()) "在微博菜单里点「屏蔽博主」添加" else "已屏蔽 ${App.blockedAuthors.size} 位",
                onClick = { nav.push(Route.BlockedAuthors) },
            )
            ArrowPreference(
                title = "关键词屏蔽",
                summary = when {
                    !App.settings.keywordBlockEnabled -> "已关闭"
                    App.settings.blockedKeywords.isEmpty() -> "未添加关键词"
                    else -> "已启用 ${App.settings.blockedKeywords.size} 个关键词"
                },
                onClick = { nav.push(Route.KeywordBlock) },
            )
        }
    }
}

private fun LazyListScope.updateSettingsItems(
    nav: NavState,
    state: SettingsUiState,
    scope: CoroutineScope,
    showHeader: Boolean,
) {
    if (showHeader) {
        item { SectionTitle("更新") }
    }
    item {
        val context = LocalContext.current
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = CardDefaults.CornerRadius,
            insideMargin = PaddingValues(0.dp),
        ) {
            ArrowPreference(
                title = "检查更新",
                modifier = Modifier.testTag("settings_update"),
                summary = if (App.checkingUpdate) "正在检查…" else "当前版本 ${state.version}",
                onClick = { scope.launch { App.checkUpdate(manual = true) } },
            )
            ArrowPreference(
                title = "139网盘更新",
                summary = "点按复制提取码并打开 139 云盘 · 提取码 $UpdateCloudShareCode",
                onClick = { openCloudShareUpdate(context) },
            )
            ArrowPreference(
                title = "夸克网盘更新",
                summary = "点按复制提取码并打开夸克网盘 · 提取码 $UpdateQuarkShareCode",
                onClick = { openQuarkShareUpdate(context) },
            )
            SwitchPreference(
                checked = state.autoCheckUpdate,
                onCheckedChange = {
                    state.autoCheckUpdate = it
                    App.settings.applyAutoCheckUpdate(it)
                },
                title = "自动检查更新",
                modifier = Modifier.testTag("settings_auto_update"),
            )
            SwitchPreference(
                checked = state.checkUpdateOnStartup,
                onCheckedChange = {
                    state.checkUpdateOnStartup = it
                    App.settings.applyCheckUpdateOnStartup(it)
                },
                title = "启动检测更新",
                modifier = Modifier.testTag("settings_startup_update"),
            )
            SwitchPreference(
                checked = state.acceptPrerelease,
                onCheckedChange = {
                    state.acceptPrerelease = it
                    App.settings.applyAcceptPrerelease(it)
                },
                title = "接收预发布版本",
                modifier = Modifier.testTag("settings_prerelease"),
            )
        }
    }
}

private fun LazyListScope.otherSettingsItems(
    nav: NavState,
    state: SettingsUiState,
    context: Context,
    scope: CoroutineScope,
    showHeader: Boolean,
) {
    if (showHeader) {
        item { SectionTitle("应用相关") }
    }
    item {
        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = CardDefaults.CornerRadius,
            insideMargin = PaddingValues(0.dp),
        ) {
            ArrowPreference(
                title = "清理缓存",
                modifier = Modifier.testTag("settings_clear_cache"),
                onClick = {
                    runCatching {
                        val loader = SingletonImageLoader.get(context)
                        loader.memoryCache?.clear()
                        loader.diskCache?.clear()
                        context.cacheDir.resolve("live").deleteRecursively()
                    }
                    App.cache.clear()
                    state.message = "已清理图片与内容缓存"
                },
            )
            ArrowPreference(
                title = "关于",
                modifier = Modifier.testTag("settings_about"),
                summary = "v${state.version} · 上游库与开源致谢",
                onClick = { nav.push(Route.About) },
            )
            ArrowPreference(
                title = "加入群组",
                modifier = Modifier.testTag("settings_group"),
                summary = "Telegram 群组",
                onClick = { openExternalUrl(context, "https://t.me/+ojt_ZyEBfaFjMDI5") },
            )
            if (ProbeLog.ENTRY_VISIBLE) {
                ArrowPreference(
                    title = "实验数据",
                    summary = "复制上传探测日志（multidiscovery / init）",
                    onClick = {
                        val probeText = ProbeLog.read()
                        if (probeText.isBlank()) {
                            state.message = "暂无实验数据：先去发微博上传一张图片，再回来复制"
                        } else {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("mibo-livephoto-probe", probeText))
                            state.message = "实验数据已复制，粘贴到聊天里发给我"
                        }
                    },
                )
            }
        }
    }

    // 更新组已并入「其他」：更新卡排在其他卡之后。
    updateSettingsItems(nav = nav, state = state, scope = scope, showHeader = false)

    if (state.message.isNotBlank()) {
        item {
            Text(
                state.message,
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        }
    }
}

@Composable
private fun SettingsDialogs(
    nav: NavState,
    state: SettingsUiState,
) {
    val farLeftOptions = feedTabOptions(state.feedGroups, allowNone = true, current = if (state.guest) null else state.feedFarLeftTab)
    val leftOptions = feedTabOptions(state.feedGroups, allowNone = true, current = if (state.guest) null else state.feedLeftTab)
    val rightOptions = feedTabOptions(state.feedGroups, allowNone = true, current = if (state.guest) null else state.feedRightTab)
    val farRightOptions = feedTabOptions(state.feedGroups, allowNone = true, current = if (state.guest) null else state.feedFarRightTab)

    if (state.pickFeedFarLeft) {
        FeedTabPicker(
            title = "顶栏拓展（最左栏）内容",
            selected = state.feedFarLeftTab,
            options = farLeftOptions,
            onDismiss = { state.pickFeedFarLeft = false },
            onPick = { selection ->
                App.settings.applyFeedFarLeftTab(selection)
                state.feedFarLeftTab = selection
                state.pickFeedFarLeft = false
            },
        )
    }

    if (state.pickFeedLeft) {
        FeedTabPicker(
            title = "微博左侧栏内容",
            selected = state.feedLeftTab,
            options = leftOptions,
            onDismiss = { state.pickFeedLeft = false },
            onPick = { selection ->
                App.settings.applyFeedLeftTab(selection)
                state.feedLeftTab = selection
                state.pickFeedLeft = false
            },
        )
    }

    if (state.pickFeedRight) {
        FeedTabPicker(
            title = "微博右侧栏内容",
            selected = state.feedRightTab,
            options = rightOptions,
            onDismiss = { state.pickFeedRight = false },
            onPick = { selection ->
                App.settings.applyFeedRightTab(selection)
                state.feedRightTab = selection
                state.pickFeedRight = false
            },
        )
    }

    if (state.pickFeedFarRight) {
        FeedTabPicker(
            title = "顶栏拓展（最右栏）内容",
            selected = state.feedFarRightTab,
            options = farRightOptions,
            onDismiss = { state.pickFeedFarRight = false },
            onPick = { selection ->
                App.settings.applyFeedFarRightTab(selection)
                state.feedFarRightTab = selection
                state.pickFeedFarRight = false
            },
        )
    }

    if (state.pickBottomBar) {
        BottomBarCustomizeDialog(onDismiss = { state.pickBottomBar = false })
    }
}

/**
 * 底栏自定义（COBO #53 移植，用户定横竖分开）：横栏（胶囊，1~5 项）与
 * 竖栏（展开竖列，0~8 项）两个独立列表，同一项可同时出现在两边。
 * 改动即时生效并持久化，关弹窗不用再确认。
 */
@Composable
private fun BottomBarCustomizeDialog(onDismiss: () -> Unit) {
    var show by remember { mutableStateOf(false) }
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show = true }

    OverlayDialog(
        show = show,
        title = "底栏自定义",
        outsideMargin = DpSize(16.dp, 8.dp),
        onDismissRequest = { show = false },
        onDismissFinished = {
            if (!settled) {
                settled = true
                onDismiss()
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            BottomBarSection(
                title = "底栏横（胶囊）",
                hint = "底栏胶囊里的横排栏位，共 ${App.settings.bottomBarHorizontal.size} 项，" +
                    "至少 ${BottomBarItem.HorizontalMinCount} 项、最多 ${BottomBarItem.HorizontalMaxCount} 项。",
                items = App.settings.bottomBarHorizontal,
                minCount = BottomBarItem.HorizontalMinCount,
                maxCount = BottomBarItem.HorizontalMaxCount,
                tagPrefix = "bottom_bar_horizontal",
                onApply = { App.settings.applyBottomBarHorizontal(it) },
            )
            Spacer(Modifier.height(20.dp))
            BottomBarSection(
                title = "底栏竖（展开）",
                hint = "点展开钮后右下竖列的栏位（刷新钮固定在顶部，不占名额），" +
                    "共 ${App.settings.bottomBarVertical.size} 项，" +
                    "至少 ${BottomBarItem.VerticalMinCount} 项、最多 ${BottomBarItem.VerticalMaxCount} 项。",
                items = App.settings.bottomBarVertical,
                minCount = BottomBarItem.VerticalMinCount,
                maxCount = BottomBarItem.VerticalMaxCount,
                tagPrefix = "bottom_bar_vertical",
                onApply = { App.settings.applyBottomBarVertical(it) },
            )
            Spacer(Modifier.height(8.dp))
        }
        DialogButtons(
            negativeText = "恢复默认",
            onNegative = { App.settings.applyBottomBarDefaults() },
            positiveText = "完成",
            onPositive = { show = false },
        )
    }
}

/**
 * 底栏自定义的一个分区（横栏或竖栏）：当前项上移/下移/移除，
 * 下方按分类列出未加入本栏的可选项。两栏互不影响，同一项可两边都加。
 */
@Composable
private fun BottomBarSection(
    title: String,
    hint: String,
    items: List<BottomBarItem>,
    minCount: Int,
    maxCount: Int,
    tagPrefix: String,
    onApply: (List<BottomBarItem>) -> Unit,
) {
    Text(
        title,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        hint,
        fontSize = 12.sp,
        color = MiuixTheme.colorScheme.onSurfaceSecondary,
    )
    Spacer(Modifier.height(8.dp))
    if (items.isEmpty()) {
        Text(
            "（空，展开后只有刷新钮）",
            fontSize = 13.sp,
            color = MiuixTheme.colorScheme.onSurfaceSecondary,
            modifier = Modifier.padding(vertical = 6.dp),
        )
    }
    items.forEachIndexed { index, item ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .testTag("${tagPrefix}_selected_${item.key}"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = bottomBarItemIcon(item, selected = false),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MiuixTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(item.label, fontSize = 15.sp)
                Text(
                    "第 ${index + 1} 项",
                    fontSize = 11.sp,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                )
            }
            TextButton(
                text = "上移",
                enabled = index > 0,
                onClick = {
                    val next = items.toMutableList()
                    next[index] = next[index - 1].also { next[index - 1] = item }
                    onApply(next)
                },
            )
            TextButton(
                text = "下移",
                enabled = index < items.lastIndex,
                onClick = {
                    val next = items.toMutableList()
                    next[index] = next[index + 1].also { next[index + 1] = item }
                    onApply(next)
                },
            )
            TextButton(
                text = "移除",
                enabled = items.size > minCount,
                onClick = { onApply(items - item) },
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    BottomBarCategory.entries.forEach { category ->
        val pool = BottomBarItem.entries.filter { it.category == category && it !in items }
        if (pool.isEmpty()) return@forEach
        Text(
            category.label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onSurfaceSecondary,
            modifier = Modifier.padding(vertical = 6.dp),
        )
        pool.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = items.size < maxCount) {
                        onApply(items + item)
                    }
                    .padding(vertical = 6.dp)
                    .testTag("${tagPrefix}_pool_${item.key}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = bottomBarItemIcon(item, selected = false),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MiuixTheme.colorScheme.onSurfaceSecondary,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.label, fontSize = 15.sp)
                    Text(
                        item.description,
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    )
                }
                Text(
                    if (items.size < maxCount) "添加" else "已满",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.primary,
                )
            }
        }
    }
}

/**
 * 「账号相关」页：从长按底栏头像的菜单进入，收纳原设置页「账号与内容」里的
 * 本地关注使用账号与同步本地收藏两项（已按用户要求从设置页移走）。
 */
@Composable
fun AccountRelatedScreen(nav: NavState) {
    val scope = rememberCoroutineScope()
    var localFollowUid by remember { mutableStateOf(App.settings.localFollowUid) }
    var pickLocalFollow by remember { mutableStateOf(false) }
    var syncing by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }
    val accounts = remember(localFollowUid) { App.store.accounts() }
    val localFollowAccount = accounts.firstOrNull { it.uid == localFollowUid }
    val localFollowSummary = if (localFollowAccount == null) {
        "跟随当前账号"
    } else {
        "用 ${localFollowAccount.name.ifBlank { "UID ${localFollowAccount.uid}" }} 的身份取数"
    }
    val blurEffects = blurEffectsEnabled()
    val pageColor = pageContainerColor()
    val backdrop = rememberLayerBackdrop()
    val topBarHeight = pinnedHeight(TopAppBarDefaults.SmallTopAppBarCenterHeight)
    val listState = rememberLazyListState()

    Box(Modifier.fillMaxSize().background(pageColor)) {
        Box(Modifier.fillMaxSize().layerBackdropIf(blurEffects, backdrop).background(pageColor)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().scrollEndHaptic(),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    top = glassBarContentTop(topBarHeight, 10.dp),
                    end = 12.dp,
                    bottom = 24.dp + navBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = CardDefaults.CornerRadius,
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        ArrowPreference(
                            title = "账号管理",
                            summary = "切换、重新登录或删除账号",
                            onClick = { nav.push(Route.Accounts) },
                            modifier = Modifier.testTag("account_related_manage_accounts"),
                        )
                        ArrowPreference(
                            title = "本地关注使用账号",
                            summary = localFollowSummary,
                            onClick = { pickLocalFollow = true },
                            modifier = Modifier.testTag("account_related_local_follow"),
                        )
                        ArrowPreference(
                            title = "同步本地收藏",
                            summary = if (syncing) {
                                "正在同步微博收藏"
                            } else {
                                "将微博收藏复制到本地收藏"
                            },
                            onClick = {
                                if (!syncing) {
                                    syncing = true
                                    scope.launch {
                                        runCatching { App.repo.syncLocalFavorites() }
                                            .onSuccess { count ->
                                                App.toast("已同步 $count 条微博到本地收藏")
                                            }
                                            .onFailure { App.toast(it.message ?: "同步失败") }
                                        syncing = false
                                    }
                                }
                            },
                            modifier = Modifier.testTag("account_related_sync_favorites"),
                        )
                    }
                }
                // 退出登录从设置「应用相关」移来：破坏性操作，单独一张卡。
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = CardDefaults.CornerRadius,
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        if (App.repo.guest) {
                            ArrowPreference(
                                title = "退出纯本地模式",
                                modifier = Modifier.testTag("settings_leave_local"),
                                summary = "回到登录页，本地关注名单保留",
                                onClick = {
                                    App.settings.applyLocalMode(false)
                                    nav.reset(Route.SmsLogin())
                                },
                            )
                        } else {
                            ArrowPreference(
                                title = "退出登录",
                                modifier = Modifier.testTag("settings_logout"),
                                summary = "清除本地会话",
                                onClick = { confirmLogout = true },
                            )
                        }
                    }
                }
            }
        }

        CompositionLocalProvider(
            LocalBackdrop provides if (blurEffects) backdrop else null,
        ) {
            PinnedBarDensity {
                AppBarSurface(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                    containerColor = pageColor,
                    scrollFraction = rememberListScrollFraction(listState),
                ) {
                    SmallTopAppBar(
                        title = "账号相关",
                        color = Color.Transparent,
                        navigationIcon = { BackIconButton { nav.pop() } },
                    )
                }
            }
        }
    }

    if (pickLocalFollow) {
        LocalFollowPicker(
            accounts = accounts,
            selectedUid = localFollowUid,
            onDismiss = { pickLocalFollow = false },
            onPick = { uid ->
                App.settings.applyLocalFollowUid(uid)
                localFollowUid = uid
                pickLocalFollow = false
            },
        )
    }

    if (confirmLogout) {
        ConfirmDialog(
            title = "退出登录",
            message = "会清除本地保存的 Cookie，下次需要重新登录。",
            confirmText = "退出",
            onDismiss = { confirmLogout = false },
            onConfirm = {
                confirmLogout = false
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                App.repo.logout()
                nav.reset(Route.SmsLogin())
            },
        )
    }
}

/**
 * 底栏调节页：全屏只有调节滑杆和底栏本体。底栏按主页同一套定位贴在屏幕底部
 * （导航栏让位 + 底边 8dp + 当前偏移），拖滑杆时实时跟随，位置所见即所得。
 */
@Composable
fun BarPositionScreen(nav: NavState) {
    var offsetX by remember { mutableFloatStateOf(App.settings.barOffsetX) }
    var offsetY by remember { mutableFloatStateOf(App.settings.barOffsetY) }
    var scale by remember { mutableFloatStateOf(App.settings.barScale) }
    val blurEffects = blurEffectsEnabled()
    val pageColor = pageContainerColor()
    val backdrop = rememberLayerBackdrop()
    val topBarHeight = pinnedHeight(TopAppBarDefaults.SmallTopAppBarCenterHeight)

    Box(Modifier.fillMaxSize().background(pageColor)) {
        Box(Modifier.fillMaxSize().layerBackdropIf(blurEffects, backdrop).background(pageColor)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = glassBarContentTop(topBarHeight, 10.dp)),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = CardDefaults.CornerRadius,
                    insideMargin = PaddingValues(0.dp),
                ) {
                    SliderPreference(
                        value = offsetX,
                        onValueChange = {
                            offsetX = it
                            App.settings.applyBarOffsetX(it)
                        },
                        title = "底栏左右偏移",
                        summary = "左右移动悬浮底栏的位置，0 为原位置",
                        valueText = "${offsetX.toInt()}dp",
                        valueRange = -32f..32f,
                        modifier = Modifier.testTag("bar_position_offset_x"),
                    )
                    SliderPreference(
                        value = offsetY,
                        onValueChange = {
                            offsetY = it
                            App.settings.applyBarOffsetY(it)
                        },
                        title = "底栏上下偏移",
                        summary = "上下移动悬浮底栏的位置，0 为原位置",
                        valueText = "${offsetY.toInt()}dp",
                        valueRange = -32f..32f,
                        modifier = Modifier.testTag("bar_position_offset_y"),
                    )
                    SliderPreference(
                        value = scale,
                        onValueChange = {
                            scale = it
                            App.settings.applyBarScale(it)
                        },
                        title = "底栏大小",
                        summary = "整体缩放悬浮底栏与展开的三个按钮，100% 为原大小",
                        valueText = "${(scale * 100).toInt()}%",
                        valueRange = 0.85f..1.15f,
                        modifier = Modifier.testTag("bar_position_scale"),
                    )
                }
                if (offsetX != 0f || offsetY != 0f || scale != 1f) {
                    TextButton(
                        text = "恢复默认",
                        onClick = {
                            offsetX = 0f
                            offsetY = 0f
                            scale = 1f
                            App.settings.applyBarOffsetX(0f)
                            App.settings.applyBarOffsetY(0f)
                            App.settings.applyBarScale(1f)
                        },
                        modifier = Modifier.testTag("bar_position_reset"),
                    )
                }
            }
        }

        // 直接渲染主页同款底栏组件（大小缩放由组件内部按设置生效，与主页一致），
        // 大小、位置与主页完全一致；guest=true 让「消息」只是普通项，回调全为空操作。
        CompositionLocalProvider(
            LocalBackdrop provides if (blurEffects) backdrop else null,
        ) {
            PinnedBarDensity {
                FloatingBottomBar(
                    tab = 0,
                    guest = true,
                    items = App.settings.bottomBarHorizontal,
                    onItem = {},
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(x = offsetX.dp, y = offsetY.dp),
                )
            }
        }

        CompositionLocalProvider(
            LocalBackdrop provides if (blurEffects) backdrop else null,
        ) {
            PinnedBarDensity {
                AppBarSurface(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                    containerColor = pageColor,
                    scrollFraction = { 0f },
                ) {
                    SmallTopAppBar(
                        title = "底栏调节",
                        color = Color.Transparent,
                        navigationIcon = { BackIconButton { nav.pop() } },
                    )
                }
            }
        }
    }
}


/**
 * 柔光玻璃调节页：只放效果明显的 8 槽滑杆 + 三项模糊半径 + 四档预设
 * （其余槽位不展示，存储与预设逻辑保留、保持预设值不动）。
 * 滑杆语义：0=原厂基参，百分比显示为乘性倍率（+100%=两倍、-100%=归零）；
 * 直赋槽（基参 0）显示原始值。拖动即写入设置并实时下发底栏/圆钮，
 * 页内预览自绘近似：场景副本真实模糊 + 叠层映射 11 项（系统玻璃
 * passWindowBlur 采窗口后方、同窗口下层采不到，故不用系统玻璃做预览），
 * 真实效果以首页底栏为准。
 * 非小米（框架方法缺失）整页置灰说明，滑杆不渲染。
 */
@Composable
fun GlassTuningScreen(nav: NavState) {
    val present = remember { com.mibo.app.ui.SystemGlassProbe.methodsPresent() }
    val pageColor = pageContainerColor()
    val topBarHeight = pinnedHeight(TopAppBarDefaults.SmallTopAppBarCenterHeight)
    // 本地镜像：预设/恢复默认后整表刷新滑杆位置。数组状态用 neverEqualPolicy：
    // 默认结构相等策略下克隆数组赋值可能被判等吞掉失效通知，手动拖滑杆时
    // 预览 item 不重组（预设靠 selectedPreset 变化顺带刷了预览，真机反馈
    // 「预设能变、手动不变」）；neverEqual 保证每次赋值都失效订阅方。
    var offsets by remember {
        mutableStateOf(App.settings.systemGlassOffsets.clone(), neverEqualPolicy())
    }
    var blurPcts by remember {
        mutableStateOf(
            intArrayOf(
                App.settings.systemGlassBgBlurPct,
                App.settings.systemGlassSmallBlurPct,
                App.settings.systemGlassBigBlurPct,
            ),
            neverEqualPolicy(),
        )
    }

    var selectedPreset by remember { mutableStateOf<String?>(null) }

    fun applyPreset(preset: Triple<String, Map<Int, Float>, IntArray>) {
        App.settings.applySystemGlassPreset(preset.second, preset.third)
        offsets = App.settings.systemGlassOffsets.clone()
        blurPcts = preset.third.clone()
        selectedPreset = preset.first
    }

    Box(Modifier.fillMaxSize().background(pageColor)) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp)
                .padding(top = glassBarContentTop(topBarHeight, 10.dp), bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!present) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = CardDefaults.CornerRadius,
                        insideMargin = PaddingValues(16.dp),
                    ) {
                        Text(
                            text = "当前设备没有小米系统柔光玻璃框架，参数调节不可用，底栏使用内置玻璃材质。",
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            } else {
                item {
                    // 自绘近似预览：仿真信息流帖子场景（头像/昵称/正文/彩色
                    // 图块铺满预览卡），预览底栏与首页一模一样——左胶囊按用户
                    // 横栏配置放图标（选中项强调色）、右独立展开圆钮，压在帖子
                    // 上调参数。玻璃层是场景副本整幅真模糊：副本必须用
                    // requiredWidth/requiredHeight 绕开胶囊约束钳制，否则副本
                    // 高度被钳到胶囊高、只剩顶部一条模糊（真机反馈）。
                    val previewAlpha = ((1f + offsets[18] / 10f) * App.settings.barGlassAlpha)
                        .coerceIn(0.05f, 1f)
                    // 三项模糊真改 BlurEffect 半径，与透明度/叠层解耦：
                    // 背景模糊为主权重，0% 近清晰、92% 明显糊、200% 重糊，
                    // 三档肉眼可分（旧映射半径差太小且场景是平滑渐变，
                    // 糊不糊看起来一样，用户判定只调了透明占比）。
                    val blurRadiusDp = (
                        blurPcts[0] / 100f * 26f +
                            blurPcts[1] / 100f * 7f +
                            blurPcts[2] / 100f * 4f
                        ).coerceIn(0f, 60f)
                    val density = LocalDensity.current
                    LaunchedEffect(blurRadiusDp) {
                        kotlinx.coroutines.delay(400)
                        ProbeLog.appendText(
                            "glass_preview",
                            "bg=${blurPcts[0]} small=${blurPcts[1]} big=${blurPcts[2]} " +
                                "radiusDp=$blurRadiusDp alpha=$previewAlpha",
                        )
                    }
                    val scheme = MiuixTheme.colorScheme
                    val sceneDark = scheme.background.luminance() < 0.5f
                    val sceneBg = if (sceneDark) Color(0xFF1C1C1E) else Color(0xFFF7F7F9)
                    val sceneText = if (sceneDark) Color.White else Color(0xFF1A1A1A)
                    val sceneSub = if (sceneDark) Color(0xFF9A9AA0) else Color(0xFF8A8A92)
                    val tiles = listOf(
                        Triple(Color(0xFF3B82F6), Color(0xFF06B6D4), "山"),
                        Triple(Color(0xFFEC4899), Color(0xFFF59E0B), "海"),
                        Triple(Color(0xFF10B981), Color(0xFF84CC16), "城"),
                    )
                    val scene: @Composable () -> Unit = {
                        Box(Modifier.fillMaxSize().background(sceneBg)) {
                            Column(
                                Modifier.fillMaxWidth().padding(start = 16.dp, top = 16.dp, end = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(0xFFF59E0B), Color(0xFFEC4899)),
                                                ),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "微",
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "微博用户",
                                            color = sceneText,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = "刚刚 · 来自 Mibo",
                                            color = sceneSub,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Text(
                                    text = "柔光玻璃预览，拖动下方滑杆看底栏压在帖子上的效果 AaBbCc 0123456789",
                                    color = sceneText,
                                    fontSize = 14.sp,
                                    maxLines = 2,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    tiles.forEach { (from, to, glyph) ->
                                        Box(
                                            Modifier
                                                .weight(1f)
                                                .height(84.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Brush.linearGradient(listOf(from, to))),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = glyph,
                                                    color = Color.White.copy(alpha = 0.9f),
                                                    fontSize = 26.sp,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Text(
                                                    text = "AaBbCc 0123",
                                                    color = Color.White.copy(alpha = 0.85f),
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // 玻璃层：带细节的图块条整幅真模糊。旧版是场景副本偏移
                    // 对齐，胶囊内只有平滑渐变，半径怎么变都一个样；且偏移
                    // 数学让胶囊下半截被预览卡裁掉、图标只露一半。改成胶囊
                    // 内自带三段图块（渐变+大字+小字细节）走 BlurEffect，
                    // 半径变化直接糊掉细节，与透明度叠层互不影响。
                    val glassLayer: @Composable (shape: RoundedCornerShape) -> Unit =
                        { shape ->
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .clip(shape)
                                    .border(
                                        width = (1f + offsets[24].coerceIn(-10f, 20f) / 8f)
                                            .coerceIn(0.5f, 3.5f).dp,
                                        color = Color.White.copy(
                                            alpha = (0.35f + offsets[24] / 30f)
                                                .coerceIn(0.05f, 0.95f),
                                        ),
                                        shape = shape,
                                    ),
                            ) {
                                Box(Modifier.matchParentSize().alpha(previewAlpha)) {
                                    Row(
                                        Modifier
                                            .matchParentSize()
                                            .graphicsLayer {
                                                if (blurRadiusDp > 0.5f) {
                                                    val r = blurRadiusDp * density.density
                                                    renderEffect =
                                                        BlurEffect(r, r, TileMode.Clamp)
                                                }
                                            },
                                    ) {
                                        tiles.forEach { (from, to, glyph) ->
                                            Box(
                                                Modifier
                                                    .weight(1f)
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.linearGradient(listOf(from, to)),
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Column(
                                                    horizontalAlignment =
                                                        Alignment.CenterHorizontally,
                                                ) {
                                                    Text(
                                                        text = glyph,
                                                        color = Color.White.copy(alpha = 0.9f),
                                                        fontSize = 22.sp,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                    Text(
                                                        text = "AaBbCc 0123",
                                                        color = Color.White.copy(alpha = 0.85f),
                                                        fontSize = 9.sp,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Box(
                                        Modifier.matchParentSize().background(
                                            Color.Black.copy(
                                                alpha = ((offsets[7] + 10f) / 40f)
                                                    .coerceIn(0f, 0.6f),
                                            ),
                                        ),
                                    )
                                    Box(
                                        Modifier.matchParentSize().background(
                                            Color.White.copy(
                                                alpha = (
                                                    0.1f + offsets[15] / 40f +
                                                        (offsets[6] + 20f) / 160f +
                                                        offsets[34].coerceIn(-2f, 2f) / 6f +
                                                        offsets[4] / 60f
                                                    ).coerceIn(0f, 0.75f),
                                            ),
                                        ),
                                    )
                                    Box(
                                        Modifier.matchParentSize().background(
                                            Color.Black.copy(
                                                alpha = (-offsets[34].coerceIn(-2f, 0f) / 6f)
                                                    .coerceIn(0f, 0.4f),
                                            ),
                                        ),
                                    )
                                    Box(
                                        Modifier.matchParentSize().background(
                                            Color(0xFFEC4899).copy(
                                                alpha = (offsets[5] / 50f)
                                                    .coerceIn(0f, 0.4f),
                                            ),
                                        ),
                                    )
                                    Box(
                                        Modifier.matchParentSize().background(
                                            Color(0xFF808080).copy(
                                                alpha = (-offsets[5] / 50f)
                                                    .coerceIn(0f, 0.4f),
                                            ),
                                        ),
                                    )
                                }
                            }
                        }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(252.dp)
                                .clip(RoundedCornerShape(16.dp)),
                        ) {
                            scene()
                            // 与首页底栏同几何：胶囊高 52、条目 64 宽、圆钮 52、
                            // 间隔 12，整组底部居中、底边距 14，完整露出不裁切。
                            val barItems = BottomBarItem.normalizeHorizontal(
                                App.settings.bottomBarHorizontal,
                            )
                            val itemWidth = if (barItems.size <= 3) {
                                64.dp
                            } else {
                                ((200f - 4f * (barItems.size - 1)) / barItems.size).dp
                            }
                            val capsuleW = itemWidth * barItems.size +
                                4.dp * (barItems.size - 1) + 12.dp
                            Row(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    Modifier.width(capsuleW).height(52.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    glassLayer(RoundedCornerShape(50))
                                    Row(
                                        Modifier.padding(horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        barItems.forEach { item ->
                                            val selected = item == BottomBarItem.Feed
                                            Box(
                                                Modifier.width(itemWidth).height(52.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = bottomBarItemIcon(
                                                        item,
                                                        selected = selected,
                                                    ),
                                                    contentDescription = item.label,
                                                    modifier = Modifier.size(26.dp),
                                                    tint = if (selected) {
                                                        scheme.primary
                                                    } else {
                                                        scheme.onSurface.copy(alpha = 0.55f)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                                Box(
                                    Modifier.size(52.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    glassLayer(RoundedCornerShape(50))
                                    Icon(
                                        imageVector = MiuixIcons.ExpandLess,
                                        contentDescription = "展开",
                                        modifier = Modifier.size(26.dp),
                                        tint = scheme.onSurface,
                                    )
                                }
                            }
                        }
                        Text(
                            text = "近似预览，系统玻璃真实效果以首页底栏为准",
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
                item {
                    // 预设：五格等宽分段，选中态实色，手动拖滑杆后取消选中。
                    val scheme = MiuixTheme.colorScheme
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(scheme.surfaceContainer)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        com.mibo.app.ui.SystemGlassProbe.PRESETS.forEach { preset ->
                            val selected = selectedPreset == preset.first
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) scheme.primary else Color.Transparent,
                                    )
                                    .clickable { applyPreset(preset) }
                                    .padding(vertical = 9.dp)
                                    .testTag("glass_preset_${preset.first}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = preset.first,
                                    fontSize = 14.sp,
                                    color = if (selected) Color.White else scheme.onSurface,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    applyPreset(com.mibo.app.ui.SystemGlassProbe.PRESETS.first())
                                }
                                .padding(vertical = 9.dp)
                                .testTag("glass_preset_reset"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "默认",
                                fontSize = 14.sp,
                                color = scheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
                item { SectionTitle("模糊半径", topPadding = 4.dp) }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = CardDefaults.CornerRadius,
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        val blurNames = listOf("背景模糊", "玻璃模糊（小）", "玻璃模糊（大）")
                        blurNames.forEachIndexed { kind, name ->
                            GlassSliderRow(
                                value = blurPcts[kind].toFloat(),
                                onValueChange = {
                                    selectedPreset = null
                                    App.settings.applySystemGlassBlur(kind, it.toInt())
                                    // 与预设同路径：写设置后镜像整表回读同步。
                                    blurPcts = intArrayOf(
                                        App.settings.systemGlassBgBlurPct,
                                        App.settings.systemGlassSmallBlurPct,
                                        App.settings.systemGlassBigBlurPct,
                                    )
                                },
                                title = name,
                                summary = "100% 为系统量级，0 关闭",
                                valueText = "${blurPcts[kind]}%",
                                valueRange = 0f..200f,
                                modifier = Modifier.testTag("glass_blur_$kind"),
                            )
                        }
                    }
                }
                item { SectionTitle("玻璃参数", topPadding = 4.dp) }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = CardDefaults.CornerRadius,
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        // 只展示调节效果明显的槽位：整体透明度/柔光强度/饱和度/亮度/
                        // 压暗/内部白色/反射强度（边缘高光）/背景亮度。
                        val visibleSlots = setOf(18, 4, 5, 6, 7, 15, 24, 34)
                        com.mibo.app.ui.SystemGlassProbe.SLOTS
                            .filter { it.index in visibleSlots }
                            .forEach { slot ->
                            val value = offsets[slot.index]
                            GlassSliderRow(
                                value = value,
                                onValueChange = {
                                    selectedPreset = null
                                    App.settings.applySystemGlassOffset(slot.index, it)
                                    // 与预设同路径：写设置后镜像整表回读同步。
                                    offsets = App.settings.systemGlassOffsets.clone()
                                },
                                title = slot.name,
                                summary = if (slot.direct) "直赋值，0 为原厂" else "0 为原厂基参",
                                valueText = if (slot.direct) {
                                    String.format("%.2f", value)
                                } else {
                                    "${(value * 10).toInt()}%"
                                },
                                valueRange = if (slot.direct) -2f..2f else -20f..20f,
                                modifier = Modifier.testTag("glass_slot_${slot.index}"),
                            )
                        }
                    }
                }
            }
        }
        AppBarSurface(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
            containerColor = pageColor,
            scrollFraction = { 0f },
        ) {
            SmallTopAppBar(
                title = "柔光玻璃调节",
                color = Color.Transparent,
                navigationIcon = { BackIconButton { nav.pop() } },
            )
        }
    }
}


/** 玻璃调节页滑杆行：标题+数值一行、说明小字、Miuix 原生细轨道 Slider。 */
@Composable
private fun GlassSliderRow(
    value: Float,
    onValueChange: (Float) -> Unit,
    title: String,
    summary: String,
    valueText: String,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
) {
    val scheme = MiuixTheme.colorScheme
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(text = title, fontSize = 15.sp, modifier = Modifier.weight(1f))
            Text(
                text = valueText,
                fontSize = 13.sp,
                color = scheme.onSurfaceVariantSummary,
            )
        }
        Text(text = summary, fontSize = 12.sp, color = scheme.onSurfaceVariantSummary)
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth().height(30.dp),
        )
    }
}

/** 打赏浮窗：只展示作者的微信赞赏码图片，无标题无边框，点浮窗外关闭。 */
@Composable
internal fun RewardCodeDialog(onDismiss: () -> Unit) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show = true }
    OverlayDialog(
        show = show,
        title = null,
        outsideMargin = DpSize(16.dp, 8.dp),
        largeScreen = true,
        onDismissRequest = { show = false },
        onDismissFinished = onDismiss,
    ) {
        Image(
            painter = painterResource(com.mibo.app.R.drawable.reward_code),
            contentDescription = "打赏",
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LocalFollowPicker(
    accounts: List<Account>,
    selectedUid: String,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    var show by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show = true }
    OverlayDialog(
        show = show,
        title = "本地关注使用账号",
        outsideMargin = DpSize(16.dp, 8.dp),
        onDismissRequest = { show = false },
        onDismissFinished = {
            if (!settled) {
                settled = true
                val uid = result
                if (uid != null) onPick(uid) else onDismiss()
            }
        },
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth(),
                propagateMinConstraints = true,
            ) {
                ListPopupColumn {
                    val optionCount = accounts.size + 1
                    Box(Modifier.testTag("local_follow_follow_current")) {
                        DropdownImpl(
                        item = DropdownItem(text = "跟随当前账号"),
                        optionSize = optionCount,
                        isSelected = selectedUid.isBlank(),
                        index = 0,
                        dialogMode = true,
                        onSelectedIndexChange = {
                            result = ""
                            show = false
                        },
                    )
                    }
                    accounts.forEachIndexed { i, account ->
                        Box(Modifier.testTag("local_follow_option_${account.uid}")) {
                            DropdownImpl(
                            item = DropdownItem(
                                text = account.name.ifBlank { "UID ${account.uid}" },
                                summary = if (account.name.isBlank()) null else "UID ${account.uid}",
                            ),
                            optionSize = optionCount,
                            isSelected = account.uid == selectedUid,
                            index = i + 1,
                            dialogMode = true,
                        onSelectedIndexChange = {
                                result = accounts[it - 1].uid
                                show = false
                            },
                        )
                        }
                    }
                }
            }
            DialogButtons(
                negativeText = "取消",
                onNegative = { show = false },
            )
        }
    }
}

@Composable
private fun FeedTabPicker(
    title: String,
    selected: FeedTabSelection,
    options: List<FeedTabSelection>,
    onDismiss: () -> Unit,
    onPick: (FeedTabSelection) -> Unit,
) {
    OptionPicker(
        title = title,
        options = options.map { it.key to it.label },
        selectedKey = selected.key,
        tagPrefix = "feed_tab",
        groupKey = "feed-tabs",
        summaryOf = { key -> if (options.firstOrNull { it.key == key }?.isGroup == true) "关注分组" else null },
        onDismiss = onDismiss,
        onPick = { key -> options.firstOrNull { it.key == key }?.let(onPick) ?: onDismiss() },
    )
}

/** 单列选项弹窗：[options] 是 key 到显示文案，选中项等窗口收完再交出去。 */
@Composable
private fun OptionPicker(
    title: String,
    options: List<Pair<String, String>>,
    selectedKey: String,
    tagPrefix: String,
    groupKey: String,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
    /** 第二行小字，没有就不显示。 */
    summaryOf: (String) -> String? = { null },
) {
    var show by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show = true }

    OverlayDialog(
        show = show,
        title = title,
        outsideMargin = DpSize(16.dp, 8.dp),
        onDismissRequest = { show = false },
        onDismissFinished = {
            if (!settled) {
                settled = true
                val picked = result
                if (picked != null) onPick(picked) else onDismiss()
            }
        },
    ) {
        Column {
            // ListPopupColumn + DropdownImpl 负责选中态的勾和蓝字（Miuix 版没有
            // COUI 的按住上下拖选手势，改为逐项点击）。propagateMinConstraints 把对话框
            // 的宽度传给列，否则列会缩到弹层的最小宽度。不给高度设上限，整张表一口气排完。
            Box(
                Modifier
                    .fillMaxWidth(),
                propagateMinConstraints = true,
            ) {
                ListPopupColumn {
                    options.forEachIndexed { index, (key, label) ->
                        Box(Modifier.testTag("${tagPrefix}_option_$key")) {
                            DropdownImpl(
                            item = DropdownItem(text = label, summary = summaryOf(key)),
                            optionSize = options.size,
                            isSelected = key == selectedKey,
                            index = index,
                            dialogMode = true,
                            onSelectedIndexChange = {
                                result = options[it].first
                                show = false
                            },
                        )
                        }
                    }
                }
            }
            DialogButtons(
                negativeText = "取消",
                onNegative = { show = false },
            )
        }
    }
}

@Composable
private fun DialogButtons(
    negativeText: String,
    onNegative: () -> Unit,
    positiveText: String? = null,
    onPositive: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(text = negativeText, onClick = onNegative)
        if (positiveText != null && onPositive != null) {
            Spacer(Modifier.width(8.dp))
            TextButton(
                text = positiveText,
                onClick = onPositive,
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }
}

/** 通知设置：后台通知总开关 + 轮询间隔（填数字，离框保存）+ 自启动 / 忽略电池优化快捷入口。 */
@Composable
fun NotifySettingsScreen(nav: NavState) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(App.settings.notifyEnabled) }
    var newPosts by remember { mutableStateOf(App.settings.notifyNewPosts) }
    var specialOnly by remember { mutableStateOf(App.settings.notifySpecialOnly) }
    var intervalText by remember { mutableStateOf(App.settings.notifyIntervalSeconds.toString()) }
    var batteryIgnored by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                batteryIgnored = isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    fun applyEnabled(value: Boolean) {
        enabled = value
        App.settings.applyNotifyEnabled(value)
        NotifyPollService.sync(context)
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            applyEnabled(true)
        } else {
            App.toast("没有通知权限，系统通知弹不出来")
        }
    }
    val blurEffects = blurEffectsEnabled()
    val pageColor = pageContainerColor()
    val backdrop = rememberLayerBackdrop()
    val topBarHeight = pinnedHeight(TopAppBarDefaults.SmallTopAppBarCenterHeight)
    val listState = rememberLazyListState()

    Box(Modifier.fillMaxSize().background(pageColor)) {
        Box(Modifier.fillMaxSize().layerBackdropIf(blurEffects, backdrop).background(pageColor)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().scrollEndHaptic(),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    top = glassBarContentTop(topBarHeight, 10.dp),
                    end = 12.dp,
                    bottom = 24.dp + navBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = CardDefaults.CornerRadius,
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        SwitchPreference(
                            checked = enabled,
                            onCheckedChange = { want ->
                                if (!want) {
                                    applyEnabled(false)
                                } else if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                                    PackageManager.PERMISSION_GRANTED
                                ) {
                                    applyEnabled(true)
                                } else {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            title = "后台通知",
                            summary = "应用不在前台时，定时检查新的赞、评论和 @，有新的就发系统通知",
                            modifier = Modifier.testTag("notify_enabled"),
                        )
                        SwitchPreference(
                            checked = newPosts,
                            onCheckedChange = { v ->
                                newPosts = v
                                App.settings.applyNotifyNewPosts(v)
                            },
                            title = "新帖推送",
                            summary = "关注的人发新微博时也发一条通知",
                            modifier = Modifier.testTag("notify_new_posts"),
                        )
                        SwitchPreference(
                            checked = specialOnly,
                            onCheckedChange = { v ->
                                specialOnly = v
                                App.settings.applyNotifySpecialOnly(v)
                            },
                            title = "只推送特别关注",
                            summary = "开启后，赞、评论、@ 和新帖只推送特别关注的人",
                            modifier = Modifier.testTag("notify_special_only"),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("轮询间隔")
                                Text(
                                    "单位秒，时间越短越耗电",
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            TextField(
                                value = intervalText,
                                onValueChange = { input ->
                                    intervalText = input.filter { it.isDigit() }.take(4)
                                },
                                modifier = Modifier
                                    .width(96.dp)
                                    .onFocusChanged { focus ->
                                        if (!focus.isFocused) {
                                            intervalText.trim().toIntOrNull()?.let {
                                                App.settings.applyNotifyIntervalSeconds(it)
                                            }
                                            intervalText = App.settings.notifyIntervalSeconds.toString()
                                        }
                                    }
                                    .testTag("notify_interval"),
                                label = "秒",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                maxLines = 1,
                                minLines = 1,
                            )
                        }
                    }
                }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = CardDefaults.CornerRadius,
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        ArrowPreference(
                            title = "自启动",
                            summary = "去系统里允许 Mibo 自启动，重启手机后通知监测才能自己恢复",
                            onClick = { openAutostartSettings(context) },
                            modifier = Modifier.testTag("notify_autostart"),
                        )
                        ArrowPreference(
                            title = "忽略电池优化",
                            summary = if (batteryIgnored) {
                                "已忽略电池优化，后台轮询不会被系统冻结"
                            } else {
                                "还没忽略，系统可能冻结后台轮询，点此去设置"
                            },
                            onClick = { if (!batteryIgnored) requestIgnoreBatteryOptimizations(context) },
                            modifier = Modifier.testTag("notify_battery"),
                        )
                    }
                }
            }
        }

        CompositionLocalProvider(
            LocalBackdrop provides if (blurEffects) backdrop else null,
        ) {
            PinnedBarDensity {
                AppBarSurface(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                    containerColor = pageColor,
                    scrollFraction = rememberListScrollFraction(listState),
                ) {
                    SmallTopAppBar(
                        title = "通知设置",
                        color = Color.Transparent,
                        navigationIcon = { BackIconButton { nav.pop() } },
                    )
                }
            }
        }
    }
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
    return powerManager.isIgnoringBatteryOptimizations(context.packageName)
}

private fun requestIgnoreBatteryOptimizations(context: Context) {
    val intent = Intent(
        android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        Uri.parse("package:" + context.packageName),
    )
    runCatching { context.startActivity(intent) }.onFailure {
        runCatching {
            context.startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }
}

/** 小米的自启动管理页在安全中心里；打不开就退到应用详情页。 */
private fun openAutostartSettings(context: Context) {
    val miuiIntent = Intent().setComponent(
        ComponentName(
            "com.miui.securitycenter",
            "com.miui.permcenter.autostart.AutoStartManagementActivity",
        ),
    )
    val opened = runCatching { context.startActivity(miuiIntent); true }.getOrDefault(false)
    if (!opened) {
        runCatching {
            context.startActivity(
                Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + context.packageName),
                ),
            )
        }
    }
}

/** 屏蔽的博主管理：列出本地屏蔽名单，逐个取消屏蔽。 */
@Composable
fun BlockedAuthorsScreen(nav: NavState) {
    val blurEffects = blurEffectsEnabled()
    val pageColor = pageContainerColor()
    val backdrop = rememberLayerBackdrop()
    val topBarHeight = pinnedHeight(TopAppBarDefaults.SmallTopAppBarCenterHeight)
    val listState = rememberLazyListState()
    val blocked = App.blockedAuthors

    Box(Modifier.fillMaxSize().background(pageColor)) {
        Box(Modifier.fillMaxSize().layerBackdropIf(blurEffects, backdrop).background(pageColor)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().scrollEndHaptic(),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    top = glassBarContentTop(topBarHeight, 10.dp),
                    end = 12.dp,
                    bottom = 24.dp + navBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (blocked.isEmpty()) {
                    item { EmptyState("暂无屏蔽的博主") }
                } else {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = CardDefaults.CornerRadius,
                            insideMargin = PaddingValues(0.dp),
                        ) {
                            blocked.forEach { author ->
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(author.name.ifBlank { "UID ${author.uid}" })
                                        if (author.name.isNotBlank()) {
                                            Text(
                                                "UID ${author.uid}",
                                                fontSize = 12.sp,
                                                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                                            )
                                        }
                                    }
                                    TextButton(
                                        text = "取消屏蔽",
                                        onClick = { App.unblockAuthor(author.uid) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        CompositionLocalProvider(
            LocalBackdrop provides if (blurEffects) backdrop else null,
        ) {
            PinnedBarDensity {
                AppBarSurface(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                    containerColor = pageColor,
                    scrollFraction = rememberListScrollFraction(listState),
                ) {
                    SmallTopAppBar(
                        title = "屏蔽的博主",
                        color = Color.Transparent,
                        navigationIcon = { BackIconButton { nav.pop() } },
                    )
                }
            }
        }
    }
}

/** 关键词屏蔽管理：总开关、添加关键词、逐个删除已添加的关键词。 */
@Composable
fun KeywordBlockScreen(nav: NavState) {
    val blurEffects = blurEffectsEnabled()
    val pageColor = pageContainerColor()
    val backdrop = rememberLayerBackdrop()
    val topBarHeight = pinnedHeight(TopAppBarDefaults.SmallTopAppBarCenterHeight)
    val listState = rememberLazyListState()
    val keywords = App.settings.blockedKeywords
    var input by remember { mutableStateOf("") }

    Box(Modifier.fillMaxSize().background(pageColor)) {
        Box(Modifier.fillMaxSize().layerBackdropIf(blurEffects, backdrop).background(pageColor)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().scrollEndHaptic(),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    top = glassBarContentTop(topBarHeight, 10.dp),
                    end = 12.dp,
                    bottom = 24.dp + navBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = CardDefaults.CornerRadius,
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        SwitchPreference(
                            checked = App.settings.keywordBlockEnabled,
                            onCheckedChange = { App.settings.applyKeywordBlockEnabled(it) },
                            title = "关键词屏蔽",
                            summary = "开启后，正文或转发原文包含下方任一关键词的微博会自动隐藏",
                        )
                    }
                }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = CardDefaults.CornerRadius,
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextField(
                                value = input,
                                onValueChange = { input = it },
                                modifier = Modifier.weight(1f),
                                label = "输入关键词",
                                maxLines = 1,
                                minLines = 1,
                            )
                            Spacer(Modifier.width(12.dp))
                            TextButton(
                                text = "添加",
                                onClick = {
                                    App.settings.addBlockedKeyword(input)
                                    input = ""
                                },
                            )
                        }
                    }
                }
                if (keywords.isEmpty()) {
                    item { EmptyState("暂无屏蔽关键词，在上方输入框添加") }
                } else {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = CardDefaults.CornerRadius,
                            insideMargin = PaddingValues(0.dp),
                        ) {
                            keywords.forEach { keyword ->
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(keyword, modifier = Modifier.weight(1f))
                                    TextButton(
                                        text = "删除",
                                        onClick = { App.settings.removeBlockedKeyword(keyword) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        CompositionLocalProvider(
            LocalBackdrop provides if (blurEffects) backdrop else null,
        ) {
            PinnedBarDensity {
                AppBarSurface(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                    containerColor = pageColor,
                    scrollFraction = rememberListScrollFraction(listState),
                ) {
                    SmallTopAppBar(
                        title = "关键词屏蔽",
                        color = Color.Transparent,
                        navigationIcon = { BackIconButton { nav.pop() } },
                    )
                }
            }
        }
    }
}
