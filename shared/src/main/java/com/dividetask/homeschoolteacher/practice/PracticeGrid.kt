package com.dividetask.homeschoolteacher.practice

import kotlin.random.Random

/** The arithmetic a grid-backed lesson drills. */
enum class GridOperation { Add, Subtract, Multiply, Divide }

/**
 * Shared policy for the lessons that keep a grid of questions: which one to
 * ask next, and when one is finished.
 *
 * A cell holds how many times running its question has been answered right,
 * and is finished at [CELL_TARGET]. Unfinished questions are asked first,
 * and a lesson with none left is complete (see `LessonProgress`).
 *
 * Pure so it can be exercised in unit tests without Android ViewModels or
 * SharedPreferences — the ViewModels supply their own cell list and a
 * lookup into whatever grid they keep.
 *
 * ## Easy cells
 *
 * Some cells are barely worth drilling: adding or subtracting zero,
 * multiplying by zero or one, dividing by one. A learner gets them right
 * on sight, so asking them as often as `7 × 8` wastes the round. They need
 * [CELL_TARGET] in a row like any other, but are damped in two ways:
 *
 * - whenever a pool is drawn from, they carry [EASY_CELL_WEIGHT] — half
 *   the weight of an ordinary cell — so they come up half as often; and
 * - the easy cells *together* never take more than [EASY_SHARE_CAP] of a
 *   pool. Halving each cell is not enough on its own where most of a
 *   lesson's cells are easy: Multiplication Difficulty 0 has sixteen easy
 *   cells against nine ordinary ones, so half weight still leaves nearly
 *   half the round on `× 0` and `× 1`. The cap binds only in that case —
 *   every other lesson is already under it, and is left alone.
 *
 * ## Balanced operands
 *
 * A lesson's cells are not always spread evenly across its operands.
 * Division is the clear case: the dividend runs 1..24 and only the pairs
 * that divide exactly are ever asked, so `÷ 1` owns 24 of the 58 cells
 * while `÷ 5` and `÷ 6` own four each. Drawing uniformly over cells
 * spends a quarter of every round dividing by one, and halving the easy
 * cells only takes that to an eighth — the problem is the shape of the
 * cell space, not the weight of any one cell.
 *
 * A lesson can pass [choose] a `balanceBy` key. Every distinct key value
 * then comes up equally often however many cells it owns, because a
 * cell's weight is divided by the number of cells in the pool sharing its
 * key. It multiplies with the easy weight rather than replacing it.
 */
object PracticeGrid {

    /** Correct answers in a row that finish a question. */
    const val CELL_TARGET = 2

    /** Pick weight of an easy cell, against 1.0 for an ordinary one. */
    const val EASY_CELL_WEIGHT = 0.5

    /** Most of a pool the easy cells may take between them. */
    const val EASY_SHARE_CAP = 1.0 / 6.0

    /** Chance of picking from the whole grid, finished questions and all. */
    private const val WILDCARD_CHANCE = 0.10

    /**
     * Whether `a op b` is one of the cells a learner gets right on sight:
     * a zero operand in addition or subtraction, a zero or one operand in
     * multiplication, dividing by one (or, if a lesson ever asks it,
     * dividing zero by something).
     */
    fun isEasy(operation: GridOperation, a: Int, b: Int): Boolean = when (operation) {
        GridOperation.Add,
        GridOperation.Subtract -> a == 0 || b == 0
        GridOperation.Multiply -> a <= 1 || b <= 1
        // a is the dividend, b the divisor.
        GridOperation.Divide -> b <= 1 || a == 0
    }

    /** How many of [cells] are still short of [CELL_TARGET] in a row. */
    fun <T> left(cells: List<T>, value: (T) -> Int): Int =
        cells.count { value(it) < CELL_TARGET }

    /**
     * Pick the next cell to ask.
     *
     * One roll in ten draws from the whole grid. Otherwise the draw is from
     * the unfinished cells, those with the shortest run first — so a
     * question never asked, or just answered wrong, outranks one already
     * answered right once — and once none are left, from the whole grid
     * again. Easy cells are drawn at [EASY_CELL_WEIGHT] throughout.
     *
     * @param cells every cell the lesson can ask, as `(a, b)`.
     * @param value how many times running a cell was answered right.
     * @param previous the cell just asked, avoided when there is a choice.
     * @param balanceBy optional key whose every value should come up
     *   equally often regardless of how many cells carry it — see
     *   "Balanced operands" above. Division passes the divisor.
     */
    fun choose(
        cells: List<Pair<Int, Int>>,
        operation: GridOperation,
        value: (Int, Int) -> Int,
        previous: Pair<Int, Int>?,
        random: Random = Random,
        balanceBy: ((Int, Int) -> Int)? = null,
    ): Pair<Int, Int> = choose(
        cells = cells,
        value = { (a, b) -> value(a, b) },
        previous = previous,
        random = random,
        weight = { (a, b) ->
            if (isEasy(operation, a, b)) EASY_CELL_WEIGHT else 1.0
        },
        balanceBy = balanceBy?.let { key -> { (a, b): Pair<Int, Int> -> key(a, b) } },
        easy = { (a, b) -> isEasy(operation, a, b) },
    )

    /**
     * The same selection for a grid whose cells are not `(op1, op2)`
     * pairs — the binary lessons key theirs by `(operator, op1, op2)`.
     * [weight] defaults to the ordinary value, since only the arithmetic
     * grids have easy cells.
     */
    fun <T> choose(
        cells: List<T>,
        value: (T) -> Int,
        previous: T?,
        random: Random = Random,
        weight: (T) -> Double = { 1.0 },
        balanceBy: ((T) -> Int)? = null,
        easy: (T) -> Boolean = { false },
    ): T {
        require(cells.isNotEmpty()) { "No cells to choose from" }
        val unfinished = cells.filter { value(it) < CELL_TARGET }
        val basePool = if (unfinished.isEmpty() || random.nextDouble() < WILDCARD_CHANCE) {
            cells
        } else {
            val shortest = unfinished.minOf(value)
            unfinished.filter { value(it) == shortest }
        }
        val pool = if (previous != null && basePool.size > 1) {
            basePool.filter { it != previous }.ifEmpty { basePool }
        } else {
            basePool
        }
        return weightedPick(pool, weight, balanceBy, easy, random)
    }

    private fun <T> weightedPick(
        pool: List<T>,
        weight: (T) -> Double,
        balanceBy: ((T) -> Int)?,
        easy: (T) -> Boolean,
        random: Random,
    ): T {
        // Cells sharing a balance key split one key's worth of weight
        // between them, so every key is drawn equally often however many
        // cells it owns.
        val share: Map<Int, Int> = if (balanceBy == null) {
            emptyMap()
        } else {
            pool.groupingBy(balanceBy).eachCount()
        }
        val weights = pool.map { cell ->
            val w = weight(cell)
            if (balanceBy == null) w else w / (share[balanceBy(cell)] ?: 1)
        }.toMutableList()

        // Hold the easy cells to their share of the pool. Scaling them as
        // a class rather than lowering each one's weight keeps whatever
        // balance is already set up among them.
        val easyTotal = pool.indices.filter { easy(pool[it]) }.sumOf { weights[it] }
        val ordinaryTotal = weights.sum() - easyTotal
        if (easyTotal > 0.0 && ordinaryTotal > 0.0) {
            val allowed = ordinaryTotal * EASY_SHARE_CAP / (1.0 - EASY_SHARE_CAP)
            if (easyTotal > allowed) {
                val scale = allowed / easyTotal
                pool.indices.filter { easy(pool[it]) }.forEach { weights[it] *= scale }
            }
        }

        var r = random.nextDouble(weights.sum())
        for (i in pool.indices) {
            if (r < weights[i]) return pool[i]
            r -= weights[i]
        }
        return pool.last()
    }
}
