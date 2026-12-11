package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Baqiyat
import com.example.ui.theme.MihrabShape
import com.example.ui.theme.rememberMotionEnabled

fun Modifier.pressScale(source: MutableInteractionSource, pressedScale: Float = 0.975f): Modifier = composed {
    val motion = rememberMotionEnabled()
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && motion) pressedScale else 1f,
        animationSpec = if (motion) spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium) else snap(),
        label = "pressScale"
    )
    graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
fun BaqiyatBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val p = Baqiyat.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(p.background, p.backgroundDeep)))
            .drawWithCache {
                val tile = 100.dp.toPx()
                val r = tile * 0.30f
                val d = r * 1.4142f
                val path = Path()
                val cols = (size.width / tile).toInt() + 2
                val rows = (size.height / tile).toInt() + 2
                for (i in 0 until cols) {
                    for (j in 0 until rows) {
                        val cx = i * tile
                        val cy = j * tile
                        path.moveTo(cx - r, cy - r)
                        path.lineTo(cx + r, cy - r)
                        path.lineTo(cx + r, cy + r)
                        path.lineTo(cx - r, cy + r)
                        path.close()
                        path.moveTo(cx, cy - d)
                        path.lineTo(cx + d, cy)
                        path.lineTo(cx, cy + d)
                        path.lineTo(cx - d, cy)
                        path.close()
                    }
                }
                val center = Offset(size.width / 2f, 0f)
                val glowRadius = size.width * 0.95f
                val glow = Brush.radialGradient(listOf(p.glow, Color.Transparent), center = center, radius = glowRadius)
                val stroke = Stroke(width = 1.dp.toPx())
                val patternColor = p.accent.copy(alpha = if (p.isLight) 0.035f else 0.025f)
                onDrawBehind {
                    drawCircle(brush = glow, radius = glowRadius, center = center)
                    drawPath(path, color = patternColor, style = stroke)
                }
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    onClick: (() -> Unit)? = null,
    clickLabel: String? = null,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = Baqiyat.colors
    val source = remember { MutableInteractionSource() }
    val base = if (onClick != null) modifier.pressScale(source) else modifier
    Column(
        modifier = base
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(p.glass.copy(alpha = (p.glass.alpha + 0.05f).coerceAtMost(1f)), p.glass))
            )
            .border(1.dp, Brush.verticalGradient(listOf(p.glassHighlight, p.line)), shape)
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = source,
                    indication = null,
                    onClickLabel = clickLabel,
                    role = Role.Button,
                    onClick = onClick
                ) else Modifier
            )
            .padding(contentPadding),
        horizontalAlignment = horizontalAlignment,
        content = content
    )
}

@Composable
fun MihrabCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    clickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = Baqiyat.colors
    val shape = remember { MihrabShape() }
    val source = remember { MutableInteractionSource() }
    val base = if (onClick != null) modifier.pressScale(source, 0.985f) else modifier
    Column(
        modifier = base
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(p.glass.copy(alpha = (p.glass.alpha + 0.06f).coerceAtMost(1f)), p.glass))
            )
            .border(1.5.dp, Brush.verticalGradient(listOf(p.accent, p.accent.copy(alpha = 0.35f))), shape)
            .drawBehind {
                val inset = 14.dp.toPx()
                if (size.width > inset * 2 && size.height > inset * 2) {
                    val inner = MihrabShape(20f).createOutline(
                        Size(size.width - inset * 2, size.height - inset * 2), layoutDirection, this
                    )
                    translate(inset, inset) {
                        drawOutline(inner, color = p.line, style = Stroke(width = 1.dp.toPx()))
                    }
                }
            }
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = source,
                    indication = null,
                    onClickLabel = clickLabel,
                    role = Role.Button,
                    onClick = onClick
                ) else Modifier
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

/** OnHero: زر فوق البطاقة المتدرجة (خلفية فاتحة بنص بلون التدرج). */
enum class BaqiyatButtonStyle { Primary, Glass, Text, OnHero }

@Composable
fun BaqiyatButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: BaqiyatButtonStyle = BaqiyatButtonStyle.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 52.dp
) {
    val p = Baqiyat.colors
    val shape = RoundedCornerShape(50)
    val source = remember { MutableInteractionSource() }
    val contentColor = when (style) {
        BaqiyatButtonStyle.Primary -> p.onButton
        BaqiyatButtonStyle.Glass -> p.ink
        BaqiyatButtonStyle.Text -> p.primary
        BaqiyatButtonStyle.OnHero -> p.buttonFrom
    }
    val look = when (style) {
        BaqiyatButtonStyle.Primary -> Modifier
            .background(Brush.linearGradient(listOf(p.buttonFrom, p.buttonTo)))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)), shape)
        BaqiyatButtonStyle.Glass -> Modifier
            .background(p.glass)
            .border(1.dp, p.accent, shape)
        BaqiyatButtonStyle.Text -> Modifier
        BaqiyatButtonStyle.OnHero -> Modifier.background(p.onButton)
    }
    Row(
        modifier = modifier
            .heightIn(min = height)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .pressScale(source, 0.97f)
            .clip(shape)
            .then(look)
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 28.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = contentColor, style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold), textAlign = TextAlign.Center)
    }
}

@Composable
fun BaqiyatChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit = {}
) {
    val p = Baqiyat.colors
    val shape = RoundedCornerShape(50)
    val bg = if (selected) p.mint.copy(alpha = if (p.isLight) 1f else 0.22f) else p.glass
    val borderColor = if (selected) p.accent else p.line
    Box(
        modifier = modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.55f }
            .heightIn(min = 40.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = p.ink, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    stroke: Dp = 5.dp,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val p = Baqiyat.colors
    val motion = rememberMotionEnabled()
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (motion) tween(220, easing = FastOutSlowInEasing) else snap(),
        label = "ring"
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val inset = w / 2f
            val arcSize = Size(this.size.width - w, this.size.height - w)
            drawArc(
                color = p.line,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = w)
            )
            if (animated > 0.001f) {
                drawArc(
                    brush = Brush.linearGradient(listOf(p.buttonFrom, p.accent)),
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = w, cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}

data class BaqiyatNavItem(val label: String, val icon: ImageVector, val badge: Boolean = false)

@Composable
fun FloatingNavBar(
    items: List<BaqiyatNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = Baqiyat.colors
    if (items.isEmpty()) return
    val motion = rememberMotionEnabled()
    val barShape = RoundedCornerShape(24.dp)
    val solid = p.glass.compositeOver(p.background)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        val itemWidth = (maxWidth - 12.dp) / items.size
        val indicatorX by animateDpAsState(
            targetValue = itemWidth * selectedIndex.coerceIn(items.indices),
            animationSpec = if (motion) tween(220, easing = FastOutSlowInEasing) else snap(),
            label = "navIndicator"
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = if (p.isLight) 6.dp else 0.dp,
                    shape = barShape,
                    ambientColor = p.primary.copy(alpha = 0.2f),
                    spotColor = p.primary.copy(alpha = 0.25f)
                )
                .clip(barShape)
                .background(solid)
                .border(1.dp, Brush.verticalGradient(listOf(p.glassHighlight, p.line)), barShape)
                .padding(6.dp)
        ) {
            Box(
                Modifier
                    .offset(x = indicatorX)
                    .width(itemWidth)
                    .fillMaxHeight()
                    .clip(barShape)
                    .background(Brush.linearGradient(listOf(p.buttonFrom, p.buttonTo)))
            )
            Row(Modifier.fillMaxSize()) {
                items.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    val tint by animateColorAsState(if (selected) p.onButton else p.muted, animationSpec = if (motion) tween(180) else snap(), label = "navTint")
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(barShape)
                            .selectable(
                                selected = selected,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = { onSelect(index) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                    ) {
                        Box {
                            Icon(item.icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                            if (item.badge) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error)
                                )
                            }
                        }
                        Text(
                            item.label,
                            color = tint,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BaqiyatBackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Baqiyat.colors.primary)
    }
}
