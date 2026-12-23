package com.example.game.engine

/**
 * Pure deterministic light-ray simulation engine implementing Section 3 rules.
 * Zero Android dependencies.
 */
object LightEngine {

    /**
     * Exact reflection mapping:
     * "/" : right->up, up->right, left->down, down->left
     * "\" : right->down, down->right, left->up, up->left
     */
    fun reflect(direction: Direction, orientation: Orientation): Direction = when (orientation) {
        Orientation.SLASH -> when (direction) {
            Direction.RIGHT -> Direction.UP
            Direction.UP -> Direction.RIGHT
            Direction.LEFT -> Direction.DOWN
            Direction.DOWN -> Direction.LEFT
        }
        Orientation.BACKSLASH -> when (direction) {
            Direction.RIGHT -> Direction.DOWN
            Direction.DOWN -> Direction.RIGHT
            Direction.LEFT -> Direction.UP
            Direction.UP -> Direction.LEFT
        }
    }

    /**
     * Full simulation returning segments (for rendering), lit crystal indices, and win state.
     * [stateMask] overrides rotatable object orientations (bit i = 1 -> BACKSLASH, 0 -> SLASH).
     */
    fun simulate(
        level: LevelData,
        stateMask: Int = level.initialMask,
        ignoreTypes: Set<ObjectType> = emptySet(),
    ): SimulationResult {
        val size = level.size
        val grid = IntArray(size * size) { -1 }
        val portalMap = HashMap<String, MutableList<Int>>()
        val rotatableBitByObj = IntArray(level.objects.size) { -1 }

        level.rotatableIndices.forEachIndexed { bit, objIdx ->
            rotatableBitByObj[objIdx] = bit
        }

        level.objects.forEachIndexed { idx, obj ->
            if (obj.type in ignoreTypes) return@forEachIndexed
            if (obj.x in 0 until size && obj.y in 0 until size) {
                grid[obj.y * size + obj.x] = idx
                if (obj.type == ObjectType.PORTAL && obj.pairId != null) {
                    portalMap.getOrPut(obj.pairId) { mutableListOf() }.add(idx)
                }
            }
        }

        fun orientationOf(objIdx: Int): Orientation {
            val bit = rotatableBitByObj[objIdx]
            return if (bit >= 0) {
                if ((stateMask and (1 shl bit)) != 0) Orientation.BACKSLASH else Orientation.SLASH
            } else {
                level.objects[objIdx].orientation ?: Orientation.SLASH
            }
        }

        // Visited state: (x, y, dir, color) packed into an int index
        val stateSpace = size * size * 16
        val visited = BooleanArray(stateSpace)

        data class Ray(val x: Int, val y: Int, val dir: Direction, val color: BeamColor)
        val queue = ArrayDeque<Ray>()
        val segments = mutableListOf<BeamSegment>()
        val litCrystals = mutableSetOf<Int>()
        val activePortalPairs = mutableSetOf<String>()

        // Seed rays from all sources (emitting white beam in fixed direction)
        level.objects.forEach { obj ->
            if (obj.type == ObjectType.SOURCE && obj.type !in ignoreTypes) {
                val dir = obj.direction ?: return@forEach
                queue.add(Ray(obj.x, obj.y, dir, BeamColor.WHITE))
            }
        }

        var safetySteps = 0
        val maxSafetySteps = stateSpace + 64

        while (queue.isNotEmpty() && safetySteps < maxSafetySteps) {
            safetySteps++
            val ray = queue.removeFirst()
            var cx = ray.x
            var cy = ray.y
            var dir = ray.dir
            var color = ray.color

            val nx = cx + dir.dx
            val ny = cy + dir.dy

            // Exits the board edge
            if (nx !in 0 until size || ny !in 0 until size) {
                segments.add(
                    BeamSegment(
                        fromX = cx.toFloat(),
                        fromY = cy.toFloat(),
                        toX = cx + dir.dx * 0.5f,
                        toY = cy + dir.dy * 0.5f,
                        color = color,
                        direction = dir,
                    )
                )
                continue
            }

            // Record segment into next cell center
            segments.add(
                BeamSegment(
                    fromX = cx.toFloat(),
                    fromY = cy.toFloat(),
                    toX = nx.toFloat(),
                    toY = ny.toFloat(),
                    color = color,
                    direction = dir,
                )
            )

            // Prevent loops with visited set of (x, y, direction, color)
            val stateKey = ((ny * size + nx) * 4 + dir.id) * 4 + color.id
            if (visited[stateKey]) continue
            visited[stateKey] = true

            cx = nx
            cy = ny
            val objIdx = grid[cy * size + cx]
            if (objIdx < 0) {
                // Empty cell: beam continues straight
                queue.add(Ray(cx, cy, dir, color))
                continue
            }

            val obj = level.objects[objIdx]
            when (obj.type) {
                ObjectType.SOURCE, ObjectType.WALL -> {
                    // Both block/absorb incoming beams
                }
                ObjectType.MIRROR -> {
                    val reflected = reflect(dir, orientationOf(objIdx))
                    queue.add(Ray(cx, cy, reflected, color))
                }
                ObjectType.SPLITTER -> {
                    // Straight beam + reflected beam
                    queue.add(Ray(cx, cy, dir, color))
                    val reflected = reflect(dir, orientationOf(objIdx))
                    queue.add(Ray(cx, cy, reflected, color))
                }
                ObjectType.FILTER -> {
                    val nextColor = obj.color ?: color
                    queue.add(Ray(cx, cy, dir, nextColor))
                }
                ObjectType.PORTAL -> {
                    val pair = obj.pairId?.let { portalMap[it] }
                    if (pair != null && pair.size == 2) {
                        val exitIdx = if (pair[0] == objIdx) pair[1] else pair[0]
                        val exitObj = level.objects[exitIdx]
                        activePortalPairs.add(obj.pairId)
                        // Exit portal continues in the exact same direction
                        val exitKey = ((exitObj.y * size + exitObj.x) * 4 + dir.id) * 4 + color.id
                        if (!visited[exitKey]) {
                            visited[exitKey] = true
                            queue.add(Ray(exitObj.x, exitObj.y, dir, color))
                        }
                    } else {
                        // Unpaired portal acts as pass-through fallback
                        queue.add(Ray(cx, cy, dir, color))
                    }
                }
                ObjectType.CRYSTAL -> {
                    val crystalColor = obj.color ?: BeamColor.WHITE
                    if (color == crystalColor) {
                        litCrystals.add(objIdx)
                    }
                    // Beam passes straight through crystal regardless of color match
                    queue.add(Ray(cx, cy, dir, color))
                }
            }
        }

        val totalCrystals = level.crystalIndices.count { level.objects[it].type !in ignoreTypes }
        val isWin = totalCrystals > 0 && litCrystals.size == totalCrystals

        return SimulationResult(
            segments = segments,
            litCrystalIndices = litCrystals,
            isWin = isWin,
            activePortalPairs = activePortalPairs,
        )
    }

    /**
     * Convenience helper returning just the orientation map for UI animation state.
     */
    fun orientationMap(level: LevelData, stateMask: Int): Map<Int, Orientation> {
        val map = HashMap<Int, Orientation>(level.rotatableIndices.size)
        level.rotatableIndices.forEachIndexed { bit, objIdx ->
            map[objIdx] = if ((stateMask and (1 shl bit)) != 0) Orientation.BACKSLASH else Orientation.SLASH
        }
        return map
    }

    /**
     * Fast zero-allocation win check used by the brute-force solver.
     */
    internal class FastEvaluator(
        val level: LevelData,
        ignoreTypes: Set<ObjectType> = emptySet(),
    ) {
        val size = level.size
        private val cellCount = size * size
        private val objType = IntArray(cellCount) { -1 } // -1 empty, 0..6 ObjectType ordinal
        private val objColor = IntArray(cellCount) { -1 }
        private val objFixedOrient = IntArray(cellCount) { 0 } // 0 slash, 1 backslash
        private val objRotBit = IntArray(cellCount) { -1 }
        private val objPortalExit = IntArray(cellCount) { -1 }
        private val objCrystalIdx = IntArray(cellCount) { -1 }
        private val crystalCount: Int
        private val sourceCells: IntArray
        private val sourceDirs: IntArray
        private val dx = intArrayOf(0, 1, 0, -1)
        private val dy = intArrayOf(-1, 0, 1, 0)
        private val reflectSlash = intArrayOf(1, 0, 3, 2) // U->R, R->U, D->L, L->D
        private val reflectBack = intArrayOf(3, 2, 1, 0)  // U->L, R->D, D->R, L->U

        // Preallocated buffers for zero-GC evaluation
        private val visitedStamp = IntArray(cellCount * 16)
        private val queue = IntArray(cellCount * 16 + 64)
        private var currentStamp = 0

        init {
            val portalGroups = HashMap<String, MutableList<Int>>()
            val srcCellsList = mutableListOf<Int>()
            val srcDirsList = mutableListOf<Int>()
            val rotBitMap = HashMap<Int, Int>()
            level.rotatableIndices.forEachIndexed { bit, objIdx -> rotBitMap[objIdx] = bit }

            var cIdx = 0
            level.objects.forEachIndexed { idx, obj ->
                if (obj.type in ignoreTypes) return@forEachIndexed
                if (obj.x !in 0 until size || obj.y !in 0 until size) return@forEachIndexed
                val cell = obj.y * size + obj.x
                objType[cell] = obj.type.ordinal
                objColor[cell] = obj.color?.id ?: 0
                objFixedOrient[cell] = if (obj.orientation == Orientation.BACKSLASH) 1 else 0
                objRotBit[cell] = rotBitMap[idx] ?: -1
                when (obj.type) {
                    ObjectType.SOURCE -> {
                        val d = obj.direction ?: return@forEachIndexed
                        srcCellsList.add(cell)
                        srcDirsList.add(d.id)
                    }
                    ObjectType.PORTAL -> {
                        if (obj.pairId != null) {
                            portalGroups.getOrPut(obj.pairId) { mutableListOf() }.add(cell)
                        }
                    }
                    ObjectType.CRYSTAL -> {
                        objCrystalIdx[cell] = cIdx++
                    }
                    else -> Unit
                }
            }
            crystalCount = cIdx
            sourceCells = srcCellsList.toIntArray()
            sourceDirs = srcDirsList.toIntArray()

            portalGroups.values.forEach { cells ->
                if (cells.size == 2) {
                    objPortalExit[cells[0]] = cells[1]
                    objPortalExit[cells[1]] = cells[0]
                }
            }
        }

        fun isWinning(stateMask: Int): Boolean {
            if (crystalCount == 0) return false
            currentStamp++
            if (currentStamp == Int.MAX_VALUE) {
                visitedStamp.fill(0)
                currentStamp = 1
            }
            val stamp = currentStamp
            val targetMask = (1L shl crystalCount) - 1L
            var litMask = 0L

            var head = 0
            var tail = 0
            for (i in sourceCells.indices) {
                // Pack (cell, dir, color=0) into Int
                queue[tail++] = (sourceCells[i] shl 4) or (sourceDirs[i] shl 2)
            }

            while (head < tail) {
                val packed = queue[head++]
                val cell = packed ushr 4
                val dir = (packed ushr 2) and 3
                val color = packed and 3

                val cx = cell % size
                val cy = cell / size
                val nx = cx + dx[dir]
                val ny = cy + dy[dir]
                if (nx < 0 || nx >= size || ny < 0 || ny >= size) continue

                val nextCell = ny * size + nx
                val stateKey = (nextCell shl 4) or (dir shl 2) or color
                if (visitedStamp[stateKey] == stamp) continue
                visitedStamp[stateKey] = stamp

                val type = objType[nextCell]
                if (type == -1) {
                    queue[tail++] = stateKey
                    continue
                }

                when (type) {
                    0, 1 -> Unit // SOURCE, WALL
                    2 -> { // MIRROR
                        val bit = objRotBit[nextCell]
                        val orient = if (bit >= 0) (stateMask ushr bit) and 1 else objFixedOrient[nextCell]
                        val nDir = if (orient == 0) reflectSlash[dir] else reflectBack[dir]
                        queue[tail++] = (nextCell shl 4) or (nDir shl 2) or color
                    }
                    3 -> { // SPLITTER
                        val bit = objRotBit[nextCell]
                        val orient = if (bit >= 0) (stateMask ushr bit) and 1 else objFixedOrient[nextCell]
                        val nDir = if (orient == 0) reflectSlash[dir] else reflectBack[dir]
                        queue[tail++] = (nextCell shl 4) or (dir shl 2) or color
                        queue[tail++] = (nextCell shl 4) or (nDir shl 2) or color
                    }
                    4 -> { // FILTER
                        val nColor = objColor[nextCell]
                        queue[tail++] = (nextCell shl 4) or (dir shl 2) or nColor
                    }
                    5 -> { // PORTAL
                        val exitCell = objPortalExit[nextCell]
                        if (exitCell >= 0) {
                            val exitKey = (exitCell shl 4) or (dir shl 2) or color
                            if (visitedStamp[exitKey] != stamp) {
                                visitedStamp[exitKey] = stamp
                                queue[tail++] = exitKey
                            }
                        } else {
                            queue[tail++] = stateKey
                        }
                    }
                    6 -> { // CRYSTAL
                        if (color == objColor[nextCell]) {
                            litMask = litMask or (1L shl objCrystalIdx[nextCell])
                        }
                        queue[tail++] = stateKey
                    }
                }
            }
            return litMask == targetMask
        }
    }
}
