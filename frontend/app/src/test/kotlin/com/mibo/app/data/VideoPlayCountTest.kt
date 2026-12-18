package com.mibo.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

/** 视频播放量外显：page_info.play_count 显示型文案原样保留，无字段不显。 */
class VideoPlayCountTest {

    @Test
    fun keepsServerLabel() {
        assertEquals("5万次播放", videoPlayCountLabel(JSONObject("""{"play_count":"5 万次播放"}"""), null))
        assertEquals("1.2亿次播放", videoPlayCountLabel(JSONObject("""{"play_count":"1.2亿"}"""), null))
    }

    @Test
    fun readsMediaInfoFallback() {
        val page = JSONObject("""{"media_info":{"play_count":"3000次播放"}}""")
        assertEquals("3000次播放", videoPlayCountLabel(page, page.optJSONObject("media_info")))
    }

    @Test
    fun formatsNumeric() {
        assertEquals("1234次播放", videoPlayCountLabel(JSONObject("""{"play_count":1234}"""), null))
        assertEquals("1.2万次播放", videoPlayCountLabel(JSONObject("""{"play_count":"12345"}"""), null))
        assertEquals("1.2亿次播放", videoPlayCountLabel(JSONObject("""{"play_count":123456789}"""), null))
    }

    @Test
    fun readsOnlineUsersNumberFallback() {
        // 客户端/桌面通道常不带 play_count，累计观看数在 media_info.online_users_number。
        val page = JSONObject("""{"media_info":{"online_users_number":1704709}}""")
        assertEquals(
            "170.5万次播放",
            videoPlayCountLabel(page, page.optJSONObject("media_info")),
        )
        val labelPage = JSONObject("""{"media_info":{"online_users":"13.8万"}}""")
        assertEquals(
            "13.8万次播放",
            videoPlayCountLabel(labelPage, labelPage.optJSONObject("media_info")),
        )
    }

    @Test
    fun readsStatusObjExtFallback() {
        assertEquals("1万次播放", videoPlayCountLabel(JSONObject("{}"), null, "1万次观看"))
        assertEquals("", videoPlayCountLabel(JSONObject("{}"), null, "热门"))
    }

    @Test
    fun missingOrGarbageIsBlank() {
        assertEquals("", videoPlayCountLabel(JSONObject("{}"), null))
        assertEquals("", videoPlayCountLabel(JSONObject("""{"play_count":0}"""), null))
        assertEquals("", videoPlayCountLabel(JSONObject("""{"play_count":"abc"}"""), null))
        assertEquals("", videoPlayCountLabel(JSONObject("""{"play_count":null}"""), null))
    }
}
