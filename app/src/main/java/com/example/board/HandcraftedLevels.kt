package com.example.board

/**
 * Handcrafted tutorial and early milestone levels (Levels 1-4 guaranteed, plus featured levels).
 */
object HandcraftedLevels {

    fun getOverride(levelNumber: Int): LevelData? = when (levelNumber) {
        1 -> buildLevel1()
        2 -> buildLevel2()
        3 -> buildLevel3()
        4 -> buildLevel4()
        else -> null
    }

    private fun buildLevel1(): LevelData {
        // Single U-shaped arrow path on a 3x3 board for first-tap tutorial
        val width = 3
        val height = 3
        val mask = SilhouetteLibrary.rectangleMask(width, height)
        val path = ArrowPath(
            id = 1,
            cells = listOf(
                Cell(0, 0), Cell(0, 1), Cell(0, 2),
                Cell(1, 2), Cell(2, 2), Cell(2, 1), Cell(2, 0)
            ),
            headDir = Direction.UP
        )
        return LevelData(
            levelNumber = 1,
            width = width,
            height = height,
            mask = mask,
            paths = listOf(path),
            drops = 3,
            isHard = false,
            shapeName = "U-Turn",
            solutionOrder = listOf(1),
            longestChain = 1
        )
    }

    private fun buildLevel2(): LevelData {
        // Teaches blocked path (red) vs clear path (green): Path 2 blocks Path 1
        val width = 4
        val height = 4
        val mask = SilhouetteLibrary.rectangleMask(width, height)
        val p1 = ArrowPath(
            id = 1,
            cells = listOf(Cell(0, 2), Cell(0, 1), Cell(1, 1)),
            headDir = Direction.RIGHT
        )
        val p2 = ArrowPath(
            id = 2,
            cells = listOf(Cell(2, 2), Cell(2, 1), Cell(2, 0)),
            headDir = Direction.UP
        )
        val p3 = ArrowPath(
            id = 3,
            cells = listOf(Cell(3, 3), Cell(2, 3), Cell(1, 3), Cell(0, 3)),
            headDir = Direction.LEFT
        )
        val paths = listOf(p1, p2, p3)
        val solve = LevelSolver.solve(paths, width, height)
        return LevelData(
            levelNumber = 2,
            width = width,
            height = height,
            mask = mask,
            paths = paths,
            drops = 3,
            isHard = false,
            shapeName = "Steps",
            solutionOrder = solve.solutionOrder,
            longestChain = solve.longestChain
        )
    }

    private fun buildLevel3(): LevelData {
        // Introduces multi-turn chain and Hint button
        val width = 5
        val height = 5
        val mask = SilhouetteLibrary.rectangleMask(width, height)
        val p1 = ArrowPath(
            id = 1,
            cells = listOf(Cell(1, 1), Cell(2, 1), Cell(2, 2)),
            headDir = Direction.DOWN
        )
        val p2 = ArrowPath(
            id = 2,
            cells = listOf(Cell(1, 3), Cell(2, 3), Cell(3, 3)),
            headDir = Direction.RIGHT
        )
        val p3 = ArrowPath(
            id = 3,
            cells = listOf(Cell(4, 4), Cell(4, 3), Cell(4, 2), Cell(4, 1)),
            headDir = Direction.UP
        )
        val p4 = ArrowPath(
            id = 4,
            cells = listOf(Cell(0, 4), Cell(0, 3), Cell(0, 2), Cell(0, 1), Cell(0, 0)),
            headDir = Direction.UP
        )
        val p5 = ArrowPath(
            id = 5,
            cells = listOf(Cell(3, 0), Cell(2, 0), Cell(1, 0)),
            headDir = Direction.LEFT
        )
        val paths = listOf(p1, p2, p3, p4, p5)
        val solve = LevelSolver.solve(paths, width, height)
        return LevelData(
            levelNumber = 3,
            width = width,
            height = height,
            mask = mask,
            paths = paths,
            drops = 3,
            isHard = false,
            shapeName = "Courtyard",
            solutionOrder = solve.solutionOrder,
            longestChain = solve.longestChain
        )
    }

    private fun buildLevel4(): LevelData {
        val width = 6
        val height = 6
        val mask = SilhouetteLibrary.rectangleMask(width, height)
        val p1 = ArrowPath(1, listOf(Cell(1, 1), Cell(2, 1), Cell(3, 1)), Direction.RIGHT)
        val p2 = ArrowPath(2, listOf(Cell(4, 2), Cell(4, 1), Cell(4, 0)), Direction.UP)
        val p3 = ArrowPath(3, listOf(Cell(1, 2), Cell(2, 2), Cell(2, 3), Cell(3, 3)), Direction.RIGHT)
        val p4 = ArrowPath(4, listOf(Cell(4, 4), Cell(4, 3)), Direction.UP)
        val p5 = ArrowPath(5, listOf(Cell(5, 5), Cell(5, 4), Cell(5, 3), Cell(5, 2)), Direction.UP)
        val p6 = ArrowPath(6, listOf(Cell(0, 4), Cell(0, 3), Cell(0, 2), Cell(0, 1), Cell(0, 0)), Direction.UP)
        val p7 = ArrowPath(7, listOf(Cell(3, 5), Cell(2, 5), Cell(1, 5), Cell(0, 5)), Direction.LEFT)
        val paths = listOf(p1, p2, p3, p4, p5, p6, p7)
        val solve = LevelSolver.solve(paths, width, height)
        return LevelData(
            levelNumber = 4,
            width = width,
            height = height,
            mask = mask,
            paths = paths,
            drops = 3,
            isHard = false,
            shapeName = "Crossroads",
            solutionOrder = solve.solutionOrder,
            longestChain = solve.longestChain
        )
    }
}
