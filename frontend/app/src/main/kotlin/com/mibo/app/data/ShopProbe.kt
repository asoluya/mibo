package com.mibo.app.data

import android.webkit.CookieManager

/**
 * v2.10 小店链接探针（本文件整体即剥除点）：把小店链接的点击分发、WebView 导航链、
 * 四个关键域的 cookie 名单写进 [ProbeLog] 的落盘日志，供设置「实验数据」一键复制定案。
 * cookie 只记名字、绝不记值。发布前删掉本文件，并按「v2.10 探针（剥除点）」注释
 * 清掉 Root / WebView / WebScreens 里的调用行，再把 [ProbeLog.ENTRY_VISIBLE] 改回 false。
 */
internal object ShopProbe {

    /** 探针关注的小店类域名：小店中转/商品页与 linkcard 所在域。 */
    private val ProbeHosts = setOf("shop.sc.weibo.com", "apps.weibo.com")

    private val CookieCheckUrls = listOf(
        "https://shop.sc.weibo.com",
        "https://apps.weibo.com",
        "https://passport.weibo.cn",
        "https://weibo.com",
    )

    /** 小店类页面（linkcard 的 shop_sc 件转换前后都落在 apps.weibo.com / shop.sc 两个域）。 */
    fun isShopTarget(raw: String): Boolean {
        val host = runCatching { java.net.URI(raw.trim()).host }.getOrNull()?.lowercase().orEmpty()
        return host in ProbeHosts
    }

    /** 链接分发处：原始 URL 与应用层解析后的 URL。 */
    fun dispatch(raw: String, resolved: String) {
        log("dispatch raw=$raw resolved=$resolved")
    }

    /** WebView 主框架导航点：kind 为 override / guard-block / started / finished / http / error。 */
    fun nav(kind: String, url: String, extra: String = "") {
        log("nav $kind $url $extra".trim())
    }

    /** 打开小店类页面时四个域的 cookie 名单（只记名，值一律丢弃）。 */
    fun cookieNames(phase: String, pageUrl: String) {
        val manager = CookieManager.getInstance()
        val lines = CookieCheckUrls.joinToString("\n") { checkUrl ->
            val header = runCatching { manager.getCookie(checkUrl) }.getOrNull().orEmpty()
            val names = header.split(';')
                .map { it.substringBefore('=').trim() }
                .filter { it.isNotEmpty() }
            "$checkUrl -> [${names.joinToString(",")}]"
        }
        log("cookies phase=$phase page=$pageUrl\n$lines")
    }

    private fun log(body: String) {
        ProbeLog.appendText("shop", "[shop] $body")
    }
}
