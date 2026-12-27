package com.mibo.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LivePhotoParseTest {

    @Test
    fun unwrapsTheMovInsideThePlayPage() {
        val status = JSONObject(
            """
            {
              "id": "1",
              "pics": [
                {
                  "pid": "a",
                  "url": "https://wx1.sinaimg.cn/orj360/a.jpg",
                  "type": "livephoto",
                  "videoSrc": "https://video.weibo.com/media/play?livephoto=https%3A%2F%2Flivephoto.us.sinaimg.cn%2Fa.mov",
                  "large": { "url": "https://wx1.sinaimg.cn/large/a.jpg", "geo": { "width": 2048, "height": 1536 } }
                },
                {
                  "pid": "b",
                  "url": "https://wx1.sinaimg.cn/orj360/b.jpg",
                  "large": { "url": "https://wx1.sinaimg.cn/large/b.jpg" }
                }
              ]
            }
            """.trimIndent(),
        )
        val parsed = Status.from(status)!!
        assertEquals(2, parsed.pics.size)
        assertTrue(parsed.pics[0].isLive)
        assertEquals(
            "https://video.weibo.com/media/play?livephoto=https%3A%2F%2Flivephoto.us.sinaimg.cn%2Fa.mov",
            parsed.pics[0].live,
        )
        assertEquals("https://wx1.sinaimg.cn/large/a.jpg", parsed.pics[0].large)
        assertEquals(2048, parsed.pics[0].width)
        assertEquals(1536, parsed.pics[0].height)
        assertFalse(parsed.pics[1].isLive)
        assertEquals("", parsed.pics[1].live)
    }

    @Test
    fun readsPicInfosAndLeavesGifsStill() {
        val status = JSONObject(
            """
            {
              "id": "2",
              "pic_ids": ["live", "gif"],
              "pic_infos": {
                "live": {
                  "type": "livephoto",
                  "video": "https://livephoto.us.sinaimg.cn/c.mov",
                  "largest": { "url": "https://wx1.sinaimg.cn/large/c.jpg" }
                },
                "gif": {
                  "type": "gif",
                  "video": "https://wx1.sinaimg.cn/large/d.mp4",
                  "largest": { "url": "https://wx1.sinaimg.cn/large/d.gif" }
                }
              }
            }
            """.trimIndent(),
        )
        val pics = Status.from(status)!!.pics
        assertEquals(
            "https://video.weibo.com/media/play?livephoto=https%3A%2F%2Flivephoto.us.sinaimg.cn%2Fc.mov",
            pics[0].live,
        )
        assertEquals("https://wx1.sinaimg.cn/large/d.gif", pics[1].large)
        assertFalse(pics[1].isLive)
    }

    @Test
    fun mergesLiveUrlFromPicInfosWhenPicsLackIt() {
        // pics 有图无实况地址、pic_infos 挂着 livephoto 时按 pid 补齐，不当静图。
        val status = JSONObject(
            """
            {
              "id": "3",
              "pics": [
                { "pid": "a", "url": "https://wx1.sinaimg.cn/orj360/a.jpg",
                  "large": { "url": "https://wx1.sinaimg.cn/large/a.jpg" } },
                { "pid": "b", "url": "https://wx1.sinaimg.cn/orj360/b.jpg",
                  "large": { "url": "https://wx1.sinaimg.cn/large/b.jpg" } }
              ],
              "pic_infos": {
                "a": { "type": "livephoto", "video": "https://livephoto.us.sinaimg.cn/a.mov",
                       "largest": { "url": "https://wx1.sinaimg.cn/large/a.jpg" } },
                "b": { "type": "pic", "largest": { "url": "https://wx1.sinaimg.cn/large/b.jpg" } }
              }
            }
            """.trimIndent(),
        )
        val pics = Status.from(status)!!.pics
        assertEquals(2, pics.size)
        assertTrue(pics[0].isLive)
        assertEquals(
            "https://video.weibo.com/media/play?livephoto=https%3A%2F%2Flivephoto.us.sinaimg.cn%2Fa.mov",
            pics[0].live,
        )
        assertFalse(pics[1].isLive)
    }

    @Test
    fun livePlayCandidatesResignExpiredSignedUrl() {
        // 已签名直链过期后靠播放页重签兜底：候选链第二条是裸 mov 进播放页。
        val signed = "https://livephoto.us.sinaimg.cn/f.mov?Expires=1&ssig=abc&KID=unistore,video"
        assertEquals(
            listOf(
                signed,
                "https://video.weibo.com/media/play?livephoto=" +
                    "https%3A%2F%2Flivephoto.us.sinaimg.cn%2Ff.mov",
            ),
            livePlayCandidates(signed),
        )
        // 播放页地址本身只有一条（重签结果与原地址相同，去重）。
        val playPage =
            "https://video.weibo.com/media/play?livephoto=https%3A%2F%2Flivephoto.us.sinaimg.cn%2Fa.mov"
        assertEquals(listOf(playPage), livePlayCandidates(playPage))
        assertEquals(emptyList<String>(), livePlayCandidates(""))
    }

    @Test
    fun keepsADirectMovAndAnHttpScheme() {
        val direct = JSONObject(
            """{"type":"livephoto","url":"https://wx1.sinaimg.cn/large/e.jpg","videoSrc":"//livephoto.us.sinaimg.cn/e.mov"}""",
        )
        assertEquals(
            "https://video.weibo.com/media/play?livephoto=https%3A%2F%2Flivephoto.us.sinaimg.cn%2Fe.mov",
            liveVideoUrl(direct),
        )
        val signed = JSONObject(
            """{"type":"livephoto","url":"https://wx1.sinaimg.cn/large/f.jpg","video":"https://livephoto.us.sinaimg.cn/f.mov?Expires=1&ssig=abc&KID=unistore,video"}""",
        )
        assertEquals(
            "https://livephoto.us.sinaimg.cn/f.mov?Expires=1&ssig=abc&KID=unistore,video",
            liveVideoUrl(signed),
        )
    }
}
