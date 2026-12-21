package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalFichasPalette

/**
 * Apple Liquid Glass-inspired surface modifier with multi-stop translucent sheen,
 * crisp specular rim highlight, and soft ambient elevation shadow.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape,
    elevation: Dp = 10.dp
): Modifier = composed {
    val palette = LocalFichasPalette.current
    val glassBrush = if (palette.isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xD82C2C30),
                Color(0xC21A1A1D),
                Color(0xCC222226)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xECFFFFFF),
                Color(0xCCF7F7FA),
                Color(0xE0FFFFFF)
            )
        )
    }
    val rimBrush = if (palette.isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0x4DFFFFFF),
                Color(0x1AFFFFFF),
                Color(0x0DFFFFFF),
                Color(0x2EFFFFFF)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0x99FFFFFF),
                Color(0x26000000),
                Color(0xB3FFFFFF)
            )
        )
    }
    this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.42f else 0.08f),
            spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.42f else 0.08f)
        )
        .clip(shape)
        .background(brush = glassBrush)
        .border(width = 1.dp, brush = rimBrush, shape = shape)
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
 * Subtle ambient radial lighting behind scrollable content so translucent Liquid Glass
 * surfaces visually sit above a soft atmospheric canvas.
 */
fun Modifier.ambientLiquidBackdrop(): Modifier = composed {
    val palette = LocalFichasPalette.current
    val warmOrb = if (palette.isDark) Color(0x244A2522) else Color(0x40FFDAD4)
    val coolOrb = if (palette.isDark) Color(0x221E3A29) else Color(0x38D8F0DF)
    val amberOrb = if (palette.isDark) Color(0x1C443618) else Color(0x30FFF1C9)
    this.drawBehind {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(warmOrb, Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.08f),
                radius = size.width * 0.72f
            ),
            radius = size.width * 0.72f,
            center = Offset(size.width * 0.85f, size.height * 0.08f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(coolOrb, Color.Transparent),
                center = Offset(size.width * 0.12f, size.height * 0.56f),
                radius = size.width * 0.68f
            ),
            radius = size.width * 0.68f,
            center = Offset(size.width * 0.12f, size.height * 0.56f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(amberOrb, Color.Transparent),
                center = Offset(size.width * 0.72f, size.height * 0.88f),
                radius = size.width * 0.64f
            ),
            radius = size.width * 0.64f,
            center = Offset(size.width * 0.72f, size.height * 0.88f)
        )
    }
}

/**
 * Shared spring spec for Apple-like inertia without jarring overshoot.
 */
object SettlePhysics {
    val SpatialSpring = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = Spring.StiffnessMediumLow
    )
    val TactileBounce = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )
}
