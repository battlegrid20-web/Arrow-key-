package com.example.board

data class SolveResult(
    val isSolvable: Boolean,
    val solutionOrder: List<Int>,
    val longestChain: Int,
    val remainingIds: Set<Int>
)

object LevelSolver {

    /**
     * Checks if the straight ray from [path.head] in [path.headDir] to the board edge
     * is completely clear of any cell belonging to another path in [remainingPaths],
     * and also does not intersect [path]'s own earlier cells.
     */
    fun isRayClear(
        path: ArrowPath,
        width: Int,
        height: Int,
        occupancy: Map<Cell, Int>
    ): Boolean {
        val dir = path.headDir
        var cx = path.head.x + dir.dx
        var cy = path.head.y + dir.dy
        while (cx in 0 until width && cy in 0 until height) {
            val occupant = occupancy[Cell(cx, cy)]
            if (occupant != null) {
                return false
            }
            cx += dir.dx
            cy += dir.dy
        }
        return true
    }

    fun hasSelfRayCollision(
        path: ArrowPath,
        width: Int,
        height: Int
    ): Boolean {
        val selfSet = path.cells.toHashSet()
        var cx = path.head.x + path.headDir.dx
        var cy = path.head.y + path.headDir.dy
        while (cx in 0 until width && cy in 0 until height) {
            if (Cell(cx, cy) in selfSet) return true
            cx += path.headDir.dx
            cy += path.headDir.dy
        }
        return false
    }

    fun blockersForPath(
        path: ArrowPath,
        width: Int,
        height: Int,
        occupancy: Map<Cell, Int>
    ): Set<Int> {
        val blockers = linkedSetOf<Int>()
        var cx = path.head.x + path.headDir.dx
        var cy = path.head.y + path.headDir.dy
        while (cx in 0 until width && cy in 0 until height) {
            val occupant = occupancy[Cell(cx, cy)]
            if (occupant != null && occupant != path.id) {
                blockers.add(occupant)
            }
            cx += path.headDir.dx
            cy += path.headDir.dy
        }
        return blockers
    }

    fun solve(
        paths: List<ArrowPath>,
        width: Int,
        height: Int
    ): SolveResult {
        if (paths.isEmpty()) {
            return SolveResult(isSolvable = true, solutionOrder = emptyList(), longestChain = 0, remainingIds = emptySet())
        }

        val occupancy = HashMap<Cell, Int>(paths.sumOf { it.cells.size } * 2)
        val pathMap = HashMap<Int, ArrowPath>(paths.size * 2)
        for (p in paths) {
            pathMap[p.id] = p
            for (c in p.cells) {
                occupancy[c] = p.id
            }
        }

        // Check self-ray collisions upfront
        for (p in paths) {
            if (hasSelfRayCollision(p, width, height)) {
                return SolveResult(
                    isSolvable = false,
                    solutionOrder = emptyList(),
                    longestChain = 0,
                    remainingIds = pathMap.keys.toSet()
                )
            }
        }

        val solutionOrder = ArrayList<Int>(paths.size)
        val remaining = pathMap.keys.toMutableSet()
        var wave = 0

        while (remaining.isNotEmpty()) {
            val removable = ArrayList<Int>()
            for (id in remaining) {
                val p = pathMap.getValue(id)
                if (isRayClear(p, width, height, occupancy)) {
                    removable.add(id)
                }
            }
            if (removable.isEmpty()) {
                return SolveResult(
                    isSolvable = false,
                    solutionOrder = solutionOrder,
                    longestChain = wave,
                    remainingIds = remaining.toSet()
                )
            }
            wave++
            removable.sort()
            for (id in removable) {
                remaining.remove(id)
                solutionOrder.add(id)
                for (c in pathMap.getValue(id).cells) {
                    occupancy.remove(c)
                }
            }
        }

        return SolveResult(
            isSolvable = true,
            solutionOrder = solutionOrder,
            longestChain = wave,
            remainingIds = emptySet()
        )
    }

    /**
     * Picks a currently removable path that unlocks the most blocked paths.
     */
    fun pickBestHint(
        remainingPaths: List<ArrowPath>,
        width: Int,
        height: Int
    ): ArrowPath? {
        if (remainingPaths.isEmpty()) return null
        val occupancy = HashMap<Cell, Int>(remainingPaths.sumOf { it.cells.size } * 2)
        for (p in remainingPaths) {
            for (c in p.cells) occupancy[c] = p.id
        }

        val freePaths = remainingPaths.filter { isRayClear(it, width, height, occupancy) }
        if (freePaths.isEmpty()) return null

        // Count how many paths reference each free path as a blocker
        val unlockScore = HashMap<Int, Int>()
        for (p in remainingPaths) {
            val blockers = blockersForPath(p, width, height, occupancy)
            for (b in blockers) {
                unlockScore[b] = (unlockScore[b] ?: 0) + 1
            }
        }
        return freePaths.maxByOrNull { unlockScore[it.id] ?: 0 } ?: freePaths.first()
    }
}
