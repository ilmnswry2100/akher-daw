package com.example.game.engine

/**
 * Pure Kotlin JSON parser for levels.json (zero Android or third-party dependencies).
 */
object LevelJsonParser {

    fun parseLevels(json: String): List<LevelData> {
        val root = SimpleJson.parse(json)
        val array = when (root) {
            is List<*> -> root
            is Map<*, *> -> root["levels"] as? List<*>
                ?: throw IllegalArgumentException("Expected 'levels' array in JSON")
            else -> throw IllegalArgumentException("Invalid JSON root for levels")
        }

        return array.map { item ->
            val obj = item as? Map<*, *> ?: throw IllegalArgumentException("Level entry must be object")
            val id = obj["id"] as? String ?: throw IllegalArgumentException("Missing level id")
            val world = (obj["world"] as Number).toInt()
            val index = (obj["index"] as Number).toInt()
            val size = (obj["size"] as Number).toInt()
            val rawObjects = obj["objects"] as? List<*>
                ?: throw IllegalArgumentException("Missing objects array in level $id")

            val objects = rawObjects.map { raw ->
                val map = raw as? Map<*, *> ?: throw IllegalArgumentException("Invalid object in level $id")
                LevelObject(
                    type = ObjectType.fromWire(map["type"] as String),
                    x = (map["x"] as Number).toInt(),
                    y = (map["y"] as Number).toInt(),
                    orientation = (map["orientation"] as? String)?.let(Orientation::fromWire),
                    direction = (map["direction"] as? String)?.let(Direction::fromWire),
                    color = (map["color"] as? String)?.let(BeamColor::fromWire),
                    pairId = map["pairId"] as? String,
                    fixed = (map["fixed"] as? Boolean) ?: false,
                )
            }
            LevelData(id = id, world = world, index = index, size = size, objects = objects)
        }
    }
}

/**
 * Minimal strict JSON parser usable in both Android runtime and pure JVM unit tests.
 */
internal class SimpleJson private constructor(private val input: String) {
    private var pos = 0

    companion object {
        fun parse(json: String): Any? = SimpleJson(json).run {
            skipWhitespace()
            val value = parseValue()
            skipWhitespace()
            value
        }
    }

    private fun skipWhitespace() {
        while (pos < input.length && input[pos].isWhitespace()) pos++
    }

    private fun parseValue(): Any? {
        skipWhitespace()
        if (pos >= input.length) throw IllegalArgumentException("Unexpected end of JSON")
        return when (val ch = input[pos]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> { expectLiteral("true"); true }
            'f' -> { expectLiteral("false"); false }
            'n' -> { expectLiteral("null"); null }
            '-', in '0'..'9' -> parseNumber()
            else -> throw IllegalArgumentException("Unexpected char '$ch' at $pos")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        pos++ // '{'
        val map = LinkedHashMap<String, Any?>()
        skipWhitespace()
        if (pos < input.length && input[pos] == '}') {
            pos++
            return map
        }
        while (pos < input.length) {
            skipWhitespace()
            val key = parseString()
            skipWhitespace()
            if (pos >= input.length || input[pos] != ':') {
                throw IllegalArgumentException("Expected ':' at $pos")
            }
            pos++
            val value = parseValue()
            map[key] = value
            skipWhitespace()
            if (pos < input.length && input[pos] == ',') {
                pos++
            } else if (pos < input.length && input[pos] == '}') {
                pos++
                return map
            } else {
                throw IllegalArgumentException("Expected ',' or '}' at $pos")
            }
        }
        throw IllegalArgumentException("Unterminated JSON object")
    }

    private fun parseArray(): List<Any?> {
        pos++ // '['
        val list = mutableListOf<Any?>()
        skipWhitespace()
        if (pos < input.length && input[pos] == ']') {
            pos++
            return list
        }
        while (pos < input.length) {
            list.add(parseValue())
            skipWhitespace()
            if (pos < input.length && input[pos] == ',') {
                pos++
            } else if (pos < input.length && input[pos] == ']') {
                pos++
                return list
            } else {
                throw IllegalArgumentException("Expected ',' or ']' at $pos")
            }
        }
        throw IllegalArgumentException("Unterminated JSON array")
    }

    private fun parseString(): String {
        if (input[pos] != '"') throw IllegalArgumentException("Expected '\"' at $pos")
        pos++
        val sb = StringBuilder()
        while (pos < input.length) {
            val ch = input[pos++]
            if (ch == '"') return sb.toString()
            if (ch == '\\') {
                if (pos >= input.length) throw IllegalArgumentException("Unterminated escape")
                when (val esc = input[pos++]) {
                    '"', '\\', '/' -> sb.append(esc)
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        val hex = input.substring(pos, pos + 4)
                        sb.append(hex.toInt(16).toChar())
                        pos += 4
                    }
                    else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                }
            } else {
                sb.append(ch)
            }
        }
        throw IllegalArgumentException("Unterminated JSON string")
    }

    private fun parseNumber(): Number {
        val start = pos
        if (input[pos] == '-') pos++
        while (pos < input.length && input[pos].isDigit()) pos++
        var isDouble = false
        if (pos < input.length && input[pos] == '.') {
            isDouble = true
            pos++
            while (pos < input.length && input[pos].isDigit()) pos++
        }
        if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
            isDouble = true
            pos++
            if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
            while (pos < input.length && input[pos].isDigit()) pos++
        }
        val token = input.substring(start, pos)
        return if (isDouble) token.toDouble() else token.toLong()
    }

    private fun expectLiteral(literal: String) {
        if (!input.startsWith(literal, pos)) {
            throw IllegalArgumentException("Expected '$literal' at $pos")
        }
        pos += literal.length
    }
}
