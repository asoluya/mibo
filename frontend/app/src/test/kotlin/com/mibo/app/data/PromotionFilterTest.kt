package com.mibo.app.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PromotionFilterTest {

    private fun statusJson(
        id: String,
        createdAt: String,
        mark: String? = null,
        adState: Int? = null,
        promotion: Boolean = false,
    ): JSONObject = JSONObject()
        .put("id", id)
        .put("mid", id)
        .put("text", "正文 $id")
        .put("created_at", createdAt)
        .put(
            "user",
            JSONObject().put("id", "101").put("screen_name", "已关注博主").put("following", true),
        )
        .apply {
            if (mark != null) put("mark", mark)
            if (adState != null) put("ad_state", adState)
            if (promotion) put("promotion", JSONObject().put("type", "fanstop"))
        }

    @Test
    fun followFeedDropsOutOfOrderOldPromotedButKeepsInOrderCommercial() {
        val arr = JSONArray()
            .put(statusJson("old_top", "11小时前", mark = "followtopweibo", adState = 1))
            .put(statusJson("fresh_commercial", "刚刚", adState = 1))
            .put(statusJson("organic", "17分钟前"))
            .put(statusJson("old_mid", "昨天 22:00", adState = 1))
            .put(statusJson("organic2", "21分钟前"))

        assertEquals(
            listOf("fresh_commercial", "organic", "organic2"),
            statusesOf(arr, dropOutOfOrderFollowPromoted = true).map { it.id },
        )
        // 开关开（不丢弃）时原序保留；推荐/主页默认不走逆序判定。
        assertEquals(
            listOf("old_top", "fresh_commercial", "organic", "old_mid", "organic2"),
            statusesOf(arr).map { it.id },
        )
    }

    @Test
    fun favoritesKeepCommercialAndPageByRawCount() {
        val list = JSONArray()
        repeat(20) { i ->
            list.put(
                statusJson(
                    "fav$i",
                    "17分钟前",
                    promotion = i == 0,
                ).apply { if (i == 1) remove("id").also { remove("mid") } },
            )
        }
        val root = JSONObject().put("data", JSONObject().put("list", list))
        val page = parseCloudFavoritesPayload(root, page = 1)
        // 商业标记收藏保留、失效占位不占可见数，但原始满页仍续翻。
        assertEquals(19, page.items.size)
        assertEquals("fav0", page.items.first().id)
        assertEquals(20, page.rawCount)
        assertEquals("2", page.sinceId)
    }

    @Test
    fun favoritesShortRawPageEndsAndServerCountPages() {
        val short = JSONObject().put(
            "data",
            JSONObject().put("list", JSONArray().put(statusJson("a", "刚刚"))),
        )
        assertNull(parseCloudFavoritesPayload(short, page = 1).sinceId)

        val list = JSONArray()
        repeat(15) { list.put(statusJson("s$it", "刚刚")) }
        val serverCount = JSONObject().put(
            "data",
            JSONObject().put("list", list).put("count", 15),
        )
        assertNotNull(parseCloudFavoritesPayload(serverCount, page = 1).sinceId)
    }

    @Test
    fun likedCardsKeepCommercialAndRawCount() {
        val cards = JSONArray()
            .put(JSONObject().put("mblog", statusJson("liked_ad", "刚刚", promotion = true)))
            .put(JSONObject().put("mblog", JSONObject().put("text", "失效占位")))
        val root = JSONObject().put("cards", cards)
        val page = parseContainerCards(root, filterPromoted = false)
        assertEquals(listOf("liked_ad"), page.items.map { it.id })
        assertEquals(2, page.rawCount)
        assertEquals("2|", nextLikedCursor(1, page.sinceId, maxOf(page.rawCount, page.items.size)))
    }
}
