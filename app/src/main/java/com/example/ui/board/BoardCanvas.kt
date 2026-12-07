package com.example.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import com.example.board.ArrowPath
import com.example.board.LevelData
import com.example.ui.theme.BoardThemePalette
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HintBlue
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class ExitingPathAnim(
    val path: ArrowPath,
    val progress: Animatable<Float, *> = Animatable(0f)
)

@Composable
fun BoardCanvas(
    level: LevelData,
    activePaths: List<ArrowPath>,
    exitingPaths: Map<Int, ExitingPathAnim>,
    shakingPathId: Int?,
    shakingNonce: Int,
    hintPathId: Int?,
    gridVisible: Boolean,
    colorBlindMode: Boolean,
    lineThicknessScale: Float,
    theme: BoardThemePalette,
    resetCameraSignal: Int,
    onPathTapped: (ArrowPath) -> Unit,
    onUserZoomOrPan: () -> Unit,
    modifier: Modifier = Modifier
) {
    var zoom by remember(level.levelNumber) { mutableFloatStateOf(1f) }
    var panOffset by remember(level.levelNumber) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(resetCameraSignal) {
        if (resetCameraSignal > 0) {
            zoom = 1f
            panOffset = Offset.Zero
        }
    }

    // Animate exiting snakes smoothly
    exitingPaths.values.forEach { anim ->
        LaunchedEffect(anim.path.id) {
            if (anim.progress.value == 0f) {
                anim.progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutLinearInEasing)
                )
            }
        }
    }

    // Shake animation for blocked tap
    val shakeAnim = remember { Animatable(0f) }
    LaunchedEffect(shakingPathId, shakingNonce) {
        if (shakingPathId != null) {
            shakeAnim.snapTo(0f)
            shakeAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = LinearEasing)
            )
        }
    }

    // Hint pulse
    val infiniteTransition = rememberInfiniteTransition(label = "hintPulse")
    val hintPulse by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hintAlpha"
    )

    val currentActivePaths by rememberUpdatedState(activePaths)
    val currentOnPathTapped by rememberUpdatedState(onPathTapped)
    val currentOnZoomOrPan by rememberUpdatedState(onUserZoomOrPan)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(theme.boardBg)
            .testTag("puzzle_board_canvas")
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val paddingPx = with(density) { 24f * density.density }

        val availW = max(1f, widthPx - paddingPx * 2f)
        val availH = max(1f, heightPx - paddingPx * 2f)
        val baseCellSize = min(availW / max(1, level.width), availH / max(1, level.height))

        val boardPixelW = baseCellSize * level.width
        val boardPixelH = baseCellSize * level.height

        fun clampPan(raw: Offset, z: Float): Offset {
            val maxX = max(80f, (boardPixelW * z) * 0.48f)
            val maxY = max(80f, (boardPixelH * z) * 0.48f)
            return Offset(
                x = raw.x.coerceIn(-maxX, maxX),
                y = raw.y.coerceIn(-maxY, maxY)
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(level.levelNumber, baseCellSize, widthPx, heightPx) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val downPos = firstDown.position
                        var totalDrag = 0f
                        var wasMultiTouch = false
                        var lastPos = downPos

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                wasMultiTouch = true
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val centroid = event.calculateCentroid(useCurrent = false)
                                val newZoom = (zoom * zoomChange).coerceIn(0.75f, 3.6f)
                                val scaleRatio = newZoom / zoom
                                val center = Offset(widthPx / 2f, heightPx / 2f)
                                val adjustedPan = (panOffset + panChange) * scaleRatio +
                                    (centroid - center) * (1f - scaleRatio)
                                zoom = newZoom
                                panOffset = clampPan(adjustedPan, newZoom)
                                currentOnZoomOrPan()
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else if (pressed.size == 1) {
                                val change = pressed.first()
                                val delta = change.position - lastPos
                                lastPos = change.position
                                totalDrag += delta.getDistance()
                                if (totalDrag > touchSlop && !wasMultiTouch) {
                                    panOffset = clampPan(panOffset + delta, zoom)
                                    currentOnZoomOrPan()
                                    change.consume()
                                }
                            } else {
                                // All fingers lifted
                                if (!wasMultiTouch && totalDrag <= touchSlop) {
                                    val cellSize = baseCellSize * zoom
                                    val boardLeft = widthPx / 2f - (level.width * cellSize) / 2f + panOffset.x
                                    val boardTop = heightPx / 2f - (level.height * cellSize) / 2f + panOffset.y
                                    val gx = (downPos.x - boardLeft) / cellSize - 0.5f
                                    val gy = (downPos.y - boardTop) / cellSize - 0.5f
                                    val hit = findNearestPath(gx, gy, currentActivePaths, maxDist = 0.62f)
                                    if (hit != null) {
                                        currentOnPathTapped(hit)
                                    }
                                }
                                break
                            }
                        }
                    }
                }
        ) {
            val cellSize = baseCellSize * zoom
            val boardLeft = size.width / 2f - (level.width * cellSize) / 2f + panOffset.x
            val boardTop = size.height / 2f - (level.height * cellSize) / 2f + panOffset.y

            fun cellCenter(cx: Float, cy: Float): Offset = Offset(
                x = boardLeft + (cx + 0.5f) * cellSize,
                y = boardTop + (cy + 0.5f) * cellSize
            )

            // 1. Faint lattice dots
            if (gridVisible) {
                val dotRadius = (cellSize * 0.085f).coerceIn(1.8f, 5.5f)
                for (y in 0 until level.height) {
                    for (x in 0 until level.width) {
                        val inside = level.mask[y][x]
                        drawCircle(
                            color = if (inside) theme.dotColor else theme.dotColor.copy(alpha = 0.25f),
                            radius = if (inside) dotRadius else dotRadius * 0.65f,
                            center = cellCenter(x.toFloat(), y.toFloat())
                        )
                    }
                }
            }

            val baseStroke = (cellSize * 0.22f * lineThicknessScale).coerceIn(3f, 22f)

            // 2. Active paths
            for (path in activePaths) {
                val isShaking = path.id == shakingPathId && shakeAnim.value < 1f
                val isHinted = path.id == hintPathId
                val shakeOffset = if (isShaking) {
                    val wave = sin(shakeAnim.value * 3f * 2f * PI.toFloat()) * (1f - shakeAnim.value)
                    val amp = cellSize * 0.16f
                    Offset(
                        x = if (path.headDir.dx == 0) wave * amp else 0f,
                        y = if (path.headDir.dy == 0) wave * amp else 0f
                    )
                } else Offset.Zero

                val points = path.cells.map { cellCenter(it.x.toFloat(), it.y.toFloat()) + shakeOffset }

                if (isHinted) {
                    drawArrowPolyline(
                        points = points,
                        headDirAngle = angleFor(path.headDir.dx, path.headDir.dy),
                        color = HintBlue.copy(alpha = 0.35f + 0.45f * hintPulse),
                        strokeWidth = baseStroke * 2.15f,
                        cellSize = cellSize,
                        dashed = false
                    )
                }

                val strokeColor = when {
                    isShaking -> CoralError
                    isHinted -> HintBlue
                    else -> theme.pathColor
                }

                drawArrowPolyline(
                    points = points,
                    headDirAngle = angleFor(path.headDir.dx, path.headDir.dy),
                    color = strokeColor,
                    strokeWidth = baseStroke,
                    cellSize = cellSize,
                    dashed = colorBlindMode && isShaking
                )

                if (colorBlindMode && isHinted) {
                    drawArrowPolyline(
                        points = points,
                        headDirAngle = angleFor(path.headDir.dx, path.headDir.dy),
                        color = Color.White.copy(alpha = 0.85f),
                        strokeWidth = baseStroke * 0.38f,
                        cellSize = cellSize,
                        dashed = true
                    )
                }
            }

            // 3. Exiting green snake animations
            for (anim in exitingPaths.values) {
                val p = anim.progress.value
                if (p >= 1f) continue
                val exitCells = max(level.width, level.height) + 4
                val slicedPoints = computeSnakeSlice(
                    path = anim.path,
                    progress = p,
                    exitDistanceCells = exitCells.toFloat()
                ).map { cellCenter(it.x, it.y) }

                if (slicedPoints.size >= 2 || anim.path.cells.size == 1) {
                    val drawPts = if (slicedPoints.size == 1) {
                        val pt = slicedPoints.first()
                        listOf(pt - Offset(anim.path.headDir.dx * cellSize * 0.2f, anim.path.headDir.dy * cellSize * 0.2f), pt)
                    } else slicedPoints

                    drawArrowPolyline(
                        points = drawPts,
                        headDirAngle = angleFor(anim.path.headDir.dx, anim.path.headDir.dy),
                        color = EmeraldSuccess,
                        strokeWidth = baseStroke,
                        cellSize = cellSize,
                        dashed = colorBlindMode
                    )
                }
            }
        }
    }
}

private fun angleFor(dx: Int, dy: Int): Float = atan2(dy.toFloat(), dx.toFloat())

private fun DrawScope.drawArrowPolyline(
    points: List<Offset>,
    headDirAngle: Float,
    color: Color,
    strokeWidth: Float,
    cellSize: Float,
    dashed: Boolean
) {
    if (points.isEmpty()) return

    val headTip = points.last()
    val headShift = cellSize * 0.16f
    val tipPoint = Offset(
        x = headTip.x + cos(headDirAngle) * headShift,
        y = headTip.y + sin(headDirAngle) * headShift
    )

    val pathEffect = if (dashed) {
        PathEffect.dashPathEffect(floatArrayOf(strokeWidth * 1.4f, strokeWidth * 0.9f), 0f)
    } else null

    if (points.size >= 2) {
        val bodyPath = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
        }
        drawPath(
            path = bodyPath,
            color = color,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = pathEffect
            )
        )
    } else {
        drawCircle(color = color, radius = strokeWidth * 0.55f, center = points[0])
    }

    // Draw crisp rounded chevron/triangle arrowhead at tipPoint
    val arrowLen = max(strokeWidth * 1.55f, cellSize * 0.34f)
    val wingAngle = 0.56f
    val leftWing = Offset(
        x = tipPoint.x - cos(headDirAngle - wingAngle) * arrowLen,
        y = tipPoint.y - sin(headDirAngle - wingAngle) * arrowLen
    )
    val rightWing = Offset(
        x = tipPoint.x - cos(headDirAngle + wingAngle) * arrowLen,
        y = tipPoint.y - sin(headDirAngle + wingAngle) * arrowLen
    )

    val headPath = Path().apply {
        moveTo(leftWing.x, leftWing.y)
        lineTo(tipPoint.x, tipPoint.y)
        lineTo(rightWing.x, rightWing.y)
    }
    drawPath(
        path = headPath,
        color = color,
        style = Stroke(
            width = strokeWidth * 0.95f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

private data class FPoint(val x: Float, val y: Float)

private fun computeSnakeSlice(
    path: ArrowPath,
    progress: Float,
    exitDistanceCells: Float
): List<FPoint> {
    val poly = ArrayList<FPoint>(path.cells.size + 1)
    for (c in path.cells) {
        poly.add(FPoint(c.x.toFloat(), c.y.toFloat()))
    }
    val head = path.head
    poly.add(
        FPoint(
            head.x + path.headDir.dx * exitDistanceCells,
            head.y + path.headDir.dy * exitDistanceCells
        )
    )

    val cumDist = FloatArray(poly.size)
    for (i in 1 until poly.size) {
        cumDist[i] = cumDist[i - 1] + hypot(poly[i].x - poly[i - 1].x, poly[i].y - poly[i - 1].y)
    }

    val bodyLen = max(0.35f, (path.cells.size - 1).toFloat())
    val travel = progress * exitDistanceCells
    val startS = travel
    val endS = travel + bodyLen

    fun sampleAt(s: Float): FPoint {
        val clamped = s.coerceIn(0f, cumDist.last())
        for (i in 1 until poly.size) {
            if (clamped <= cumDist[i] || i == poly.lastIndex) {
                val segLen = max(0.0001f, cumDist[i] - cumDist[i - 1])
                val t = ((clamped - cumDist[i - 1]) / segLen).coerceIn(0f, 1f)
                return FPoint(
                    poly[i - 1].x + (poly[i].x - poly[i - 1].x) * t,
                    poly[i - 1].y + (poly[i].y - poly[i - 1].y) * t
                )
            }
        }
        return poly.last()
    }

    val result = ArrayList<FPoint>()
    result.add(sampleAt(startS))
    for (i in 1 until poly.size - 1) {
        if (cumDist[i] > startS && cumDist[i] < endS) {
            result.add(poly[i])
        }
    }
    result.add(sampleAt(endS))
    return result
}

private fun findNearestPath(
    gx: Float,
    gy: Float,
    paths: List<ArrowPath>,
    maxDist: Float
): ArrowPath? {
    var bestPath: ArrowPath? = null
    var bestDist = maxDist

    for (p in paths) {
        val cells = p.cells
        if (cells.size == 1) {
            val d = hypot(gx - cells[0].x, gy - cells[0].y)
            if (d < bestDist) {
                bestDist = d
                bestPath = p
            }
        } else {
            for (i in 0 until cells.size - 1) {
                val d = distToSegment(
                    gx, gy,
                    cells[i].x.toFloat(), cells[i].y.toFloat(),
                    cells[i + 1].x.toFloat(), cells[i + 1].y.toFloat()
                )
                if (d < bestDist) {
                    bestDist = d
                    bestPath = p
                }
            }
        }
    }
    return bestPath
}

private fun distToSegment(
    px: Float, py: Float,
    ax: Float, ay: Float,
    bx: Float, by: Float
): Float {
    val vx = bx - ax
    val vy = by - ay
    val wx = px - ax
    val wy = py - ay
    val lenSq = vx * vx + vy * vy
    val t = if (lenSq <= 0.0001f) 0f else ((wx * vx + wy * vy) / lenSq).coerceIn(0f, 1f)
    val projX = ax + t * vx
    val projY = ay + t * vy
    return sqrt((px - projX) * (px - projX) + (py - projY) * (py - projY))
}
