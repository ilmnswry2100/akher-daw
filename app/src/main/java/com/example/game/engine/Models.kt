package com.example.game.engine

/**
 * Pure Kotlin models for the Last Light (آخر ضوء) optical puzzle engine.
 * Board coordinates: x grows LEFT to RIGHT (0..size-1), y grows TOP to BOTTOM (0..size-1).
 */
enum class Direction(val dx: Int, val dy: Int, val id: Int) {
    UP(0, -1, 0),
    RIGHT(1, 0, 1),
    DOWN(0, 1, 2),
    LEFT(-1, 0, 3);

    companion object {
        fun fromWire(value: String): Direction = when (value.lowercase()) {
            "up" -> UP
            "right" -> RIGHT
            "down" -> DOWN
            "left" -> LEFT
            else -> throw IllegalArgumentException("Unknown direction: $value")
        }
    }
}

enum class BeamColor(val id: Int) {
    WHITE(0),
    RED(1),
    BLUE(2),
    GREEN(3);

    companion object {
        fun fromWire(value: String): BeamColor = when (value.lowercase()) {
            "white" -> WHITE
            "red" -> RED
            "blue" -> BLUE
            "green" -> GREEN
            else -> throw IllegalArgumentException("Unknown color: $value")
        }
    }
}

enum class Orientation(val symbol: String) {
    SLASH("/"),
    BACKSLASH("\\");

    fun toggled(): Orientation = if (this == SLASH) BACKSLASH else SLASH

    companion object {
        fun fromWire(value: String): Orientation = when (value) {
            "/" -> SLASH
            "\\" -> BACKSLASH
            else -> throw IllegalArgumentException("Unknown orientation: $value")
        }
    }
}

enum class ObjectType {
    SOURCE,
    WALL,
    MIRROR,
    SPLITTER,
    FILTER,
    PORTAL,
    CRYSTAL;

    val isRotatableType: Boolean
        get() = this == MIRROR || this == SPLITTER

    companion object {
        fun fromWire(value: String): ObjectType = when (value.lowercase()) {
            "source" -> SOURCE
            "wall" -> WALL
            "mirror" -> MIRROR
            "splitter" -> SPLITTER
            "filter" -> FILTER
            "portal" -> PORTAL
            "crystal" -> CRYSTAL
            else -> throw IllegalArgumentException("Unknown object type: $value")
        }
    }
}

data class LevelObject(
    val type: ObjectType,
    val x: Int,
    val y: Int,
    val orientation: Orientation? = null,
    val direction: Direction? = null,
    val color: BeamColor? = null,
    val pairId: String? = null,
    val fixed: Boolean = false,
) {
    val isRotatable: Boolean
        get() = type.isRotatableType && !fixed
}

data class LevelData(
    val id: String,
    val world: Int,
    val index: Int,
    val size: Int,
    val objects: List<LevelObject>,
) {
    /** Indices into [objects] that are rotatable mirrors or splitters. */
    val rotatableIndices: List<Int> by lazy {
        objects.indices.filter { objects[it].isRotatable }
    }

    /** Indices into [objects] that are crystals. */
    val crystalIndices: List<Int> by lazy {
        objects.indices.filter { objects[it].type == ObjectType.CRYSTAL }
    }

    /** Initial bitmask of rotatable orientations: bit i = 1 means BACKSLASH, 0 means SLASH. */
    val initialMask: Int by lazy {
        var mask = 0
        rotatableIndices.forEachIndexed { bit, objIdx ->
            if (objects[objIdx].orientation == Orientation.BACKSLASH) {
                mask = mask or (1 shl bit)
            }
        }
        mask
    }

    fun minTapsRange(): IntRange = when (index) {
        1 -> 1..2
        2, 3 -> 2..3
        4 -> 3..4
        5 -> 2..3
        6, 7 -> 4..5
        8 -> 3..3
        9 -> 5..6
        10 -> 6..8
        else -> 1..8
    }

    fun expectedMaxGridSize(): Int = when (world) {
        1, 2 -> 6
        3, 4 -> 7
        5 -> 8
        else -> 8
    }

    fun allowedGridRange(): IntRange = when (world) {
        1, 2 -> 5..6
        3, 4 -> 6..7
        5 -> 7..8
        else -> 5..8
    }
}

/**
 * A beam segment drawn from the center of (fromX, fromY) to either the center of (toX, toY)
 * or the board edge (represented by fractional coordinates like -0.5 or size - 0.5).
 */
data class BeamSegment(
    val fromX: Float,
    val fromY: Float,
    val toX: Float,
    val toY: Float,
    val color: BeamColor,
    val direction: Direction,
    val isPortalExit: Boolean = false,
)

data class SimulationResult(
    val segments: List<BeamSegment>,
    val litCrystalIndices: Set<Int>,
    val isWin: Boolean,
    val activePortalPairs: Set<String>,
)

data class SolutionReport(
    val solutions: List<Int>,
    val minTaps: Int,
    val initialStateSolved: Boolean,
) {
    val isSolvable: Boolean get() = solutions.isNotEmpty()
}

data class HintSuggestion(
    val objectIndex: Int,
    val targetOrientation: Orientation,
    val closestSolutionMask: Int,
)

data class LevelValidationResult(
    val levelId: String,
    val world: Int,
    val index: Int,
    val minTaps: Int?,
    val solutionCount: Int,
    val issues: List<String>,
) {
    val passed: Boolean get() = issues.isEmpty()
}

data class RuleCheckResult(
    val name: String,
    val passed: Boolean,
    val detail: String = "",
)
