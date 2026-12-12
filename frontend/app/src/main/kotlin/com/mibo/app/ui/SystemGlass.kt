package com.mibo.app.ui

import android.os.Build
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.viewinterop.AndroidView
import com.mibo.app.App
import com.mibo.app.data.ProbeLog
import java.lang.reflect.InvocationTargetException
import java.util.WeakHashMap

/**
 * 系统柔光玻璃探针（v2.34 试用）：HyperOS 框架给普通 View 加了柔光玻璃扩展方法，
 * 这里反射调用把底栏玻璃层换成系统材质；方法缺失或调用失败一律回退 Miuix 玻璃。
 * 方法名、调用顺序与 42 槽统一基参为公开文档记载的事实（HyperLight SFG API 文档
 * 第 3.4/4 节），实现为自写，未复制其客户端代码。
 *
 * 未验证点（真机探针要回答的）：普通第三方进程反射调用是否被系统拦截；
 * 采样的是同窗口底栏下方滚动内容还是窗口后方；与 HDR 边/透明度叠加表现。
 * 结果逐方法写入实验数据（system_glass 段）。
 */
internal object SystemGlassProbe {
    // 统一基参 float[42]（文档 3.4 槽位表），槽 18 overallAlpha 由透明度滑杆覆写。
    private val BASE_PARAMS = floatArrayOf(
        0.67f, 0.16f, 0.09f, 0f, 0.24f, 1.4f, -0.02f, 0.30f, 0.6f, 1.0f,
        0.03f, 1f, 1f, 1f, 0.10f, 0.2f, 0.3f, 1f, 1f, 72f,
        3.8f, 80f, 800f, 1.2f, 1f, -0.4f, 0.6f, -0.8f, 1.4f, 0.7f,
        0.8f, 1.15f, 4f, 2f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f,
    )

    // 文档示例量级：玻璃模糊 small=36 / big=500，背景模糊半径 100。
    private const val GLASS_BLUR_SMALL = 36
    private const val GLASS_BLUR_BIG = 500
    private const val BACKGROUND_BLUR_RADIUS = 100

    private data class Spec(val name: String, val types: Array<Class<*>>)

    private val SPECS = listOf(
        Spec("setPassWindowBlurEnabled", arrayOf(Boolean::class.javaPrimitiveType!!)),
        Spec("setMiViewBlurMode", arrayOf(Int::class.javaPrimitiveType!!)),
        Spec("setMiBackgroundBlurMode", arrayOf(Int::class.javaPrimitiveType!!)),
        Spec("setMiBackgroundBlurRadius", arrayOf(Int::class.javaPrimitiveType!!)),
        Spec("setMiViewMaterialType", arrayOf(Int::class.javaPrimitiveType!!)),
        Spec(
            "setMiGlassSdfMaxSize",
            arrayOf(Float::class.javaPrimitiveType!!, Float::class.javaPrimitiveType!!),
        ),
        Spec(
            "setMiGlassBlurRadius",
            arrayOf(Int::class.javaPrimitiveType!!, Int::class.javaPrimitiveType!!),
        ),
        Spec("setMiGlass", arrayOf(FloatArray::class.java)),
    )

    @Volatile
    private var presentCache: Boolean? = null

    private val logged = mutableSetOf<String>()
    private val appliedSignatures = WeakHashMap<View, String>()

    private fun deviceLine(): String {
        fun prop(key: String): String = runCatching {
            Class.forName("android.os.SystemProperties")
                .getMethod("get", String::class.java, String::class.java)
                .invoke(null, key, "") as? String
        }.getOrNull().orEmpty()
        return "device=${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE}) " +
            "android=${Build.VERSION.RELEASE} sdk=${Build.VERSION.SDK_INT} " +
            "incremental=${Build.VERSION.INCREMENTAL} " +
            "miOs=${prop("ro.mi.os.version.name")} miui=${prop("ro.miui.ui.version.name")}"
    }

    private fun logOnce(key: String, body: String) {
        synchronized(logged) {
            if (!logged.add(key)) return
        }
        ProbeLog.appendText("system_glass", body)
    }

    /** 8 个框架扩展方法是否都在（非小米/HyperOS 上不存在）。结果记一次实验数据。 */
    fun methodsPresent(): Boolean {
        presentCache?.let { return it }
        val lines = mutableListOf<String>()
        var all = true
        for (spec in SPECS) {
            val found = runCatching {
                View::class.java.getMethod(spec.name, *spec.types)
            }.isSuccess
            if (!found) all = false
            lines += "${spec.name}: ${if (found) "exists" else "missing"}"
        }
        logOnce(
            "methods_present",
            "probe=methods_present all=$all\n${deviceLine()}\n" + lines.joinToString("\n"),
        )
        presentCache = all
        return all
    }

    /**
     * 按文档前置序列对 [view] 下发系统玻璃。尺寸或透明度没变时去重不重发；
     * 任一步抛异常记日志并返回 false，调用方回退 Miuix 玻璃。
     */
    fun apply(view: View, label: String, overallAlpha: Float): Boolean {
        if (view.width <= 0 || view.height <= 0) return true // 等布局出尺寸再下发
        val signature = "${view.width}x${view.height}@$overallAlpha"
        synchronized(appliedSignatures) {
            if (appliedSignatures[view] == signature) return true
        }
        val params = BASE_PARAMS.clone()
        params[18] = overallAlpha.coerceIn(0f, 1f)
        val steps: List<Pair<String, Array<Any>>> = listOf(
            "setPassWindowBlurEnabled" to arrayOf<Any>(true),
            "setMiViewBlurMode" to arrayOf<Any>(1),
            "setMiBackgroundBlurMode" to arrayOf<Any>(1),
            "setMiBackgroundBlurRadius" to arrayOf<Any>(BACKGROUND_BLUR_RADIUS),
            "setMiViewMaterialType" to arrayOf<Any>(1),
            "setMiGlassSdfMaxSize" to arrayOf<Any>(view.width.toFloat(), view.height.toFloat()),
            "setMiGlassBlurRadius" to arrayOf<Any>(GLASS_BLUR_SMALL, GLASS_BLUR_BIG),
            "setMiGlass" to arrayOf<Any>(params),
        )
        val lines = mutableListOf<String>()
        var ok = true
        // 防 HyperLight 等模块二次改写参数（文档 5 节的标记事实）。
        runCatching { view.setTag(0x484C5347, java.lang.Boolean.TRUE) }
        for ((name, args) in steps) {
            val spec = SPECS.first { it.name == name }
            val result = runCatching {
                View::class.java.getMethod(name, *spec.types).invoke(view, *args)
            }
            if (result.isSuccess) {
                lines += "$name: ok"
            } else {
                ok = false
                val e = result.exceptionOrNull()
                val cause = (e as? InvocationTargetException)?.targetException ?: e
                lines += "$name: FAIL ${cause?.javaClass?.name}: ${cause?.message}"
            }
        }
        logOnce(
            "apply:$label:$ok:${lines.hashCode()}",
            "probe=apply label=$label ok=$ok size=${view.width}x${view.height} " +
                "alpha=$overallAlpha\n${deviceLine()}\n" + lines.joinToString("\n"),
        )
        if (ok) {
            synchronized(appliedSignatures) { appliedSignatures[view] = signature }
        }
        return ok
    }
}

/**
 * 底栏玻璃背景层：开关开且系统方法齐全时垫一层 AndroidView 走系统柔光玻璃
 * （HDR 边保留在上层），否则原样画 [fallback]（Miuix 玻璃或实色）。
 * 反射下发失败时自动切回 fallback，并经 [onFailure] 通知调用方（如横胶囊容器形状）。
 */
@Composable
internal fun SystemGlassBackground(
    cornerRadius: Dp,
    isDark: Boolean,
    label: String,
    fallback: Modifier,
    modifier: Modifier = Modifier,
    onFailure: () -> Unit = {},
) {
    var failed by remember(label) { mutableStateOf(false) }
    val present = remember { SystemGlassProbe.methodsPresent() }
    val enabled = App.settings.systemGlassExperimental && !failed && present
    if (!enabled) {
        Box(modifier.then(fallback))
        return
    }
    val alpha = App.settings.barGlassAlpha
    Box(modifier) {
        AndroidView(
            factory = { context ->
                View(context).apply {
                    isClickable = false
                    isFocusable = false
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                        // 尺寸变化（含首次布局）重调全序列，含 setMiGlassSdfMaxSize。
                        if (!SystemGlassProbe.apply(v, label, App.settings.barGlassAlpha)) {
                            failed = true
                            onFailure()
                        }
                    }
                }
            },
            update = { view ->
                if (!SystemGlassProbe.apply(view, label, alpha)) {
                    failed = true
                    onFailure()
                }
            },
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(cornerRadius)),
        )
        // HDR 玻璃框高光保留：单独一层只画边，不挡系统玻璃采样。
        Box(Modifier.matchParentSize().hdrGlassEdge(cornerRadius, isDark))
    }
}
