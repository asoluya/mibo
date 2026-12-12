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
 * 液态玻璃面：按 Kyant 官方 NavigationBar 配方——vibrancy + blur 4dp（少雾，
 * 背景轮廓透出来被折射弯曲）+ lens 折射带 16dp/折射量 32dp；色散静态关
 * （官方只在按压/拖动时开，常开会一直有红蓝边）。表面叠一层克制的淡染色
 * （alpha 上限 0.18，随透明度滑杆走）。边缘光只用 Highlight.Default 的角度
 * 渐隐，不再叠 HDR 描边（叠了变塑料感）。
 * 须挂在纯背景元素上（与 coolBarGlassPanel 同规矩），内容在上层另画。
 */
fun Modifier.liquidGlassPanel(
    backdrop: LayerBackdrop,
    cornerRadius: Dp,
    isDark: Boolean,
): Modifier {
    val tintAlpha = (App.settings.barGlassAlpha * 0.18f).coerceIn(0f, 0.18f)
    val tint = if (isDark) Color.Black else Color.White
    return drawBackdrop(
        backdrop = backdrop,
        shape = { RoundedCornerShape(cornerRadius) },
        effects = {
            vibrancy()
            blur(4.dp.toPx())
            lens(
                refractionHeight = 16.dp.toPx(),
                refractionAmount = 32.dp.toPx(),
                chromaticAberration = false,
            )
        },
        highlight = { Highlight.Default },
        onDrawSurface = {
            drawRect(tint.copy(alpha = tintAlpha))
        },
    )
}
