package com.mibo.app.screen

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mibo.app.App
import com.mibo.app.data.Api
import com.mibo.app.data.CaptchaGate
import com.mibo.app.data.ClientLogin
import com.mibo.app.data.CookieVault
import com.mibo.app.data.ProbeLog
import com.mibo.app.data.VisitorMintGate
import com.mibo.app.ui.AppBarSurface
import com.mibo.app.ui.PinnedBarDensity
import com.mibo.app.ui.components.BackIconButton
import com.mibo.app.ui.components.TopBarTextButton
import com.mibo.app.ui.components.WeiboWebView
import com.mibo.app.ui.components.extractWebViewFallbackUrl
import com.mibo.app.ui.pageContainerColor
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.concurrent.atomic.AtomicBoolean
import org.json.JSONArray
import org.json.JSONObject
import com.mibo.app.ui.PageGlassBackdropHost

/**
 * 验证码弹窗宿主，挂在根节点：数据层经 [CaptchaGate] 挂起请求并给出验证码地址，
 * 这里弹全屏 WebView 让用户就地过验证。完成判定照 WeiboX：页面离开 captcha、
 * 回到 m.weibo.cn 且 CookieManager 里已有 SUB——判定成立就把整表回写给数据层
 * （[com.mibo.app.data.Repo.onCaptchaSolved]）再唤醒挂起的请求重试。
 * 用户关闭弹窗 = 取消，挂起的请求走原有回落，不重试。
 */
@Composable
fun CaptchaHost() {
    DisposableEffect(Unit) {
        CaptchaGate.uiAttached = true
        onDispose { CaptchaGate.uiAttached = false }
    }
    val url = CaptchaGate.pendingUrl ?: return
    BackHandler { CaptchaGate.resolve(false) }
    PageGlassBackdropHost {
        Scaffold(
            containerColor = pageContainerColor(),
            topBar = {
                PinnedBarDensity {
                    // 顶栏全模糊（2026-12-15 用户定，逐页不漏）：整幅玻璃材质，按钮悬浮其上。
                    AppBarSurface(modifier = Modifier.fillMaxWidth()) {
                    SmallTopAppBar(
                        color = Color.Transparent,
                        title = "安全验证",
                        navigationIcon = {
                            BackIconButton { CaptchaGate.resolve(false) }
                        },
                        actions = {
                            // 兜底官方页没有自动完成信号，用户过完验证手动确认，
                            // 同步登录态后唤醒签到重试一次（COBO 15d0839a）。
                            run {
                                TopBarTextButton("已完成验证", onClick = {
                                    val manager = CookieManager.getInstance()
                                    manager.flush()
                                    val table = CookieVault.readDomains()
                                    val header = CookieVault.authHeader(table, "m.weibo.cn")
                                    if (header.contains("SUB=")) {
                                        App.repo.onCaptchaSolved(header, table)
                                    }
                                    CaptchaGate.resolve(true)
                                })
                            }
                        },
                    )
                    }
                }
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                Text(
                    text = CaptchaGate.pendingNote ?: "完成验证后将自动继续加载",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                // 验证窗带官方桥（照短信登录 WebAltVerifyView）：注入 wbjs+aid、
                // 官方形态 UA、桥动作与重定向解析。裸 WebView 过验可能不被服务端
                // 认账（过验与 aid/桥回调绑定），是双弹窗后仍失败的头号嫌疑。
                val bridge = remember(url) { CaptchaBridge() }
                WeiboWebView(
                    url = url,
                    modifier = Modifier.fillMaxSize(),
                    // 验证码页跑在 passport 域上，验证流程内的跳转不能被登录墙守卫拦掉。
                    guardPassportLogin = false,
                    userAgent = bridge.userAgent(),
                    onConfigure = { wv -> bridge.attach(wv) },
                    onUrlLoading = { wv, target -> bridge.handleRedirect(wv, target) },
                    onCustomScheme = { target -> bridge.handleRedirect(bridge.webView, target) },
                    onPageCommitVisible = { wv, committed ->
                        if (!bridge.handleRedirect(wv, committed)) bridge.injectWbjs(wv)
                    },
                    onProgressChanged = { wv, progress ->
                        if (progress >= 10) bridge.injectWbjs(wv)
                    },
                    onPageFinished = { finished ->
                        if (!bridge.handleRedirect(bridge.webView, finished)) {
                            bridge.webView?.let { bridge.injectWbjs(it) }
                            checkCaptchaSolved(finished)
                        }
                    },
                    onCloseWindow = { bridge.markSolved("closeWindow") },
                )
            }
        }
    }
}

private fun checkCaptchaSolved(finishedUrl: String) {
    val pending = CaptchaGate.pendingUrl ?: return
    // 兜底官方超话页本身就在 m.weibo.cn 且带 SUB，自动判定会秒放行；
    // 这种形态只认用户点「已完成验证」，不自动 resolve。
    if (CaptchaGate.pendingNote?.contains("未返回直达验证链接") == true) return
    // 账号安全验证（security.weibo.com/verify）的完成落地页尚无样本：全程记下
    // 落地地址，真机一跑就知道过完验证跳回哪，再按实证收紧判定。
    if (pending.contains("security.weibo.com")) {
        ProbeLog.appendText("captcha_gate", "security finished=$finishedUrl")
        // 2026-12-06 真机实证：验证过完跳 huati 的 /super/browser/close 关闭页，
        // 这页就是成功信号（官方 App 在此关窗）。此前卡在 m.weibo.cn 的 SUB 校验上
        // 没认出来，用户被迫手点第二次才签上。这里见到关闭页直接认作已过：
        // 会话回写尽力而为（表里有 SUB 才写），不让它再拦放行。
        if (finishedUrl.contains("/super/browser/close")) {
            val manager = CookieManager.getInstance()
            manager.flush()
            val table = CookieVault.readDomains()
            val header = CookieVault.authHeader(table, "m.weibo.cn")
            if (header.contains("SUB=")) App.repo.onCaptchaSolved(header, table)
            CaptchaGate.resolve(true)
            return
        }
    }
    if (finishedUrl.contains("captcha", ignoreCase = true)) return
    // 安全验证只认 /super/browser/close 关闭页与桥 close 回调（上方已处理）：
    // 旧 leftSecurityVerify 宽松分支（离开 /verify/index 落任意 weibo.com 即认过）
    // 会在滑块没滑完、中间跳转时假过验关窗重试，已删（2026-12-28）。
    if (pending.contains("security.weibo.com")) return
    if (!finishedUrl.contains("m.weibo.cn")) return
    val manager = CookieManager.getInstance()
    manager.flush()
    if (!manager.getCookie("https://m.weibo.cn").orEmpty().contains("SUB=")) return
    val table = CookieVault.readDomains()
    val header = CookieVault.authHeader(table, "m.weibo.cn")
    if (!header.contains("SUB=")) return
    App.repo.onCaptchaSolved(header, table)
    CaptchaGate.resolve(true)
}


/**
 * 安全验证窗的官方桥，照短信登录 WebAltVerifyView（SmsLoginScreen）搬：
 * wbjs.js 注入（env 带 aid）、UA 拼 `Weibo (clientUa)` 官方形态、
 * getAid/getWM/closeBrowser/loginWithALT 等桥动作、sinaweibo:// 重定向解析
 * （复用同包 parseVerifyRedirectAction）。完成信号只认桥 close/loginWithALT/
 * close 重定向与 /super/browser/close 页；认账时回写 cookie 会话再 resolve。
 * 短信登录原实现不动，两处独立演进。
 */
private class CaptchaBridge {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val handled = AtomicBoolean(false)
    var webView: WebView? = null
        private set

    private val wbjsBody: String by lazy {
        runCatching {
            App.context.assets.open("wbjs.js").bufferedReader().use { it.readText() }
                .trim().removePrefix("!")
        }.getOrDefault("")
    }

    fun userAgent(): String {
        val base = runCatching { WebSettings.getDefaultUserAgent(App.context) }
            .getOrDefault(Api.WEB_UA)
        return "$base Weibo (${Api.clientUa()})"
    }

    @android.annotation.SuppressLint("JavascriptInterface")
    fun attach(wv: WebView) {
        webView = wv
        wv.addJavascriptInterface(
            object {
                @JavascriptInterface
                fun invoke() {
                    val view = webView ?: return
                    mainHandler.post {
                        view.evaluateJavascript(
                            "window.__WeiboJSBridge && window.__WeiboJSBridge._messageQueue();",
                            null,
                        )
                    }
                }

                @JavascriptInterface
                fun processHTML(html: String?, title: String?) = Unit

                @JavascriptInterface
                fun transferData(raw: String) {
                    val view = webView ?: return
                    mainHandler.post { dispatchTransfer(view, raw) }
                }
            },
            "WeiboJSBridgeDataTransfer",
        )
    }

    fun injectWbjs(wv: WebView) {
        if (wbjsBody.isBlank()) return
        val env = JSONObject()
            .put("aid", App.store.clientAid())
            .put("initTextPercent", 100)
        wv.evaluateJavascript("if(!window.WeiboJSBridge){($wbjsBody)($env);}", null)
    }

    /** 桥/重定向确认过验：回写会话（尽力而为）后唤醒等待方，只认一次。 */
    fun markSolved(source: String) {
        if (!handled.compareAndSet(false, true)) return
        ProbeLog.appendText("captcha_gate", "bridge_solved source=$source")
        val manager = CookieManager.getInstance()
        manager.flush()
        val table = CookieVault.readDomains()
        val header = CookieVault.authHeader(table, "m.weibo.cn")
        if (header.contains("SUB=")) App.repo.onCaptchaSolved(header, table)
        CaptchaGate.resolve(true)
    }

    fun handleRedirect(wv: WebView?, target: String): Boolean {
        return when (val action = parseVerifyRedirectAction(target)) {
            is VerifyRedirectAction.SubmitAlt -> {
                markSolved("redirect_alt")
                true
            }
            is VerifyRedirectAction.CloseAndRetry -> {
                markSolved("redirect_close")
                true
            }
            is VerifyRedirectAction.LoadUrl -> {
                if (wv != null) mainHandler.post { wv.loadUrl(action.url) }
                true
            }
            is VerifyRedirectAction.BridgeInvoke -> {
                if (wv != null) {
                    mainHandler.post {
                        wv.evaluateJavascript(
                            "window.__WeiboJSBridge && window.__WeiboJSBridge._messageQueue();",
                            null,
                        )
                    }
                }
                true
            }
            is VerifyRedirectAction.BridgeTransfer -> {
                if (wv != null) {
                    mainHandler.post {
                        val wrapped = JSONObject()
                            .put("scene", action.scene)
                            .put("data", action.data)
                            .toString()
                        dispatchTransfer(wv, wrapped)
                    }
                }
                true
            }
            VerifyRedirectAction.Ignore -> false
        }
    }

    private fun dispatchTransfer(wv: WebView, raw: String) {
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return
        if (json.optString("scene") == "SCENE_MESSAGEQUEUE") {
            val items = runCatching { JSONArray(json.optString("data")) }.getOrNull() ?: return
            for (i in 0 until items.length()) {
                items.optJSONObject(i)?.let { handleAction(wv, it) }
            }
        } else if (extractAltFromBridgeItem(json) != null) {
            markSolved("transfer_alt")
        }
    }

    private fun reply(
        wv: WebView,
        cbId: String,
        eventName: String = "",
        params: JSONObject = JSONObject(),
        ok: Boolean = true,
        status: Int = if (ok) 200 else 500,
    ) {
        if (cbId.isBlank()) return
        val msg = JSONObject()
            .put("__msg_type", "callback")
            .put("__callback_id", cbId)
            .put("__event_name", eventName)
            .put("status", status)
            .put("failed", !ok)
            .put("params", params)
        mainHandler.post {
            wv.evaluateJavascript(
                "window.__WeiboJSBridge && window.__WeiboJSBridge._handleMessage($msg);",
                null,
            )
        }
    }

    private fun handleAction(wv: WebView, item: JSONObject) {
        val action = item.optString("action")
        val cbId = item.optString("__callback_id")
        ProbeLog.appendText("captcha_gate", "bridge_action=$action")
        when (action) {
            "getAid" -> reply(wv, cbId, action, JSONObject().put("aid", App.store.clientAid()))
            "getWM" -> reply(wv, cbId, action, JSONObject().put("wm", "2468_1001"))
            "getNetworkType" -> {
                val netType = when (Api.networkType()) {
                    "wifi" -> "wifi"
                    "none" -> "fail"
                    else -> "wwan"
                }
                reply(wv, cbId, action, JSONObject().put("network_type", netType))
            }
            "CheckCanOpenUrl" -> reply(wv, cbId, action, JSONObject().put("canOpenUrl", false))
            "getBrowserInfo" -> reply(
                wv,
                cbId,
                action,
                JSONObject()
                    .put("clientVersion", "11.6.3")
                    .put("browserType", "normal")
                    .put("from", ClientLogin.FROM)
                    .put("wm", "2468_1001")
                    .put("oldwm", Api.oldWm())
                    .put("ua", Api.clientUa())
                    .put("c", "android")
                    .put("uid", "")
                    .put("lang", "zh_CN")
                    .put("networktype", Api.networkType()),
            )
            "loginWithALT" -> {
                val alt = extractAltFromBridgeItem(item).orEmpty()
                reply(wv, cbId, action, ok = alt.isNotBlank(), status = if (alt.isNotBlank()) 200 else 400)
                if (alt.isNotBlank()) markSolved("loginWithALT")
            }
            // 与短信登录同口径：探测 loginWeiboAccount 返回失败，让页面回退
            // &nojsbridge=1 流程，避免误以为已同步 Cookie 停在空白页。
            "loginWeiboAccount" -> reply(wv, cbId, action, ok = false, status = 500)
            "closeBrowser", "close", "closeWebView", "dismiss" -> {
                reply(wv, cbId, action)
                markSolved(action)
            }
            "openURL", "openBrowser", "openScheme", "openWindow" -> {
                val targetUrl = extractBridgeTargetUrl(item).orEmpty()
                reply(wv, cbId, action)
                if (targetUrl.isNotBlank() && !handleRedirect(wv, targetUrl)) {
                    val resolved = extractWebViewFallbackUrl(targetUrl) ?: targetUrl
                    if (resolved.startsWith("http://", true) || resolved.startsWith("https://", true)) {
                        mainHandler.post { wv.loadUrl(resolved) }
                    }
                }
            }
            "setBrowserTitle",
            "setImmersiveStyle",
            "setBrowserGestureBackEnable",
            "setTopNavigationOptionItems",
            "privateChangeFont",
            "visibilityChange",
            -> reply(wv, cbId, action)
            else -> reply(wv, cbId, action, ok = false, status = 501)
        }
    }
}

/**
 * 访客铸造宿主，挂在根节点：数据层经 [VisitorMintGate] 要全量访客 cookie 时，
 * 这里用一个 1dp 的不可见 WebView 跑完铸造（见 [VisitorMinter]），铸完即拆。
 */
@Composable
fun VisitorMintHost() {
    DisposableEffect(Unit) {
        VisitorMintGate.uiAttached = true
        onDispose { VisitorMintGate.uiAttached = false }
    }
    if (!VisitorMintGate.requested) return
    val context = LocalContext.current
    val minter = remember(context) { VisitorMinter(context) }
    DisposableEffect(minter) {
        onDispose {
            minter.abort()
            runCatching {
                minter.webView.stopLoading()
                minter.webView.destroy()
            }
        }
    }
    LaunchedEffect(minter) { minter.start() }
    AndroidView(
        factory = { minter.webView },
        modifier = Modifier.size(1.dp).alpha(0f),
    )
}

/**
 * 一次性访客铸造：让 m.weibo.cn 的页面 JS 自己跑完 genvisitor2 → incarnate，
 * 轮询 CookieManager 凑齐 SUB + XSRF-TOKEN 后把合并 cookie 头交回去。
 *
 * 与登录态的隔离是这里的红线，分两步：
 * 1. 进场先快照 CookieManager 里的微博域 cookie 并逐条过期清掉——不清的话页面 JS
 *    会直接把现有登录 SUB 当「访客身份」交回来，铸造就成了把登录态抄一份；
 * 2. 结束时把铸造残留逐条清掉、快照原样 plant 回去。铸到的访客 cookie 只经
 *    [VisitorMintGate.complete] 进数据层的访客槽，绝不留在这张全局表里冒充登录态。
 */
private class VisitorMinter(context: Context) {
    private val cookieManager = CookieManager.getInstance()
    private val handler = Handler(Looper.getMainLooper())
    private val snapshot: Map<String, String> = CookieVault.readDomains()
    private var finished = false
    private var polls = 0

    val webView: WebView = WebView(context).apply {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.userAgentString = Api.WEB_UA
        cookieManager.setAcceptThirdPartyCookies(this, true)
        webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                if (url?.contains("m.weibo.cn") == true) {
                    handler.removeCallbacksAndMessages(null)
                    handler.postDelayed({ poll() }, POLL_INTERVAL_MS)
                    handler.postDelayed({ finish(null) }, TOTAL_TIMEOUT_MS)
                }
            }
        }
    }

    fun start() {
        cookieManager.setAcceptCookie(true)
        expireWeiboCookies(snapshot)
        handler.postDelayed({ finish(null) }, TOTAL_TIMEOUT_MS)
        webView.loadUrl("https://m.weibo.cn")
    }

    /** 宿主被拆时兜底：没铸完也要恢复快照并放掉等待方，别把全局 cookie 表留在清空状态。 */
    fun abort() {
        if (!finished) finish(null)
    }

    private fun poll() {
        if (finished) return
        cookieManager.flush()
        val merged = mergedMintCookie()
        if (merged.contains("SUB=") && merged.contains("XSRF-TOKEN=")) {
            finish(merged)
            return
        }
        if (++polls >= MAX_POLLS) {
            finish(null)
            return
        }
        handler.postDelayed({ poll() }, POLL_INTERVAL_MS)
    }

    private fun finish(result: String?) {
        if (finished) return
        finished = true
        handler.removeCallbacksAndMessages(null)
        runCatching { webView.stopLoading() }
        expireWeiboCookies(CookieVault.readDomains())
        if (snapshot.isNotEmpty()) CookieVault.plant(snapshot)
        cookieManager.flush()
        VisitorMintGate.complete(result)
    }

    /** m.weibo.cn 与 weibo.cn 两域合并（后者补前者缺的），同名以后出现的为准。照 WeiboX 口径。 */
    private fun mergedMintCookie(): String {
        val merged = LinkedHashMap<String, String>()
        for (raw in listOf(
            cookieManager.getCookie("https://m.weibo.cn").orEmpty(),
            cookieManager.getCookie("https://weibo.cn").orEmpty(),
        )) {
            for (line in CookieVault.parseHeader(raw)) {
                merged[line.substringBefore('=').trim()] = line.substringAfter('=', "")
            }
        }
        return CookieVault.joinHeader(merged.map { "${it.key}=${it.value}" })
    }

    /** WebView 没有按域删除 cookie 的 API，只能按名逐条置过期；带 Domain 与不带各一次，覆盖域 cookie 与 host-only 两种。 */
    private fun expireWeiboCookies(table: Map<String, String>) {
        for ((domain, lines) in table) {
            val host = domain.trim().trimStart('.').substringBefore('/')
            if (host.isBlank()) continue
            val url = "https://$host/"
            for (line in lines.split('\n')) {
                val name = line.substringBefore('=').trim()
                if (name.isBlank()) continue
                cookieManager.setCookie(url, "$name=; Path=/; Expires=Thu, 01 Jan 1970 00:00:00 GMT")
                cookieManager.setCookie(url, "$name=; Domain=.$host; Path=/; Expires=Thu, 01 Jan 1970 00:00:00 GMT")
            }
        }
        cookieManager.flush()
    }

    private companion object {
        const val POLL_INTERVAL_MS = 1_000L
        const val MAX_POLLS = 15
        const val TOTAL_TIMEOUT_MS = 20_000L
    }
}
