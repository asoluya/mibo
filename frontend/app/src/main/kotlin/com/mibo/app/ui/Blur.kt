package com.mibo.app.ui

import androidx.compose.foundation.layout.Box
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.mibo.app.App
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterial
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 应用级 backdrop 通道（替代 COUI 的 LocalBackdrop）：由 Shell / Root 在内容根部
 * 用 rememberLayerBackdrop() 录制并 provide，顶栏与玻璃面从这里取样。
 * 模糊关闭时 provide null，消费端自动退回实色。
 */
val LocalBackdrop = compositionLocalOf<LayerBackdrop?> { null }


/**
 * HDR 玻璃框高光：描边用约 1.35 倍 SDR 白的扩展色域颜色绘制（克制档），
 * 需窗口处于 HDR 色彩模式（MainActivity 按设置切换）才真正发亮；
 * SDR 模式下自动钳回普通白边，不影响观感。开关关时不画。
 * [bottomEdgeOnly] 用于整幅顶栏：只画底部一条发丝线，不画整圈（整圈会被看成分割线）。
 */
fun Modifier.hdrGlassEdge(cornerRadius: Dp, isDark: Boolean, bottomEdgeOnly: Boolean = false): Modifier {
    if (!App.settings.hdrGlassHighlight) return this
    // drawWithContent 且先画内容再画边：横栏胶囊的组件底色在 modifier 之后绘制，
    // drawBehind 的边会被盖住（竖列圆钮无此层所以亮、横栏不亮，用户真机点名）。
    return drawWithContent {
        drawContent()
        // 浅色下白边压白底，alpha 必须拉满才看得见（0.4 真机不可见，用户点名）。
        val alpha = if (isDark) 0.55f else 0.6f
        // 扩展 sRGB 色域里 1.35 的分量不被钳制，Compose 以 float 颜色下发，
        // 窗口 HDR 模式下即约 1.35 倍 SDR 白。android.graphics.Paint 只有
        // setColor(Int)，装不下扩展色域颜色，别改回原生 Paint。
        val hdrWhite = Color(
            1.25f, 1.25f, 1.25f, alpha,
            androidx.compose.ui.graphics.colorspace.ColorSpaces.ExtendedSrgb,
        )
        val strokeWidth = 1.5.dp.toPx()
        // 描边往内收 1dp：横栏胶囊的 modifier 在组件 squircle 裁剪之内，
        // 贴边画会被裁掉大半（竖列圆钮无裁剪所以看得见），内收后两边一致。
        val inset = strokeWidth
        if (bottomEdgeOnly) {
            drawLine(
                color = hdrWhite,
                start = androidx.compose.ui.geometry.Offset(0f, size.height - inset),
                end = androidx.compose.ui.geometry.Offset(size.width, size.height - inset),
                strokeWidth = strokeWidth,
            )
        } else {
            // 圆角半径钳到短边一半：横栏传 50dp 但胶囊高约 64dp，
            // 半径超高时描边弧线与胶囊外形对不上、被裁剪吃掉。
            val r = minOf(cornerRadius.toPx(), minOf(size.width, size.height) / 2f)
            drawRoundRect(
                color = hdrWhite,
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(
                    size.width - inset * 2, size.height - inset * 2,
                ),
                cornerRadius = CornerRadius(r, r),
                style = androidx.compose.ui.graphics.drawscope.Stroke(strokeWidth),
            )
        }
    }
}

/**
 * HDR 增亮一份颜色（图标/标题字用）：分量乘 1.35 进扩展 sRGB，
 * 窗口 HDR 模式下比 SDR 白亮一截；开关关时原样返回。
 */
fun hdrBoost(color: Color, isDark: Boolean): Color {
    if (!App.settings.hdrGlassHighlight) return color
    val c = color.convert(androidx.compose.ui.graphics.colorspace.ColorSpaces.ExtendedSrgb)
    return Color(
        c.red * 1.25f, c.green * 1.25f, c.blue * 1.25f, c.alpha,
        androidx.compose.ui.graphics.colorspace.ColorSpaces.ExtendedSrgb,
    )
}

/** 模糊效果恒定开启（原设置开关已按用户要求去掉）：顶栏与玻璃面始终采样 backdrop。 */
@Composable
fun blurEffectsEnabled(): Boolean = true

/** 模糊关掉时连 backdrop 的录制一起省掉：没人采样它，这个图层每帧重录就是纯浪费。 */
fun Modifier.layerBackdropIf(enabled: Boolean, backdrop: LayerBackdrop): Modifier =
    if (enabled) layerBackdrop(backdrop) else this

/**
 * 根据 [LazyListState] 的纵向滚动偏移换算顶栏材质透明度：
 * 位于列表顶部（或尚未越过 [startOffset] 留白）时为 `0f`，
 * 越过 [startOffset] 后在 [rampDistance] 内平滑渐显至 `1f`。
 * （原 COUI AppBarBlurOverlayDefaults.scrollAlpha 的等价实现。）
 */
fun listScrollAlpha(
    listState: LazyListState,
    density: Density,
    startOffset: Dp = 0.dp,
    rampDistance: Dp = 48.dp,
): Float {
    val scrolled = if (listState.firstVisibleItemIndex > 0) Float.MAX_VALUE
    else listState.firstVisibleItemScrollOffset.toFloat()
    val startPx = with(density) { startOffset.toPx() }
    val rampPx = with(density) { rampDistance.toPx() }
    if (rampPx <= 0f) return if (scrolled > startPx) 1f else 0f
    return ((scrolled - startPx) / rampPx).coerceIn(0f, 1f)
}

/**
 * 双行顶栏的滚动淡入透明度：先跳过标签行下方留白 [contentGap]，再在 `56dp` 内平滑淡入。
 * （原 COUI TwoRowTopAppBarDefaults.scrollAlpha 的等价实现。）
 */
fun twoRowListScrollAlpha(
    listState: LazyListState,
    density: Density,
    contentGap: Dp = 64.dp,
): Float = listScrollAlpha(
    listState = listState,
    density = density,
    startOffset = contentGap,
    rampDistance = 56.dp,
)

/** [listScrollAlpha] 的 draw 阶段 producer 封装，供 [AppBarSurface] 等复用。 */
@Composable
fun rememberListScrollFraction(listState: LazyListState): () -> Float {
    val density = LocalDensity.current
    return remember(listState, density) {
        { listScrollAlpha(listState, density) }
    }
}


/** 材质层尺寸：默认铺满；[topStripOnly] 时只占状态栏以下 [stripHeight] 一条。 */
private fun BoxScope.materialLayerSize(
    statusBarTop: Dp,
    topStripOnly: Boolean,
    stripHeight: Dp,
): Modifier =
    if (topStripOnly) {
        Modifier.fillMaxWidth().padding(top = statusBarTop).height(stripHeight)
    } else {
        Modifier.matchParentSize().padding(top = statusBarTop)
    }

/**
 * strip 材质下沿羽化：整层 alpha 向下衰减到 0，带子融入背景无硬边
 * （状态栏衬底 + 胶囊上方模糊 strip 的下沿曾是一条明显横带，用户截图点名）。
 * 上部 35% 保持全 alpha，保模糊与可读性；须 Offscreen 合成 DstIn 才作用于整层。
 */
private fun Modifier.featherBottomEdge(enabled: Boolean): Modifier =
    if (!enabled) this
    else graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Black,
                    0.35f to Color.Black,
                    1f to Color.Transparent,
                ),
                blendMode = BlendMode.DstIn,
            )
        }

/**
 * 状态栏渐变衬底：顶部 [containerColor] 渐变到透明，alpha 随滚动雾面渐入。
 * [featherHeight] > 0 时渐变延伸过状态栏下沿、盖住 strip 全高再衰减到 0，
 * 与 strip 羽化叠加，接缝处不再有硬边；顶部 alpha 不变，状态栏可读性保留。
 */
@Composable
private fun BoxScope.StatusBarScrim(
    containerColor: Color,
    statusBarTop: Dp,
    scrollFraction: () -> Float,
    featherHeight: Dp = 0.dp,
) {
    val total = statusBarTop + featherHeight
    val seam = if (total > 0.dp) (statusBarTop / total).coerceIn(0f, 1f) else 1f
    Box(
        Modifier
            .fillMaxWidth()
            .height(total)
            .graphicsLayer { alpha = scrollFraction().coerceIn(0f, 1f) }
            .background(
                Brush.verticalGradient(
                    0f to containerColor.copy(alpha = 0.65f),
                    seam to containerColor.copy(alpha = if (featherHeight > 0.dp) 0.3f else 0f),
                    1f to containerColor.copy(alpha = 0f),
                ),
            ),
    )
}

/**
 * 自定义顶栏的材质层：模糊开着且有 backdrop 时走 miuix-blur 的 textureBlur
 * （以 [containerColor] 高透明度混色，近似原 COUI AppBarBlurOverlay 的玻璃感），
 * 否则画整块实色，透明度由 [scrollFraction] 在绘制阶段决定。
 */
@Composable
fun AppBarSurface(
    modifier: Modifier = Modifier,
    containerColor: Color = pageContainerColor(),
    scrollFraction: () -> Float = { 1f },
    cornerRadius: Dp = 0.dp,
    transparent: Boolean = false,
    systemGlassLabel: String? = null,
    // 材质只画胶囊/标题行上方一条（状态栏下沿到胶囊顶部），下方不模糊、
    // 帖子清晰滚过（用户定）。[materialStripHeight] 为状态栏以下那条的高度。
    materialTopStripOnly: Boolean = false,
    materialStripHeight: Dp = 8.dp,
    // 状态栏渐变衬底：深色帖子图滚到状态栏下时，黑色时钟/图标看不清；
    // 顶部实色渐变到透明，随滚动雾面 alpha 渐入，静止不显。
    statusBarScrim: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {},
) {
    if (transparent) {
        // 全透明：只保留内容盒（布局测量与边界上报都在调用方的 content / modifier 里），不画任何材质。
        Box(modifier, content = content)
        return
    }
    val backdrop = LocalBackdrop.current
    // 玻璃/雾面只覆盖状态栏分割线以下（用户截图橙线定）：材质层顶部让出
    // statusBars inset，状态栏区域保持透明不模糊；内容布局不变。
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    if (systemGlassLabel != null && App.settings.systemGlassExperimental &&
        SystemGlassProbe.methodsPresent()
    ) {
        // 详情顶栏与底栏统一：系统玻璃同参数下发，滚动雾面 alpha 仍乘整层，
        // 标题/按钮在上层不跟着淡；开关关走下面 Miuix 分支。
        val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
        Box(modifier) {
            if (statusBarScrim) StatusBarScrim(
            containerColor, statusBarTop, scrollFraction,
            featherHeight = if (materialTopStripOnly) materialStripHeight else 0.dp,
        )
            Box(
                materialLayerSize(statusBarTop, materialTopStripOnly, materialStripHeight)
                    .featherBottomEdge(materialTopStripOnly),
            ) {
            SystemGlassBackground(
                cornerRadius = cornerRadius,
                isDark = isDark,
                label = systemGlassLabel,
                fallback = Modifier.background(
                    containerColor.copy(alpha = App.settings.barGlassAlpha),
                    RoundedCornerShape(cornerRadius),
                ),
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = scrollFraction().coerceIn(0f, 1f) *
                            App.settings.barGlassAlpha
                    },
            )
            }
            content()
        }
        return
    }
    if (blurEffectsEnabled() && backdrop != null) {
        // OS4 柔光玻璃：miuix-glass 的 glassPanel（材质与底栏共用 hyperGlassMaterial），
        // 浓度沿用「顶栏与底栏透明度」；滚动提白与磨砂分支同一套逻辑。
        val glassAlpha = App.settings.barGlassAlpha
        val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
        // 动态雾面：静态（列表在顶部、scrollFraction=0）时顶栏保持全透明原样，
        // 滚动后雾面随 scrollFraction 渐入、回顶部渐隐。材质单独一层用
        // graphicsLayer 在 draw 阶段乘 alpha，顶栏内容（标题/按钮）不跟着淡。
        // 透明度滑杆必须乘在整层材质上：glassPanel 的 alpha 只调染色浓度、
        // 模糊层本身仍不透明，再叠一层 (1-glassAlpha) 提白，总不透明度恒定，
        // 滑杆等于没生效（v2.32 修复）。提白改固定小浓度，只保可读性。
        Box(modifier) {
            if (statusBarScrim) StatusBarScrim(
            containerColor, statusBarTop, scrollFraction,
            featherHeight = if (materialTopStripOnly) materialStripHeight else 0.dp,
        )
            Box(
                materialLayerSize(statusBarTop, materialTopStripOnly, materialStripHeight)
                    .featherBottomEdge(materialTopStripOnly),
            ) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = scrollFraction().coerceIn(0f, 1f) * glassAlpha
                    }
                    .glassPanel(
                        backdrop = backdrop,
                        shape = GlassShape(cornerRadius),
                        style = GlassDefaults.style(isDark),
                        alpha = 1f,
                        material = hyperGlassMaterial(isDark),
                        // 不描边：整幅顶栏的边缘高光会被看成分割线（分段行上下各一道）。
                        stroke = null,
                        shadow = null,
                        shading = false,
                    )
                    .drawBehind {
                        drawRoundRect(
                            containerColor,
                            cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
                            alpha = 0.2f,
                        )
                    }
                    // 整幅顶栏底部那根线不挂 HDR（用户定：这根不用），只给带框的胶囊挂。
                    .then(
                        if (cornerRadius > 0.dp) Modifier.hdrGlassEdge(cornerRadius, isDark)
                        else Modifier,
                    ),
            )
            }
            content()
        }
        return
    }
    Box(modifier) {
        if (statusBarScrim) StatusBarScrim(
            containerColor, statusBarTop, scrollFraction,
            featherHeight = if (materialTopStripOnly) materialStripHeight else 0.dp,
        )
        Box(
            Modifier
                .then(materialLayerSize(statusBarTop, materialTopStripOnly, materialStripHeight))
                .featherBottomEdge(materialTopStripOnly)
                .drawBehind {
                    // 无玻璃时实色也要跟随透明度滑杆，否则滑杆在此分支完全没生效。
                    val alpha = scrollFraction().coerceIn(0f, 1f) * App.settings.barGlassAlpha
                    if (alpha > 0f) {
                        drawRoundRect(
                            containerColor,
                            cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
                            alpha = alpha,
                        )
                    }
                },
        )
        content()
    }
}

/**
 * 全应用统一的玻璃材质：顶栏、悬浮底栏一家、首页分类条、玻璃菜单 / 弹窗 / 对话框、
 * 各处玻璃圆钮与胶囊共用这一份配方，别再在调用点各自写材质。
 *
 * v2.11 起换用 HyperChanger 底栏的材质配方：它给 GlassNavigationBar 传的 material 是
 * 组件默认的 puredThinGlass 再经其 translucentHyperGlass 变换——模糊半径 ×0.5
 * （20dp → 10dp）、三层染色的 alpha 各 ×0.5。这里对同一基底做同一变换，逐参数一致；
 * 它自家悬浮栏的有效模糊约 10.5dp，与此吻合。总浓度仍由「顶栏与底栏透明度」滑杆
 * （barGlassAlpha）在各调用点的 alpha 上作乘子，与材质本身分工不变，不另设开关。
 */
fun hyperGlassMaterial(isDark: Boolean): GlassMaterial {
    val base = GlassMaterials.puredThinGlass(isDark)
    return base.copy(
        blurRadius = base.blurRadius * 0.5f,
        first = base.first.copy(color = base.first.color.copy(alpha = base.first.color.alpha * 0.5f)),
        second = base.second?.let { it.copy(color = it.color.copy(alpha = it.color.alpha * 0.5f)) },
        third = base.third?.let { it.copy(color = it.color.copy(alpha = it.color.alpha * 0.5f)) },
    )
}

/**
 * 底栏一家的玻璃面：全应用统一材质（hyperGlassMaterial）+ 细高光描边、无阴影，浓度跟随顶/底栏透明度滑杆。
 * 玻璃不可用（模糊关或无 backdrop）时调用方不要挂这个 modifier，直接画实色。
 */
@Composable
fun Modifier.coolBarGlassPanel(backdrop: LayerBackdrop?, isDark: Boolean, cornerRadius: Dp): Modifier =
    // 透明度滑杆乘在整层上（graphicsLayer），不能只传给 glassPanel 的 alpha：
    // 那只调染色、模糊层仍不透明，滑杆看不出变化（v2.32 修复）。
    // 注意：本 modifier 须挂在纯背景元素上，挂在带内容的容器上内容会跟着淡。
    graphicsLayer { alpha = App.settings.barGlassAlpha }
        .glassPanel(
            backdrop = backdrop,
            shape = GlassShape(cornerRadius),
            style = GlassDefaults.style(isDark),
            alpha = 1f,
            material = hyperGlassMaterial(isDark),
            stroke = GlassEdgeStrokes.forTheme(isDark),
            shadow = null,
            shading = false,
        )
        .hdrGlassEdge(cornerRadius, isDark)

/**
 * 柔光玻璃小胶囊提示：Toast 与保存进度 HUD 共用。
 * 玻璃开着且有 backdrop 时用 glassPanel（全应用统一材质 hyperGlassMaterial，透明度跟随顶/底栏滑杆），否则实色胶囊。
 */
@Composable
fun GlassToastPill(text: String, modifier: Modifier = Modifier) {
    val scheme = MiuixTheme.colorScheme
    val backdrop = LocalBackdrop.current
    val glassActive = blurEffectsEnabled() && backdrop != null
    val isDark = scheme.background.luminance() < 0.5f
    Box(
        modifier = modifier
            .then(
                if (glassActive) {
                    Modifier.glassPanel(
                        backdrop = backdrop,
                        shape = GlassShape(50.dp),
                        style = GlassDefaults.style(isDark),
                        alpha = App.settings.barGlassAlpha,
                        material = hyperGlassMaterial(isDark),
                        stroke = GlassEdgeStrokes.forTheme(isDark),
                        shadow = null,
                        shading = false,
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(scheme.surfaceContainer)
                },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = scheme.onSurface,
            fontSize = 14.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
