package com.mibo.app.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.mibo.app.App

/**
 * 液态玻璃（Kyant0 AndroidLiquidGlass，io.github.kyant0:backdrop，Apache-2.0）：
 * 与 Miuix backdrop 并行录制同一份页面内容，顶栏大胶囊、底栏、详情顶栏采样它做
 * vibrancy + blur + lens 折射。开关默认关，与「高透」互斥（开一个自动关另一个）；
 * 开关关或本通道未提供（未录制的页面）时回退现行 Miuix 玻璃。
 * 只在开关开时录制，关时零开销。
 */
val LocalLiquidBackdrop = compositionLocalOf<LayerBackdrop?> { null }

/** 液态玻璃是否生效：开关开且当前页面提供了 Kyant backdrop。 */
fun liquidGlassActive(backdrop: LayerBackdrop?): Boolean =
    App.settings.liquidGlass && backdrop != null

/**
 * 液态玻璃面：折射带 18dp、色散开，模糊 10dp，表面叠一层随透明度滑杆走的淡染色。
 * 须挂在纯背景元素上（与 coolBarGlassPanel 同规矩），内容在上层另画。
 */
fun Modifier.liquidGlassPanel(
    backdrop: LayerBackdrop,
    cornerRadius: Dp,
    isDark: Boolean,
): Modifier {
    val tintAlpha = (App.settings.barGlassAlpha * 0.35f).coerceIn(0f, 0.35f)
    val tint = if (isDark) Color.Black else Color.White
    return drawBackdrop(
        backdrop = backdrop,
        shape = { RoundedCornerShape(cornerRadius) },
        effects = {
            vibrancy()
            blur(10.dp.toPx())
            lens(
                refractionHeight = 18.dp.toPx(),
                refractionAmount = 18.dp.toPx(),
                chromaticAberration = true,
            )
        },
        highlight = { Highlight.Default },
        onDrawSurface = {
            drawRect(tint.copy(alpha = tintAlpha))
        },
    ).hdrGlassEdge(cornerRadius, isDark)
}
