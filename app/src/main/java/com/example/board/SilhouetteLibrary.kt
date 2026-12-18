package com.example.board

import kotlin.math.roundToInt

data class SilhouetteTemplate(
    val name: String,
    val rows: List<String>
)

object SilhouetteLibrary {

    val templates: List<SilhouetteTemplate> = listOf(
        SilhouetteTemplate(
            name = "Heart",
            rows = listOf(
                ".###...###.",
                "#####.#####",
                "###########",
                "###########",
                ".#########.",
                "..#######..",
                "...#####...",
                "....###....",
                ".....#....."
            )
        ),
        SilhouetteTemplate(
            name = "Anchor",
            rows = listOf(
                "....###....",
                "...#...#...",
                "....###....",
                ".....#.....",
                "..#######..",
                ".....#.....",
                "#....#....#",
                "##...#...##",
                ".#########.",
                "...#####..."
            )
        ),
        SilhouetteTemplate(
            name = "Trophy",
            rows = listOf(
                ".#########.",
                "###########",
                "#.#######.#",
                "#.#######.#",
                "..#######..",
                "...#####...",
                "....###....",
                "....###....",
                "..#######..",
                ".#########."
            )
        ),
        SilhouetteTemplate(
            name = "Butterfly",
            rows = listOf(
                "###.....###",
                "####...####",
                "#####.#####",
                ".#########.",
                "..#######..",
                ".#########.",
                "#####.#####",
                "####...####",
                "##.......##"
            )
        ),
        SilhouetteTemplate(
            name = "Star",
            rows = listOf(
                ".....#.....",
                "....###....",
                "....###....",
                "###########",
                ".#########.",
                "..#######..",
                "..#######..",
                ".####.####.",
                "###.....###"
            )
        ),
        SilhouetteTemplate(
            name = "Tree",
            rows = listOf(
                "....###....",
                "...#####...",
                "..#######..",
                "...#####...",
                "..#######..",
                ".#########.",
                "###########",
                "....###....",
                "....###....",
                "...#####..."
            )
        ),
        SilhouetteTemplate(
            name = "Car",
            rows = listOf(
                "........... ",
                "...#####...",
                "..#######..",
                ".#########.",
                "###########",
                "###########",
                ".###...###.",
                "..#.....#.."
            ).map { it.trim() }
        ),
        SilhouetteTemplate(
            name = "House",
            rows = listOf(
                ".....#.....",
                "....###....",
                "...#####...",
                "..#######..",
                ".#########.",
                "###########",
                ".#########.",
                ".###...###.",
                ".###...###.",
                ".#########"
                    .let { "$it." }
            )
        ),
        SilhouetteTemplate(
            name = "Fish",
            rows = listOf(
                "....####...",
                "..#######..",
                ".#########.",
                "##########.",
                "###########",
                "##########.",
                ".#########.",
                "..#######..",
                "....####..."
            )
        ),
        SilhouetteTemplate(
            name = "Key",
            rows = listOf(
                "...#####...",
                "..##...##..",
                "..##...##..",
                "...#####...",
                ".....#.....",
                ".....###...",
                ".....#.....",
                ".....####..",
                ".....#.....",
                ".....#....."
            )
        ),
        SilhouetteTemplate(
            name = "Cup",
            rows = listOf(
                ".#######...",
                ".#########.",
                ".#######.##",
                ".#######.##",
                ".#########.",
                ".#######...",
                "..#####....",
                ".########.."
            )
        ),
        SilhouetteTemplate(
            name = "Rocket",
            rows = listOf(
                ".....#.....",
                "....###....",
                "...#####...",
                "...##.##...",
                "...#####...",
                "...#####...",
                "..#######..",
                ".###.#.###.",
                ".#...#...#."
            )
        ),
        SilhouetteTemplate(
            name = "Cat",
            rows = listOf(
                ".##.....##.",
                ".###...###.",
                ".#########.",
                ".##.###.##.",
                ".#########.",
                "..#######..",
                "..#######..",
                ".#########.",
                ".#########."
            )
        ),
        SilhouetteTemplate(
            name = "Dog",
            rows = listOf(
                ".##.....##.",
                "####...####",
                "###########",
                ".#########.",
                "..#######..",
                "..#######..",
                "..#######..",
                "..##...##..",
                "..##...##.."
            )
        ),
        SilhouetteTemplate(
            name = "Crown",
            rows = listOf(
                "#....#....#",
                "##..###..##",
                "###########",
                "###########",
                "###########",
                ".#########.",
                ".#########."
            )
        ),
        SilhouetteTemplate(
            name = "Crescent",
            rows = listOf(
                "...######..",
                "..#######..",
                ".#####.....",
                "#####......",
                "#####......",
                "#####......",
                ".#####.....",
                "..#######..",
                "...######.."
            )
        ),
        SilhouetteTemplate(
            name = "Leaf",
            rows = listOf(
                "......####.",
                "....######.",
                "...#######.",
                "..########.",
                ".########..",
                ".#######...",
                ".######....",
                "..###......",
                ".#........."
            )
        ),
        SilhouetteTemplate(
            name = "Umbrella",
            rows = listOf(
                "....###....",
                "..#######..",
                ".#########.",
                "###########",
                "###########",
                ".....#.....",
                ".....#.....",
                "...#.#.....",
                "....##....."
            )
        ),
        SilhouetteTemplate(
            name = "Bell",
            rows = listOf(
                "....###....",
                "...#####...",
                "...#####...",
                "..#######..",
                "..#######..",
                ".#########.",
                "###########",
                "....###...."
            )
        ),
        SilhouetteTemplate(
            name = "Diamond",
            rows = listOf(
                "...#####...",
                "..#######..",
                ".#########.",
                "###########",
                ".#########.",
                "..#######..",
                "...#####...",
                "....###....",
                ".....#....."
            )
        ),
        SilhouetteTemplate(
            name = "Arrow",
            rows = listOf(
                "....###....",
                "...#####...",
                "..#######..",
                ".#########.",
                "....###....",
                "....###....",
                "....###....",
                "....###....",
                "....###...."
            )
        ),
        SilhouetteTemplate(
            name = "Spiral",
            rows = listOf(
                ".#########.",
                "###########",
                "##.......##",
                "##.#####.##",
                "##.##.##.##",
                "##.##....##",
                "##.########",
                "##.........",
                ".##########"
            )
        )
    )

    fun rectangleMask(width: Int, height: Int): Array<BooleanArray> {
        return Array(height) { BooleanArray(width) { true } }
    }

    /**
     * Samples a template silhouette to the requested (width, height) grid.
     * Ensures the resulting mask is 4-connected or cleanly fillable with no isolated 1-cell islands.
     */
    fun sampleMask(
        template: SilhouetteTemplate,
        width: Int,
        height: Int,
        flipH: Boolean = false,
        flipV: Boolean = false
    ): Array<BooleanArray> {
        val srcH = template.rows.size
        val srcW = template.rows.maxOf { it.length }
        val mask = Array(height) { BooleanArray(width) }

        for (y in 0 until height) {
            val fy = if (flipV) (height - 1 - y) else y
            val sy = ((fy + 0.5f) / height * srcH).toInt().coerceIn(0, srcH - 1)
            val row = template.rows[sy]
            for (x in 0 until width) {
                val fx = if (flipH) (width - 1 - x) else x
                val sx = ((fx + 0.5f) / width * srcW).toInt().coerceIn(0, row.length - 1)
                mask[y][x] = row[sx] == '#'
            }
        }
        return cleanAndValidateMask(mask, width, height)
    }

    fun pickTemplateForLevel(levelNumber: Int): SilhouetteTemplate {
        val index = (levelNumber - 5).coerceAtLeast(0) % templates.size
        return templates[index]
    }

    /**
     * Returns an endlessly varied (shapeName, mask) pair for unlimited levels.
     * Uses classic templates first, then introduces mirrored variants and
     * procedural symmetric silhouettes so high levels stay fresh forever.
     */
    fun pickMaskForLevel(levelNumber: Int, width: Int, height: Int): Pair<String, Array<BooleanArray>> {
        val offset = (levelNumber - 5).coerceAtLeast(0)
        val cycle = offset / templates.size
        if (cycle == 0) {
            val t = templates[offset]
            return t.name to sampleMask(t, width, height)
        }
        // Alternate between procedural symmetric silhouettes and transformed templates
        return if (levelNumber % 3 == 0) {
            generateProceduralMask(levelNumber.toLong() * 6364136223846793005L + 1442695040888963407L, width, height)
        } else {
            val mixedIdx = ((offset * 7 + cycle * 3) % templates.size + templates.size) % templates.size
            val t = templates[mixedIdx]
            val flipH = (cycle % 2 == 1)
            val flipV = (cycle >= 2 && offset % 2 == 1)
            t.name to sampleMask(t, width, height, flipH = flipH, flipV = flipV)
        }
    }

    fun generateProceduralMask(seed: Long, width: Int, height: Int): Pair<String, Array<BooleanArray>> {
        val rng = kotlin.random.Random(seed)
        val mask = Array(height) { BooleanArray(width) }
        val halfW = (width + 1) / 2
        val mode = ((seed ushr 4) % 4).toInt().let { if (it < 0) -it else it }

        val shapeName = when (mode) {
            0 -> "Prism"
            1 -> "Totem"
            2 -> "Crest"
            else -> "Lotus"
        }

        // Build horizontally mirrored organic shape around a connected central spine
        var prevSpan = (halfW * 0.6f).toInt().coerceIn(2, halfW)
        for (y in 0 until height) {
            val ny = y.toFloat() / (height - 1).coerceAtLeast(1)
            val targetMax = when (mode) {
                0 -> { // Diamond/Prism taper
                    val d = 1f - kotlin.math.abs(ny - 0.5f) * 1.7f
                    (halfW * d.coerceIn(0.28f, 1f)).roundToInt()
                }
                1 -> { // Totem stepped silhouette
                    val step = if (y % 4 == 0) -1 else rng.nextInt(-1, 2)
                    (prevSpan + step).coerceIn(2, halfW)
                }
                2 -> { // Crest / Shield
                    val taper = if (ny > 0.65f) (1f - (ny - 0.65f) * 2.1f) else 0.92f
                    (halfW * taper.coerceIn(0.25f, 1f)).roundToInt()
                }
                else -> { // Wave / Lotus
                    val wave = 0.62f + 0.35f * kotlin.math.sin(ny * kotlin.math.PI * 2.0).toFloat()
                    (halfW * wave.coerceIn(0.28f, 1f)).roundToInt()
                }
            }.coerceIn(1, halfW)
            prevSpan = targetMax

            val startX = (halfW - targetMax).coerceIn(0, halfW - 1)
            for (x in startX until halfW) {
                mask[y][x] = true
                mask[y][width - 1 - x] = true
            }

            // Optional inner symmetric cutouts on wider boards
            if (width >= 10 && y in 2 until (height - 2) && targetMax >= 4 && rng.nextFloat() < 0.28f) {
                val holeX = halfW - 2
                if (holeX > startX) {
                    mask[y][holeX] = false
                    mask[y][width - 1 - holeX] = false
                }
            }
        }
        return shapeName to cleanAndValidateMask(mask, width, height)
    }

    private fun cleanAndValidateMask(
        mask: Array<BooleanArray>,
        width: Int,
        height: Int
    ): Array<BooleanArray> {
        // Remove single isolated cells that have 0 orthogonal neighbors inside the mask
        val cleaned = Array(height) { y -> mask[y].copyOf() }
        for (y in 0 until height) {
            for (x in 0 until width) {
                if (!mask[y][x]) continue
                var neighbors = 0
                if (x > 0 && mask[y][x - 1]) neighbors++
                if (x + 1 < width && mask[y][x + 1]) neighbors++
                if (y > 0 && mask[y - 1][x]) neighbors++
                if (y + 1 < height && mask[y + 1][x]) neighbors++
                if (neighbors == 0) {
                    cleaned[y][x] = false
                }
            }
        }

        // Fallback to full rectangle if sampling became empty on very tiny grids
        var activeCount = 0
        for (y in 0 until height) for (x in 0 until width) if (cleaned[y][x]) activeCount++
        if (activeCount < (width * height) / 4) {
            return rectangleMask(width, height)
        }
        return cleaned
    }
}
