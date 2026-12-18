package com.example.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.board.Cell
import com.example.board.LevelData
import com.example.ui.theme.BoardThemePalette
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HintBlue
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private val SnakeExitEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private const val WING_ANGLE = 0.56f

data class ExitingPathAnim(
    val path: ArrowPath,
    val progress: Animatable<Float, *> = Animatable(0f)
)

private class PreparedArrowGeom(
    val path: ArrowPath,
    val cosAngle: Float,
    val sinAngle: Float,
    val leftWingCos: Float,
    val leftWingSin: Float,
    val rightWingCos: Float,
    val rightWingSin: Float
)

private fun prepareArrowGeom(path: ArrowPath): PreparedArrowGeom {
    val angle = atan2(path.headDir.dy.toFloat(), path.headDir.dx.toFloat())
    return PreparedArrowGeom(
        path = path,
        cosAngle = cos(angle),
        sinAngle = sin(angle),
        leftWingCos = cos(angle - WING_ANGLE),
        leftWingSin = sin(angle - WING_ANGLE),
        rightWingCos = cos(angle + WING_ANGLE),
        rightWingSin = sin(angle + WING_ANGLE)
    )
}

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
    val coroutineScope = rememberCoroutineScope()
    val zoomAnim = remember(level.levelNumber) { Animatable(1f) }
    val panAnim = remember(level.levelNumber) { Animatable(Offset.Zero, Offset.VectorConverter) }

    LaunchedEffect(resetCameraSignal) {
        if (resetCameraSignal > 0) {
            launch {
                zoomAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                panAnim.animateTo(
                    targetValue = Offset.Zero,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
        }
    }

    // Animate exiting snakes smoothly with ease-out curve
    exitingPaths.values.forEach { anim ->
        LaunchedEffect(anim.path.id) {
            if (anim.progress.value == 0f) {
                anim.progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 390, easing = SnakeExitEasing)
                )
            }
        }
    }

    // Shake animation for blocked tap
    val shakeAnim = remember { Animatable(1f) }
    LaunchedEffect(shakingPathId, shakingNonce) {
        if (shakingPathId != null) {
            shakeAnim.snapTo(0f)
            shakeAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 340, easing = LinearEasing)
            )
        }
    }

    // Hint pulse ONLY runs while a hint is actively displayed (zero idle frame redraws!)
    val hintPulseAnim = remember { Animatable(0.45f) }
    LaunchedEffect(hintPathId) {
        if (hintPathId != null) {
            hintPulseAnim.snapTo(0.35f)
            hintPulseAnim.animateTo(
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(620),
                    repeatMode = RepeatMode.Reverse
                )
            )
        } else {
            hintPulseAnim.snapTo(0.45f)
        }
    }

    // Precompute trig & grid cell lists only when activePaths / level changes
    val preparedActivePaths = remember(activePaths) {
        activePaths.map { prepareArrowGeom(it) }
    }
    val insideMaskCells = remember(level.levelNumber) {
        buildList {
            for (y in 0 until level.height) {
                for (x in 0 until level.width) {
                    if (level.mask[y][x]) add(Cell(x, y))
                }
            }
        }
    }
    val outsideMaskCells = remember(level.levelNumber) {
        buildList {
            for (y in 0 until level.height) {
                for (x in 0 until level.width) {
                    if (!level.mask[y][x]) add(Cell(x, y))
                }
            }
        }
    }

    // Reusable objects to avoid per-frame GC allocations inside DrawScope
    val reusableBodyPath = remember { Path() }
    val reusableHeadPath = remember { Path() }
    val reusableSliceBuffer = remember { ArrayList<FPoint>(24) }
    val reusableCumDist = remember { FloatArray(64) }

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
                                val currentZ = zoomAnim.value
                                val currentPan = panAnim.value
                                val newZoom = (currentZ * zoomChange).coerceIn(0.75f, 3.6f)
                                val scaleRatio = newZoom / currentZ
                                val center = Offset(widthPx / 2f, heightPx / 2f)
                                val adjustedPan = (currentPan + panChange) * scaleRatio +
                                    (centroid - center) * (1f - scaleRatio)
                                val clampedPan = clampPan(adjustedPan, newZoom)
                                coroutineScope.launch {
                                    zoomAnim.snapTo(newZoom)
                                    panAnim.snapTo(clampedPan)
                                }
                                currentOnZoomOrPan()
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else if (pressed.size == 1) {
                                val change = pressed.first()
                                val delta = change.position - lastPos
                                lastPos = change.position
                                totalDrag += delta.getDistance()
                                if (totalDrag > touchSlop && !wasMultiTouch) {
                                    val clamped = clampPan(panAnim.value + delta, zoomAnim.value)
                                    coroutineScope.launch {
                                        panAnim.snapTo(clamped)
                                    }
                                    currentOnZoomOrPan()
                                    change.consume()
                                }
                            } else {
                                // All fingers lifted
                                if (!wasMultiTouch && totalDrag <= touchSlop) {
                                    val z = zoomAnim.value
                                    val pan = panAnim.value
                                    val cellSize = baseCellSize * z
                                    val boardLeft = widthPx / 2f - (level.width * cellSize) / 2f + pan.x
                                    val boardTop = heightPx / 2f - (level.height * cellSize) / 2f + pan.y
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
            val z = zoomAnim.value
            val pan = panAnim.value
            val cellSize = baseCellSize * z
            val boardLeft = size.width / 2f - (level.width * cellSize) / 2f + pan.x
            val boardTop = size.height / 2f - (level.height * cellSize) / 2f + pan.y

            // 1. Subtle silhouette tray pads behind mask cells for visual depth
            val padInset = cellSize * 0.08f
            val padSize = Size(cellSize - padInset * 2f, cellSize - padInset * 2f)
            val padRadius = CornerRadius(cellSize * 0.24f, cellSize * 0.24f)
            val trayColor = theme.dotColor.copy(alpha = 0.16f)
            for (i in insideMaskCells.indices) {
                val c = insideMaskCells[i]
                drawRoundRect(
                    color = trayColor,
                    topLeft = Offset(boardLeft + c.x * cellSize + padInset, boardTop + c.y * cellSize + padInset),
                    size = padSize,
                    cornerRadius = padRadius
                )
            }

            // 2. Faint lattice dots
            if (gridVisible) {
                val dotRadius = (cellSize * 0.085f).coerceIn(1.8f, 5.5f)
                val outsideRadius = dotRadius * 0.65f
                val outsideDotColor = theme.dotColor.copy(alpha = 0.25f)
                for (i in insideMaskCells.indices) {
                    val c = insideMaskCells[i]
                    drawCircle(
                        color = theme.dotColor,
                        radius = dotRadius,
                        center = Offset(
                            boardLeft + (c.x + 0.5f) * cellSize,
                            boardTop + (c.y + 0.5f) * cellSize
                        )
                    )
                }
                for (i in outsideMaskCells.indices) {
                    val c = outsideMaskCells[i]
                    drawCircle(
                        color = outsideDotColor,
                        radius = outsideRadius,
                        center = Offset(
                            boardLeft + (c.x + 0.5f) * cellSize,
                            boardTop + (c.y + 0.5f) * cellSize
                        )
                    )
                }
            }

            val baseStroke = (cellSize * 0.22f * lineThicknessScale).coerceIn(3f, 22f)
            val bodyStroke = Stroke(width = baseStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val headStroke = Stroke(width = baseStroke * 0.95f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val shadowStroke = Stroke(width = baseStroke * 1.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val dashEffect = if (colorBlindMode) {
                PathEffect.dashPathEffect(floatArrayOf(baseStroke * 1.4f, baseStroke * 0.9f), 0f)
            } else null
            val dashedBodyStroke = if (dashEffect != null) {
                Stroke(width = baseStroke, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dashEffect)
            } else bodyStroke

            val shadowColor = Color.Black.copy(alpha = if (theme.id == "midnight_ink") 0.30f else 0.08f)
            val shadowOffsetY = baseStroke * 0.26f
            val shakeProgress = shakeAnim.value
            val hintAlpha = if (hintPathId != null) 0.35f + 0.45f * hintPulseAnim.value else 0f

            // 3. Active paths (zero allocation draw loop)
            for (idx in preparedActivePaths.indices) {
                val geom = preparedActivePaths[idx]
                val path = geom.path
                val isShaking = path.id == shakingPathId && shakeProgress < 1f
                val isHinted = path.id == hintPathId

                val shakeX: Float
                val shakeY: Float
                if (isShaking) {
                    val wave = sin(shakeProgress * 3f * 2f * PI.toFloat()) * (1f - shakeProgress)
                    val amp = cellSize * 0.16f
                    shakeX = if (path.headDir.dx == 0) wave * amp else 0f
                    shakeY = if (path.headDir.dy == 0) wave * amp else 0f
                } else {
                    shakeX = 0f
                    shakeY = 0f
                }

                // Soft depth shadow beneath resting paths
                if (!isShaking && !isHinted) {
                    drawArrowFromCells(
                        cells = path.cells,
                        geom = geom,
                        boardLeft = boardLeft + shakeX,
                        boardTop = boardTop + shakeY + shadowOffsetY,
                        cellSize = cellSize,
                        color = shadowColor,
                        bodyStroke = shadowStroke,
                        headStroke = shadowStroke,
                        dotRadius = baseStroke * 0.58f,
                        bodyPath = reusableBodyPath,
                        headPath = reusableHeadPath
                    )
                }

                if (isHinted) {
                    val hintGlowStroke = Stroke(
                        width = baseStroke * 2.15f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                    drawArrowFromCells(
                        cells = path.cells,
                        geom = geom,
                        boardLeft = boardLeft + shakeX,
                        boardTop = boardTop + shakeY,
                        cellSize = cellSize,
                        color = HintBlue.copy(alpha = hintAlpha),
                        bodyStroke = hintGlowStroke,
                        headStroke = hintGlowStroke,
                        dotRadius = baseStroke * 0.9f,
                        bodyPath = reusableBodyPath,
                        headPath = reusableHeadPath
                    )
                }

                val strokeColor = when {
                    isShaking -> CoralError
                    isHinted -> HintBlue
                    else -> theme.pathColor
                }

                val activeBodyStroke = if (colorBlindMode && isShaking) dashedBodyStroke else bodyStroke
                drawArrowFromCells(
                    cells = path.cells,
                    geom = geom,
                    boardLeft = boardLeft + shakeX,
                    boardTop = boardTop + shakeY,
                    cellSize = cellSize,
                    color = strokeColor,
                    bodyStroke = activeBodyStroke,
                    headStroke = headStroke,
                    dotRadius = baseStroke * 0.55f,
                    bodyPath = reusableBodyPath,
                    headPath = reusableHeadPath
                )

                if (colorBlindMode && isHinted && dashEffect != null) {
                    val cbStroke = Stroke(
                        width = baseStroke * 0.38f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = dashEffect
                    )
                    drawArrowFromCells(
                        cells = path.cells,
                        geom = geom,
                        boardLeft = boardLeft + shakeX,
                        boardTop = boardTop + shakeY,
                        cellSize = cellSize,
                        color = Color.White.copy(alpha = 0.85f),
                        bodyStroke = cbStroke,
                        headStroke = cbStroke,
                        dotRadius = baseStroke * 0.25f,
                        bodyPath = reusableBodyPath,
                        headPath = reusableHeadPath
                    )
                }
            }

            // 4. Exiting green snake animations
            for (anim in exitingPaths.values) {
                val p = anim.progress.value
                if (p >= 1f) continue
                val exitCells = max(level.width, level.height) + 4
                computeSnakeSliceInto(
                    path = anim.path,
                    progress = p,
                    exitDistanceCells = exitCells.toFloat(),
                    out = reusableSliceBuffer,
                    cumDistBuffer = reusableCumDist
                )
                if (reusableSliceBuffer.isEmpty()) continue

                val geom = prepareArrowGeom(anim.path)
                val alpha = (1f - (p - 0.7f).coerceAtLeast(0f) / 0.3f).coerceIn(0f, 1f)
                val exitGlowStroke = Stroke(
                    width = baseStroke * 1.75f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                drawArrowFromFPoints(
                    points = reusableSliceBuffer,
                    geom = geom,
                    boardLeft = boardLeft,
                    boardTop = boardTop,
                    cellSize = cellSize,
                    color = EmeraldSuccess.copy(alpha = 0.22f * alpha),
                    bodyStroke = exitGlowStroke,
                    headStroke = exitGlowStroke,
                    bodyPath = reusableBodyPath,
                    headPath = reusableHeadPath
                )

                val exitStroke = if (colorBlindMode) dashedBodyStroke else bodyStroke
                drawArrowFromFPoints(
                    points = reusableSliceBuffer,
                    geom = geom,
                    boardLeft = boardLeft,
                    boardTop = boardTop,
                    cellSize = cellSize,
                    color = EmeraldSuccess.copy(alpha = alpha),
                    bodyStroke = exitStroke,
                    headStroke = headStroke,
                    bodyPath = reusableBodyPath,
                    headPath = reusableHeadPath
                )
            }
        }
    }
}

private fun DrawScope.drawArrowFromCells(
    cells: List<Cell>,
    geom: PreparedArrowGeom,
    boardLeft: Float,
    boardTop: Float,
    cellSize: Float,
    color: Color,
    bodyStroke: Stroke,
    headStroke: Stroke,
    dotRadius: Float,
    bodyPath: Path,
    headPath: Path
) {
    if (cells.isEmpty()) return

    if (cells.size >= 2) {
        bodyPath.rewind()
        val first = cells[0]
        bodyPath.moveTo(
            boardLeft + (first.x + 0.5f) * cellSize,
            boardTop + (first.y + 0.5f) * cellSize
        )
        for (i in 1 until cells.size) {
            val c = cells[i]
            bodyPath.lineTo(
                boardLeft + (c.x + 0.5f) * cellSize,
                boardTop + (c.y + 0.5f) * cellSize
            )
        }
        drawPath(path = bodyPath, color = color, style = bodyStroke)
    } else {
        val c = cells[0]
        drawCircle(
            color = color,
            radius = dotRadius,
            center = Offset(
                boardLeft + (c.x + 0.5f) * cellSize,
                boardTop + (c.y + 0.5f) * cellSize
            )
        )
    }

    val last = cells[cells.lastIndex]
    val headCenterX = boardLeft + (last.x + 0.5f) * cellSize
    val headCenterY = boardTop + (last.y + 0.5f) * cellSize
    drawChevronHead(
        headCenterX = headCenterX,
        headCenterY = headCenterY,
        geom = geom,
        cellSize = cellSize,
        baseStroke = bodyStroke.width,
        color = color,
        headStroke = headStroke,
        headPath = headPath
    )
}

private fun DrawScope.drawArrowFromFPoints(
    points: List<FPoint>,
    geom: PreparedArrowGeom,
    boardLeft: Float,
    boardTop: Float,
    cellSize: Float,
    color: Color,
    bodyStroke: Stroke,
    headStroke: Stroke,
    bodyPath: Path,
    headPath: Path
) {
    if (points.isEmpty()) return
    if (points.size >= 2) {
        bodyPath.rewind()
        bodyPath.moveTo(
            boardLeft + (points[0].x + 0.5f) * cellSize,
            boardTop + (points[0].y + 0.5f) * cellSize
        )
        for (i in 1 until points.size) {
            bodyPath.lineTo(
                boardLeft + (points[i].x + 0.5f) * cellSize,
                boardTop + (points[i].y + 0.5f) * cellSize
            )
        }
        drawPath(path = bodyPath, color = color, style = bodyStroke)
    } else {
        val pt = points[0]
        bodyPath.rewind()
        val px = boardLeft + (pt.x + 0.5f) * cellSize
        val py = boardTop + (pt.y + 0.5f) * cellSize
        bodyPath.moveTo(px - geom.path.headDir.dx * cellSize * 0.2f, py - geom.path.headDir.dy * cellSize * 0.2f)
        bodyPath.lineTo(px, py)
        drawPath(path = bodyPath, color = color, style = bodyStroke)
    }

    val last = points[points.lastIndex]
    drawChevronHead(
        headCenterX = boardLeft + (last.x + 0.5f) * cellSize,
        headCenterY = boardTop + (last.y + 0.5f) * cellSize,
        geom = geom,
        cellSize = cellSize,
        baseStroke = bodyStroke.width,
        color = color,
        headStroke = headStroke,
        headPath = headPath
    )
}

private fun DrawScope.drawChevronHead(
    headCenterX: Float,
    headCenterY: Float,
    geom: PreparedArrowGeom,
    cellSize: Float,
    baseStroke: Float,
    color: Color,
    headStroke: Stroke,
    headPath: Path
) {
    val headShift = cellSize * 0.16f
    val tipX = headCenterX + geom.cosAngle * headShift
    val tipY = headCenterY + geom.sinAngle * headShift
    val arrowLen = max(baseStroke * 1.55f, cellSize * 0.34f)

    headPath.rewind()
    headPath.moveTo(tipX - geom.leftWingCos * arrowLen, tipY - geom.leftWingSin * arrowLen)
    headPath.lineTo(tipX, tipY)
    headPath.lineTo(tipX - geom.rightWingCos * arrowLen, tipY - geom.rightWingSin * arrowLen)
    drawPath(path = headPath, color = color, style = headStroke)
}

private data class FPoint(val x: Float, val y: Float)

private fun computeSnakeSliceInto(
    path: ArrowPath,
    progress: Float,
    exitDistanceCells: Float,
    out: ArrayList<FPoint>,
    cumDistBuffer: FloatArray
) {
    out.clear()
    val cellCount = path.cells.size
    val totalPts = cellCount + 1

    // Fallback to temporary array if an unusually huge snake exceeds 64 vertices
    val cumDist = if (totalPts <= cumDistBuffer.size) cumDistBuffer else FloatArray(totalPts)

    fun ptX(i: Int): Float = if (i < cellCount) path.cells[i].x.toFloat() else {
        path.head.x + path.headDir.dx * exitDistanceCells
    }
    fun ptY(i: Int): Float = if (i < cellCount) path.cells[i].y.toFloat() else {
        path.head.y + path.headDir.dy * exitDistanceCells
    }

    cumDist[0] = 0f
    for (i in 1 until totalPts) {
        cumDist[i] = cumDist[i - 1] + hypot(ptX(i) - ptX(i - 1), ptY(i) - ptY(i - 1))
    }

    val maxDist = cumDist[totalPts - 1]
    val bodyLen = max(0.35f, (cellCount - 1).toFloat())
    val travel = progress * exitDistanceCells
    val startS = travel
    val endS = travel + bodyLen

    fun sampleAt(s: Float): FPoint {
        val clamped = s.coerceIn(0f, maxDist)
        for (i in 1 until totalPts) {
            if (clamped <= cumDist[i] || i == totalPts - 1) {
                val segLen = max(0.0001f, cumDist[i] - cumDist[i - 1])
                val t = ((clamped - cumDist[i - 1]) / segLen).coerceIn(0f, 1f)
                val x0 = ptX(i - 1)
                val y0 = ptY(i - 1)
                return FPoint(
                    x0 + (ptX(i) - x0) * t,
                    y0 + (ptY(i) - y0) * t
                )
            }
        }
        return FPoint(ptX(totalPts - 1), ptY(totalPts - 1))
    }

    out.add(sampleAt(startS))
    for (i in 1 until totalPts - 1) {
        if (cumDist[i] > startS && cumDist[i] < endS) {
            out.add(FPoint(ptX(i), ptY(i)))
        }
    }
    out.add(sampleAt(endS))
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
