package com.mibo.app.ui.components

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil3.imageLoader
import com.mibo.app.App
import com.mibo.app.data.MotionPhotoExporter
import com.mibo.app.data.MotionPhotoParser
import com.mibo.app.data.MotionPhotoRemuxer
import com.mibo.app.data.ProbeLog
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger
import com.mibo.app.ui.GlassToastPill
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.mibo.app.data.ApiException
import com.mibo.app.data.MessageItem
import com.mibo.app.data.livePlayCandidates
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val LiveSaveTag = "MiboLiveSave"
private val SaveSequence = AtomicInteger(0)

/** 待保存的媒体项；[liveUrl] 非空时按 Android Motion Photo 实况照片合成保存。 */
data class SaveImageItem(
    val url: String,
    val liveUrl: String = "",
    val preserveUrl: Boolean = false,
) {
    val isLive: Boolean get() = liveUrl.isNotBlank()
}

/**
 * Weibo serves one picture at several sizes off the same path segment. Everything the app stores
 * is already `large`, but links copied out of retweets and edit history still carry `orj360`,
 * `mw690` or `thumb150`, so the segment is rewritten before a full-resolution decode.
 */
val SinaSizeSegment = Regex(
    """^(https?://[^/]+)/(?:large|original|woriginal|bmiddle|small|square|thumbnail|thumb\d+|orj\d+|mw\d+|crop\.[0-9.]+)(/.*)$"""
)

fun originalSize(url: String): String {
    if (url.contains("ssig=", ignoreCase = true) ||
        url.contains("KID=", ignoreCase = true) ||
        url.contains("Expires=", ignoreCase = true) ||
        url.contains("Signature=", ignoreCase = true)
    ) {
        return url
    }
    return SinaSizeSegment.replace(url) { "${it.groupValues[1]}/large${it.groupValues[2]}" }
}

/** 保存候选地址链：最高画质档优先，其次原始地址（去重保序）。 */
fun imageSaveCandidates(url: String, preserveUrl: Boolean): List<String> =
    if (preserveUrl) listOf(url) else listOf(originalSize(url), url).distinct()

private val ImageClient by lazy { OkHttpClient.Builder().followRedirects(true).build() }

internal fun liveMediaCacheDir(context: Context): File =
    File(context.cacheDir, "live").apply { mkdirs() }

internal fun liveMediaCacheFile(context: Context, url: String, ext: String): File {
    val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
    val name = digest.joinToString("") { "%02x".format(it) }
    return File(liveMediaCacheDir(context), "$name.$ext")
}

/**
 * 将远程媒体下载到 [dest]；已存在非空文件时直接复用。写入先落 `.part` 临时文件再原子改名，
 * 避免看图页播放或保存链路读到半截文件。
 */
internal suspend fun downloadMediaToFile(url: String, dest: File): File? = withContext(Dispatchers.IO) {
    if (dest.isFile && dest.length() > 0L) return@withContext dest
    runCatching {
        dest.parentFile?.mkdirs()
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
            .header("Referer", "https://m.weibo.cn/")
            .build()
        ImageClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val body = response.body ?: return@use null
            val tmp = File(dest.parentFile, "${dest.name}.${System.nanoTime()}.part")
            try {
                tmp.outputStream().use { out -> body.byteStream().copyTo(out) }
                if (tmp.length() <= 0L) {
                    tmp.delete()
                    return@use null
                }
                if (!tmp.renameTo(dest)) {
                    tmp.copyTo(dest, overwrite = true)
                    tmp.delete()
                }
                dest
            } catch (error: Throwable) {
                tmp.delete()
                throw error
            }
        }
    }.getOrNull()
}

/**
 * 实况视频下载：按候选链逐个试（原地址 → 播放页重签），签名过期不再整单失败。
 * 缓存文件始终按原始 [url] 命名，与看图页预缓存共用同一份。
 */
internal suspend fun downloadLiveMediaToFile(url: String, dest: File): File? {
    if (dest.isFile && dest.length() > 0L) return dest
    for (candidate in livePlayCandidates(url)) {
        downloadMediaToFile(candidate, dest)?.let { return it }
    }
    return null
}

private suspend fun resolveImageFile(context: Context, url: String): File? = withContext(Dispatchers.IO) {
    if (!url.startsWith("http://") && !url.startsWith("https://")) {
        return@withContext File(url).takeIf { it.isFile && it.length() > 0L }
    }
    val dest = liveMediaCacheFile(context, url, "img")
    if (dest.isFile && dest.length() > 0L) return@withContext dest
    val fromDiskCache = runCatching {
        context.imageLoader.diskCache?.openSnapshot(url)?.use { snapshot ->
            val src = snapshot.data.toFile()
            if (src.isFile && src.length() > 0L) {
                val tmp = File(dest.parentFile, "${dest.name}.${System.nanoTime()}.part")
                try {
                    src.copyTo(tmp, overwrite = true)
                    if (!tmp.renameTo(dest)) {
                        tmp.copyTo(dest, overwrite = true)
                        tmp.delete()
                    }
                    dest
                } catch (error: Throwable) {
                    tmp.delete()
                    throw error
                }
            } else {
                null
            }
        }
    }.getOrNull()
    if (fromDiskCache != null) return@withContext fromDiskCache
    downloadMediaToFile(url, dest)
}

private fun extensionFor(url: String): String {
    val ext = url.substringBefore('?').substringAfterLast('.', "")
    return if (ext.length in 2..4 && ext.all { it.isLetterOrDigit() }) ext.lowercase() else "jpg"
}

private fun mimeFor(ext: String): String = when (ext) {
    "png" -> "image/png"
    "gif" -> "image/gif"
    "webp" -> "image/webp"
    "heic", "heif" -> "image/heic"
    else -> "image/jpeg"
}

/** 分享文件的真实格式：扩展名与 MIME 一起按文件头魔数判定，不信 URL 后缀。 */
private data class ImageFormat(val ext: String, val mime: String)

private fun sniffImageFormat(file: File): ImageFormat = runCatching {
    val header = ByteArray(16)
    var read = 0
    file.inputStream().use { input ->
        while (read < header.size) {
            val n = input.read(header, read, header.size - read)
            if (n <= 0) break
            read += n
        }
    }
    fun ascii(start: Int, length: Int): String =
        if (read >= start + length) String(header, start, length, Charsets.US_ASCII) else ""
    val brand = ascii(8, 4)
    when {
        read >= 3 &&
            header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte() ->
            ImageFormat("jpg", "image/jpeg")
        read >= 8 &&
            header[0] == 0x89.toByte() && ascii(1, 3) == "PNG" &&
            header[4] == 0x0D.toByte() && header[5] == 0x0A.toByte() &&
            header[6] == 0x1A.toByte() && header[7] == 0x0A.toByte() ->
            ImageFormat("png", "image/png")
        ascii(0, 6) == "GIF87a" || ascii(0, 6) == "GIF89a" ->
            ImageFormat("gif", "image/gif")
        ascii(0, 4) == "RIFF" && ascii(8, 4) == "WEBP" ->
            ImageFormat("webp", "image/webp")
        ascii(4, 4) == "ftyp" && brand in setOf("avif", "avis") ->
            ImageFormat("avif", "image/avif")
        ascii(4, 4) == "ftyp" && brand in setOf(
            "heic", "heix", "hevc", "hevx", "heim", "heis", "hevm", "hevs",
            "heif", "mif1", "mif2", "msf1",
        ) -> ImageFormat("heic", "image/heic")
        else -> ImageFormat("jpg", "image/jpeg")
    }
}.getOrDefault(ImageFormat("jpg", "image/jpeg"))

private fun uniqueSaveName(prefix: String, ext: String): String {
    val seq = SaveSequence.incrementAndGet() and 0xfff
    return "${prefix}_${System.currentTimeMillis()}_$seq.$ext"
}

suspend fun downloadImage(url: String): ByteArray? = withContext(Dispatchers.IO) {
    runCatching {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14)")
            .header("Referer", "https://m.weibo.cn/")
            .build()
        ImageClient.newCall(request).execute().use { response ->
            if (response.isSuccessful) response.body?.bytes() else null
        }
    }.getOrNull()
}

/** Writes straight into the shared gallery, so the picture survives an app reinstall. */
suspend fun saveToGallery(context: Context, bytes: ByteArray, url: String): Boolean =
    withContext(Dispatchers.IO) {
        val ext = extensionFor(url)
        val name = uniqueSaveName("mibo", ext)
        writeStreamToGallery(context, name, mimeFor(ext)) { out -> out.write(bytes) }
    }

private suspend fun saveFileToGallery(
    context: Context,
    file: File,
    displayName: String,
    mimeType: String,
): Boolean = withContext(Dispatchers.IO) {
    writeStreamToGallery(context, displayName, mimeType) { out ->
        file.inputStream().use { input -> input.copyTo(out) }
    }
}

private fun writeStreamToGallery(
    context: Context,
    displayName: String,
    mimeType: String,
    write: (java.io.OutputStream) -> Unit,
): Boolean = runCatching {
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
        put(MediaStore.Images.Media.MIME_TYPE, mimeType)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                Environment.DIRECTORY_PICTURES + "/Mibo",
            )
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
    }
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: return@runCatching false
    try {
        val out = resolver.openOutputStream(uri)
            ?: throw IllegalStateException("无法打开相册输出流")
        out.use(write)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        true
    } catch (error: Throwable) {
        runCatching { resolver.delete(uri, null, null) }
        throw error
    }
}.onFailure { err ->
    Log.w(LiveSaveTag, "写入系统相册失败: $displayName", err)
}.getOrDefault(false)

/**
 * 将微博实况图（静图原图 + 附带 `.mov` 视频）规范化重封装并合成为 Android 通用 Motion Photo JPEG，
 * 保存到系统相册 `Pictures/Mibo`。
 */
suspend fun saveLivePhotoToGallery(context: Context, item: SaveImageItem): Boolean =
    withContext(Dispatchers.IO) {
        val workDir = File(context.cacheDir, "livephoto-export-${System.nanoTime()}")
        workDir.mkdirs()
        try {
            val stillFile = imageSaveCandidates(item.url, item.preserveUrl)
                .firstNotNullOfOrNull { resolveImageFile(context, it) }
            if (stillFile == null) {
                Log.w(LiveSaveTag, "实况静图下载失败: ${item.url}")
                return@withContext false
            }

            val jpegFile = MotionPhotoRemuxer.ensureJpeg(stillFile, File(workDir, "still.jpg"))
            val existingInfo = MotionPhotoParser.parse(jpegFile, expectMotionPhoto = true)

            val mp4File = if (existingInfo.embeddedVideoLength != null) {
                null
            } else {
                val movCache = liveMediaCacheFile(context, item.liveUrl, "mov")
                val movFile = downloadLiveMediaToFile(item.liveUrl, movCache)
                if (movFile == null) {
                    Log.w(LiveSaveTag, "实况视频下载失败: ${item.liveUrl}")
                    return@withContext false
                }
                MotionPhotoRemuxer.prepareMp4(movFile, File(workDir, "motion.mp4"))
            }

            val exported = MotionPhotoExporter.export(
                sourceImage = jpegFile,
                video = mp4File,
                destination = File(workDir, "export.jpg"),
                presentationTimestampUs = existingInfo.presentationTimestampUs,
            )
            saveFileToGallery(
                context = context,
                file = exported,
                displayName = uniqueSaveName("mibo_live", "jpg"),
                mimeType = "image/jpeg",
            )
        } catch (error: Throwable) {
            Log.w(LiveSaveTag, "实况图合成保存失败: ${item.url}", error)
            false
        } finally {
            workDir.deleteRecursively()
        }
    }

/**
 * Save queue shared by the viewer and the feed. Both surfaces show the same actions, so the
 * download / permission / progress plumbing lives here once instead of in every screen.
 */
@Stable
class ImageSaveState internal constructor(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    internal var launchPermission: ((String) -> Unit)? = null
    internal var afterGrant: (() -> Unit)? = null

    var saving by mutableStateOf(false)
        private set

    var hud by mutableStateOf("")
        internal set

    internal var tick by mutableIntStateOf(0)

    /** Shows a short status line; the caller only has to render [hud]. */
    fun flash(text: String) {
        hud = text
        tick++
    }

    fun saveOne(item: SaveImageItem) {
        if (item.url.isBlank()) return
        withPermission { scope.launch { performSaveOne(item) } }
    }

    fun saveOne(url: String, preserveUrl: Boolean = false) {
        saveOne(SaveImageItem(url = url, preserveUrl = preserveUrl))
    }

    /**
     * 分享原图（53 第一步）：下载静态原图字节到 cache/share 后走系统分享面板；
     * 实况图也只分享静态原图，不合成 Motion Photo。分享不写相册，不需要存储权限。
     */
    fun shareOne(item: SaveImageItem) {
        if (item.url.isBlank()) return
        scope.launch { performShareOne(item) }
    }

    /** 私信快选：下载原图到 cache/share 并返回文件（真实格式扩展名），失败 null。 */
    suspend fun downloadForDm(item: SaveImageItem): File? =
        downloadShareFile(item)?.first

    /** Every original of the post, in the order the gallery shows them. */
    fun saveAll(items: List<SaveImageItem>) {
        if (items.isEmpty()) return
        withPermission { scope.launch { performSaveAll(items) } }
    }

    fun saveAll(urls: List<String>, preserveUrl: Boolean = false) {
        saveAll(urls.map { SaveImageItem(url = it, preserveUrl = preserveUrl) })
    }

    private fun withPermission(action: () -> Unit) {
        val needsLegacyGrant = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsLegacyGrant) {
            afterGrant = action
            launchPermission?.invoke(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            action()
        }
    }

    private suspend fun performSaveOne(item: SaveImageItem) {
        if (saving) return
        saving = true
        val saved = if (item.isLive) {
            flash("正在保存实况图…")
            saveLivePhotoToGallery(context, item)
        } else {
            flash("正在保存原图…")
            saveStillItem(item)
        }
        saving = false
        flash(
            when {
                saved && item.isLive -> "已保存实况图到相册"
                saved -> "已保存到相册"
                item.isLive -> "实况图保存失败"
                else -> "保存失败"
            },
        )
    }

    private suspend fun performShareOne(item: SaveImageItem) {
        if (saving) {
            App.toast("正在处理，请稍候")
            return
        }
        saving = true
        flash("正在准备分享原图…")
        try {
            val (file, format) = downloadShareFile(item)
                ?: throw IllegalStateException("原图下载失败")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val send = Intent(Intent.ACTION_SEND).apply {
                type = format.mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(send, "分享原图")
            if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            flash("")
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            Log.w(LiveSaveTag, "分享原图失败: ${item.url}", error)
            flash("")
            App.toast("分享失败")
        } finally {
            saving = false
        }
    }

    /** 按保存候选链下载原字节到 cache/share，落盘后再按魔数定扩展名改名。 */
    private suspend fun downloadShareFile(item: SaveImageItem): Pair<File, ImageFormat>? =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            for (target in imageSaveCandidates(item.url, item.preserveUrl)) {
                val tmp = File(dir, uniqueSaveName("mibo_share", "part"))
                val downloaded = if (
                    target.startsWith("http://") || target.startsWith("https://")
                ) {
                    downloadMediaToFile(target, tmp)
                } else {
                    runCatching {
                        File(target).takeIf { it.isFile && it.length() > 0L }
                            ?.copyTo(tmp, overwrite = true)
                        tmp.takeIf { it.isFile && it.length() > 0L }
                    }.getOrNull()
                }
                if (downloaded == null) {
                    tmp.delete()
                    continue
                }
                val format = sniffImageFormat(downloaded)
                val dest = File(dir, uniqueSaveName("mibo_share", format.ext))
                val finalFile = if (downloaded.renameTo(dest)) {
                    dest
                } else {
                    runCatching {
                        downloaded.copyTo(dest, overwrite = true)
                        downloaded.delete()
                        dest
                    }.getOrNull()
                }
                if (finalFile != null && finalFile.isFile && finalFile.length() > 0L) {
                    return@withContext finalFile to format
                }
                tmp.delete()
                dest.delete()
            }
            null
        }

    private suspend fun performSaveAll(items: List<SaveImageItem>) {
        if (saving) return
        saving = true
        var ok = 0
        var liveOk = 0
        for ((position, item) in items.withIndex()) {
            flash(
                if (item.isLive) {
                    "正在保存实况图 ${position + 1}/${items.size}…"
                } else {
                    "正在保存 ${position + 1}/${items.size}…"
                },
            )
            val saved = if (item.isLive) saveLivePhotoToGallery(context, item) else saveStillItem(item)
            if (saved) {
                ok++
                if (item.isLive) liveOk++
            }
        }
        saving = false
        flash(
            when {
                ok == items.size && liveOk == items.size -> "已保存 $ok 张实况图到相册"
                ok == items.size && liveOk > 0 -> "已保存 $ok 张到相册（含 $liveOk 张实况图）"
                ok == items.size -> "已保存 $ok 张到相册"
                else -> "已保存 $ok/${items.size} 张"
            },
        )
    }

    private suspend fun saveStillItem(item: SaveImageItem): Boolean {
        val candidates = imageSaveCandidates(item.url, item.preserveUrl)
        for (target in candidates) {
            val cachedOrDownloaded = resolveImageFile(context, target) ?: continue
            val ext = extensionFor(target)
            if (saveFileToGallery(
                    context = context,
                    file = cachedOrDownloaded,
                    displayName = uniqueSaveName("mibo", ext),
                    mimeType = mimeFor(ext),
                )
            ) {
                return true
            }
        }
        for (target in candidates) {
            val bytes = downloadImage(target) ?: continue
            if (saveToGallery(context, bytes, target)) return true
        }
        return false
    }
}

@Composable
fun rememberImageSaveState(): ImageSaveState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { ImageSaveState(context, scope) }
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = state.afterGrant
        state.afterGrant = null
        if (granted) action?.invoke() else state.flash("没有存储权限")
    }
    SideEffect { state.launchPermission = { name -> permission.launch(name) } }
    LaunchedEffect(state.tick) {
        if (state.hud.isNotEmpty()) {
            delay(1600)
            state.hud = ""
        }
    }
    return state
}

/**
 * 图片的点击 / 长按手势，单一手势识别器包办：长按触发的那一刻把手指在窗口中的坐标
 * 快照直接交给 [onLongPress]。旧实现靠旁路观察按下事件再拼坐标，菜单总是弹在固定位置，
 * 这次把「记录落点」和「呼出菜单」合成同一个手势回调，没有中间状态可丢。
 */
fun Modifier.imagePressGestures(
    onClick: () -> Unit,
    onLongPress: ((Offset) -> Unit)?,
): Modifier = composed {
    var anchorInWindow by remember { mutableStateOf(Offset.Zero) }
    val currentClick by rememberUpdatedState(onClick)
    val currentLongPress by rememberUpdatedState(onLongPress)
    this
        .onGloballyPositioned { anchorInWindow = it.positionInWindow() }
        .pointerInput(currentLongPress != null) {
            detectTapGestures(
                onTap = { currentClick() },
                onLongPress = if (currentLongPress != null) {
                    { local -> currentLongPress?.invoke(anchorInWindow + local) }
                } else {
                    null
                },
            )
        }
}

/** 把弹窗摆在按下点：水平以落点为中心，纵向优先向下展开、放不下时翻到落点上方，并夹进窗口安全区。 */
private class PreciseClickPositionProvider(
    private val pressInWindow: Offset,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowBounds: IntRect,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
        popupMargin: IntRect,
        alignment: PopupPositionProvider.Align,
    ): IntOffset {
        val maxX = (windowBounds.right - popupContentSize.width).coerceAtLeast(windowBounds.left)
        val x = (pressInWindow.x.toInt() - popupContentSize.width / 2)
            .coerceIn(windowBounds.left, maxX)
        val pressY = pressInWindow.y.toInt()
        val maxY = (windowBounds.bottom - popupContentSize.height).coerceAtLeast(windowBounds.top)
        val y = if (pressY + popupContentSize.height <= windowBounds.bottom) {
            pressY
        } else {
            pressY - popupContentSize.height
        }.coerceIn(windowBounds.top, maxY)
        return IntOffset(x, y)
    }

    override fun getMargins(): PaddingValues = PaddingValues(0.dp)
}

/**
 * 任意页面都能呼出保存菜单：菜单本体挂在根节点，长按处只负责把手指落点快照传进来。
 */
@Stable
class ImageSaver internal constructor(
    private val open: (List<SaveImageItem>, Int, Offset?) -> Unit,
) {
    fun showItems(
        items: List<SaveImageItem>,
        index: Int = 0,
        press: Offset? = null,
    ) {
        if (items.isNotEmpty()) open(items, index.coerceIn(0, items.lastIndex), press)
    }

    fun show(
        urls: List<String>,
        index: Int = 0,
        press: Offset? = null,
        preserveUrls: Boolean = false,
    ) {
        showItems(
            items = urls.map { SaveImageItem(url = it, preserveUrl = preserveUrls) },
            index = index,
            press = press,
        )
    }
}

val LocalImageSaver = staticCompositionLocalOf<ImageSaver?> { null }

/**
 * 长按呼出的保存菜单：使用 Miuix 的 [OverlayListPopup] 悬浮菜单，挂载于根宿主，
 * 有长按落点快照时经 [PreciseClickPositionProvider] 摆在手指落点处，否则走默认下拉定位。
 * [items] == null 表示收起；收起动画期间靠上一次的列表把条目留住。
 */
@Composable
fun SaveImagesMenu(
    items: List<SaveImageItem>?,
    index: Int,
    press: Offset?,
    onDismiss: () -> Unit,
    state: ImageSaveState = rememberImageSaveState(),
) {
    var last by remember { mutableStateOf(items.orEmpty()) }
    var lastIndex by remember { mutableIntStateOf(index) }
    LaunchedEffect(items, index) {
        if (items != null) {
            last = items
            lastIndex = index
        }
    }
    val targets = items ?: last
    if (targets.isEmpty()) return
    // 索引必须同步取本次传入值：lastIndex 靠 LaunchedEffect 滞后一帧更新，
    // 菜单动作若按它捕获，长按第二张会存成第一张（2026-12-12 真机）。
    val effectiveIndex = (if (items != null) index else lastIndex)
        .coerceIn(0, targets.lastIndex)

    val actions = remember(targets, effectiveIndex, state) {
        val current = targets[effectiveIndex]
        val hasLive = targets.any { it.isLive }
        buildList {
            add(
                "分享原图" to {
                    state.shareOne(current)
                },
            )
            add(
                "私信发送" to {
                    App.requestDmShare(current)
                },
            )
            add(
                (if (current.isLive) "保存实况图" else "保存原图") to {
                    state.saveOne(current)
                },
            )
            if (targets.size > 1) {
                val batchLabel = if (hasLive) {
                    "一键保存全部（${targets.size} 张，含实况）"
                } else {
                    "一键保存原图（${targets.size} 张）"
                }
                add(batchLabel to { state.saveAll(targets) })
            }
        }
    }

    // 菜单本体由根节点的全局玻璃菜单宿主渲染（整块柔光玻璃），锚点是长按落点；
    // 没有落点时传 Rect.Zero，宿主把面板放在窗口中央。关菜单时宿主回调 onDismiss。
    LaunchedEffect(items, effectiveIndex, press) {
        if (items != null) {
            val current = items.getOrNull(effectiveIndex)
            ProbeLog.appendText(
                "image_save_menu",
                "index=$effectiveIndex total=${items.size} " +
                    "url_tail=${current?.url?.substringBefore('?')?.takeLast(48)}",
            )
            App.showGlassMenu(
                anchorBounds = press?.let { Rect(it.x, it.y, it.x, it.y) } ?: Rect.Zero,
                items = actions.map { (label, action) ->
                    App.GlassMenuItem(text = label, onClick = action)
                },
                onDismissed = onDismiss,
            )
        }
    }
}

/** 保存进度浮字，跟菜单解耦：菜单收起之后它还要自己活 1.6 秒。样式与 Toast 共用玻璃胶囊。 */
@Composable
fun SaveHud(state: ImageSaveState) {
    if (state.hud.isEmpty()) return
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        GlassToastPill(
            text = state.hud,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(bottom = 30.dp),
        )
    }
}

/**
 * 私信快选宿主（53 第二步）：看图/信息流长按「私信发送」后弹最近联系人面板，
 * 点选联系人再点底部按钮确认，下载原图到缓存走现有发图通道发送，不跳聊天页。
 */
@Composable
fun DmShareHost() {
    val target = App.dmShareTarget ?: return
    val scheme = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    val saver = rememberImageSaveState()
    var contacts by remember(target) { mutableStateOf<List<MessageItem>?>(null) }
    var loadError by remember(target) { mutableStateOf<String?>(null) }
    var selected by remember(target) { mutableStateOf<MessageItem?>(null) }
    var sending by remember(target) { mutableStateOf(false) }
    LaunchedEffect(target) {
        try {
            contacts = App.repo.messages(1, force = true)
                .filter { it.user != null && (it.gid.isNotBlank() || it.user.id.isNotBlank()) }
                .distinctBy { if (it.gid.isNotBlank()) "gid:${it.gid}" else it.user!!.id }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            loadError = (error as? ApiException)?.message ?: "联系人加载失败"
        }
    }
    OverlayBottomSheet(
        show = true,
        cornerRadius = 24.dp,
        allowDismiss = !sending,
        onDismissRequest = { if (!sending) App.dismissDmShare() },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                "私信发送原图",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onBackground,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "选择最近联系人，确认后发送",
                fontSize = 12.sp,
                color = scheme.onSurfaceSecondary,
            )
            Spacer(Modifier.height(12.dp))
            when {
                loadError != null -> EmptyState(loadError!!)
                contacts == null -> LoadingText(
                    "正在加载联系人…",
                    modifier = Modifier.padding(vertical = 24.dp),
                )
                contacts!!.isEmpty() -> EmptyState("暂无最近联系人")
                else -> LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(contacts!!, key = { if (it.gid.isNotBlank()) "gid:${it.gid}" else it.user!!.id }) { item ->
                        val isSelected = selected === item
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) scheme.primary.copy(alpha = 0.15f)
                                    else Color.Transparent,
                                )
                                .clickable(enabled = !sending) { selected = item }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(item.user?.avatar, 42.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.user?.name.orEmpty().ifBlank { "群聊" },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (item.text.isNotBlank()) {
                                    Text(
                                        item.text,
                                        fontSize = 12.sp,
                                        color = scheme.onSurfaceSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (isSelected) {
                                Box(
                                    Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(scheme.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("✓", fontSize = 13.sp, color = scheme.onPrimary)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            val chosen = selected
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (chosen != null && !sending) scheme.primary
                        else scheme.primary.copy(alpha = 0.4f),
                    )
                    .clickable(enabled = chosen != null && !sending) {
                        val contact = chosen ?: return@clickable
                        sending = true
                        scope.launch {
                            try {
                                val file = saver.downloadForDm(target)
                                    ?: throw IllegalStateException("原图下载失败")
                                val uri = FileProvider.getUriForFile(
                                    App.context,
                                    "${App.context.packageName}.fileprovider",
                                    file,
                                )
                                App.repo.sendChatImageMessage(
                                    uid = contact.user?.id.orEmpty(),
                                    uri = uri,
                                    gid = contact.gid,
                                )
                                App.toast("已发送给 ${contact.user?.name.orEmpty().ifBlank { "群聊" }}")
                                App.dismissDmShare()
                            } catch (error: CancellationException) {
                                throw error
                            } catch (error: Throwable) {
                                App.toast(
                                    (error as? ApiException)?.message ?: error.message ?: "发送失败",
                                )
                                sending = false
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (sending) {
                    LoadingText(
                        "正在发送…",
                        fontSize = 15.sp,
                        color = scheme.onPrimary,
                        spinnerSize = 16.dp,
                    )
                } else {
                    Text(
                        if (chosen != null) {
                            "发送给 ${chosen.user?.name.orEmpty().ifBlank { "群聊" }}"
                        } else {
                            "选择联系人"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onPrimary,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
