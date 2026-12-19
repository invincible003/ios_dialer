package com.invincible.liquidphone.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.invincible.liquidphone.R

val SfProFontFamily = FontFamily(
    Font(R.font.sf_pro_light, FontWeight.Light),
    Font(R.font.sf_pro_regular, FontWeight.Normal),
    Font(R.font.sf_pro_medium, FontWeight.Medium),
    Font(R.font.sf_pro_semibold, FontWeight.SemiBold),
    Font(R.font.sf_pro_bold, FontWeight.Bold)
)

@Immutable
data class IosGlassPalette(
    val isDark: Boolean,
    val backdropVeil: Color,
    val surfaceTint: Color,
    val surfaceElevated: Color,
    val selectedPill: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val tertiaryText: Color,
    val hairlineTop: Color,
    val hairlineBottom: Color,
    val subtleFill: Color,
    val accentPrimary: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val accentSecondary: Color,
    val accentGreen: Color,
    val accentRed: Color
)

private fun buildDynamicGlassPalette(scheme: ColorScheme, isDark: Boolean): IosGlassPalette {
    return if (isDark) {
        IosGlassPalette(
            isDark = true,
            backdropVeil = lerp(scheme.background, Color(0xFF06080D), 0.50f).copy(alpha = 0.78f),
            surfaceTint = lerp(scheme.surfaceContainerHigh, Color(0xFF131620), 0.30f).copy(alpha = 0.62f),
            surfaceElevated = lerp(scheme.surfaceContainerHigh, Color(0xFF0E1118), 0.48f).copy(alpha = 0.76f),
            selectedPill = scheme.primary.copy(alpha = 0.22f),
            primaryText = scheme.onSurface,
            secondaryText = scheme.onSurfaceVariant,
            tertiaryText = scheme.onSurfaceVariant.copy(alpha = 0.70f),
            hairlineTop = lerp(Color.White, scheme.primary, 0.30f).copy(alpha = 0.32f),
            hairlineBottom = scheme.primary.copy(alpha = 0.08f),
            subtleFill = scheme.primary.copy(alpha = 0.14f),
            accentPrimary = scheme.primary,
            accentContainer = scheme.primaryContainer.copy(alpha = 0.85f),
            onAccentContainer = scheme.onPrimaryContainer,
            accentSecondary = scheme.tertiary,
            accentGreen = lerp(Color(0xFF30D158), scheme.primary, 0.10f),
            accentRed = lerp(Color(0xFFFF3B30), scheme.error, 0.25f)
        )
    } else {
        IosGlassPalette(
            isDark = false,
            backdropVeil = lerp(scheme.surfaceContainerLowest, Color.White, 0.25f).copy(alpha = 0.54f),
            surfaceTint = lerp(scheme.surfaceContainerHigh, Color.White, 0.52f).copy(alpha = 0.76f),
            surfaceElevated = lerp(scheme.surfaceContainerLowest, Color.White, 0.72f).copy(alpha = 0.86f),
            selectedPill = lerp(scheme.primaryContainer, Color.White, 0.30f).copy(alpha = 0.85f),
            primaryText = scheme.onSurface,
            secondaryText = scheme.onSurfaceVariant,
            tertiaryText = scheme.onSurfaceVariant.copy(alpha = 0.72f),
            hairlineTop = lerp(Color.White, scheme.primary, 0.14f).copy(alpha = 0.86f),
            hairlineBottom = scheme.primary.copy(alpha = 0.22f),
            subtleFill = scheme.primary.copy(alpha = 0.10f),
            accentPrimary = scheme.primary,
            accentContainer = scheme.primaryContainer.copy(alpha = 0.90f),
            onAccentContainer = scheme.onPrimaryContainer,
            accentSecondary = scheme.tertiary,
            accentGreen = lerp(Color(0xFF34C759), scheme.primary, 0.10f),
            accentRed = lerp(Color(0xFFFF3B30), scheme.error, 0.25f)
        )
    }
}

val LocalIosGlassPalette = compositionLocalOf {
    IosGlassPalette(
        isDark = true,
        backdropVeil = Color(0x88080A0F),
        surfaceTint = Color(0x621B1E28),
        surfaceElevated = Color(0x78252936),
        selectedPill = Color(0x28FFFFFF),
        primaryText = Color(0xFFF8FAFC),
        secondaryText = Color(0xFFB4B9C7),
        tertiaryText = Color(0xFF8E95A5),
        hairlineTop = Color(0x3BFFFFFF),
        hairlineBottom = Color(0x0DFFFFFF),
        subtleFill = Color(0x1FFFFFFF),
        accentPrimary = Color(0xFF5AC8FA),
        accentContainer = Color(0xFF004A77),
        onAccentContainer = Color(0xFFC2E7FF),
        accentSecondary = Color(0xFFD0BCFF),
        accentGreen = Color(0xFF30D158),
        accentRed = Color(0xFFFF3B30)
    )
}

@Stable
class LiquidBackdropState(
    val blurredLayer: GraphicsLayer
)

private class PositionHolder(var offset: Offset = Offset.Zero)

val LocalLiquidBackdrop = compositionLocalOf<LiquidBackdropState?> { null }
val LocalLiquidOverlayBackdrop = compositionLocalOf<LiquidBackdropState?> { null }

private const val IOS_GLASS_AGSL = """
uniform float2 iResolution;
uniform float4 uTint;
uniform float4 uAccent;
uniform float uPressed;
uniform float uIsDark;
uniform float uIsFloatingPill;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(iResolution, float2(1.0));
    float edge = min(min(uv.x, 1.0 - uv.x), min(uv.y, 1.0 - uv.y));
    float cornerEdge = min(uv.y, 1.0 - uv.y);

    // Proper premultiplied alpha output for Skia RuntimeShader
    half3 outRgb = half3(uTint.rgb) * half(uTint.a);
    float outA = uTint.a;

    if (uIsFloatingPill > 0.5) {
        float rimFactor = 1.0 - smoothstep(0.0, 0.24, cornerEdge);
        float topBevel = exp(-uv.y * 9.5) * (uIsDark > 0.5 ? 0.15 : 0.26);
        float bottomBounce = exp(-(1.0 - uv.y) * 14.0) * 0.09;
        float edgeCaustic = exp(-edge * 22.0) * 0.18;

        half3 accentTint = mix(half3(1.0), half3(uAccent.rgb), half(0.12));
        float spec = topBevel + bottomBounce + edgeCaustic;
        outRgb += accentTint * half(rimFactor * (uIsDark > 0.5 ? 0.09 : 0.16)) + half3(spec);
        outA += rimFactor * 0.08 + spec * 0.60;
    } else {
        // Match clean crisp Favorites/Recents card look without cloudy rectangular inner bezel
        float softTop = exp(-uv.y * 18.0) * (uIsDark > 0.5 ? 0.025 : 0.08);
        outRgb += half3(softTop);
        outA += softTop * 0.35;
    }

    if (uPressed > 0.001) {
        outRgb += half3(uPressed * 0.14);
        outA += uPressed * 0.10;
    }
    outA = clamp(outA, 0.0, 0.94);
    outRgb = clamp(outRgb, half3(0.0), half3(outA));
    return half4(outRgb, half(outA));
}
"""

// Dedicated iOS 27.3 Liquid Glass Circular Lens shader: clear convex glass + directional reflection from neighboring End button
private const val LIQUID_LENS_CIRCLE_AGSL = """
uniform float2 iResolution;
uniform float iTime;
uniform float4 uTint;
uniform float4 uBottomReflect;
uniform float2 uReflectDir;
uniform float uReflectStrength;
uniform float uPressed;
uniform float uIsDark;
uniform float uIsEmissive;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(iResolution, float2(1.0));
    float2 p = uv * 2.0 - 1.0;
    float r = length(p);

    // Circular convex glass meniscus & Fresnel rim
    float fresnel = smoothstep(0.42, 0.98, r);
    float outerEdge = smoothstep(0.84, 1.0, r);
    float innerFrost = (1.0 - smoothstep(0.0, 0.85, r)) * (uIsDark > 0.5 ? 0.04 : 0.08);

    // Directional top-left curved specular arc + soft opposite bounce
    float2 lightDir = normalize(float2(-0.55, -0.83));
    float2 normP = p / max(r, 0.001);
    float arcTop = pow(clamp(dot(normP, lightDir), 0.0, 1.0), 3.4) * fresnel;
    float arcBottom = pow(clamp(dot(normP, -lightDir), 0.0, 1.0), 4.2) * fresnel;

    // Gentle living liquid shimmer inside the glass lens
    float wave = 0.5 + 0.5 * sin(p.x * 2.4 - p.y * 2.0 + iTime * 1.15);
    float meniscus = exp(-abs(r - 0.88) * 14.0) * (0.28 + 0.12 * wave);

    // Premultiplied alpha compositing so tint never clips directional red glow into white
    half3 outRgb = half3(uTint.rgb) * half(uTint.a);
    float outA = uTint.a;

    if (uIsEmissive > 0.5) {
        // Keep red End Call rich crystal scarlet without washing out top half into pink
        float subtleRim = arcTop * 0.12 + meniscus * 0.09 + arcBottom * 0.05;
        outRgb += half3(subtleRim);
        outA += subtleRim * 0.30 + outerEdge * 0.04;
    } else {
        float highlightBoost = (uIsDark > 0.5) ? 0.26 : 0.42;
        float glassLight = arcTop * highlightBoost + meniscus * 0.22 + arcBottom * 0.10 + innerFrost + outerEdge * 0.09;
        outRgb += half3(glassLight);
        outA += glassLight * 0.55 + outerEdge * 0.12;
    }

    // Directional red glow cast FROM bottom-middle End button onto surrounding white/black/glass buttons ONLY
    float dirLen = length(uReflectDir);
    if (dirLen > 0.01 && uReflectStrength > 0.001 && uIsEmissive < 0.5) {
        float2 rDir = uReflectDir / dirLen;
        float facing = clamp(dot(normP, rDir) * 0.55 + 0.45, 0.0, 1.0);
        float radialReach = smoothstep(0.10, 0.96, r);
        float rimKiss = exp(-abs(r - 0.85) * 7.5) * pow(facing, 2.0);
        float reflectMask = (pow(facing, 2.1) * radialReach * 0.95 + rimKiss * 0.85) * uReflectStrength;

        // Warm red glow replaces/colors the facing arc cleanly even on bright/white active glass buttons
        half3 redLight = half3(uBottomReflect.rgb);
        outRgb = mix(outRgb, max(outRgb, redLight * half(max(outA, 0.55))), half(clamp(reflectMask * 0.55, 0.0, 0.65)))
            + redLight * half(reflectMask * 0.65);
        outA += reflectMask * 0.38;
    }

    if (uPressed > 0.001) {
        outRgb += half3(uPressed * 0.18);
        outA += uPressed * 0.14;
    }

    outA = clamp(outA, 0.0, 0.97);
    outRgb = clamp(outRgb, half3(0.0), half3(outA));
    return half4(outRgb, half(outA));
}
"""

@Composable
fun rememberLiquidTime(): Float {
    val transition = rememberInfiniteTransition(label = "glassTime")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 62.8318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 44_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "t"
    )
    return t
}

@Composable
fun LiquidPhoneTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val dynamicScheme = remember(darkTheme, context) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    val palette = remember(dynamicScheme, darkTheme) {
        buildDynamicGlassPalette(dynamicScheme, darkTheme)
    }
    val typography = remember {
        val base = TextStyle(fontFamily = SfProFontFamily)
        Typography(
            displayLarge = base,
            displayMedium = base,
            displaySmall = base,
            headlineLarge = base,
            headlineMedium = base,
            headlineSmall = base,
            titleLarge = base,
            titleMedium = base,
            titleSmall = base,
            bodyLarge = base,
            bodyMedium = base,
            bodySmall = base,
            labelLarge = base,
            labelMedium = base,
            labelSmall = base
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }
                .filterIsInstance<Activity>()
                .firstOrNull()
                ?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = dynamicScheme,
        typography = typography
    ) {
        CompositionLocalProvider(
            LocalIosGlassPalette provides palette,
            LocalTextStyle provides TextStyle(fontFamily = SfProFontFamily, color = palette.primaryText),
            content = content
        )
    }
}

@Composable
fun WallpaperBackdrop(
    wallpaper: ImageBitmap?,
    palette: IosGlassPalette,
    modifier: Modifier = Modifier,
    extraDim: Float = 0f
) {
    val saturationMatrix = remember(palette.isDark) {
        ColorMatrix().apply {
            setToSaturation(if (palette.isDark) 1.30f else 1.40f)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (wallpaper != null) {
            Image(
                bitmap = wallpaper,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.colorMatrix(saturationMatrix),
                modifier = Modifier
                    .fillMaxSize()
                    .blur(34.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.backdropVeil)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.backdropVeil.copy(alpha = palette.backdropVeil.alpha * 0.72f))
            )
        }
        if (extraDim > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = extraDim))
            )
        }
    }
}

@Composable
fun LiquidBackdropHost(
    modifier: Modifier = Modifier,
    blurRadiusPx: Float = 72f,
    backdropContent: @Composable BoxScope.() -> Unit,
    foregroundContent: @Composable BoxScope.() -> Unit
) {
    val rawLayer = rememberGraphicsLayer()
    val blurredLayer = rememberGraphicsLayer()
    val blurEffect = remember(blurRadiusPx) {
        BlurEffect(
            radiusX = blurRadiusPx,
            radiusY = blurRadiusPx,
            edgeTreatment = TileMode.Mirror
        )
    }
    val backdropState = remember(blurredLayer) { LiquidBackdropState(blurredLayer) }

    CompositionLocalProvider(LocalLiquidBackdrop provides backdropState) {
        Box(modifier = modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        rawLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        if (blurredLayer.renderEffect != blurEffect) {
                            blurredLayer.renderEffect = blurEffect
                        }
                        blurredLayer.record {
                            drawLayer(rawLayer)
                        }
                        drawLayer(rawLayer)
                    },
                content = backdropContent
            )
            Box(modifier = Modifier.fillMaxSize(), content = foregroundContent)
        }
    }
}

fun Modifier.liquidGlass(
    shape: Shape,
    tintColor: Color? = null,
    pressed: Float = 0f,
    enableBackdropSampling: Boolean = true,
    isFloatingPill: Boolean = false
): Modifier = composed {
    val palette = LocalIosGlassPalette.current
    val effectiveTint = tintColor ?: if (isFloatingPill) {
        if (palette.isDark) Color(0x1CFFFFFF) else Color(0x46FFFFFF)
    } else {
        palette.surfaceTint
    }
    val accent = palette.accentPrimary
    val overlayBackdrop = LocalLiquidOverlayBackdrop.current
    val baseBackdrop = LocalLiquidBackdrop.current
    val positionHolder = remember { PositionHolder() }
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(IOS_GLASS_AGSL)
        } else null
    }
    val shaderBrush = remember(shader) { shader?.let { ShaderBrush(it) } }
    val borderStroke = remember(palette, isFloatingPill) {
        BorderStroke(
            width = if (isFloatingPill) 1.05.dp else 0.75.dp,
            brush = Brush.verticalGradient(
                colors = if (isFloatingPill) {
                    listOf(
                        Color.White.copy(alpha = if (palette.isDark) 0.44f else 0.92f),
                        Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.40f)
                    )
                } else {
                    listOf(palette.hairlineTop, palette.hairlineBottom)
                }
            )
        )
    }

    this
        .clip(shape)
        .onGloballyPositioned { positionHolder.offset = it.positionInRoot() }
        .drawBehind {
            val pos = positionHolder.offset
            if (enableBackdropSampling && (baseBackdrop != null || (isFloatingPill && overlayBackdrop != null))) {
                clipRect {
                    if (isFloatingPill) {
                        scale(scaleX = 1.05f, scaleY = 1.05f, pivot = center) {
                            translate(left = -pos.x, top = -pos.y) {
                                baseBackdrop?.let { drawLayer(it.blurredLayer) }
                                overlayBackdrop?.let { drawLayer(it.blurredLayer) }
                            }
                        }
                    } else if (baseBackdrop != null) {
                        translate(left = -pos.x, top = -pos.y) {
                            drawLayer(baseBackdrop.blurredLayer)
                        }
                    }
                }
            }
            if (shader != null && shaderBrush != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                shader.setFloatUniform("iResolution", size.width, size.height)
                shader.setFloatUniform(
                    "uTint",
                    effectiveTint.red,
                    effectiveTint.green,
                    effectiveTint.blue,
                    effectiveTint.alpha
                )
                shader.setFloatUniform("uAccent", accent.red, accent.green, accent.blue, accent.alpha)
                shader.setFloatUniform("uPressed", pressed)
                shader.setFloatUniform("uIsDark", if (palette.isDark) 1f else 0f)
                shader.setFloatUniform("uIsFloatingPill", if (isFloatingPill) 1f else 0f)
                drawRect(brush = shaderBrush)
            } else {
                drawRect(effectiveTint)
            }
        }
        .border(borderStroke, shape = shape)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    tintColor: Color? = null,
    enableBackdropSampling: Boolean = true,
    isFloatingPill: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val interactive = onClick != null || onLongClick != null
    val scale by animateFloatAsState(
        targetValue = if (isPressed && interactive) 0.955f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 560f),
        label = "surfacePressScale"
    )
    val pressGlow by animateFloatAsState(
        targetValue = if (isPressed && interactive) 1f else 0f,
        animationSpec = spring(stiffness = 620f),
        label = "surfacePressGlow"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlass(
                shape = shape,
                tintColor = tintColor,
                pressed = pressGlow,
                enableBackdropSampling = enableBackdropSampling,
                isFloatingPill = isFloatingPill
            )
            .then(
                if (onClick != null || onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onClick?.invoke() },
                        onLongClick = onLongClick
                    )
                } else Modifier
            ),
        content = content
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiquidLensCircle(
    modifier: Modifier = Modifier,
    tintColor: Color? = null,
    reflectionColor: Color = Color.Transparent,
    reflectionDir: Offset = Offset.Zero,
    reflectionStrength: Float = 0f,
    shaderTime: Float = 0f,
    isEmissive: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalIosGlassPalette.current
    val clearGlassDefault = if (palette.isDark) Color(0x1CFFFFFF) else Color(0x46FFFFFF)
    val effectiveTint = tintColor ?: clearGlassDefault
    val backdrop = LocalLiquidBackdrop.current
    val positionHolder = remember { PositionHolder() }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.64f, stiffness = 520f),
        label = "lensPressScale"
    )
    val pressGlow by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 1f else 0f,
        animationSpec = spring(stiffness = 600f),
        label = "lensPressGlow"
    )
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShader(LIQUID_LENS_CIRCLE_AGSL)
        } else null
    }
    val shaderBrush = remember(shader) { shader?.let { ShaderBrush(it) } }
    val borderStroke = remember(palette.isDark, isEmissive) {
        BorderStroke(
            width = 1.0.dp,
            brush = Brush.linearGradient(
                colors = if (isEmissive) {
                    listOf(
                        Color.White.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.22f)
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = if (palette.isDark) 0.52f else 0.92f),
                        Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.30f),
                        Color.White.copy(alpha = if (palette.isDark) 0.28f else 0.55f)
                    )
                },
                start = Offset.Zero,
                end = Offset(220f, 220f)
            )
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .onGloballyPositioned { positionHolder.offset = it.positionInRoot() }
            .drawBehind {
                val pos = positionHolder.offset
                if (backdrop != null && !isEmissive) {
                    clipRect {
                        scale(scaleX = 1.09f, scaleY = 1.09f, pivot = center) {
                            translate(left = -pos.x, top = -pos.y) {
                                drawLayer(backdrop.blurredLayer)
                            }
                        }
                    }
                }
                if (shader != null && shaderBrush != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    shader.setFloatUniform("iResolution", size.width, size.height)
                    shader.setFloatUniform("iTime", shaderTime)
                    shader.setFloatUniform(
                        "uTint",
                        effectiveTint.red,
                        effectiveTint.green,
                        effectiveTint.blue,
                        effectiveTint.alpha
                    )
                    shader.setFloatUniform(
                        "uBottomReflect",
                        reflectionColor.red,
                        reflectionColor.green,
                        reflectionColor.blue,
                        reflectionColor.alpha
                    )
                    shader.setFloatUniform("uReflectDir", reflectionDir.x, reflectionDir.y)
                    shader.setFloatUniform("uReflectStrength", reflectionStrength)
                    shader.setFloatUniform("uPressed", pressGlow)
                    shader.setFloatUniform("uIsDark", if (palette.isDark) 1f else 0f)
                    shader.setFloatUniform("uIsEmissive", if (isEmissive) 1f else 0f)
                    drawRect(brush = shaderBrush)
                } else {
                    drawRect(effectiveTint)
                }
            }
            .border(borderStroke, shape = CircleShape)
            .then(
                if (onClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            ),
        content = content
    )
}
