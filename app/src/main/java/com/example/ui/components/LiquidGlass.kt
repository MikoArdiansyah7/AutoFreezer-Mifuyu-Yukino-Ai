package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLanguage
import kotlinx.coroutines.delay

private val WALLPAPER_SCRIM_BRUSH = Brush.verticalGradient(
    colors = listOf(
        Color(0x52050B14),
        Color(0x3607111E),
        Color(0x6E040A12)
    )
)

private val DEFAULT_GLASS_COLOR = Color(0xFF07121E).copy(alpha = 0.56f)

private val DEFAULT_SPECULAR_BRUSH = Brush.linearGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.17f),
        Color(0xFF7DD3FC).copy(alpha = 0.06f),
        Color.Transparent
    )
)

private val DEFAULT_BORDER_BRUSH = Brush.linearGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.48f),
        Color(0xFF7DD3FC).copy(alpha = 0.25f),
        Color.White.copy(alpha = 0.14f)
    )
)

@Composable
fun LiquidGlassWallpaperBackground(
    isLockedBlur: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        val imageModifier = if (isLockedBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier
                .fillMaxSize()
                .blur(10.dp)
        } else {
            Modifier.fillMaxSize()
        }

        Image(
            painter = painterResource(id = R.drawable.bg_app_wallpaper),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = imageModifier
        )

        // Light smoked gradient so the anime wallpaper remains clearly visible while white text pops cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(WALLPAPER_SCRIM_BRUSH)
        )

        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tintColor: Color? = null,
    borderAccent: Color? = null,
    enableShimmer: Boolean = false,
    enablePressScale: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val baseGlass = tintColor ?: DEFAULT_GLASS_COLOR

    val specularBrush = if (enableShimmer) {
        val transition = rememberInfiniteTransition(label = "liquidShimmer")
        val shimmerOffset by transition.animateFloat(
            initialValue = -200f,
            targetValue = 900f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmerShift"
        )
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f),
                Color(0xFF7DD3FC).copy(alpha = 0.12f),
                Color.White.copy(alpha = 0.04f),
                Color.Transparent
            ),
            start = Offset(shimmerOffset, 0f),
            end = Offset(shimmerOffset + 420f, 360f)
        )
    } else {
        DEFAULT_SPECULAR_BRUSH
    }

    val borderBrush = remember(borderAccent) {
        if (borderAccent != null) {
            Brush.linearGradient(
                colors = listOf(
                    borderAccent.copy(alpha = 0.85f),
                    Color.White.copy(alpha = 0.42f),
                    borderAccent.copy(alpha = 0.45f)
                )
            )
        } else {
            DEFAULT_BORDER_BRUSH
        }
    }

    val borderStroke = remember(borderBrush) { BorderStroke(1.dp, borderBrush) }

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val scaleModifier = if (enablePressScale) {
            val isPressed by interactionSource.collectIsPressedAsState()
            val pressScale by animateFloatAsState(
                targetValue = if (isPressed) 0.975f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "glassPressScale"
            )
            Modifier.graphicsLayer {
                if (pressScale != 1f) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
        } else {
            Modifier
        }

        Surface(
            modifier = modifier
                .then(scaleModifier)
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(color = Color.White),
                    onClick = onClick
                ),
            shape = shape,
            color = baseGlass,
            border = borderStroke,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Box(
                modifier = Modifier.background(specularBrush),
                content = content
            )
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = baseGlass,
            border = borderStroke,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Box(
                modifier = Modifier.background(specularBrush),
                content = content
            )
        }
    }
}

@Composable
fun AnimatedGlassEntrance(
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!visible) {
            if (delayMillis > 0) delay(delayMillis.toLong())
            visible = true
        }
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(animationSpec = tween(260)) +
            slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialOffsetY = { it / 6 }
            ) +
            scaleIn(
                animationSpec = tween(240),
                initialScale = 0.97f
            )
    ) {
        content()
    }
}

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    tintColor: Color? = null,
    cornerRadius: Dp = 18.dp,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        tintColor = tintColor,
        content = content
    )
}

@Composable
fun LanguageTogglePill(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xFF07121E).copy(alpha = 0.68f))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.18f)
                    )
                ),
                shape = CircleShape
            )
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppLanguage.entries.forEach { lang ->
            val selected = currentLanguage == lang
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                    )
                    .clickable { onSelectLanguage(lang) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("lang_pill_${lang.code}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = lang.shortLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = Color.White
                )
            }
        }
    }
}
