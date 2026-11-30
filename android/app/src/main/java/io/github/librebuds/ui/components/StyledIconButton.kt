/*
    LibrePods - AirPods liberated from Apple’s ecosystem
    Copyright (C) 2025 LibrePods contributors

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.
    Modified for LibreBuds (2026): adapted to FreeBuds, optional label (back capsule); see NOTICE.
*/

package io.github.librebuds.ui.components

import android.content.res.Configuration.UI_MODE_NIGHT_NO
import android.content.res.Configuration.UI_MODE_NIGHT_YES
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import io.github.librebuds.ui.icons.MaterialIcons
import io.github.librebuds.ui.theme.DesignSystem
import io.github.librebuds.ui.theme.LocalDesignSystem
import io.github.librebuds.ui.theme.interFamily
import io.github.librebuds.ui.util.inspectDragGestures
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh
import kotlinx.coroutines.launch
import io.github.librebuds.ui.theme.LocalIsDarkTheme

@Composable
fun StyledIconButton(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconTint: Color = Color.Unspecified,
    surfaceColor: Color = Color.Unspecified,
    backdrop: LayerBackdrop = rememberLayerBackdrop(),
    onClick: () -> Unit,
    enabled: Boolean = true,
    materialButtonStyle: MaterialButtonStyle = MaterialButtonStyle.Normal,
    /** Apple style only: text after the icon, which turns the round button into a capsule (iOS back button). */
    label: String? = null,
    contentDescription: String? = null,
) {
    when (LocalDesignSystem.current) {
        DesignSystem.Material -> {
            when (materialButtonStyle) {
                MaterialButtonStyle.Tonal -> {
                    FilledTonalIconButton(
                        onClick = onClick,
                        enabled = enabled,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = contentDescription,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                MaterialButtonStyle.Filled -> {
                    FilledIconButton(
                        onClick = onClick,
                        enabled = enabled,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = contentDescription,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                MaterialButtonStyle.Outlined -> {
                    OutlinedIconButton(
                        onClick = onClick,
                        enabled = enabled,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = contentDescription,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                MaterialButtonStyle.Normal -> {
                    IconButton(
                        onClick = onClick,
                        enabled = enabled,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = contentDescription,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        DesignSystem.Apple -> {
            val haptics = LocalHapticFeedback.current
            val darkMode = LocalIsDarkTheme.current
            val scope = rememberCoroutineScope()
            val progressAnimationSpec = spring(0.5f, 300f, 0.001f)
            val offsetAnimationSpec = spring(1f, 300f, Offset.VisibilityThreshold)
            val progressAnimation = remember { Animatable(0f) }
            val offsetAnimation = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
            var pressStartPosition by remember { mutableStateOf(Offset.Zero) }
            val innerShadowLayer = rememberGraphicsLayer().apply {
                compositingStrategy = CompositingStrategy.Offscreen
            }
            val density = LocalDensity.current

            val interactiveHighlightShader = remember {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    RuntimeShader(
                        """
uniform float2 size;
layout(color) uniform half4 color;
uniform float radius;
uniform float2 offset;

half4 main(float2 coord) {
    float2 center = offset;
    float dist = distance(coord, center);
    float intensity = smoothstep(radius, radius * 0.5, dist);
    return color * intensity;
}"""
                    )
                } else {
                    null
                }
            }
            val isDarkTheme = LocalIsDarkTheme.current
            TextButton(
                onClick = {
                    if (enabled) {
                        scope.launch { haptics.performHapticFeedback(HapticFeedbackType.ContextClick) }
                        onClick()
                    }
                },
                shape = RoundedCornerShape(56.dp),
                modifier = modifier
                    .padding(horizontal = if (label == null) 12.dp else 8.dp)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { RoundedCornerShape(56.dp) },
                        highlight = { Highlight.Ambient.copy(alpha = if (isDarkTheme) 1f else 0f) },
                        innerShadow = {
                            if (isDarkTheme) {
                                InnerShadow(
                                    radius = 0.5.dp,
                                    offset = DpOffset(1.dp, 1.dp),
                                    color = Color.White.copy(0.6f),
                                )
                            } else InnerShadow()
                        },
                        layerBlock = {
                            if (!enabled) return@drawBackdrop
                            val width = size.width
                            val height = size.height

                            val progress = progressAnimation.value
                            val scale = lerp(1f, 1.5f, progress)

                            val maxOffset = size.minDimension
                            val initialDerivative = 0.05f
                            val offset = offsetAnimation.value
                            translationX =
                                maxOffset * tanh(initialDerivative * offset.x / maxOffset)
                            translationY =
                                maxOffset * tanh(initialDerivative * offset.y / maxOffset)

                            val maxDragScale = 0.1f
                            val offsetAngle = atan2(offset.y, offset.x)
                            scaleX =
                                scale +
                                    maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension) *
                                    (width / height).fastCoerceAtMost(1f)
                            scaleY =
                                scale +
                                    maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension) *
                                    (height / width).fastCoerceAtMost(1f)
                        },
                        onDrawSurface = {
                            if (!enabled) {
                                drawRect(
                                    (if (isDarkTheme) Color(0xFFAFAFAF) else Color.White).copy(0.5f)
                                )
                                return@drawBackdrop
                            }
                            val progress = progressAnimation.value.coerceIn(0f, 1f)

                            val shape = RoundedCornerShape(56.dp)
                            val outline = shape.createOutline(size, layoutDirection, this)
                            val innerShadowOffset = 4f.dp.toPx()
                            val innerShadowBlurRadius = 4f.dp.toPx()

                            innerShadowLayer.alpha = progress
                            innerShadowLayer.renderEffect =
                                BlurEffect(
                                    innerShadowBlurRadius,
                                    innerShadowBlurRadius,
                                    TileMode.Decal
                                )
                            innerShadowLayer.record {
                                drawOutline(outline, Color.Black.copy(0.2f))
                                translate(0f, innerShadowOffset) {
                                    drawOutline(
                                        outline,
                                        Color.Transparent,
                                        blendMode = BlendMode.Clear
                                    )
                                }
                            }
                            drawLayer(innerShadowLayer)

                            if (surfaceColor.isSpecified) {
                                drawRect(surfaceColor)
                            }

                            if (!isDarkTheme) {
                                drawOutline(
                                    outline = outline,
                                    color = Color.Black.copy(0.4f),
                                    style = Stroke(1f),
                                )
                            }

                            drawRect(
                                (if (isDarkTheme) Color(0xFFAFAFAF) else Color.White).copy(
                                    progress.coerceIn(
                                        0.15f,
                                        0.35f
                                    )
                                )
                            )
                        },
                        onDrawFront = {
                            if (!enabled) return@drawBackdrop
                            val progress = progressAnimation.value.fastCoerceIn(0f, 1f)
                            if (progress > 0f) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && interactiveHighlightShader != null) {
                                    drawRect(
                                        Color.White.copy(0.1f * progress),
                                        blendMode = BlendMode.Plus
                                    )
                                    interactiveHighlightShader.apply {
                                        val offset = pressStartPosition + offsetAnimation.value
                                        setFloatUniform("size", size.width, size.height)
                                        setColorUniform(
                                            "color",
                                            Color.White.copy(0.15f * progress).toArgb()
                                        )
                                        setFloatUniform("radius", size.maxDimension)
                                        setFloatUniform(
                                            "offset",
                                            offset.x.fastCoerceIn(0f, size.width),
                                            offset.y.fastCoerceIn(0f, size.height)
                                        )
                                    }
                                    drawRect(
                                        ShaderBrush(interactiveHighlightShader),
                                        blendMode = BlendMode.Plus
                                    )
                                } else {
                                    drawRect(
                                        Color.White.copy(0.25f * progress),
                                        blendMode = BlendMode.Plus
                                    )
                                }
                            }
                        },
                        effects = {
                            lens(
                                refractionHeight = 6f.dp.toPx(),
                                refractionAmount = size.height / 2f,
                                depthEffect = true,
                                chromaticAberration = true
                            )
                        },
                    )
                    .pointerInput(scope) {
                        val onDragStop: () -> Unit = {
                            if (enabled) {
                                scope.launch {
                                    launch { haptics.performHapticFeedback(HapticFeedbackType.Reject) }
                                    launch {
                                        progressAnimation.animateTo(
                                            0f,
                                            progressAnimationSpec
                                        )
                                    }
                                    launch {
                                        offsetAnimation.animateTo(
                                            Offset.Zero,
                                            offsetAnimationSpec
                                        )
                                    }
                                }
                            }
                        }
                        inspectDragGestures(
                            onDragStart = { down ->
                                if (enabled) {
                                    pressStartPosition = down.position
                                    scope.launch {
                                        launch { haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
                                        launch {
                                            progressAnimation.animateTo(
                                                1f,
                                                progressAnimationSpec
                                            )
                                        }
                                        launch { offsetAnimation.snapTo(Offset.Zero) }
                                    }
                                }
                            },
                            onDragEnd = { onDragStop() },
                            onDragCancel = onDragStop
                        ) { _, dragAmount ->
                            scope.launch {
                                if (enabled) {
                                    if (dragAmount.getDistanceSquared() > 350) haptics.performHapticFeedback(
                                        HapticFeedbackType.SegmentFrequentTick
                                    )
                                    offsetAnimation.snapTo(offsetAnimation.value + dragAmount)
                                }
                            }
                        }
                    }
                    .then(
                        if (label == null) Modifier.size(with(density) { 48.sp.toDp() })
                        else Modifier.height(with(density) { 48.sp.toDp() }).widthIn(max = 160.dp)
                    ),
                contentPadding = if (label == null) ButtonDefaults.TextButtonContentPadding else PaddingValues(start = 4.dp, end = 12.dp),
            ) {
                val tint = if (iconTint.isSpecified) iconTint else if (darkMode) Color.White else Color.Black
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(if (label == null) 20.dp else 26.dp)
                )
                if (label != null) {
                    Text(
                        text = label,
                        color = tint,
                        fontSize = 15.sp,
                        fontFamily = interFamily,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Preview(uiMode = UI_MODE_NIGHT_NO, name = "Light")
@Preview(uiMode = UI_MODE_NIGHT_YES, name = "Dark")
@Composable
fun StyledIconButtonPreview() {
    Box(modifier = Modifier
        .height(120.dp)
        .width(200.dp)
        .background(
            if (LocalIsDarkTheme.current) Color(0xFF000000) else Color(0xFFF2F2F7),
            RoundedCornerShape(28.dp)
        ), contentAlignment = Alignment.Center) {
        StyledIconButton(
            icon = MaterialIcons.notifications,
            onClick = { }
        )
    }
}
