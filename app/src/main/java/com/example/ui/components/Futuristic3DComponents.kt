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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraJade
import com.example.ui.theme.CelestialAzure
import com.example.ui.theme.DiamondGoldBright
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
 * Supports continuous orbital rotation, reactive pulse mode, and finger-drag 3D inspection.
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
            animation = tween(durationMillis = if (isActivePulse) 6500 else 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_yaw"
    )
    val pulseScale by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = if (isActivePulse) 1.10f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActivePulse) 850 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    var userYaw by remember { mutableFloatStateOf(0f) }
    var userPitch by remember { mutableFloatStateOf(0.28f) }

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

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AuroraCyan.copy(alpha = if (isActivePulse) 0.48f else 0.30f),
                    CelestialAzure.copy(alpha = 0.24f),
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

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.92f),
                    AuroraCyan.copy(alpha = 0.74f),
                    AuroraJade.copy(alpha = 0.50f),
                    Color.Transparent
                ),
                center = Offset(cx - radius * 0.14f, cy - radius * 0.16f),
                radius = radius * 0.78f
            ),
            radius = radius * 0.74f,
            center = Offset(cx, cy)
        )

        val projectedNodes = nodes.mapIndexed { idx, v -> project(v, idx) }

        edges.forEach { (i, j) ->
            val a = projectedNodes[i]
            val b = projectedNodes[j]
            val avgDepth = ((a.sz + b.sz) * 0.5f + 1.2f) / 2.4f
            val alpha = avgDepth.coerceIn(0.12f, 0.80f)
            val edgeColor = if ((i + j) % 2 == 0) AuroraCyan else CelestialAzure
            drawLine(
                color = edgeColor.copy(alpha = alpha),
                start = Offset(a.sx, a.sy),
                end = Offset(b.sx, b.sy),
                strokeWidth = (1.1f + alpha * 1.4f)
            )
        }

        val projectedRingA = ringA.mapIndexed { idx, v -> project(v, idx, extraYaw = autoYaw * 0.4f) }
        for (k in projectedRingA.indices) {
            val a = projectedRingA[k]
            val b = projectedRingA[(k + 1) % projectedRingA.size]
            val alpha = (((a.sz + b.sz) * 0.5f + 1.3f) / 2.6f).coerceIn(0.14f, 0.85f)
            drawLine(
                color = AuroraCyan.copy(alpha = alpha * 0.78f),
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
                color = CelestialAzure.copy(alpha = alpha * 0.72f),
                start = Offset(a.sx, a.sy),
                end = Offset(b.sx, b.sy),
                strokeWidth = 1.4f * alpha + 0.5f
            )
        }

        val beaconA = projectedRingA.first()
        val beaconB = projectedRingB[projectedRingB.size / 2]
        listOf(beaconA to AuroraCyan, beaconB to DiamondGoldBright).forEach { (node, color) ->
            drawCircle(
                color = color.copy(alpha = 0.48f),
                radius = 5.5f * node.scale,
                center = Offset(node.sx, node.sy)
            )
            drawCircle(
                color = Color.White,
                radius = 2.6f * node.scale,
                center = Offset(node.sx, node.sy)
            )
        }

        projectedNodes.sortedBy { it.sz }.forEach { node ->
            val depthAlpha = ((node.sz + 1.1f) / 2.2f).coerceIn(0.25f, 1f)
            val nodeColor = when (node.idx % 3) {
                0 -> AuroraCyan
                1 -> CelestialAzure
                else -> DiamondGoldBright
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
 * Lightweight 3D animated holographic icon projector for EVERY module & tool option.
 * Draws a live rotating 3D wireframe octahedron + orbital ring behind a crisp M3 icon.
 */
@Composable
fun Hologram3DModuleIcon(
    icon: ImageVector,
    accentColor: Color,
    phaseSeed: Float = 0f,
    size: Dp = 50.dp,
    iconSize: Dp = 22.dp
) {
    val infinite = rememberInfiniteTransition(label = "holo_icon_3d")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "holo_yaw"
    )
    val bob by infinite.animateFloat(
        initialValue = -1.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "holo_bob"
    )

    val octahedron = remember {
        val verts = listOf(
            Vec3(0f, -1.05f, 0f),
            Vec3(1f, 0f, 0f),
            Vec3(0f, 0f, 1f),
            Vec3(-1f, 0f, 0f),
            Vec3(0f, 0f, -1f),
            Vec3(0f, 1.05f, 0f)
        )
        val edges = listOf(
            0 to 1, 0 to 2, 0 to 3, 0 to 4,
            5 to 1, 5 to 2, 5 to 3, 5 to 4,
            1 to 2, 2 to 3, 3 to 4, 4 to 1
        )
        verts to edges
    }
    val (verts, edges) = octahedron

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f + bob
            val r = this.size.minDimension * 0.36f
            val yaw = angle + phaseSeed
            val pitch = 0.42f
            val cY = cos(yaw)
            val sY = sin(yaw)
            val cP = cos(pitch)
            val sP = sin(pitch)
            val fov = 3.2f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.34f),
                        AuroraCyan.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = this.size.minDimension * 0.50f
                ),
                radius = this.size.minDimension * 0.50f,
                center = Offset(cx, cy)
            )

            val projected = verts.map { v ->
                val rx = v.x * cY - v.z * sY
                val rz1 = v.x * sY + v.z * cY
                val ry = v.y * cP - rz1 * sP
                val rz = v.y * sin(pitch) + rz1 * cP
                val p = fov / (fov - rz).coerceAtLeast(0.9f)
                Triple(cx + rx * r * p, cy + ry * r * p, rz)
            }

            edges.forEach { (i, j) ->
                val a = projected[i]
                val b = projected[j]
                val depth = ((a.third + b.third) * 0.5f + 1.1f) / 2.2f
                drawLine(
                    color = accentColor.copy(alpha = depth.coerceIn(0.18f, 0.78f)),
                    start = Offset(a.first, a.second),
                    end = Offset(b.first, b.second),
                    strokeWidth = 1.4f
                )
            }

            // Orbiting tilted hologram ring
            val ringSteps = 18
            val ringPoints = List(ringSteps) { k ->
                val a = (2f * PI.toFloat() * k) / ringSteps + yaw * 0.8f
                val vx = cos(a) * 1.18f
                val vz = sin(a) * 1.18f
                val vy = sin(a) * 0.25f
                val p = fov / (fov - vz).coerceAtLeast(0.9f)
                Offset(cx + vx * r * p, cy + vy * r * p)
            }
            for (k in ringPoints.indices) {
                val p1 = ringPoints[k]
                val p2 = ringPoints[(k + 1) % ringPoints.size]
                drawLine(
                    color = AuroraCyan.copy(alpha = 0.42f),
                    start = p1,
                    end = p2,
                    strokeWidth = 1.2f
                )
            }
        }

        Box(
            modifier = Modifier
                .size(size * 0.62f)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            accentColor.copy(alpha = 0.24f),
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.80f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Nexora live animated horizon grid + 3D drifting hologram stars + subtle HUD radar arcs.
 */
@Composable
fun LiveCyberHorizonBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val infinite = rememberInfiniteTransition(label = "cyber_aurora_bg")
    val gridPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "grid_phase"
    )
    val radarSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_spin"
    )

    val starSeeds = remember {
        List(22) { idx ->
            val fx = ((idx * 37 + 13) % 100) / 100f
            val fy = ((idx * 53 + 7) % 100) / 100f
            val speed = 0.4f + ((idx * 17) % 10) / 14f
            Triple(fx, fy, speed)
        }
    }

    val bgColor = MaterialTheme.colorScheme.background
    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.08f)
    val cyanGlow = AuroraCyan.copy(alpha = if (isDark) 0.14f else 0.07f)
    val gridColor = (if (isDark) AuroraCyan else CelestialAzure).copy(alpha = if (isDark) 0.10f else 0.055f)

    Box(modifier = modifier.background(bgColor)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top-right neural aurora
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(cyanGlow, Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.10f),
                    radius = size.maxDimension * 0.48f
                ),
                radius = size.maxDimension * 0.48f,
                center = Offset(size.width * 0.88f, size.height * 0.10f)
            )
            // Bottom-left sapphire aurora
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryGlow, Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.85f),
                    radius = size.maxDimension * 0.52f
                ),
                radius = size.maxDimension * 0.52f,
                center = Offset(size.width * 0.12f, size.height * 0.85f)
            )

            // Rotating HUD holographic radar arc in upper canvas
            val hudCenter = Offset(size.width * 0.84f, size.height * 0.16f)
            val hudR = size.minDimension * 0.28f
            drawArc(
                color = AuroraCyan.copy(alpha = if (isDark) 0.09f else 0.05f),
                startAngle = radarSpin,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(hudCenter.x - hudR, hudCenter.y - hudR),
                size = androidx.compose.ui.geometry.Size(hudR * 2f, hudR * 2f),
                style = Stroke(width = 1.6f, cap = StrokeCap.Round)
            )
            drawArc(
                color = CelestialAzure.copy(alpha = if (isDark) 0.10f else 0.05f),
                startAngle = -radarSpin * 1.3f,
                sweepAngle = 80f,
                useCenter = false,
                topLeft = Offset(hudCenter.x - hudR * 0.72f, hudCenter.y - hudR * 0.72f),
                size = androidx.compose.ui.geometry.Size(hudR * 1.44f, hudR * 1.44f),
                style = Stroke(width = 1.4f, cap = StrokeCap.Round)
            )

            // Drifting 3D cyber-starfield particles
            starSeeds.forEachIndexed { idx, (fx, fy, speed) ->
                val yNorm = (fy + (1f - gridPhase * speed * 0.35f) + 1f) % 1f
                val sx = size.width * fx
                val sy = size.height * yNorm
                val r = 1.2f + (idx % 3) * 0.8f
                val alpha = (if (isDark) 0.34f else 0.18f) * (0.4f + 0.6f * speed)
                drawCircle(
                    color = (if (idx % 2 == 0) AuroraCyan else CelestialAzure).copy(alpha = alpha),
                    radius = r,
                    center = Offset(sx, sy)
                )
            }

            // 3D perspective horizon grid
            val horizonY = size.height * 0.58f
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
            val lines = 7
            for (k in 0 until lines) {
                val t = ((k + gridPhase) / lines.toFloat())
                val easeT = t * t
                val y = horizonY + easeT * (size.height - horizonY)
                drawLine(
                    color = gridColor.copy(alpha = gridColor.alpha * (0.28f + 0.72f * easeT)),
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
 * Tactile Nexora glassmorphic card with 3D perspective press tilt & animated holographic border sheen.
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
        targetValue = if (pressed) 0.968f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "card_scale"
    )
    val tiltX by animateFloatAsState(
        targetValue = if (pressed) 5.5f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 400f),
        label = "card_tilt"
    )
    val infinite = rememberInfiniteTransition(label = "card_holo_sheen")
    val sheenAlpha by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.62f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sheen_alpha"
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
            MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
        },
        tonalElevation = if (isDark) 4.dp else 2.dp,
        shadowElevation = if (isDark) 8.dp else 3.dp,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    accentColor.copy(alpha = if (isDark) sheenAlpha else 0.36f),
                    AuroraCyan.copy(alpha = if (isDark) 0.38f else 0.22f),
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
            )
        )
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    listOf(
                        accentColor.copy(alpha = if (isDark) 0.10f else 0.045f),
                        Color.Transparent
                    )
                )
            )
        ) {
            content()
        }
    }
}

/**
 * Clean 3D Hologram Banner with simple human-readable guidance for every tool screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Hologram3DHeaderBanner(
    badge: String,
    title: String,
    subtitle: String,
    accentColor: Color = AuroraCyan,
    steps: List<String> = emptyList(),
    isActive: Boolean = false,
    orbSize: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    Futuristic3DTiltCard(
        accentColor = accentColor,
        cornerRadius = 22.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Live3DNeuralOrb(
                    orbSize = orbSize,
                    isActivePulse = isActive,
                    interactive = true
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (steps.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    steps.forEachIndexed { idx, step ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FuturisticHudBadge(
    text: String,
    icon: ImageVector,
    accentColor: Color = AuroraCyan,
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

/**
 * Interactive 3D faceted spinning Diamond jewel for token balance, 72h chest, coupons & rewards.
 */
@Composable
fun Live3DDiamondIcon(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    primaryColor: Color = AuroraCyan,
    highlightColor: Color = DiamondGoldBright
) {
    val infinite = rememberInfiniteTransition(label = "diamond_3d")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "diamond_spin"
    )
    val floatBob by infinite.animateFloat(
        initialValue = -1.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "diamond_bob"
    )

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f + floatBob
        val rx = this.size.minDimension * 0.40f
        val ry = this.size.minDimension * 0.44f

        // Outer ambient jewel aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = 0.36f),
                    highlightColor.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = this.size.minDimension * 0.52f
            ),
            radius = this.size.minDimension * 0.52f,
            center = Offset(cx, cy)
        )

        val girdleY = cy - ry * 0.14f
        val crownTopY = cy - ry * 0.80f
        val tipY = cy + ry * 0.92f

        val phase = sin(spin) * 0.24f
        val leftX = cx - rx
        val rightX = cx + rx
        val topLeftX = cx - rx * (0.58f - phase * 0.25f)
        val topRightX = cx + rx * (0.58f + phase * 0.25f)
        val midX = cx + rx * phase

        // Faceted body fill
        val bodyPath = androidx.compose.ui.graphics.Path().apply {
            moveTo(topLeftX, crownTopY)
            lineTo(topRightX, crownTopY)
            lineTo(rightX, girdleY)
            lineTo(cx, tipY)
            lineTo(leftX, girdleY)
            close()
        }
        drawPath(
            path = bodyPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.94f),
                    primaryColor,
                    highlightColor.copy(alpha = 0.85f)
                ),
                start = Offset(leftX, crownTopY),
                end = Offset(rightX, tipY)
            )
        )

        // Internal 3D crystal facet edges
        val facetColor = Color.White.copy(alpha = 0.88f)
        drawLine(facetColor, Offset(leftX, girdleY), Offset(rightX, girdleY), strokeWidth = 1.4f)
        drawLine(facetColor, Offset(topLeftX, crownTopY), Offset(midX, girdleY), strokeWidth = 1.2f)
        drawLine(facetColor, Offset(topRightX, crownTopY), Offset(midX, girdleY), strokeWidth = 1.2f)
        drawLine(facetColor, Offset(midX, girdleY), Offset(cx, tipY), strokeWidth = 1.3f)
        drawLine(facetColor.copy(alpha = 0.7f), Offset(topLeftX, crownTopY), Offset(leftX, girdleY), strokeWidth = 1.1f)
        drawLine(facetColor.copy(alpha = 0.7f), Offset(topRightX, crownTopY), Offset(rightX, girdleY), strokeWidth = 1.1f)

        // Sparkling glint dot
        val glintAlpha = ((cos(spin * 2f) + 1f) * 0.5f).coerceIn(0.25f, 1f)
        drawCircle(
            color = Color.White.copy(alpha = glintAlpha),
            radius = this.size.minDimension * 0.08f,
            center = Offset(topRightX * 0.85f + cx * 0.15f, crownTopY + ry * 0.18f)
        )
    }
}

