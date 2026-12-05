package com.example.game

data class GridCell(val col: Int, val row: Int)

data class GridPoint(val col: Float, val row: Float)

/**
 * Pure-Kotlin geometry for a classic 15x15 Ludo board.
 * All cell coordinates, yard slots, home triangle slots, and cluster offsets are precomputed once
 * so rendering and animations perform zero object allocations per frame.
 */
object BoardLayout {
    const val GRID_SIZE = 15

    val OUTER_TRACK: List<GridCell> = listOf(
        // 0..4: Red start arm moving right
        GridCell(1, 6),  // 0 - Red Start (SAFE)
        GridCell(2, 6),  // 1
        GridCell(3, 6),  // 2
        GridCell(4, 6),  // 3
        GridCell(5, 6),  // 4
        // 5..10: Top arm left column moving up
        GridCell(6, 5),  // 5
        GridCell(6, 4),  // 6
        GridCell(6, 3),  // 7
        GridCell(6, 2),  // 8 - Star (SAFE)
        GridCell(6, 1),  // 9
        GridCell(6, 0),  // 10
        // 11..12: Top edge moving right
        GridCell(7, 0),  // 11 - Green home entry
        GridCell(8, 0),  // 12
        // 13..17: Top arm right column moving down
        GridCell(8, 1),  // 13 - Green Start (SAFE)
        GridCell(8, 2),  // 14
        GridCell(8, 3),  // 15
        GridCell(8, 4),  // 16
        GridCell(8, 5),  // 17
        // 18..23: Right arm top row moving right
        GridCell(9, 6),  // 18
        GridCell(10, 6), // 19
        GridCell(11, 6), // 20
        GridCell(12, 6), // 21 - Star (SAFE)
        GridCell(13, 6), // 22
        GridCell(14, 6), // 23
        // 24..25: Right edge moving down
        GridCell(14, 7), // 24 - Yellow home entry
        GridCell(14, 8), // 25
        // 26..30: Right arm bottom row moving left
        GridCell(13, 8), // 26 - Yellow Start (SAFE)
        GridCell(12, 8), // 27
        GridCell(11, 8), // 28
        GridCell(10, 8), // 29
        GridCell(9, 8),  // 30
        // 31..36: Bottom arm right column moving down
        GridCell(8, 9),  // 31
        GridCell(8, 10), // 32
        GridCell(8, 11), // 33
        GridCell(8, 12), // 34 - Star (SAFE)
        GridCell(8, 13), // 35
        GridCell(8, 14), // 36
        // 37..38: Bottom edge moving left
        GridCell(7, 14), // 37 - Blue home entry
        GridCell(6, 14), // 38
        // 39..43: Bottom arm left column moving up
        GridCell(6, 13), // 39 - Blue Start (SAFE)
        GridCell(6, 12), // 40
        GridCell(6, 11), // 41
        GridCell(6, 10), // 42
        GridCell(6, 9),  // 43
        // 44..49: Left arm bottom row moving left
        GridCell(5, 8),  // 44
        GridCell(4, 8),  // 45
        GridCell(3, 8),  // 46
        GridCell(2, 8),  // 47 - Star (SAFE)
        GridCell(1, 8),  // 48
        GridCell(0, 8),  // 49
        // 50..51: Left edge moving up
        GridCell(0, 7),  // 50 - Red home entry
        GridCell(0, 6)   // 51
    )

    val STAR_TRACK_INDICES: Set<Int> = setOf(8, 21, 34, 47)

    val START_TRACK_INDICES: Map<PlayerColor, Int> = mapOf(
        PlayerColor.RED to 0,
        PlayerColor.GREEN to 13,
        PlayerColor.YELLOW to 26,
        PlayerColor.BLUE to 39
    )

    val SAFE_TRACK_INDICES: Set<Int> = STAR_TRACK_INDICES + START_TRACK_INDICES.values

    val HOME_COLUMN_CELLS: Map<PlayerColor, List<GridCell>> = mapOf(
        PlayerColor.RED to listOf(
            GridCell(1, 7), GridCell(2, 7), GridCell(3, 7), GridCell(4, 7), GridCell(5, 7)
        ),
        PlayerColor.GREEN to listOf(
            GridCell(7, 1), GridCell(7, 2), GridCell(7, 3), GridCell(7, 4), GridCell(7, 5)
        ),
        PlayerColor.YELLOW to listOf(
            GridCell(13, 7), GridCell(12, 7), GridCell(11, 7), GridCell(10, 7), GridCell(9, 7)
        ),
        PlayerColor.BLUE to listOf(
            GridCell(7, 13), GridCell(7, 12), GridCell(7, 11), GridCell(7, 10), GridCell(7, 9)
        )
    )

    private val yardOrigins: Array<GridCell> = arrayOf(
        GridCell(0, 0), // RED
        GridCell(9, 0), // GREEN
        GridCell(9, 9), // YELLOW
        GridCell(0, 9)  // BLUE
    )

    private val precomputedYardSlots: Array<Array<GridPoint>> = Array(4) { colorIdx ->
        val origin = yardOrigins[colorIdx]
        val ox = origin.col.toFloat()
        val oy = origin.row.toFloat()
        arrayOf(
            GridPoint(ox + 2.15f, oy + 2.15f),
            GridPoint(ox + 3.85f, oy + 2.15f),
            GridPoint(ox + 2.15f, oy + 3.85f),
            GridPoint(ox + 3.85f, oy + 3.85f)
        )
    }

    private val precomputedHomeSlots: Array<Array<GridPoint>> = arrayOf(
        // RED (Left triangle)
        arrayOf(
            GridPoint(6.42f, 7.05f),
            GridPoint(6.42f, 7.95f),
            GridPoint(6.92f, 7.25f),
            GridPoint(6.92f, 7.75f)
        ),
        // GREEN (Top triangle)
        arrayOf(
            GridPoint(7.05f, 6.42f),
            GridPoint(7.95f, 6.42f),
            GridPoint(7.25f, 6.92f),
            GridPoint(7.75f, 6.92f)
        ),
        // YELLOW (Right triangle)
        arrayOf(
            GridPoint(8.58f, 7.05f),
            GridPoint(8.58f, 7.95f),
            GridPoint(8.08f, 7.25f),
            GridPoint(8.08f, 7.75f)
        ),
        // BLUE (Bottom triangle)
        arrayOf(
            GridPoint(7.05f, 8.58f),
            GridPoint(7.95f, 8.58f),
            GridPoint(7.25f, 8.08f),
            GridPoint(7.75f, 8.08f)
        )
    )

    // Precomputed [color.ordinal][progress] for progress 0..55 (outer track + home column)
    private val precomputedPathPoints: Array<Array<GridPoint>> = Array(4) { colorIdx ->
        val color = PlayerColor.entries[colorIdx]
        val homeCols = HOME_COLUMN_CELLS.getValue(color)
        Array(FINISHED_PROGRESS) { progress ->
            if (progress <= MAX_TRACK_PROGRESS) {
                val trackIdx = (color.startTrackIndex + progress) % OUTER_TRACK_LENGTH
                val cell = OUTER_TRACK[trackIdx]
                GridPoint(cell.col + 0.5f, cell.row + 0.5f)
            } else {
                val homeIdx = progress - (MAX_TRACK_PROGRESS + 1)
                val cell = homeCols[homeIdx]
                GridPoint(cell.col + 0.5f, cell.row + 0.5f)
            }
        }
    }

    // Precomputed cluster offsets for 2, 3, and 4+ shared tokens in a cell (zero allocations)
    private val clusterTwo = arrayOf(
        GridPoint(-0.20f, 0f),
        GridPoint(0.20f, 0f)
    )
    private val clusterThree = arrayOf(
        GridPoint(0f, -0.19f),
        GridPoint(-0.20f, 0.16f),
        GridPoint(0.20f, 0.16f)
    )
    private val clusterFour = arrayOf(
        GridPoint(-0.20f, -0.19f),
        GridPoint(0.20f, -0.19f),
        GridPoint(-0.20f, 0.19f),
        GridPoint(0.20f, 0.19f)
    )
    private val zeroOffset = GridPoint(0f, 0f)

    fun startCell(color: PlayerColor): GridCell =
        OUTER_TRACK[color.startTrackIndex]

    fun homeColumnCells(color: PlayerColor): List<GridCell> =
        HOME_COLUMN_CELLS.getValue(color)

    fun yardOrigin(color: PlayerColor): GridCell =
        yardOrigins[color.ordinal]

    fun yardSlotPositions(color: PlayerColor): Array<GridPoint> =
        precomputedYardSlots[color.ordinal]

    fun yardSlotPosition(color: PlayerColor, tokenId: Int): GridPoint =
        precomputedYardSlots[color.ordinal][tokenId.coerceIn(0, TOKENS_PER_PLAYER - 1)]

    fun homeTrianglePosition(color: PlayerColor, tokenId: Int): GridPoint =
        precomputedHomeSlots[color.ordinal][tokenId.coerceIn(0, TOKENS_PER_PLAYER - 1)]

    /**
     * O(1), allocation-free coordinate lookup for any token state (-1..56).
     */
    fun tokenGridPoint(color: PlayerColor, tokenId: Int, progress: Int): GridPoint = when {
        progress <= YARD_PROGRESS -> yardSlotPosition(color, tokenId)
        progress < FINISHED_PROGRESS -> precomputedPathPoints[color.ordinal][progress]
        else -> homeTrianglePosition(color, tokenId)
    }

    fun sharedCellOffset(slotIndex: Int, groupSize: Int): GridPoint = when {
        groupSize <= 1 -> zeroOffset
        groupSize == 2 -> clusterTwo[slotIndex.coerceIn(0, 1)]
        groupSize == 3 -> clusterThree[slotIndex.coerceIn(0, 2)]
        else -> clusterFour[slotIndex and 3]
    }

    fun isSafeTrackIndex(trackIndex: Int): Boolean = trackIndex in SAFE_TRACK_INDICES
}
