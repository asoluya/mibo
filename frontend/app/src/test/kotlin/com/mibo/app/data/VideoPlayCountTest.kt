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
    fun missingOrGarbageIsBlank() {
        assertEquals("", videoPlayCountLabel(JSONObject("{}"), null))
        assertEquals("", videoPlayCountLabel(JSONObject("""{"play_count":0}"""), null))
        assertEquals("", videoPlayCountLabel(JSONObject("""{"play_count":"abc"}"""), null))
        assertEquals("", videoPlayCountLabel(JSONObject("""{"play_count":null}"""), null))
    }
}
