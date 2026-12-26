package com.mibo.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * halfxai UI（ui.halfxai.com，MIT）动效参数的 Compose 复刻层。
 * 原库 token：--hx-ease cubic-bezier(.16,1,.3,1)，--hx-spring cubic-bezier(.34,1.56,.64,1)，
 * --hx-accent #0071E3。各组件时长/缩放/位移照 components.json 原文；
 * 颜色改走 Miuix 主题（强调色随莫奈风格走、深色模式不瞎），形态与参数不改。
 */
val HxEase = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
val HxSpring = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

/** number-flow：每位数字一列 0–9，translateY(-1.1em × digit)，.9s --hx-ease。 */
@Composable
fun RollingCountText(
    text: String,
    fontSize: TextUnit = 12.sp,
    color: Color = MiuixTheme.colorScheme.onSurfaceSecondary,
    fontWeight: FontWeight? = null,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        text.forEach { ch ->
            if (ch.isDigit()) {
                RollingDigit(ch.digitToInt(), fontSize, color, fontWeight)
            } else {
                Text(
                    text = ch.toString(),
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.1f,
                    color = color,
                    fontWeight = fontWeight,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun RollingDigit(
    digit: Int,
    fontSize: TextUnit,
    color: Color,
    fontWeight: FontWeight?,
) {
    // 不用固定格高+整列偏移：Miuix Text 实际测量行高大于 1.1em，
    // 偏移量对不齐会把数字裁到窗口外（#510 角标只剩「+」）。
    // 改 AnimatedContent 上下滑动，尺寸由数字文本自然测量，永不裁切；
    // 首帧直接显示当前数字，只有数值变化时滚。
    AnimatedContent(
        // 必须 wrapContentSize：AnimatedContent 默认会撑满父级给的宽度，
        // 多位计数时每一位都抢宽，数字被挤出窗口只剩末位（详情底栏回归）。
        modifier = Modifier.wrapContentSize(),
        contentAlignment = Alignment.Center,
        targetState = digit,
        transitionSpec = {
            (slideInVertically(tween(900, easing = HxEase)) { it } + fadeIn(tween(900, easing = HxEase)))
                .togetherWith(
                    slideOutVertically(tween(900, easing = HxEase)) { -it } + fadeOut(tween(900, easing = HxEase)),
                )
        },
        label = "rollingDigit",
    ) { d ->
        Text(
            text = d.toString(),
            fontSize = fontSize,
            lineHeight = fontSize * 1.1f,
            color = color,
            fontWeight = fontWeight,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * like-heart：点亮时爱心 .6s --hx-spring 弹跳（scale 1→.6@25%→1.25@60%→1），
 * 外圈光环 .6s --hx-ease 从 scale .3 扩到 1.4 淡出，10 颗小圆点 600ms
 * --hx-ease 向外迸 22–30px 缩到 0。只做动画层，不碰点赞请求。
 * 调用方须以微博/评论 id 做 key，防列表复用串触发。
 */
@Composable
fun LikeBurstIcon(
    liked: Boolean,
    filledIcon: ImageVector,
    outlineIcon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 17.dp,
    contentDescription: String? = null,
) {
    val scheme = MiuixTheme.colorScheme
    var prevLiked by remember { mutableStateOf(liked) }
    var burst by remember { mutableIntStateOf(0) }
    LaunchedEffect(liked) {
        if (liked && !prevLiked) burst++
        prevLiked = liked
    }
    val progress = remember { Animatable(1f) }
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(burst) {
        if (burst == 0) return@LaunchedEffect
        // 与下方 popScale 同长 600ms 并行：光环/粒子走 ease，爱心走 keyframes 弹跳。
        progress.snapTo(0f)
        progress.animateTo(1f, tween(600, easing = HxEase))
    }
    LaunchedEffect(burst) {
        if (burst == 0) return@LaunchedEffect
        popScale.animateTo(
            1f,
            keyframes {
                durationMillis = 600
                1f at 0
                0.6f at 150
                1.25f at 360
                1f at 600
            },
        )
    }
    val p = progress.value
    val particleColors = listOf(
        scheme.primary,
        scheme.primary.copy(alpha = 0.55f),
        scheme.onSurface,
        scheme.onSurfaceSecondary,
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        if (p < 1f) {
            Canvas(modifier = Modifier.size(size + 12.dp)) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                // 光环：原组件 inset:-6px、2px 描边、scale .3→1.4、opacity 1→0。
                val ringRadius = (this.size.minDimension / 2f - 1.dp.toPx()) *
                    (0.3f + 1.1f * p)
                drawCircle(
                    color = scheme.primary.copy(alpha = 1f - p),
                    radius = ringRadius,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                )
                // 粒子：10 颗、6px、距离 22+rand*8、scale 1→0、opacity 1→.2。
                for (i in 0 until 10) {
                    val angle = i / 10.0 * Math.PI * 2
                    val dist = (22f + (i * 37 % 8)) * densityScale(size) * p
                    val r = 3.dp.toPx() * (1f - p)
                    if (r <= 0f) continue
                    drawCircle(
                        color = particleColors[i % 4].copy(alpha = 1f - 0.8f * p),
                        radius = r,
                        center = Offset(
                            center.x + (cos(angle) * dist).toFloat(),
                            center.y + (sin(angle) * dist).toFloat(),
                        ),
                    )
                }
            }
        }
        Icon(
            imageVector = if (liked) filledIcon else outlineIcon,
            contentDescription = contentDescription,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                },
            tint = tint,
        )
    }
}

/** 原组件图标 28px，Mibo 操作栏 17dp，粒子距离按图标比例缩放。 */
private fun densityScale(size: Dp): Float = size.value / 28f * 2.2f

/**
 * bookmark-save：填充层从顶部 scaleY 0→1 灌满（.55s --hx-ease，
 * transform-origin 50% 3px），图标 translateY -6px→0 落下（.6s --hx-spring）。
 * Mibo 收藏图标是星星（定版），灌满动画套在星星上。
 */
@Composable
fun BookmarkFillIcon(
    saved: Boolean,
    filledIcon: ImageVector,
    outlineIcon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 17.dp,
    contentDescription: String? = null,
) {
    val fill by animateFloatAsState(
        targetValue = if (saved) 1f else 0f,
        animationSpec = tween(550, easing = HxEase),
        label = "bookmarkFill",
    )
    var prevSaved by remember { mutableStateOf(saved) }
    var drop by remember { mutableIntStateOf(0) }
    LaunchedEffect(saved) {
        if (saved && !prevSaved) drop++
        prevSaved = saved
    }
    val dropY = remember { Animatable(0f) }
    LaunchedEffect(drop) {
        if (drop == 0) return@LaunchedEffect
        dropY.snapTo(-6f)
        dropY.animateTo(0f, tween(600, easing = HxSpring))
    }
    Box(
        modifier = modifier
            .size(size)
            .offset { IntOffset(0, dropY.value.roundToInt()) },
        contentAlignment = Alignment.TopCenter,
    ) {
        Icon(
            imageVector = outlineIcon,
            contentDescription = contentDescription,
            modifier = Modifier.size(size),
            tint = tint,
        )
        if (fill > 0f) {
            Box(
                modifier = Modifier
                    .width(size)
                    .height(size * fill)
                    .clip(RoundedCornerShape(0.dp)),
                contentAlignment = Alignment.TopCenter,
            ) {
                Icon(
                    imageVector = filledIcon,
                    contentDescription = null,
                    modifier = Modifier.size(size),
                    tint = tint,
                )
            }
        }
    }
}

/**
 * notify-bell 摇摆：.8s --hx-ease，rotate 0→18°→-15°→10°→-6°→3°→0，
 * transform-origin 50% 8%。trigger 每次递增摇一轮。
 */
@Composable
fun rememberBellRingRotation(trigger: Int): Float {
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        rotation.snapTo(0f)
        rotation.animateTo(
            0f,
            keyframes {
                durationMillis = 800
                0f at 0
                18f at 120
                -15f at 240
                10f at 360
                -6f at 480
                3f at 600
                0f at 800
            },
        )
    }
    return rotation.value
}

/** 铃铛摇摆的旋转轴（原组件 transform-origin: 50% 8%）。 */
val BellRingOrigin = TransformOrigin(0.5f, 0.08f)

/**
 * notify-bell 角标：pop .5s --hx-spring（scale .4→1）+ 光环 .8s --hx-ease
 * （scale 1→1.9、opacity .9→0）。trigger 递增时播一轮。
 */
@Composable
fun BadgePopHalo(
    trigger: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    val pop = remember { Animatable(1f) }
    val halo = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        pop.snapTo(0.4f)
        pop.animateTo(1f, tween(500, easing = HxSpring))
    }
    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        halo.snapTo(0f)
        halo.animateTo(1f, tween(800, easing = HxEase))
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (halo.value < 1f) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val s = 1f + 0.9f * halo.value
                        scaleX = s
                        scaleY = s
                        alpha = 0.9f * (1f - halo.value)
                    }
                    .border(2.dp, scheme.error, RoundedCornerShape(50)),
            )
        }
        Box(
            Modifier.graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            },
        ) {
            content()
        }
    }
}

/**
 * liquid-toggle：轨道 64×30 全圆角，关 rgba(0,0,0,.12)、开强调色纵向渐变
 * （原 #0A7AEA→#0071E3，这里走主题 primary 提亮→primary），背景 .35s 过渡；
 * 玻璃滑块 34×24 完整落在轨道内、left 3→27、垂直居中、.55s --hx-spring 滑动，
 * 按压/切换瞬间 scale(1.18,.92) 拉长压扁 260ms 再弹回（#510 溢出修复后尺寸）。
 */
@Composable
fun LiquidToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MiuixTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var squish by remember { mutableStateOf(false) }
    var prevChecked by remember { mutableStateOf(checked) }
    LaunchedEffect(checked) {
        if (checked != prevChecked) {
            squish = true
            delay(260)
            squish = false
        }
        prevChecked = checked
    }
    // 滑块 34×24 完整落在 64×30 轨道内（左右各留 3dp），
    // 不再用 46×40 探出轨道再靠 scale .78 收缩对齐（#510 偏上溢出）。
    val knobLeft by animateDpAsState(
        targetValue = if (checked) 27.dp else 3.dp,
        animationSpec = tween(550, easing = HxSpring),
        label = "liquidToggleKnob",
    )
    val trackOff by animateColorAsState(
        targetValue = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f),
        animationSpec = tween(350),
        label = "liquidToggleTrackOff",
    )
    val onAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(350),
        label = "liquidToggleOnAlpha",
    )
    // 静止 scale 1，按压/切换瞬间拉长压扁（原 1.12/.9 相对 .78 的比例）再弹回。
    val knobScaleX by animateFloatAsState(
        targetValue = if (pressed || squish) 1.18f else 1f,
        animationSpec = tween(550, easing = HxSpring),
        label = "liquidToggleKnobScaleX",
    )
    val knobScaleY by animateFloatAsState(
        targetValue = if (pressed || squish) 0.92f else 1f,
        animationSpec = tween(550, easing = HxSpring),
        label = "liquidToggleKnobScaleY",
    )
    Box(
        modifier = modifier
            .size(width = 64.dp, height = 30.dp)
            .semantics { contentDescription = if (checked) "已开启" else "已关闭" }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
            ) { onCheckedChange(!checked) },
    ) {
        // 轨道：关态底色 + 开态渐变淡入（原 background .35s 过渡）。
        Box(
            Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(50))
                .background(trackOff),
        )
        if (onAlpha > 0f) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = onAlpha }
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                blendWithWhite(scheme.primary, 0.18f),
                                scheme.primary,
                            ),
                        ),
                    ),
            )
        }
        // 玻璃滑块：34×24，align CenterStart 保证垂直居中，offset 只管左右滑动。
        LiquidGlassKnob(
            active = pressed || squish,
            scaleX = knobScaleX,
            scaleY = knobScaleY,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = knobLeft),
        )
    }
}

/**
 * 液态玻璃滑块本体（开关与滑杆共用，保证质感一致）：
 * 34×24 全圆角，静止白 .95→.65 纵向渐变（半透明、高光在上），
 * 按压/拖动时 .55→.2 变透，0.5dp 黑 .06 描边 + 6dp 投影。
 * 深色下同为浅色玻璃（与开关深色表现一致），不另设色。
 */
@Composable
private fun LiquidGlassKnob(
    active: Boolean,
    scaleX: Float,
    scaleY: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(width = 34.dp, height = 24.dp)
            .graphicsLayer {
                this.scaleX = scaleX
                this.scaleY = scaleY
                transformOrigin = TransformOrigin(0.5f, 0.5f)
                shadowElevation = 6f
                shape = RoundedCornerShape(50)
                clip = false
            }
            .clip(RoundedCornerShape(50))
            .background(
                Brush.verticalGradient(
                    if (active) {
                        listOf(
                            Color.White.copy(alpha = 0.55f),
                            Color.White.copy(alpha = 0.2f),
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.95f),
                            Color.White.copy(alpha = 0.65f),
                        )
                    },
                ),
            )
            .border(0.5.dp, Color.Black.copy(alpha = 0.06f), RoundedCornerShape(50)),
    )
}

/**
 * 液态玻璃滑杆：底层仍是 Miuix Slider（手势/触感/无障碍不变），
 * 原小白圆钮设为透明，上层叠与 LiquidToggle 同款玻璃滑块。
 * Miuix 轨道高 28dp、圆钮中心行程为左右各内缩 14dp，
 * 玻璃滑块 34×24 以中心对齐该行程；按压/拖动拉长压扁
 * scale(1.18,.92) .55s --hx-spring 弹回，与开关一致。
 */
@Composable
fun LiquidSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    var pressed by remember { mutableStateOf(false) }
    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start))
        .coerceIn(0f, 1f)
    val knobScaleX by animateFloatAsState(
        targetValue = if (pressed) 1.18f else 1f,
        animationSpec = tween(550, easing = HxSpring),
        label = "liquidSliderKnobScaleX",
    )
    val knobScaleY by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(550, easing = HxSpring),
        label = "liquidSliderKnobScaleY",
    )
    BoxWithConstraints(
        modifier = modifier
            .height(28.dp)
            // 只观察按压状态给玻璃滑块做拉长动画，不消费事件，
            // 拖动/点按仍由底层 Miuix Slider 处理。
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        pressed = event.changes.any { it.pressed }
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        top.yukonga.miuix.kmp.basic.Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            valueRange = valueRange,
            onValueChangeFinished = onValueChangeFinished,
            colors = top.yukonga.miuix.kmp.basic.SliderDefaults.sliderColors(
                thumbColor = Color.Transparent,
                disabledThumbColor = Color.Transparent,
            ),
        )
        // 圆钮中心 = 14dp + fraction × (轨道宽 − 28dp)，滑块宽 34dp 故左缘再减 17dp。
        val knobLeft = 14.dp + (maxWidth - 28.dp) * fraction - 17.dp
        LiquidGlassKnob(
            active = pressed,
            scaleX = knobScaleX,
            scaleY = knobScaleY,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = knobLeft)
                .graphicsLayer { alpha = if (enabled) 1f else 0.5f },
        )
    }
}

/**
 * 设置页滑杆行：行布局照 Miuix SliderPreference（BasicComponent + valueText +
 * bottomAction），滑杆本体换 LiquidSlider 玻璃圆钮。签名对齐现有调用参数。
 */
@Composable
fun MiboSliderPreference(
    value: Float,
    onValueChange: (Float) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    valueText: String? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    top.yukonga.miuix.kmp.basic.BasicComponent(
        modifier = modifier,
        title = title,
        summary = summary,
        endActions = if (valueText != null) {
            {
                Row(
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .align(Alignment.CenterVertically),
                ) {
                    Text(
                        text = valueText,
                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                        color = if (enabled) {
                            MiuixTheme.colorScheme.onSurfaceVariantActions
                        } else {
                            MiuixTheme.colorScheme.disabledOnSecondaryVariant
                        },
                    )
                }
            }
        } else {
            null
        },
        bottomAction = {
            LiquidSlider(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                valueRange = valueRange,
                onValueChangeFinished = onValueChangeFinished,
            )
        },
        enabled = enabled,
    )
}

private fun blendWithWhite(color: Color, fraction: Float): Color = Color(
    red = color.red + (1f - color.red) * fraction,
    green = color.green + (1f - color.green) * fraction,
    blue = color.blue + (1f - color.blue) * fraction,
    alpha = color.alpha,
)

/**
 * 把颜色饱和度拉满：莫奈取色给的 primary 是浅蓝灰，开关轨道面积大还撑得住，
 * 勾选框 24dp 小面积填它就发灰、与页面风格脱节（用户真机点名）。保持明度峰值、
 * 把各通道离峰值的距离按倍数拉开，再整体压暗一点，得到同色相的实填强调色。
 */
private fun saturate(color: Color, factor: Float): Color {
    val peak = maxOf(color.red, color.green, color.blue)
    if (peak <= 0f) return color
    fun channel(c: Float): Float =
        ((peak - (peak - c) * factor) * 0.92f).coerceIn(0f, 1f)
    return Color(
        red = channel(color.red),
        green = channel(color.green),
        blue = channel(color.blue),
        alpha = color.alpha,
    )
}


/**
 * 液态玻璃勾选框（与 LiquidToggle/LiquidSlider 同质感）：24dp 圆角方框，
 * 未选为半透明高光玻璃 + 中性描边，选中填充强调色纵向渐变（提亮→primary，
 * 与开关轨道同配方）+ 白色对勾；按压/切换瞬间 scale(1.18,.92) 拉长压扁
 * .55s --hx-spring 弹回。onCheckedChange 为 null 时只做展示（整行点击由
 * 调用方承担，如投票/分组行），语义仍挂 Role.Checkbox + selected。
 * 可点击时触控区 40dp，不小于原 Miuix Checkbox。
 */
@Composable
fun LiquidCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    LiquidCheckable(
        checked = checked,
        isRadio = false,
        onClick = onCheckedChange?.let { cb -> { cb(!checked) } },
        modifier = modifier,
        enabled = enabled,
    )
}

/**
 * 液态玻璃单选钮：24dp 圆，未选半透明高光玻璃 + 中性描边，
 * 选中填充强调色渐变 + 白色圆点，其余质感/动效/语义同 [LiquidCheckbox]。
 */
@Composable
fun LiquidRadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    LiquidCheckable(
        checked = selected,
        isRadio = true,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
    )
}

@Composable
private fun LiquidCheckable(
    checked: Boolean,
    isRadio: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MiuixTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var squish by remember { mutableStateOf(false) }
    var prevChecked by remember { mutableStateOf(checked) }
    LaunchedEffect(checked) {
        if (checked != prevChecked) {
            squish = true
            delay(260)
            squish = false
        }
        prevChecked = checked
    }
    val fill by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(350, easing = HxEase),
        label = "liquidCheckableFill",
    )
    val scaleX by animateFloatAsState(
        targetValue = if (pressed || squish) 1.18f else 1f,
        animationSpec = tween(550, easing = HxSpring),
        label = "liquidCheckableScaleX",
    )
    val scaleY by animateFloatAsState(
        targetValue = if (pressed || squish) 0.92f else 1f,
        animationSpec = tween(550, easing = HxSpring),
        label = "liquidCheckableScaleY",
    )
    val shape = if (isRadio) CircleShape else RoundedCornerShape(7.dp)
    val role = if (isRadio) Role.RadioButton else Role.Checkbox
    Box(
        modifier = modifier
            .size(if (onClick != null) 40.dp else 24.dp)
            .then(
                if (onClick != null) {
                    Modifier
                        .semantics { this.selected = checked }
                        .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = enabled,
                        role = role,
                        onClick = onClick,
                    )
                } else {
                    Modifier.semantics {
                        this.role = role
                        this.selected = checked
                    }
                },
            )
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .graphicsLayer {
                    this.scaleX = scaleX
                    this.scaleY = scaleY
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                    shadowElevation = if (fill > 0f) 6f else 2f
                    this.shape = shape
                    clip = false
                }
                .clip(shape)
                // 未选内里：浅色纯白实填（用户点名：没勾时里边应该是白色，
                // 半透明灰底压在白面板上发灰），只留一道极淡的底部渐变保玻璃感；
                // 深色用深灰实填 + 白描边，与深色面板可辨。按压时浅色略透。
                .background(
                    Brush.verticalGradient(
                        when {
                            isDark -> listOf(
                                Color(0xFF333338),
                                Color(0xFF26262B),
                            )
                            pressed || squish -> listOf(
                                Color.White.copy(alpha = 0.92f),
                                Color.White.copy(alpha = 0.85f),
                            )
                            else -> listOf(
                                Color.White,
                                Color(0xFFF4F4F6),
                            )
                        },
                    ),
                )
                .border(
                    1.dp,
                    when {
                        fill > 0.5f -> saturate(scheme.primary, 1.9f)
                        isDark -> Color.White.copy(alpha = 0.45f)
                        else -> scheme.onSurface.copy(alpha = 0.28f)
                    },
                    shape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (fill > 0f) {
                // 选中填充：强调色饱和拉满实填（莫奈 primary 太淡，小面积发灰），
                // 上层只叠一道淡高光，白对勾保持清晰。
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = fill }
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    blendWithWhite(saturate(scheme.primary, 1.9f), 0.10f),
                                    saturate(scheme.primary, 1.9f),
                                ),
                            ),
                        ),
                )
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = fill }
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.18f),
                                    Color.White.copy(alpha = 0f),
                                ),
                            ),
                        ),
                )
                if (isRadio) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .graphicsLayer {
                                val s = 0.4f + 0.6f * fill
                                this.scaleX = s
                                this.scaleY = s
                                alpha = fill
                            }
                            .clip(CircleShape)
                            .background(Color.White),
                    )
                } else {
                    Canvas(
                        Modifier
                            .size(14.dp)
                            .graphicsLayer {
                                val s = 0.6f + 0.4f * fill
                                this.scaleX = s
                                this.scaleY = s
                                alpha = fill
                            },
                    ) {
                        val w = size.width
                        val h = size.height
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(w * 0.08f, h * 0.54f)
                            lineTo(w * 0.38f, h * 0.84f)
                            lineTo(w * 0.94f, h * 0.16f)
                        }
                        drawPath(
                            path = path,
                            color = Color.White,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = 2.4.dp.toPx(),
                                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                join = androidx.compose.ui.graphics.StrokeJoin.Round,
                            ),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 设置页开关行：行布局照 Miuix SwitchPreference（BasicComponent + 整行点击切换），
 * 开关本体换 halfxai liquid-toggle。签名与 SwitchPreference 对齐常用参数。
 */
@Composable
fun MiboSwitchPreference(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
) {
    top.yukonga.miuix.kmp.basic.BasicComponent(
        modifier = modifier,
        title = title,
        summary = summary,
        endActions = {
            LiquidToggle(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        },
        onClick = { if (enabled) onCheckedChange(!checked) },
        role = Role.Switch,
        enabled = enabled,
    )
}
