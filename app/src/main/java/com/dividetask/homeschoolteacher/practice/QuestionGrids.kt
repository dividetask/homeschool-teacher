package com.dividetask.homeschoolteacher.practice

import com.dividetask.homeschoolteacher.Storage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * How many times running each question of one kind has been answered right,
 * live and persisted. Order matters: `2 + 3` and `3 + 2` are two questions.
 *
 * @param key the storage namespace, `<key>.<a>.<b>`.
 */
class QuestionGrid internal constructor(private val key: String, rows: Int, cols: Int) {

    private val state = MutableStateFlow(
        List(rows) { a -> List(cols) { b -> Storage.loadQuestionRun(key, a, b) } },
    )

    /** Every run, indexed `[a][b]`. */
    val runs: StateFlow<List<List<Int>>> = state.asStateFlow()

    fun run(a: Int, b: Int): Int = state.value[a][b]

    /** The question `a, b` was answered. Giving up is a wrong answer. */
    fun record(a: Int, b: Int, correct: Boolean) {
        val run = if (correct) run(a, b) + 1 else 0
        Storage.saveQuestionRun(key, a, b, run)
        state.value = state.value.mapIndexed { i, row ->
            if (i == a) row.mapIndexed { j, old -> if (j == b) run else old } else row
        }
    }

    /** How many of [cells] are still unfinished. */
    fun left(cells: List<Pair<Int, Int>>): Int =
        PracticeGrid.left(cells) { (a, b) -> run(a, b) }
}

/**
 * One [QuestionGrid] per kind of question, shared by every lesson that asks
 * it: `2 + 3` answered with animals counts towards the vertical and the
 * horizontal lesson too, and a mistake in one brings it back in all three.
 *
 * `Storage.init()` must have run before the first use.
 */
object QuestionGrids {
    val addition by lazy { QuestionGrid("math.streak", rows = 20, cols = 20) }

    val subtraction by lazy { QuestionGrid("subtraction.streak", rows = 20, cols = 20) }

    val multiplication by lazy { QuestionGrid("multgrid.streak", rows = 20, cols = 20) }

    /** `[dividend][divisor]`; only the pairs that divide exactly are asked. */
    val division by lazy { QuestionGrid("divgrid.streak", rows = 41, cols = 9) }

    /** Multiplication Construction's "which two numbers?", a different question. */
    val multiplicationOperands by lazy { QuestionGrid("multoperands.streak", rows = 10, cols = 10) }
}
