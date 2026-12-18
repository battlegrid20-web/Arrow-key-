package com.example.board

import kotlin.random.Random

/**
 * Deterministic procedural level generator & solvability guarantee.
 *
 * Implements the spec algorithm:
 * 1. Sample a silhouette mask (or rectangle for early levels).
 * 2. Fill mask with self-avoiding random-walk snake paths; merge 1-cell leftovers on >4 levels.
 * 3. Orient heads away from own body and solve topologically.
 * 4. If a dependency cycle remains, break cycles by flipping/re-orienting heads and, if any
 *    residual cycle persists, re-peeling/replacing the cyclic cells from outside-in so the
 *    dependency graph is guaranteed 100% acyclic and every mask cell is covered with no overlaps.
 */
object LevelGenerator {

    private const val MAX_CACHED_LEVELS = 16
    private val cache = object : LinkedHashMap<Int, LevelData>(MAX_CACHED_LEVELS + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, LevelData>?): Boolean {
            return size > MAX_CACHED_LEVELS
        }
    }

    fun generateLevel(levelNumber: Int): LevelData {
        synchronized(cache) {
            cache[levelNumber]?.let { return it }
        }
        HandcraftedLevels.getOverride(levelNumber)?.let {
            synchronized(cache) { cache[levelNumber] = it }
            return it
        }

        val spec = DifficultyConfig.specForLevel(levelNumber)
        val (shapeName, mask) = if (levelNumber <= 4) {
            "Classic" to SilhouetteLibrary.rectangleMask(spec.width, spec.height)
        } else {
            SilhouetteLibrary.pickMaskForLevel(levelNumber, spec.width, spec.height)
        }

        val level = generateFromMask(
            seed = levelNumber.toLong() * 2654435761L + 1013904223L,
            levelNumber = levelNumber,
            width = spec.width,
            height = spec.height,
            mask = mask,
            spec = spec,
            shapeName = shapeName
        )
        synchronized(cache) { cache[levelNumber] = level }
        return level
    }

    fun generateEndlessLevel(stageNumber: Int, runSalt: Long): LevelData {
        val growth = (stageNumber / 3).coerceAtMost(10)
        val isHard = stageNumber >= 3 && stageNumber % 3 == 0
        val width = (8 + growth).coerceAtMost(24)
        val height = (10 + (growth * 1.4f).toInt()).coerceAtMost(32)
        val spec = DifficultySpec(
            width = width,
            height = height,
            minPathLen = 3,
            maxPathLen = if (isHard) 15 else 11,
            drops = 4,
            isHard = isHard,
            turnBias = if (isHard) 0.72f else 0.52f
        )
        val seed = runSalt * 6364136223846793005L + stageNumber.toLong() * 2654435761L + 97L
        val (shapeName, mask) = if (stageNumber == 1) {
            "Classic" to SilhouetteLibrary.rectangleMask(width, height)
        } else {
            val mixed = (stageNumber + ((runSalt ushr 3) % 100).toInt()).coerceAtLeast(5)
            SilhouetteLibrary.pickMaskForLevel(mixed, width, height)
        }
        return generateFromMask(
            seed = seed,
            levelNumber = stageNumber,
            width = width,
            height = height,
            mask = mask,
            spec = spec,
            shapeName = "$shapeName · ∞"
        )
    }

    fun generateDailyLevel(year: Int, month: Int, day: Int): LevelData {
        val dateSeed = (year * 10000L + month * 100L + day)
        val templateIndex = ((dateSeed % SilhouetteLibrary.templates.size).toInt()).coerceAtLeast(0)
        val template = SilhouetteLibrary.templates[templateIndex]
        val spec = DifficultySpec(
            width = 16,
            height = 20,
            minPathLen = 3,
            maxPathLen = 13,
            drops = 4,
            isHard = true,
            turnBias = 0.7f
        )
        val mask = SilhouetteLibrary.sampleMask(template, spec.width, spec.height)
        return generateFromMask(
            seed = dateSeed * 1103515245L + 12345L,
            levelNumber = (dateSeed % 9999).toInt().coerceAtLeast(100),
            width = spec.width,
            height = spec.height,
            mask = mask,
            spec = spec,
            shapeName = "${template.name} Daily"
        )
    }

    private fun generateFromMask(
        seed: Long,
        levelNumber: Int,
        width: Int,
        height: Int,
        mask: Array<BooleanArray>,
        spec: DifficultySpec,
        shapeName: String
    ): LevelData {
        var bestLevel: LevelData? = null
        var bestChain = -1

        // Try deterministic roll attempts on Hard levels to maximize blocking-chain depth
        val attempts = if (spec.isHard) 2 else 1
        for (attempt in 0 until attempts) {
            val rng = Random(seed + attempt * 7919L)
            val rawPaths = buildRandomWalkPaths(mask, width, height, spec, rng)
            val repaired = ensureAcyclic(rawPaths, width, height, rng)
            val solve = LevelSolver.solve(repaired, width, height)
            if (solve.isSolvable) {
                val candidate = LevelData(
                    levelNumber = levelNumber,
                    width = width,
                    height = height,
                    mask = mask,
                    paths = repaired,
                    drops = spec.drops,
                    isHard = spec.isHard,
                    shapeName = shapeName,
                    solutionOrder = solve.solutionOrder,
                    longestChain = solve.longestChain
                )
                if (solve.longestChain > bestChain) {
                    bestChain = solve.longestChain
                    bestLevel = candidate
                }
            }
        }

        if (bestLevel != null) return bestLevel

        // Guaranteed constructive peel fallback (always 100% acyclic & covers every mask cell)
        val rng = Random(seed + 99991L)
        val fallbackPaths = buildGuaranteedAcyclicPaths(mask, width, height, spec, rng)
        val solve = LevelSolver.solve(fallbackPaths, width, height)
        return LevelData(
            levelNumber = levelNumber,
            width = width,
            height = height,
            mask = mask,
            paths = fallbackPaths,
            drops = spec.drops,
            isHard = spec.isHard,
            shapeName = shapeName,
            solutionOrder = solve.solutionOrder,
            longestChain = solve.longestChain
        )
    }

    private fun buildRandomWalkPaths(
        mask: Array<BooleanArray>,
        width: Int,
        height: Int,
        spec: DifficultySpec,
        rng: Random
    ): List<ArrowPath> {
        val used = Array(height) { BooleanArray(width) }
        val activeCells = ArrayList<Cell>(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                if (mask[y][x]) activeCells.add(Cell(x, y))
            }
        }
        activeCells.shuffle(rng)

        val cellToPathIdx = HashMap<Cell, Int>(activeCells.size * 2)
        val pathLists = ArrayList<MutableList<Cell>>()

        for (start in activeCells) {
            if (used[start.y][start.x]) continue
            val targetLen = rng.nextInt(spec.minPathLen, spec.maxPathLen + 1)
            val current = ArrayList<Cell>(targetLen)
            current.add(start)
            used[start.y][start.x] = true

            var lastDir: Direction? = null
            while (current.size < targetLen) {
                val head = current.last()
                val neighbors = Direction.entries.mapNotNull { dir ->
                    val nx = head.x + dir.dx
                    val ny = head.y + dir.dy
                    if (nx in 0 until width && ny in 0 until height && mask[ny][nx] && !used[ny][nx]) {
                        dir to Cell(nx, ny)
                    } else null
                }
                if (neighbors.isEmpty()) break

                val chosen = if (lastDir != null && neighbors.size > 1) {
                    val straight = neighbors.firstOrNull { it.first == lastDir }
                    val turns = neighbors.filter { it.first != lastDir }
                    if (straight != null && rng.nextFloat() > spec.turnBias) {
                        straight
                    } else if (turns.isNotEmpty()) {
                        turns[rng.nextInt(turns.size)]
                    } else {
                        neighbors[rng.nextInt(neighbors.size)]
                    }
                } else {
                    neighbors[rng.nextInt(neighbors.size)]
                }

                lastDir = chosen.first
                current.add(chosen.second)
                used[chosen.second.y][chosen.second.x] = true
            }

            val idx = pathLists.size
            pathLists.add(current)
            for (c in current) cellToPathIdx[c] = idx
        }

        // Merge 1-cell (and very short <2 cell) leftovers into an adjacent path endpoint if possible
        for (idx in pathLists.indices) {
            val p = pathLists[idx]
            if (p.size != 1) continue
            val lone = p[0]
            var merged = false
            for (dir in Direction.entries) {
                val neighbor = Cell(lone.x + dir.dx, lone.y + dir.dy)
                val otherIdx = cellToPathIdx[neighbor]
                if (otherIdx != null && otherIdx != idx) {
                    val other = pathLists[otherIdx]
                    if (other.last() == neighbor) {
                        other.add(lone)
                        cellToPathIdx[lone] = otherIdx
                        p.clear()
                        merged = true
                        break
                    } else if (other.first() == neighbor) {
                        other.add(0, lone)
                        cellToPathIdx[lone] = otherIdx
                        p.clear()
                        merged = true
                        break
                    }
                }
            }
            // If still unmerged, try attaching to any adjacent cell by keeping lone as 1-cell only if isolated
            if (!merged) {
                // leave as 1-cell; orientation logic handles 1-cell paths cleanly
            }
        }

        val result = ArrayList<ArrowPath>(pathLists.size)
        var idCounter = 1
        for (cells in pathLists) {
            if (cells.isEmpty()) continue
            val oriented = orientPath(idCounter++, cells, width, height, rng)
            result.add(oriented)
        }
        return result
    }

    private fun orientPath(
        id: Int,
        cells: List<Cell>,
        width: Int,
        height: Int,
        rng: Random
    ): ArrowPath {
        val candidates = candidateOrientations(cells, width, height)
        val picked = candidates[rng.nextInt(candidates.size)]
        return ArrowPath(id = id, cells = picked.first, headDir = picked.second)
    }

    private fun candidateOrientations(
        cells: List<Cell>,
        width: Int,
        height: Int
    ): List<Pair<List<Cell>, Direction>> {
        val out = ArrayList<Pair<List<Cell>, Direction>>(8)
        val selfSet = cells.toHashSet()

        fun isSelfClear(head: Cell, dir: Direction): Boolean {
            var cx = head.x + dir.dx
            var cy = head.y + dir.dy
            while (cx in 0 until width && cy in 0 until height) {
                if (Cell(cx, cy) in selfSet) return false
                cx += dir.dx
                cy += dir.dy
            }
            return true
        }

        if (cells.size == 1) {
            for (dir in Direction.entries) {
                out.add(cells to dir)
            }
            return out
        }

        // Forward: head = cells.last()
        val fwdLast = cells[cells.size - 1]
        val fwdPrev = cells[cells.size - 2]
        val naturalFwd = Direction.fromDelta(fwdLast.x - fwdPrev.x, fwdLast.y - fwdPrev.y)
        if (naturalFwd != null && isSelfClear(fwdLast, naturalFwd)) {
            out.add(cells to naturalFwd)
        }
        for (dir in Direction.entries) {
            if (dir != naturalFwd && dir != naturalFwd?.opposite() && isSelfClear(fwdLast, dir)) {
                out.add(cells to dir)
            }
        }

        // Reversed: head = cells.first()
        val revCells = cells.asReversed()
        val revLast = revCells[revCells.size - 1]
        val revPrev = revCells[revCells.size - 2]
        val naturalRev = Direction.fromDelta(revLast.x - revPrev.x, revLast.y - revPrev.y)
        if (naturalRev != null && isSelfClear(revLast, naturalRev)) {
            out.add(revCells to naturalRev)
        }
        for (dir in Direction.entries) {
            if (dir != naturalRev && dir != naturalRev?.opposite() && isSelfClear(revLast, dir)) {
                out.add(revCells to dir)
            }
        }

        if (out.isEmpty()) {
            // Point directly outward from head toward nearest board edge
            val h = cells.last()
            val edgeDir = listOf(
                Direction.LEFT to h.x,
                Direction.RIGHT to (width - 1 - h.x),
                Direction.UP to h.y,
                Direction.DOWN to (height - 1 - h.y)
            ).minBy { it.second }.first
            out.add(cells to edgeDir)
        }
        return out
    }

    /**
     * Iteratively solves and breaks any remaining dependency cycles by:
     * 1. Re-orienting stuck paths so their ray hits ZERO remaining stuck paths (or fewest).
     * 2. If a stubborn mutual deadlock persists, splitting a stuck path into smaller acyclic segments
     *    whose heads point out into already-cleared space!
     */
    private fun ensureAcyclic(
        initialPaths: List<ArrowPath>,
        width: Int,
        height: Int,
        rng: Random
    ): List<ArrowPath> {
        val paths = initialPaths.toMutableList()
        var nextId = (paths.maxOfOrNull { it.id } ?: 0) + 1

        for (iter in 0 until 45) {
            val solve = LevelSolver.solve(paths, width, height)
            if (solve.isSolvable) return paths

            val stuckIds = solve.remainingIds
            val stuckOccupancy = HashMap<Cell, Int>(stuckIds.size * 8)
            for (p in paths) {
                if (p.id in stuckIds) {
                    for (c in p.cells) stuckOccupancy[c] = p.id
                }
            }

            // Try to find a stuck path that can immediately be flipped/re-oriented to have a clear ray
            var fixedAny = false
            val stuckList = paths.filter { it.id in stuckIds }.shuffled(rng)
            for (p in stuckList) {
                val options = candidateOrientations(p.cells, width, height)
                val clearOpt = options.firstOrNull { (newCells, newDir) ->
                    val candidate = ArrowPath(p.id, newCells, newDir)
                    val selfSet = newCells.toHashSet()
                    var cx = candidate.head.x + newDir.dx
                    var cy = candidate.head.y + newDir.dy
                    var blocked = false
                    while (cx in 0 until width && cy in 0 until height) {
                        val cell = Cell(cx, cy)
                        val occ = stuckOccupancy[cell]
                        if (cell in selfSet || (occ != null && occ != p.id)) {
                            blocked = true
                            break
                        }
                        cx += newDir.dx
                        cy += newDir.dy
                    }
                    !blocked
                }
                if (clearOpt != null) {
                    val idx = paths.indexOfFirst { it.id == p.id }
                    paths[idx] = ArrowPath(p.id, clearOpt.first, clearOpt.second)
                    fixedAny = true
                    break
                }
            }

            if (!fixedAny) {
                // Split one stuck path so its outer exposed cell(s) peel away cleanly!
                val candidateToSplit = stuckList.firstOrNull { p ->
                    p.cells.any { c ->
                        Direction.entries.any { dir ->
                            hasClearRayFromCell(c, dir, p.id, width, height, stuckOccupancy, emptySet())
                        }
                    }
                } ?: stuckList.first()

                val idx = paths.indexOfFirst { it.id == candidateToSplit.id }
                paths.removeAt(idx)

                // Peel off maximal clear sub-segments or single exposed cells from this path
                val remainingCells = candidateToSplit.cells.toMutableList()
                while (remainingCells.isNotEmpty()) {
                    // Prefer splitting at an endpoint with a clear ray
                    val tailDir = Direction.entries.firstOrNull { d ->
                        hasClearRayFromCell(remainingCells.last(), d, -1, width, height, stuckOccupancy, remainingCells.dropLast(1).toSet())
                    }
                    if (tailDir != null && remainingCells.size >= 2) {
                        val newPath = ArrowPath(nextId++, remainingCells.toList(), tailDir)
                        paths.add(newPath)
                        remainingCells.clear()
                    } else if (remainingCells.size > 1) {
                        val popped = remainingCells.removeAt(remainingCells.lastIndex)
                        val popDir = Direction.entries.firstOrNull { d ->
                            hasClearRayFromCell(popped, d, candidateToSplit.id, width, height, stuckOccupancy, emptySet())
                        } ?: Direction.UP
                        paths.add(ArrowPath(nextId++, listOf(popped), popDir))
                    } else {
                        val last = remainingCells.removeAt(0)
                        val d = Direction.entries.firstOrNull { dir ->
                            hasClearRayFromCell(last, dir, candidateToSplit.id, width, height, stuckOccupancy, emptySet())
                        } ?: Direction.UP
                        paths.add(ArrowPath(nextId++, listOf(last), d))
                    }
                }
            }
        }
        return paths
    }

    private fun hasClearRayFromCell(
        cell: Cell,
        dir: Direction,
        ignoreId: Int,
        width: Int,
        height: Int,
        occupancy: Map<Cell, Int>,
        selfBlockers: Set<Cell>
    ): Boolean {
        var cx = cell.x + dir.dx
        var cy = cell.y + dir.dy
        while (cx in 0 until width && cy in 0 until height) {
            val c = Cell(cx, cy)
            if (c in selfBlockers) return false
            val occ = occupancy[c]
            if (occ != null && occ != ignoreId) return false
            cx += dir.dx
            cy += dir.dy
        }
        return true
    }

    /**
     * Constructive outside-in peeling fallback: guaranteed 100% acyclic, 100% mask coverage.
     */
    private fun buildGuaranteedAcyclicPaths(
        mask: Array<BooleanArray>,
        width: Int,
        height: Int,
        spec: DifficultySpec,
        rng: Random
    ): List<ArrowPath> {
        val remaining = HashSet<Cell>()
        for (y in 0 until height) {
            for (x in 0 until width) {
                if (mask[y][x]) remaining.add(Cell(x, y))
            }
        }

        val paths = ArrayList<ArrowPath>()
        var nextId = 1

        while (remaining.isNotEmpty()) {
            // Find any cell that has a clear ray to a board edge over currently remaining cells
            val occ = remaining.associateWith { 1 }
            var foundHead: Cell? = null
            var foundDir: Direction? = null

            val shuffled = remaining.shuffled(rng)
            for (cell in shuffled) {
                val dirs = Direction.entries.shuffled(rng)
                for (d in dirs) {
                    if (hasClearRayFromCell(cell, d, -1, width, height, occ, emptySet())) {
                        foundHead = cell
                        foundDir = d
                        break
                    }
                }
                if (foundHead != null) break
            }

            // On any finite grid, the outermost cell in any direction always has a clear ray!
            val head = foundHead!!
            val dir = foundDir!!

            // Grow tail backwards from head inside remaining without crossing the head's ray
            val rayCells = HashSet<Cell>()
            var rx = head.x + dir.dx
            var ry = head.y + dir.dy
            while (rx in 0 until width && ry in 0 until height) {
                rayCells.add(Cell(rx, ry))
                rx += dir.dx
                ry += dir.dy
            }

            val body = mutableListOf(head)
            remaining.remove(head)
            val targetLen = rng.nextInt(spec.minPathLen, spec.maxPathLen + 1)
            while (body.size < targetLen) {
                val tail = body.first()
                val nextTail = Direction.entries.shuffled(rng).mapNotNull { d ->
                    val nc = Cell(tail.x + d.dx, tail.y + d.dy)
                    if (nc in remaining && nc !in rayCells) nc else null
                }.firstOrNull() ?: break
                body.add(0, nextTail)
                remaining.remove(nextTail)
            }

            paths.add(ArrowPath(nextId++, body, dir))
        }
        return paths
    }
}
