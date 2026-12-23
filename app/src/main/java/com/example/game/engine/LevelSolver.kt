package com.example.game.engine

/**
 * Brute-force solver over all rotatable states (2^N, where N <= 16) and full level validator.
 */
object LevelSolver {

    /**
     * Enumerates every rotatable configuration and returns all winning state masks
     * and the minimum number of taps from the level's initial state.
     */
    fun solve(
        level: LevelData,
        ignoreTypes: Set<ObjectType> = emptySet(),
    ): SolutionReport {
        val rotCount = level.rotatableIndices.size
        require(rotCount <= 16) { "Level ${level.id} has $rotCount rotatable objects (max 16)" }

        val evaluator = LightEngine.FastEvaluator(level, ignoreTypes)
        val totalStates = 1 shl rotCount
        val initial = level.initialMask
        val solutions = mutableListOf<Int>()
        var minTaps = Int.MAX_VALUE
        var initialSolved = false

        for (mask in 0 until totalStates) {
            if (evaluator.isWinning(mask)) {
                solutions.add(mask)
                val taps = Integer.bitCount(mask xor initial)
                if (taps < minTaps) minTaps = taps
                if (mask == initial) initialSolved = true
            }
        }

        return SolutionReport(
            solutions = solutions,
            minTaps = if (solutions.isEmpty()) -1 else minTaps,
            initialStateSolved = initialSolved,
        )
    }

    /**
     * Finds a hint suggestion from the player's current state, respecting already locked objects.
     * Picks one wrong rotatable object from the closest valid solution.
     */
    fun findHint(
        level: LevelData,
        currentMask: Int,
        lockedObjectIndices: Set<Int>,
    ): HintSuggestion? {
        val rotIndices = level.rotatableIndices
        var lockedMask = 0
        var lockedValue = 0
        rotIndices.forEachIndexed { bit, objIdx ->
            if (objIdx in lockedObjectIndices) {
                lockedMask = lockedMask or (1 shl bit)
                if ((currentMask and (1 shl bit)) != 0) {
                    lockedValue = lockedValue or (1 shl bit)
                }
            }
        }

        val evaluator = LightEngine.FastEvaluator(level)
        val rotCount = rotIndices.size
        val totalStates = 1 shl rotCount
        var bestMask = -1
        var bestDistance = Int.MAX_VALUE

        for (mask in 0 until totalStates) {
            if ((mask and lockedMask) != lockedValue) continue
            val dist = Integer.bitCount(mask xor currentMask)
            if (dist >= bestDistance) continue
            if (evaluator.isWinning(mask)) {
                bestDistance = dist
                bestMask = mask
                if (dist == 0) break
            }
        }

        if (bestMask < 0 || bestDistance == 0) return null

        // Pick the first unlocked bit that differs from the closest solution
        val diff = bestMask xor currentMask
        for (bit in 0 until rotCount) {
            if ((diff and (1 shl bit)) != 0) {
                val objIdx = rotIndices[bit]
                if (objIdx !in lockedObjectIndices) {
                    val target = if ((bestMask and (1 shl bit)) != 0) Orientation.BACKSLASH else Orientation.SLASH
                    return HintSuggestion(
                        objectIndex = objIdx,
                        targetOrientation = target,
                        closestSolutionMask = bestMask,
                    )
                }
            }
        }
        return null
    }

    /**
     * Computes a canonical signature invariant under all 8 symmetries of the square (D4).
     * Two levels that are identical up to rotation or reflection produce the same signature.
     */
    fun canonicalSignature(level: LevelData): String {
        val n = level.size
        val variants = (0 until 8).map { sym ->
            val transformed = level.objects.map { obj ->
                val (tx, ty) = transformPoint(obj.x, obj.y, n, sym)
                val tDir = obj.direction?.let { transformDirection(it, sym) }
                val tOri = obj.orientation?.let { transformOrientation(it, sym) }
                // Include initial orientation for mirrors/splitters and fixed flag
                val colorTag = obj.color?.name ?: "-"
                val pairTag = if (obj.type == ObjectType.PORTAL) "P" else "-"
                "$tx,$ty:${obj.type.name}:${tOri?.symbol ?: "-"}:${tDir?.name ?: "-"}:$colorTag:$pairTag:${if (obj.fixed) 1 else 0}"
            }.sorted()
            "$n|${transformed.joinToString(";")}"
        }
        return variants.minOrNull().orEmpty()
    }

    private fun transformPoint(x: Int, y: Int, n: Int, sym: Int): Pair<Int, Int> {
        var px = x
        var py = y
        val rot = sym and 3
        repeat(rot) {
            val nx = n - 1 - py
            val ny = px
            px = nx
            py = ny
        }
        if ((sym and 4) != 0) {
            px = n - 1 - px
        }
        return px to py
    }

    private fun transformDirection(dir: Direction, sym: Int): Direction {
        var d = dir
        val rot = sym and 3
        repeat(rot) {
            d = when (d) {
                Direction.UP -> Direction.RIGHT
                Direction.RIGHT -> Direction.DOWN
                Direction.DOWN -> Direction.LEFT
                Direction.LEFT -> Direction.UP
            }
        }
        if ((sym and 4) != 0) {
            d = when (d) {
                Direction.LEFT -> Direction.RIGHT
                Direction.RIGHT -> Direction.LEFT
                else -> d
            }
        }
        return d
    }

    private fun transformOrientation(ori: Orientation, sym: Int): Orientation {
        // Every 90° rotation and every horizontal flip swaps "/" and "\"
        var o = ori
        val rot = sym and 3
        if ((rot and 1) != 0) o = o.toggled()
        if ((sym and 4) != 0) o = o.toggled()
        return o
    }

    /**
     * Validates a single level against all Section 4 & Section 5 constraints.
     */
    fun validateLevel(level: LevelData): LevelValidationResult {
        val issues = mutableListOf<String>()
        val size = level.size

        // Grid size bounds
        if (size !in level.allowedGridRange()) {
            issues.add("حجم الشبكة $size خارج النطاق المسموح ${level.allowedGridRange()}")
        }
        if (level.index == 10 && size != level.expectedMaxGridSize()) {
            issues.add("المرحلة 10 يجب أن تستخدم أكبر شبكة للحي (${level.expectedMaxGridSize()})")
        }

        // Rotatable object cap
        if (level.rotatableIndices.size > 16) {
            issues.add("عدد العناصر القابلة للتدوير (${level.rotatableIndices.size}) يتجاوز 16")
        }

        // Object bounds & collisions
        val occupied = mutableSetOf<Pair<Int, Int>>()
        val portalCounts = HashMap<String, Int>()
        var hasSource = false
        var hasCrystal = false

        level.objects.forEach { obj ->
            if (obj.x !in 0 until size || obj.y !in 0 until size) {
                issues.add("عنصر خارج حدود اللوحة: ${obj.type} في (${obj.x},${obj.y})")
            }
            if (!occupied.add(obj.x to obj.y)) {
                issues.add("تعارض عنصرين في الخلية (${obj.x},${obj.y})")
            }
            if (obj.type == ObjectType.SOURCE) hasSource = true
            if (obj.type == ObjectType.CRYSTAL) hasCrystal = true
            if (obj.type == ObjectType.PORTAL) {
                val id = obj.pairId
                if (id.isNullOrBlank()) {
                    issues.add("بوابة بدون معرف زوج (pairId)")
                } else {
                    portalCounts[id] = (portalGroupsCount(portalCounts, id)) + 1
                }
            }
            // World introduction checks
            when (obj.type) {
                ObjectType.SPLITTER -> if (level.world < 2) {
                    issues.add("تم تقديم المقسم قبل الحي 2")
                }
                ObjectType.FILTER -> if (level.world < 3) {
                    issues.add("تم تقديم المرشح قبل الحي 3")
                }
                ObjectType.CRYSTAL -> if (obj.color != null && obj.color != BeamColor.WHITE && level.world < 3) {
                    issues.add("تم تقديم بلورة ملونة قبل الحي 3")
                }
                ObjectType.PORTAL -> if (level.world < 4) {
                    issues.add("تم تقديم البوابة قبل الحي 4")
                }
                else -> Unit
            }
        }

        if (!hasSource) issues.add("لا يوجد مصدر ضوء في المرحلة")
        if (!hasCrystal) issues.add("لا توجد بلورة في المرحلة")

        portalCounts.forEach { (pid, count) ->
            if (count != 2) {
                issues.add("البوابة '$pid' غير مقترنة بشكل صحيح (العدد: $count)")
            }
        }

        // Brute-force solve check
        val report = if (level.rotatableIndices.size <= 16 && issues.none { it.contains("خارج") }) {
            solve(level)
        } else {
            return LevelValidationResult(level.id, level.world, level.index, null, 0, issues)
        }

        if (!report.isSolvable) {
            issues.add("المرحلة غير قابلة للحل")
        } else {
            if (report.initialStateSolved) {
                issues.add("المرحلة محلولة بالفعل في البداية")
            }
            val expectedRange = level.minTapsRange()
            if (report.minTaps !in expectedRange) {
                issues.add("الحد الأدنى للنقرات (${report.minTaps}) خارج النطاق $expectedRange")
            }
        }

        // Must require the world's new object in W2..W4
        if (report.isSolvable) {
            when (level.world) {
                2 -> {
                    val withoutSplitters = solve(level, setOf(ObjectType.SPLITTER))
                    if (withoutSplitters.isSolvable) {
                        issues.add("يمكن حل المرحلة بدون استخدام المقسمات")
                    }
                }
                3 -> {
                    val withoutFilters = solve(level, setOf(ObjectType.FILTER))
                    if (withoutFilters.isSolvable) {
                        issues.add("يمكن حل المرحلة بدون استخدام المرشحات")
                    }
                }
                4 -> {
                    val withoutPortals = solve(level, setOf(ObjectType.PORTAL))
                    if (withoutPortals.isSolvable) {
                        issues.add("يمكن حل المرحلة بدون استخدام البوابات")
                    }
                }
            }
        }

        return LevelValidationResult(
            levelId = level.id,
            world = level.world,
            index = level.index,
            minTaps = if (report.isSolvable) report.minTaps else null,
            solutionCount = report.solutions.size,
            issues = issues,
        )
    }

    private fun portalGroupsCount(map: Map<String, Int>, key: String): Int = map[key] ?: 0

    /**
     * Validates an entire list of levels including D4 duplicate detection.
     */
    fun validateAllLevels(levels: List<LevelData>): List<LevelValidationResult> {
        val seenSignatures = HashMap<String, String>()
        return levels.map { level ->
            val base = validateLevel(level)
            val sig = canonicalSignature(level)
            val existing = seenSignatures.putIfAbsent(sig, level.id)
            if (existing != null) {
                base.copy(issues = base.issues + "تطابق هندسي (دوران/انعكاس) مع المرحلة $existing")
            } else {
                base
            }
        }
    }

    /**
     * Built-in pure engine rule self-tests (used both by unit tests and /debug screen).
     */
    fun runEngineRuleChecks(): List<RuleCheckResult> {
        val results = mutableListOf<RuleCheckResult>()

        fun check(name: String, block: () -> Pair<Boolean, String>) {
            val (ok, detail) = try {
                block()
            } catch (t: Throwable) {
                false to (t.message ?: t.javaClass.simpleName)
            }
            results.add(RuleCheckResult(name, ok, detail))
        }

        check("انعكاس المرآة '/' و '\\'") {
            val ok = LightEngine.reflect(Direction.RIGHT, Orientation.SLASH) == Direction.UP &&
                LightEngine.reflect(Direction.UP, Orientation.SLASH) == Direction.RIGHT &&
                LightEngine.reflect(Direction.LEFT, Orientation.SLASH) == Direction.DOWN &&
                LightEngine.reflect(Direction.DOWN, Orientation.SLASH) == Direction.LEFT &&
                LightEngine.reflect(Direction.RIGHT, Orientation.BACKSLASH) == Direction.DOWN &&
                LightEngine.reflect(Direction.DOWN, Orientation.BACKSLASH) == Direction.RIGHT &&
                LightEngine.reflect(Direction.LEFT, Orientation.BACKSLASH) == Direction.UP &&
                LightEngine.reflect(Direction.UP, Orientation.BACKSLASH) == Direction.LEFT
            ok to "8/8 اتجاهات صحيحة"
        }

        check("الجدار يمتص الشعاع") {
            val lvl = LevelData("t_wall", 1, 1, 5, listOf(
                LevelObject(ObjectType.SOURCE, 0, 2, direction = Direction.RIGHT),
                LevelObject(ObjectType.WALL, 2, 2),
                LevelObject(ObjectType.CRYSTAL, 4, 2, color = BeamColor.WHITE),
            ))
            val res = LightEngine.simulate(lvl)
            (!res.isWin && res.litCrystalIndices.isEmpty()) to "الشعاع توقف عند الجدار"
        }

        check("المصدر يحجب الشعاع الوارد") {
            val lvl = LevelData("t_src_block", 1, 1, 5, listOf(
                LevelObject(ObjectType.SOURCE, 0, 2, direction = Direction.RIGHT),
                LevelObject(ObjectType.SOURCE, 2, 2, direction = Direction.DOWN),
                LevelObject(ObjectType.CRYSTAL, 4, 2, color = BeamColor.WHITE),
            ))
            val res = LightEngine.simulate(lvl)
            (!res.isWin && res.litCrystalIndices.isEmpty()) to "المصدر الثاني حجب الشعاع الأول"
        }

        check("المقسم يمرر ويعكس معاً") {
            val lvl = LevelData("t_split", 2, 1, 5, listOf(
                LevelObject(ObjectType.SOURCE, 0, 2, direction = Direction.RIGHT),
                LevelObject(ObjectType.SPLITTER, 2, 2, orientation = Orientation.SLASH, fixed = true),
                LevelObject(ObjectType.CRYSTAL, 4, 2, color = BeamColor.WHITE),
                LevelObject(ObjectType.CRYSTAL, 2, 0, color = BeamColor.WHITE),
            ))
            val res = LightEngine.simulate(lvl)
            res.isWin to "أضاء البلورتين في آن واحد"
        }

        check("المرشح يستبدل لون الشعاع") {
            val lvl = LevelData("t_filter", 3, 1, 6, listOf(
                LevelObject(ObjectType.SOURCE, 0, 2, direction = Direction.RIGHT),
                LevelObject(ObjectType.FILTER, 2, 2, color = BeamColor.RED),
                LevelObject(ObjectType.FILTER, 3, 2, color = BeamColor.BLUE),
                LevelObject(ObjectType.CRYSTAL, 5, 2, color = BeamColor.BLUE),
            ))
            val res = LightEngine.simulate(lvl)
            res.isWin to "تغير اللون من أبيض إلى أحمر ثم أزرق"
        }

        check("البلورة تضيء بلونها المطابق فقط وتمرر الشعاع") {
            val lvl = LevelData("t_crystal_pass", 3, 1, 6, listOf(
                LevelObject(ObjectType.SOURCE, 0, 2, direction = Direction.RIGHT),
                LevelObject(ObjectType.CRYSTAL, 2, 2, color = BeamColor.RED),
                LevelObject(ObjectType.CRYSTAL, 4, 2, color = BeamColor.WHITE),
            ))
            val res = LightEngine.simulate(lvl)
            (!res.isWin && res.litCrystalIndices.size == 1) to "مرت الأشعة عبر البلورة الحمراء وأضاءت البيضاء فقط"
        }

        check("البوابة تنقل الشعاع بنفس الاتجاه") {
            val lvl = LevelData("t_portal", 4, 1, 6, listOf(
                LevelObject(ObjectType.SOURCE, 0, 1, direction = Direction.RIGHT),
                LevelObject(ObjectType.PORTAL, 2, 1, pairId = "A"),
                LevelObject(ObjectType.PORTAL, 2, 4, pairId = "A"),
                LevelObject(ObjectType.CRYSTAL, 5, 4, color = BeamColor.WHITE),
            ))
            val res = LightEngine.simulate(lvl)
            (res.isWin && "A" in res.activePortalPairs) to "انتقل الشعاع إلى البوابة المقابلة بنفس الاتجاه"
        }

        check("منع الحلقات اللانهائية") {
            val lvl = LevelData("t_loop", 1, 1, 5, listOf(
                LevelObject(ObjectType.SOURCE, 0, 1, direction = Direction.RIGHT),
                LevelObject(ObjectType.MIRROR, 3, 1, orientation = Orientation.BACKSLASH, fixed = true),
                LevelObject(ObjectType.MIRROR, 3, 3, orientation = Orientation.SLASH, fixed = true),
                LevelObject(ObjectType.MIRROR, 1, 3, orientation = Orientation.BACKSLASH, fixed = true),
                LevelObject(ObjectType.SPLITTER, 1, 1, orientation = Orientation.SLASH, fixed = true),
                LevelObject(ObjectType.CRYSTAL, 2, 1, color = BeamColor.WHITE),
            ))
            val res = LightEngine.simulate(lvl)
            (res.segments.isNotEmpty() && res.isWin) to "اكتمل التحليل بأمان بدون تجميد"
        }

        check("إرجاع جميع الحلول والحد الأدنى للنقرات") {
            val lvl = LevelData("t_solver", 1, 1, 5, listOf(
                LevelObject(ObjectType.SOURCE, 0, 2, direction = Direction.RIGHT),
                LevelObject(ObjectType.MIRROR, 2, 2, orientation = Orientation.SLASH),
                LevelObject(ObjectType.CRYSTAL, 2, 4, color = BeamColor.WHITE),
            ))
            val report = solve(lvl)
            (report.isSolvable && report.minTaps == 1 && !report.initialStateSolved) to "الحد الأدنى = ${report.minTaps}"
        }

        return results
    }
}
