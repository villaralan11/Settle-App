package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import android.os.Build
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalFichasPalette
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Apple Liquid Glass translucent surface with neutral depth, subtle specular rim,
 * and soft ambient elevation shadow.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape,
    elevation: Dp = 12.dp
): Modifier = composed {
    val palette = LocalFichasPalette.current
    val glassBrush = if (palette.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xD9242426),
                Color(0xE018181A)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xE8FFFFFF),
                Color(0xDCF6F6F9)
            )
        )
    }
    val rimBrush = if (palette.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x2EFFFFFF),
                Color(0x10FFFFFF),
                Color(0x1AFFFFFF)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0x18000000),
                Color(0x24000000)
            )
        )
    }
    this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.12f),
            spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.55f else 0.12f)
        )
        .clip(shape)
        .background(brush = glassBrush)
        .border(width = 0.8.dp, brush = rimBrush, shape = shape)
}

/**
 * Real Liquid Glass surface powered by Backdrop drawBackdrop.
 * Uses vibrancy + blur on Android 12+, adds refractive lens on Android 13+,
 * and falls back to [liquidGlassSurface] on older Android versions or when [backdrop] is null.
 */
fun Modifier.liquidGlass(
    backdrop: Backdrop?,
    shape: CornerBasedShape,
    elevation: Dp = 12.dp
): Modifier = composed {
    if (backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return@composed liquidGlassSurface(shape = shape, elevation = elevation)
    }
    val isDark = LocalFichasPalette.current.isDark
    val overlayColor = remember(isDark) {
        if (isDark) Color(0x991C1C1E) else Color(0x99FFFFFF)
    }
    val shadowColor = remember(isDark) {
        Color.Black.copy(alpha = if (isDark) 0.55f else 0.12f)
    }
    val rimBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0x2EFFFFFF),
                    Color(0x10FFFFFF),
                    Color(0x1AFFFFFF)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0x18000000),
                    Color(0x24000000)
                )
            )
        }
    }
    val shapeProvider = remember(shape) { { shape } }
    val drawSurfaceBlock: DrawScope.() -> Unit = remember(overlayColor) {
        { drawRect(overlayColor) }
    }
    this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = shadowColor,
            spotColor = shadowColor
        )
        .drawBackdrop(
            backdrop = backdrop,
            shape = shapeProvider,
            effects = {
                vibrancy()
                blur(4f.dp.toPx())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    lens(16f.dp.toPx(), 32f.dp.toPx())
                }
            },
            onDrawSurface = drawSurfaceBlock
        )
        .clip(shape)
        .border(width = 0.8.dp, brush = rimBrush, shape = shape)
}

/**
 * Tactile spring scale press response with instant light haptic tap feedback.
 */
@Composable
fun Modifier.springClickable(
    pressedScale: Float = 0.965f,
    enableHaptics: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "spring_press_scale"
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (enableHaptics) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
}

/**
 * Staggered GPU-only vertical rise + gentle scale + fade entrance inspired by iOS spring reveals.
 * Capped delay ensures rapid settling and smooth scrolling on every screen.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    key: Any = Unit,
    offsetYDp: Dp = 18.dp,
    initialScale: Float = 0.965f,
    delayStepMs: Long = 38L,
    maxDelayMs: Long = 220L
): Modifier = composed {
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        val staggerDelay = (index.coerceAtLeast(0) * delayStepMs).coerceAtMost(maxDelayMs)
        if (staggerDelay > 0L) delay(staggerDelay)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = SettlePhysics.SpatialSpring
        )
    }
    this.graphicsLayer {
        val p = progress.value
        val inv = (1f - p).coerceAtLeast(0f)
        alpha = p.coerceIn(0f, 1f)
        translationY = inv * offsetYDp.toPx()
        val s = initialScale + (1f - initialScale) * p
        scaleX = s
        scaleY = s
    }
}

/**
 * Subtle one-shot diagonal glass sheen sweep when a hero surface or dock enters.
 */
fun Modifier.glassSheenOnEnter(
    key: Any = Unit,
    delayMs: Long = 140L
): Modifier = composed {
    val palette = LocalFichasPalette.current
    val sweep = remember(key) { Animatable(-0.6f) }
    LaunchedEffect(key) {
        delay(delayMs)
        sweep.animateTo(
            targetValue = 1.6f,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
        )
    }
    val sheenAlpha = if (palette.isDark) 0.14f else 0.34f
    this.drawWithContent {
        drawContent()
        val s = sweep.value
        if (s > -0.55f && s < 1.55f) {
            val bandWidth = size.width * 0.42f
            val centerX = s * size.width
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = sheenAlpha),
                        Color.Transparent
                    ),
                    start = Offset(centerX - bandWidth, 0f),
                    end = Offset(centerX + bandWidth, size.height)
                )
            )
        }
    }
}

/**
 * Rotating chevron with silky spring turn for collapsible sections.
 */
@Composable
fun RotatingChevron(
    expanded: Boolean,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    size: Dp = 18.dp,
    collapsedRotation: Float = -90f,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 0f else collapsedRotation,
        animationSpec = SettlePhysics.BouncyPop,
        label = "chevron_rotation"
    )
    Icon(
        imageVector = Icons.Rounded.KeyboardArrowDown,
        contentDescription = null,
        tint = tint,
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = rotation }
    )
}

/**
 * Odometer-style vertical rolling integer counter for KPIs, folder counts, and progress labels.
 */
@Composable
fun AnimatedCounterText(
    count: Int,
    style: TextStyle = LocalTextStyle.current,
    color: Color = MaterialTheme.colorScheme.onSurface,
    suffix: String = "",
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = count,
        transitionSpec = {
            val increasing = targetState >= initialState
            val enter = slideInVertically(
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMedium
                )
            ) { height -> if (increasing) height / 2 else -height / 2 } + fadeIn(tween(180))
            val exit = slideOutVertically(
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMedium
                )
            ) { height -> if (increasing) -height / 2 else height / 2 } + fadeOut(tween(130))
            enter togetherWith exit
        },
        modifier = modifier,
        label = "animated_counter"
    ) { value ->
        Text(
            text = if (suffix.isEmpty()) value.toString() else "$value$suffix",
            style = style,
            color = color,
            maxLines = 1
        )
    }
}

/**
 * Joyful radial particle burst & expanding shockwave halo fired when checking off a task.
 */
@Composable
fun CompletionBurstEffect(
    burstTrigger: Int,
    accentColor: Color,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(burstTrigger) {
        if (burstTrigger > 0) {
            progress.snapTo(0f)
            launch {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 480, easing = SettlePhysics.AppleEaseOut)
                )
            }
        }
    }
    if (progress.value < 0.99f) {
        Canvas(modifier = modifier.size(size)) {
            val p = progress.value
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val maxR = this.size.minDimension / 2f

            // Expanding crisp halo ring
            val ringAlpha = (1f - p) * 0.55f
            drawCircle(
                color = accentColor.copy(alpha = ringAlpha),
                radius = maxR * (0.35f + 0.55f * p),
                center = Offset(cx, cy),
                style = Stroke(width = (3.dp.toPx() * (1f - p)).coerceAtLeast(0.5f))
            )

            // 8 radial micro-dots radiating outward
            val dotCount = 8
            val dotAlpha = ((1f - p) * 1.15f).coerceIn(0f, 1f)
            val baseRadius = maxR * (0.32f + 0.62f * p)
            val dotRadius = 2.6.dp.toPx() * (1f - p * 0.55f)
            for (i in 0 until dotCount) {
                val angleRad = (i * (360.0 / dotCount) + 22.5) * (PI / 180.0)
                val x = cx + cos(angleRad).toFloat() * baseRadius
                val y = cy + sin(angleRad).toFloat() * baseRadius
                drawCircle(
                    color = accentColor.copy(alpha = dotAlpha),
                    radius = dotRadius,
                    center = Offset(x, y)
                )
            }
        }
    }
}

/**
 * Ultra-subtle monochrome atmospheric glow behind OLED / porcelain canvas so Liquid Glass
 * surfaces read with tactile depth without muddying pure neutral surfaces.
 */
fun Modifier.ambientLiquidBackdrop(): Modifier = composed {
    val palette = LocalFichasPalette.current
    val orbColor = if (palette.isDark) Color(0x0AFFFFFF) else Color(0x18FFFFFF)
    this.drawBehind {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orbColor, Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.04f),
                radius = size.width * 0.85f
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.5f, size.height * 0.04f)
        )
    }
}

object SettlePhysics {
    val AppleEaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val SpatialSpring = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow
    )
    val TactileBounce = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )
    val BouncyPop = spring<Float>(
        dampingRatio = 0.62f,
        stiffness = Spring.StiffnessMedium
    )
    val CrispSpring = spring<Float>(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMedium
    )
    val IndicatorSpring = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMediumLow
    )
}

