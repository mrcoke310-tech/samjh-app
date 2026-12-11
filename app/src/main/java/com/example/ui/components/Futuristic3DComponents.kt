package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.ElectricBlue
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private data class Vec3(val x: Float, val y: Float, val z: Float)

private data class ProjectedNode(
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val scale: Float,
    val idx: Int
)

/**
 * Real-time interactive 3D Geodesic Neural Orb rendered in Jetpack Compose Canvas.
 * Supports continuous orbital rotation, reactive pulse mode (e.g. while AI speaks/thinks),
 * and finger-drag 3D inspection.
 */
@Composable
fun Live3DNeuralOrb(
    modifier: Modifier = Modifier,
    orbSize: Dp = 128.dp,
    isActivePulse: Boolean = false,
    interactive: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val infinite = rememberInfiniteTransition(label = "nexora_3d_orb")
    val autoYaw by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActivePulse) 7000 else 13000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_yaw"
    )
    val pulseScale by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = if (isActivePulse) 1.09f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActivePulse) 900 else 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    var userYaw by remember { mutableFloatStateOf(0f) }
    var userPitch by remember { mutableFloatStateOf(0.28f) }

    // Precompute 34 Fibonacci sphere nodes + nearest-neighbor neural edges once
    val sphereData = remember {
        val count = 34
        val goldenAngle = (PI * (3.0 - sqrt(5.0))).toFloat()
        val nodes = List(count) { i ->
            val y = 1f - (i / (count - 1f)) * 2f
            val r = sqrt((1f - y * y).coerceAtLeast(0f))
            val theta = goldenAngle * i
            Vec3(cos(theta) * r, y, sin(theta) * r)
        }
        val edges = buildList {
            for (i in nodes.indices) {
                for (j in i + 1 until nodes.size) {
                    val dx = nodes[i].x - nodes[j].x
                    val dy = nodes[i].y - nodes[j].y
                    val dz = nodes[i].z - nodes[j].z
                    if (dx * dx + dy * dy + dz * dz < 0.72f) {
                        add(i to j)
                    }
                }
            }
        }
        val ringA = List(26) { k ->
            val a = (2f * PI.toFloat() * k) / 26f
            Vec3(cos(a) * 1.24f, sin(a) * 0.28f, sin(a) * 1.20f)
        }
        val ringB = List(24) { k ->
            val a = (2f * PI.toFloat() * k) / 24f
            Vec3(cos(a) * 1.14f, -sin(a) * 0.45f, sin(a) * 1.06f)
        }
        Triple(nodes, edges, ringA to ringB)
    }

    val (nodes, edges, rings) = sphereData
    val (ringA, ringB) = rings

    var interactionModifier = modifier
        .size(orbSize)
        .clip(CircleShape)
    if (interactive) {
        interactionModifier = interactionModifier.pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                userYaw += dragAmount.x * 0.01f
                userPitch = (userPitch + dragAmount.y * 0.01f).coerceIn(-1.2f, 1.2f)
            }
        }
    }
    if (onClick != null) {
        interactionModifier = interactionModifier.clickable(onClick = onClick)
    }

    Canvas(modifier = interactionModifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = (size.minDimension * 0.34f) * pulseScale
        val fov = 3.1f

        // Ambient 3D halo glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CyanAccent.copy(alpha = if (isActivePulse) 0.45f else 0.28f),
                    DeepPurple.copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.50f
            ),
            radius = size.minDimension * 0.50f,
            center = Offset(cx, cy)
        )

        val yaw = autoYaw + userYaw
        val pitch = userPitch
        val cosY = cos(yaw)
        val sinY = sin(yaw)
        val cosP = cos(pitch)
        val sinP = sin(pitch)

        fun project(v: Vec3, idx: Int, extraYaw: Float = 0f): ProjectedNode {
            val ey = yaw + extraYaw
            val cY = cos(ey)
            val sY = sin(ey)
            val rx = v.x * cY - v.z * sY
            val rz1 = v.x * sY + v.z * cY
            val ry = v.y * cosP - rz1 * sinP
            val rz = v.y * sinP + rz1 * cosP
            val perspective = fov / (fov - rz).coerceAtLeast(0.8f)
            return ProjectedNode(
                sx = cx + rx * radius * perspective,
                sy = cy + ry * radius * perspective,
                sz = rz,
                scale = perspective,
                idx = idx
            )
        }

        // Core plasma sphere inside geodesic mesh
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.9f),
                    CyanAccent.copy(alpha = 0.72f),
                    DeepPurple.copy(alpha = 0.48f),
                    Color.Transparent
                ),
                center = Offset(cx - radius * 0.14f, cy - radius * 0.16f),
                radius = radius * 0.78f
            ),
            radius = radius * 0.74f,
            center = Offset(cx, cy)
        )

        val projectedNodes = nodes.mapIndexed { idx, v -> project(v, idx) }

        // Draw 3D geodesic edges depth-aware
        edges.forEach { (i, j) ->
            val a = projectedNodes[i]
            val b = projectedNodes[j]
            val avgDepth = ((a.sz + b.sz) * 0.5f + 1.2f) / 2.4f
            val alpha = avgDepth.coerceIn(0.12f, 0.78f)
            val edgeColor = if ((i + j) % 2 == 0) CyanAccent else DeepPurple
            drawLine(
                color = edgeColor.copy(alpha = alpha),
                start = Offset(a.sx, a.sy),
                end = Offset(b.sx, b.sy),
                strokeWidth = (1.1f + alpha * 1.4f)
            )
        }

        // Draw back-to-front orbital rings & glowing satellite nodes
        val projectedRingA = ringA.mapIndexed { idx, v -> project(v, idx, extraYaw = autoYaw * 0.4f) }
        for (k in projectedRingA.indices) {
            val a = projectedRingA[k]
            val b = projectedRingA[(k + 1) % projectedRingA.size]
            val alpha = (((a.sz + b.sz) * 0.5f + 1.3f) / 2.6f).coerceIn(0.14f, 0.85f)
            drawLine(
                color = CyanAccent.copy(alpha = alpha * 0.75f),
                start = Offset(a.sx, a.sy),
                end = Offset(b.sx, b.sy),
                strokeWidth = 1.6f * alpha + 0.5f
            )
        }

        val projectedRingB = ringB.mapIndexed { idx, v -> project(v, idx, extraYaw = -autoYaw * 0.65f) }
        for (k in projectedRingB.indices) {
            val a = projectedRingB[k]
            val b = projectedRingB[(k + 1) % projectedRingB.size]
            val alpha = (((a.sz + b.sz) * 0.5f + 1.3f) / 2.6f).coerceIn(0.12f, 0.75f)
            drawLine(
                color = ElectricBlue.copy(alpha = alpha * 0.7f),
                start = Offset(a.sx, a.sy),
                end = Offset(b.sx, b.sy),
                strokeWidth = 1.4f * alpha + 0.5f
            )
        }

        // Orbiting bright quantum beacons
        val beaconA = projectedRingA.first()
        val beaconB = projectedRingB[projectedRingB.size / 2]
        listOf(beaconA to CyanAccent, beaconB to Color(0xFFA78BFA)).forEach { (node, color) ->
            drawCircle(
                color = color.copy(alpha = 0.45f),
                radius = 5.5f * node.scale,
                center = Offset(node.sx, node.sy)
            )
            drawCircle(
                color = Color.White,
                radius = 2.6f * node.scale,
                center = Offset(node.sx, node.sy)
            )
        }

        // Depth-sorted sphere vertices
        projectedNodes.sortedBy { it.sz }.forEach { node ->
            val depthAlpha = ((node.sz + 1.1f) / 2.2f).coerceIn(0.25f, 1f)
            val nodeColor = when (node.idx % 3) {
                0 -> CyanAccent
                1 -> ElectricBlue
                else -> Color(0xFFC4B5FD)
            }
            drawCircle(
                color = nodeColor.copy(alpha = depthAlpha),
                radius = (2.1f + depthAlpha * 2.1f) * node.scale,
                center = Offset(node.sx, node.sy)
            )
        }
    }
}

/**
 * Live perspective 3D horizon & ambient aurora grid background.
 */
@Composable
fun LiveCyberHorizonBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val infinite = rememberInfiniteTransition(label = "cyber_grid")
    val gridPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "grid_phase"
    )

    val bgColor = MaterialTheme.colorScheme.background
    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.14f else 0.08f)
    val cyanGlow = CyanAccent.copy(alpha = if (isDark) 0.12f else 0.07f)
    val gridColor = (if (isDark) CyanAccent else ElectricBlue).copy(alpha = if (isDark) 0.08f else 0.055f)

    Box(modifier = modifier.background(bgColor)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top-right neural aurora
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(cyanGlow, Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.10f),
                    radius = size.maxDimension * 0.45f
                ),
                radius = size.maxDimension * 0.45f,
                center = Offset(size.width * 0.88f, size.height * 0.10f)
            )
            // Bottom-left violet aurora
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryGlow, Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.85f),
                    radius = size.maxDimension * 0.5f
                ),
                radius = size.maxDimension * 0.5f,
                center = Offset(size.width * 0.12f, size.height * 0.85f)
            )

            // Subtle 3D perspective horizon grid at lower third
            val horizonY = size.height * 0.62f
            val vpX = size.width * 0.5f
            val rays = 8
            for (i in -rays..rays) {
                val endX = vpX + i * (size.width * 0.22f)
                drawLine(
                    color = gridColor,
                    start = Offset(vpX, horizonY),
                    end = Offset(endX, size.height),
                    strokeWidth = 1f
                )
            }
            val lines = 6
            for (k in 0 until lines) {
                val t = ((k + gridPhase) / lines.toFloat())
                val easeT = t * t
                val y = horizonY + easeT * (size.height - horizonY)
                drawLine(
                    color = gridColor.copy(alpha = gridColor.alpha * (0.3f + 0.7f * easeT)),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
            }
        }
        content()
    }
}

/**
 * Tactile glassmorphic card with subtle 3D perspective press & neon gradient border.
 */
@Composable
fun Futuristic3DTiltCard(
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "card_scale"
    )
    val tiltX by animateFloatAsState(
        targetValue = if (pressed) 4.5f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "card_tilt"
    )
    val density = LocalDensity.current.density
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val cardModifier = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            rotationX = tiltX
            cameraDistance = 12f * density
        }
        .let { m ->
            if (onClick != null) {
                m.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
            } else m
        }

    Surface(
        modifier = cardModifier,
        shape = RoundedCornerShape(cornerRadius),
        color = if (isDark) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        tonalElevation = if (isDark) 4.dp else 2.dp,
        shadowElevation = if (isDark) 6.dp else 3.dp,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    accentColor.copy(alpha = if (isDark) 0.52f else 0.34f),
                    CyanAccent.copy(alpha = if (isDark) 0.30f else 0.20f),
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
            )
        )
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    listOf(
                        accentColor.copy(alpha = if (isDark) 0.08f else 0.045f),
                        Color.Transparent
                    )
                )
            )
        ) {
            content()
        }
    }
}

@Composable
fun FuturisticHudBadge(
    text: String,
    icon: ImageVector,
    accentColor: Color = CyanAccent,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            )
        }
    }
}
