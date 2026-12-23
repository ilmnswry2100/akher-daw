package com.example.game.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.game.CrystalBurstEvent
import com.example.game.Strings
import com.example.game.engine.BeamColor
import com.example.game.engine.Direction
import com.example.game.engine.LevelData
import com.example.game.engine.LevelObject
import com.example.game.engine.ObjectType
import com.example.game.engine.Orientation
import com.example.game.engine.SimulationResult
import com.example.ui.theme.BeamBlue
import com.example.ui.theme.BeamBlueGlow
import com.example.ui.theme.BeamGreen
import com.example.ui.theme.BeamGreenGlow
import com.example.ui.theme.BeamRed
import com.example.ui.theme.BeamRedGlow
import com.example.ui.theme.BeamWhite
import com.example.ui.theme.BeamWhiteGlow
import com.example.ui.theme.FixedFrameBorder
import com.example.ui.theme.FixedFrameColor
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GridLine
import com.example.ui.theme.LockedHintGold
import com.example.ui.theme.NightBg
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.PortalColorA
import com.example.ui.theme.PortalColorB
import com.example.ui.theme.PortalColorC
import com.example.ui.theme.RotatableFrameBorder
import com.example.ui.theme.RotatableFrameColor
import com.example.ui.theme.WallFill
import com.example.ui.theme.WallStroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Canvas/Vector board renderer.
 * Always locked to LTR so x grows left-to-right regardless of Arabic RTL UI.
 */
@Composable
fun BoardCanvas(
    level: LevelData,
    stateMask: Int,
    simulation: SimulationResult?,
    lockedObjectIndices: Set<Int>,
    burstEvents: List<CrystalBurstEvent>,
    reducedMotion: Boolean,
    showTutorialFinger: Boolean,
    onCellTap: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Animate each rotatable mirror/splitter angle smoothly over 150ms
    val rotIndices = level.rotatableIndices
    val angleMap = mutableMapOf<Int, Float>()
    rotIndices.forEachIndexed { bit, objIdx ->
        val orient = if ((stateMask and (1 shl bit)) != 0) Orientation.BACKSLASH else Orientation.SLASH
        val targetDeg = if (orient == Orientation.SLASH) -45f else 45f
        val animatedDeg by animateFloatAsState(
            targetValue = targetDeg,
            animationSpec = if (reducedMotion) tween(0) else tween(150, easing = FastOutSlowInEasing),
            label = "rot_$objIdx",
        )
        angleMap[objIdx] = animatedDeg
    }

    // Track burst animation progress per event id
    val burstProgress = remember { mutableStateMapOf<Long, Animatable<Float, *>>() }
    burstEvents.forEach { ev ->
        val anim = burstProgress.getOrPut(ev.id) { Animatable(0f) }
        LaunchedEffect(ev.id) {
            anim.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(burstEvents) {
        val activeIds = burstEvents.map { it.id }.toSet()
        burstProgress.keys.toList().filter { it !in activeIds }.forEach { burstProgress.remove(it) }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "board_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse",
    )
    val fingerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "finger",
    )
    val effectivePulse = if (reducedMotion) 0.5f else pulse

    // First rotatable object index for L1 tutorial finger hint
    val tutorialTargetObj = if (showTutorialFinger) {
        level.rotatableIndices.firstOrNull()?.let { level.objects[it] }
    } else null

    val shape = RoundedCornerShape(18.dp)

    // Strictly enforce LTR on the board itself so x grows left-to-right!
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .aspectRatio(1f)
                .clip(shape)
                .background(NightBg)
                .border(1.5.dp, PanelBorder, shape)
                .testTag("game_board_canvas")
                .semantics { contentDescription = Strings.CD_BOARD }
                .pointerInput(level.id, level.size) {
                    detectTapGestures { offset ->
                        val cellPx = size.width.toFloat() / level.size
                        val cx = (offset.x / cellPx).toInt().coerceIn(0, level.size - 1)
                        val cy = (offset.y / cellPx).toInt().coerceIn(0, level.size - 1)
                        onCellTap(cx, cy)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val n = level.size
                val cell = size.width / n
                val pad = cell * 0.08f

                // 1. Subtle radial ambient backdrop
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF121A3D), NightBg),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.width * 0.72f,
                    )
                )

                // 2. Grid lines (#1E2748)
                val gridStroke = 1.2.dp.toPx()
                for (i in 1 until n) {
                    val p = i * cell
                    drawLine(GridLine, Offset(p, 0f), Offset(p, size.height), strokeWidth = gridStroke)
                    drawLine(GridLine, Offset(0f, p), Offset(size.width, p), strokeWidth = gridStroke)
                }

                // 3. Draw object back-frames (under beams for clean optics)
                level.objects.forEachIndexed { idx, obj ->
                    val cx = (obj.x + 0.5f) * cell
                    val cy = (obj.y + 0.5f) * cell
                    val center = Offset(cx, cy)
                    val isLocked = idx in lockedObjectIndices

                    when (obj.type) {
                        ObjectType.WALL -> drawWall(center, cell - pad * 1.4f)
                        ObjectType.PORTAL -> drawPortalBase(
                            center = center,
                            cellSize = cell,
                            pairId = obj.pairId ?: "A",
                            active = obj.pairId in (simulation?.activePortalPairs ?: emptySet()),
                            pulse = effectivePulse,
                        )
                        ObjectType.MIRROR, ObjectType.SPLITTER -> drawOpticFrame(
                            center = center,
                            boxSize = cell - pad * 2.1f,
                            fixed = obj.fixed,
                            locked = isLocked,
                        )
                        ObjectType.FILTER -> drawFilterBase(center, cell, obj.color ?: BeamColor.WHITE)
                        ObjectType.CRYSTAL -> {
                            val isLit = idx in (simulation?.litCrystalIndices ?: emptySet())
                            if (isLit) {
                                val (_, glow) = beamPalette(obj.color ?: BeamColor.WHITE)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(glow.copy(alpha = 0.45f), Color.Transparent),
                                        center = center,
                                        radius = cell * 0.68f,
                                    ),
                                    radius = cell * 0.68f,
                                    center = center,
                                )
                            }
                        }
                        ObjectType.SOURCE -> Unit
                    }
                }

                // 4. Multi-pass glowing light beams
                simulation?.segments?.forEach { seg ->
                    val start = Offset((seg.fromX + 0.5f) * cell, (seg.fromY + 0.5f) * cell)
                    val end = Offset((seg.toX + 0.5f) * cell, (seg.toY + 0.5f) * cell)
                    val (coreColor, glowColor) = beamPalette(seg.color)
                    val breathe = 1f + 0.08f * sin(effectivePulse * 2f * PI.toFloat())

                    // Outer soft bloom
                    drawLine(
                        color = glowColor.copy(alpha = 0.22f),
                        start = start,
                        end = end,
                        strokeWidth = cell * 0.26f * breathe,
                        cap = StrokeCap.Round,
                    )
                    // Mid halo
                    drawLine(
                        color = glowColor.copy(alpha = 0.55f),
                        start = start,
                        end = end,
                        strokeWidth = cell * 0.11f,
                        cap = StrokeCap.Round,
                    )
                    // Crisp bright core
                    drawLine(
                        color = coreColor,
                        start = start,
                        end = end,
                        strokeWidth = cell * 0.048f,
                        cap = StrokeCap.Round,
                    )
                }

                // 5. Draw foreground optics (mirrors, splitters, sources, filters, crystals)
                level.objects.forEachIndexed { idx, obj ->
                    val center = Offset((obj.x + 0.5f) * cell, (obj.y + 0.5f) * cell)
                    val isLocked = idx in lockedObjectIndices

                    when (obj.type) {
                        ObjectType.SOURCE -> drawSource(center, cell, obj.direction ?: Direction.RIGHT, effectivePulse)
                        ObjectType.MIRROR -> {
                            val deg = angleMap[idx] ?: if (obj.orientation == Orientation.BACKSLASH) 45f else -45f
                            drawMirrorBlade(center, cell, deg, obj.fixed, isLocked)
                        }
                        ObjectType.SPLITTER -> {
                            val deg = angleMap[idx] ?: if (obj.orientation == Orientation.BACKSLASH) 45f else -45f
                            drawSplitterBlade(center, cell, deg, obj.fixed, isLocked)
                        }
                        ObjectType.FILTER -> drawFilterShape(center, cell, obj.color ?: BeamColor.WHITE)
                        ObjectType.CRYSTAL -> {
                            val isLit = idx in (simulation?.litCrystalIndices ?: emptySet())
                            drawCrystal(center, cell, obj.color ?: BeamColor.WHITE, isLit, effectivePulse)
                        }
                        ObjectType.WALL, ObjectType.PORTAL -> Unit
                    }

                    // Small gold padlock dot indicator for hint-locked objects
                    if (isLocked) {
                        val badgeCenter = Offset(center.x + cell * 0.30f, center.y - cell * 0.30f)
                        drawCircle(NightBg, radius = cell * 0.11f, center = badgeCenter)
                        drawCircle(LockedHintGold, radius = cell * 0.085f, center = badgeCenter)
                    }
                }

                // 6. Crystal lit particle bursts
                burstEvents.forEach { ev ->
                    val t = burstProgress[ev.id]?.value ?: return@forEach
                    if (t >= 1f) return@forEach
                    val center = Offset((ev.x + 0.5f) * cell, (ev.y + 0.5f) * cell)
                    val (core, glow) = beamPalette(ev.color)
                    val ringRadius = cell * (0.28f + t * 0.65f)
                    drawCircle(
                        color = glow.copy(alpha = (1f - t) * 0.65f),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = (1f - t) * cell * 0.08f),
                    )
                    val count = 10
                    for (i in 0 until count) {
                        val a = (2.0 * PI * i / count) + (t * 0.5)
                        val r = cell * (0.18f + t * 0.62f)
                        val p = Offset(
                            center.x + (cos(a) * r).toFloat(),
                            center.y + (sin(a) * r).toFloat(),
                        )
                        drawCircle(
                            color = (if (i % 2 == 0) core else glow).copy(alpha = 1f - t),
                            radius = cell * 0.045f * (1f - t * 0.5f),
                            center = p,
                        )
                    }
                }

                // 7. Animated finger hint on first level of each world
                if (tutorialTargetObj != null && !reducedMotion) {
                    val target = Offset(
                        (tutorialTargetObj.x + 0.5f) * cell,
                        (tutorialTargetObj.y + 0.5f) * cell,
                    )
                    val rippleR = cell * (0.34f + fingerPhase * 0.22f)
                    drawCircle(
                        color = GoldAccent.copy(alpha = (1f - fingerPhase) * 0.7f),
                        radius = rippleR,
                        center = target,
                        style = Stroke(width = 2.5.dp.toPx()),
                    )
                    // Minimal geometric tap pointer triangle/circle
                    val tipOffset = Offset(target.x + cell * 0.14f, target.y + cell * (0.20f + (1f - fingerPhase) * 0.12f))
                    drawCircle(Color.Black.copy(alpha = 0.45f), radius = cell * 0.14f, center = tipOffset + Offset(1f, 2f))
                    drawCircle(GoldAccent, radius = cell * 0.13f, center = tipOffset)
                    drawCircle(BeamWhite, radius = cell * 0.06f, center = tipOffset)
                }
            }
        }
    }
}

private fun beamPalette(color: BeamColor): Pair<Color, Color> = when (color) {
    BeamColor.WHITE -> BeamWhite to BeamWhiteGlow
    BeamColor.RED -> BeamRed to BeamRedGlow
    BeamColor.BLUE -> BeamBlue to BeamBlueGlow
    BeamColor.GREEN -> BeamGreen to BeamGreenGlow
}

private fun portalColor(pairId: String): Color = when (pairId.uppercase()) {
    "A" -> PortalColorA
    "B" -> PortalColorB
    else -> PortalColorC
}

private fun DrawScope.drawWall(center: Offset, boxSize: Float) {
    val topLeft = Offset(center.x - boxSize / 2f, center.y - boxSize / 2f)
    val cr = CornerRadius(boxSize * 0.16f)
    drawRoundRect(
        color = WallFill,
        topLeft = topLeft,
        size = Size(boxSize, boxSize),
        cornerRadius = cr,
    )
    drawRoundRect(
        color = WallStroke,
        topLeft = topLeft,
        size = Size(boxSize, boxSize),
        cornerRadius = cr,
        style = Stroke(width = 1.6.dp.toPx()),
    )
    // Subtle architectural masonry crosshatch
    val inset = boxSize * 0.22f
    drawLine(
        WallStroke.copy(alpha = 0.55f),
        Offset(center.x - inset, center.y - inset * 0.35f),
        Offset(center.x + inset, center.y - inset * 0.35f),
        strokeWidth = 1.2.dp.toPx(),
    )
    drawLine(
        WallStroke.copy(alpha = 0.55f),
        Offset(center.x - inset, center.y + inset * 0.35f),
        Offset(center.x + inset, center.y + inset * 0.35f),
        strokeWidth = 1.2.dp.toPx(),
    )
}

private fun DrawScope.drawOpticFrame(
    center: Offset,
    boxSize: Float,
    fixed: Boolean,
    locked: Boolean,
) {
    val half = boxSize / 2f
    val topLeft = Offset(center.x - half, center.y - half)
    val cr = CornerRadius(boxSize * 0.18f)

    if (fixed) {
        // Distinct bolted metallic frame for fixed objects
        drawRoundRect(
            color = FixedFrameColor.copy(alpha = 0.55f),
            topLeft = topLeft,
            size = Size(boxSize, boxSize),
            cornerRadius = cr,
        )
        drawRoundRect(
            color = FixedFrameBorder,
            topLeft = topLeft,
            size = Size(boxSize, boxSize),
            cornerRadius = cr,
            style = Stroke(width = 2.2.dp.toPx()),
        )
        // Four corner rivets / bolts
        val boltInset = boxSize * 0.16f
        val boltR = boxSize * 0.055f
        val corners = listOf(
            Offset(topLeft.x + boltInset, topLeft.y + boltInset),
            Offset(topLeft.x + boxSize - boltInset, topLeft.y + boltInset),
            Offset(topLeft.x + boltInset, topLeft.y + boxSize - boltInset),
            Offset(topLeft.x + boxSize - boltInset, topLeft.y + boxSize - boltInset),
        )
        corners.forEach { c ->
            drawCircle(Color(0xFF1A2238), radius = boltR * 1.25f, center = c)
            drawCircle(Color(0xFF94A3B8), radius = boltR, center = c)
        }
    } else {
        // Sleek glowing rotatable frame
        val borderColor = if (locked) LockedHintGold else RotatableFrameBorder
        drawRoundRect(
            color = RotatableFrameColor.copy(alpha = 0.45f),
            topLeft = topLeft,
            size = Size(boxSize, boxSize),
            cornerRadius = cr,
        )
        drawRoundRect(
            color = borderColor.copy(alpha = if (locked) 0.95f else 0.72f),
            topLeft = topLeft,
            size = Size(boxSize, boxSize),
            cornerRadius = cr,
            style = Stroke(width = if (locked) 2.2.dp.toPx() else 1.4.dp.toPx()),
        )
        // Small circular pivot ring hint
        if (!locked) {
            drawCircle(
                color = RotatableFrameBorder.copy(alpha = 0.25f),
                radius = boxSize * 0.34f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
        }
    }
}

private fun DrawScope.drawMirrorBlade(
    center: Offset,
    cell: Float,
    angleDeg: Float,
    fixed: Boolean,
    locked: Boolean,
) {
    val len = cell * 0.62f
    val thickness = cell * 0.13f
    rotate(degrees = angleDeg, pivot = center) {
        // Soft metallic drop shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(center.x - len / 2f, center.y - thickness / 2f + 2f),
            size = Size(len, thickness),
            cornerRadius = CornerRadius(thickness / 2f),
        )
        // Brushed mirror surface
        val gradient = if (fixed) {
            listOf(Color(0xFF64748B), Color(0xFF94A3B8), Color(0xFF475569))
        } else if (locked) {
            listOf(Color(0xFFF59E0B), Color(0xFFFFF4C2), Color(0xFFD97706))
        } else {
            listOf(Color(0xFF7DD3FC), Color(0xFFF8FAFC), Color(0xFF38BDF8))
        }
        drawRoundRect(
            brush = Brush.verticalGradient(gradient, startY = center.y - thickness / 2f, endY = center.y + thickness / 2f),
            topLeft = Offset(center.x - len / 2f, center.y - thickness / 2f),
            size = Size(len, thickness),
            cornerRadius = CornerRadius(thickness / 2f),
        )
    }
}

private fun DrawScope.drawSplitterBlade(
    center: Offset,
    cell: Float,
    angleDeg: Float,
    fixed: Boolean,
    locked: Boolean,
) {
    val len = cell * 0.64f
    val thickness = cell * 0.11f
    rotate(degrees = angleDeg, pivot = center) {
        // Hollow translucent prism glass blade clearly distinguishing splitters from solid mirrors
        val tint = when {
            locked -> LockedHintGold
            fixed -> Color(0xFF94A3B8)
            else -> Color(0xFFC4B5FD)
        }
        drawRoundRect(
            color = tint.copy(alpha = 0.25f),
            topLeft = Offset(center.x - len / 2f, center.y - thickness / 2f),
            size = Size(len, thickness),
            cornerRadius = CornerRadius(thickness / 2f),
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(center.x - len / 2f, center.y - thickness / 2f),
            size = Size(len, thickness),
            cornerRadius = CornerRadius(thickness / 2f),
            style = Stroke(width = 1.8.dp.toPx()),
        )
        // Center diamond node signifying beam division
        val d = cell * 0.085f
        val path = Path().apply {
            moveTo(center.x, center.y - d)
            lineTo(center.x + d, center.y)
            lineTo(center.x, center.y + d)
            lineTo(center.x - d, center.y)
            close()
        }
        drawPath(path, color = Color(0xFFF5F3FF))
    }
}

private fun DrawScope.drawSource(center: Offset, cell: Float, dir: Direction, pulse: Float) {
    val r = cell * 0.30f
    val glowR = cell * (0.44f + 0.05f * sin(pulse * 2f * PI.toFloat()))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(BeamWhiteGlow.copy(alpha = 0.55f), Color.Transparent),
            center = center,
            radius = glowR,
        ),
        radius = glowR,
        center = center,
    )
    // Lamp housing
    drawCircle(color = Color(0xFF233058), radius = r * 1.12f, center = center)
    drawCircle(color = GoldAccent, radius = r * 1.12f, center = center, style = Stroke(width = 2.dp.toPx()))
    // Glowing core
    drawCircle(color = BeamWhite, radius = r * 0.62f, center = center)
    // Directional emitter nozzle arrow
    val angle = when (dir) {
        Direction.RIGHT -> 0f
        Direction.DOWN -> 90f
        Direction.LEFT -> 180f
        Direction.UP -> 270f
    }
    rotate(degrees = angle, pivot = center) {
        val path = Path().apply {
            moveTo(center.x + r * 1.48f, center.y)
            lineTo(center.x + r * 0.72f, center.y - r * 0.48f)
            lineTo(center.x + r * 0.72f, center.y + r * 0.48f)
            close()
        }
        drawPath(path, color = BeamWhite)
    }
}

private fun DrawScope.drawFilterBase(center: Offset, cell: Float, color: BeamColor) {
    val (_, glow) = beamPalette(color)
    drawCircle(
        color = glow.copy(alpha = 0.16f),
        radius = cell * 0.38f,
        center = center,
    )
}

private fun DrawScope.drawFilterShape(center: Offset, cell: Float, color: BeamColor) {
    val (core, glow) = beamPalette(color)
    val r = cell * 0.30f
    val path = colorBlindShapePath(center, r, color)
    drawPath(path, color = glow.copy(alpha = 0.32f))
    drawPath(path, color = core, style = Stroke(width = 2.4.dp.toPx(), join = StrokeJoin.Round))
    // Inner aperture ring
    drawCircle(color = NightBg.copy(alpha = 0.45f), radius = r * 0.32f, center = center)
    drawCircle(color = core, radius = r * 0.32f, center = center, style = Stroke(width = 1.2.dp.toPx()))
}

private fun DrawScope.drawCrystal(
    center: Offset,
    cell: Float,
    color: BeamColor,
    isLit: Boolean,
    pulse: Float,
) {
    val (core, glow) = beamPalette(color)
    val scale = if (isLit) 1.06f + 0.05f * sin(pulse * 2f * PI.toFloat()) else 0.96f
    val r = cell * 0.31f * scale
    val path = colorBlindShapePath(center, r, color)

    if (isLit) {
        drawPath(path, color = core)
        drawPath(
            colorBlindShapePath(center, r * 0.56f, color),
            color = Color.White.copy(alpha = 0.85f),
        )
        drawPath(path, color = glow, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
    } else {
        drawPath(path, color = Color(0xFF151E3C))
        drawPath(path, color = core.copy(alpha = 0.72f), style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round))
        drawPath(colorBlindShapePath(center, r * 0.42f, color), color = core.copy(alpha = 0.25f))
    }
}

/**
 * Distinct geometric shape per color for color-blind accessibility (Section 8):
 * White = 4-point Star, Red = Diamond, Blue = Hexagon, Green = Triangle.
 */
private fun colorBlindShapePath(center: Offset, radius: Float, color: BeamColor): Path =
    Path().apply {
        when (color) {
            BeamColor.WHITE -> {
                // 4-point radiant star
                val inner = radius * 0.42f
                for (i in 0 until 8) {
                    val a = -PI / 2.0 + i * PI / 4.0
                    val rad = if (i % 2 == 0) radius * 1.12f else inner
                    val px = center.x + (cos(a) * rad).toFloat()
                    val py = center.y + (sin(a) * rad).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            BeamColor.RED -> {
                // Diamond
                moveTo(center.x, center.y - radius * 1.05f)
                lineTo(center.x + radius * 0.92f, center.y)
                lineTo(center.x, center.y + radius * 1.05f)
                lineTo(center.x - radius * 0.92f, center.y)
                close()
            }
            BeamColor.BLUE -> {
                // Hexagon
                for (i in 0 until 6) {
                    val a = -PI / 2.0 + i * PI / 3.0
                    val px = center.x + (cos(a) * radius).toFloat()
                    val py = center.y + (sin(a) * radius).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            BeamColor.GREEN -> {
                // Triangle
                for (i in 0 until 3) {
                    val a = -PI / 2.0 + i * 2.0 * PI / 3.0
                    val px = center.x + (cos(a) * radius * 1.1f).toFloat()
                    val py = center.y + (sin(a) * radius * 1.1f).toFloat() + radius * 0.1f
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
        }
    }

private fun DrawScope.drawPortalBase(
    center: Offset,
    cellSize: Float,
    pairId: String,
    active: Boolean,
    pulse: Float,
) {
    val pColor = portalColor(pairId)
    val outerR = cellSize * 0.34f
    val innerR = cellSize * 0.20f

    if (active) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(pColor.copy(alpha = 0.45f), Color.Transparent),
                center = center,
                radius = cellSize * 0.52f,
            ),
            radius = cellSize * 0.52f,
            center = center,
        )
    }

    drawCircle(color = Color(0xFF141836), radius = outerR, center = center)
    rotate(degrees = pulse * 360f, pivot = center) {
        drawCircle(
            color = pColor,
            radius = outerR,
            center = center,
            style = Stroke(width = 2.4.dp.toPx()),
        )
        // Two orbiting beacon dots distinguishing pair identity visually
        val dotCount = if (pairId.uppercase() == "B") 3 else 2
        for (i in 0 until dotCount) {
            val a = 2.0 * PI * i / dotCount
            drawCircle(
                color = Color.White,
                radius = cellSize * 0.045f,
                center = Offset(
                    center.x + (cos(a) * outerR).toFloat(),
                    center.y + (sin(a) * outerR).toFloat(),
                ),
            )
        }
    }
    drawCircle(
        color = pColor.copy(alpha = if (active) 0.9f else 0.45f),
        radius = innerR,
        center = center,
        style = Stroke(width = 1.6.dp.toPx()),
    )
}
