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
    fun sampleMask(template: SilhouetteTemplate, width: Int, height: Int): Array<BooleanArray> {
        val srcH = template.rows.size
        val srcW = template.rows.maxOf { it.length }
        val mask = Array(height) { BooleanArray(width) }

        for (y in 0 until height) {
            val sy = ((y + 0.5f) / height * srcH).toInt().coerceIn(0, srcH - 1)
            val row = template.rows[sy]
            for (x in 0 until width) {
                val sx = ((x + 0.5f) / width * srcW).toInt().coerceIn(0, row.length - 1)
                mask[y][x] = row[sx] == '#'
            }
        }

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

    fun pickTemplateForLevel(levelNumber: Int): SilhouetteTemplate {
        val index = (levelNumber - 5).coerceAtLeast(0) % templates.size
        return templates[index]
    }
}
