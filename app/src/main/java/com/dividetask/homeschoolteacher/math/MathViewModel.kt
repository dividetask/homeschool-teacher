package com.dividetask.homeschoolteacher.math

import androidx.lifecycle.ViewModel
import com.dividetask.homeschoolteacher.Storage
import com.dividetask.homeschoolteacher.division.divisionCells
import com.dividetask.homeschoolteacher.lesson.LessonId
import com.dividetask.homeschoolteacher.lesson.LessonRunner
import com.dividetask.homeschoolteacher.lesson.ProgressStore
import com.dividetask.homeschoolteacher.practice.GridOperation
import com.dividetask.homeschoolteacher.practice.PracticeGrid
import com.dividetask.homeschoolteacher.practice.QuestionGrid
import com.dividetask.homeschoolteacher.practice.QuestionGrids
import com.dividetask.homeschoolteacher.reading.Animal
import com.dividetask.homeschoolteacher.reading.Animals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random

enum class MathOperator(val symbol: String) {
    Plus("+"), Minus("−"), Times("×"), DividedBy("÷")
}

data class MathProblem(
    val left: Int,
    val right: Int,
    val operator: MathOperator = MathOperator.Plus,
    /** Only populated for picture-style problems. */
    val leftAnimal: Animal? = null,
    /** Only populated for picture-style problems. */
    val rightAnimal: Animal? = null,
) {
    val answer: Int get() = when (operator) {
        MathOperator.Plus -> left + right
        MathOperator.Minus -> left - right
        MathOperator.Times -> left * right
        // left is the dividend, right the divisor; every problem asked
        // divides exactly, so this is never a remainder.
        MathOperator.DividedBy -> left / right
    }
}

enum class MathFeedback { None, Correct, Wrong, Revealed }

/**
 * What the learner has marked on the number line, in the lessons where that
 * comes before answering: the first number, then where they end up.
 */
data class LineMarks(
    /** The first number has been marked. */
    val start: Boolean = false,
    /** Their answer on the line, right or wrong. */
    val end: Int? = null,
)

data class MathState(
    val problem: MathProblem,
    val feedback: MathFeedback = MathFeedback.None,
    val selected: Int? = null,
    /** Null in lessons with no number line to mark. */
    val marks: LineMarks? = null,
    /** Once answered: whether to count the problem out before moving on. */
    val showWorking: Boolean = false,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
) {
    /** The line still has to be marked before the problem can be answered. */
    val answerLocked: Boolean get() = marks != null && marks.end == null
}

/**
 * Ceiling on the product across the whole Multiplication Level 1 tier —
 * the `Z` of the standard Difficulty 1 range (docs/lessons.md § Standard
 * operand ranges).
 *
 * The number line is what forces it: that screen has to *draw* every
 * integer up to the answer, and a line to 90 is a smear of unreadable
 * ticks on a phone. The other two presentations type their answer and
 * could take more, but a tier whose three screens ask different problems
 * is harder to reason about than one shared ceiling.
 */
internal const val MAX_PRODUCT_L1 = 40

private val SUPPORTED_LESSONS = setOf(
    // Addition L0
    LessonId.MathPictures,
    LessonId.Math0,
    LessonId.HorizontalAddition0,
    LessonId.NumberLineHorizontal,
    LessonId.NumberLineVertical,
    // Addition L1
    LessonId.CountingAddition1,
    LessonId.Math1,
    LessonId.HorizontalAddition1,
    // Subtraction L0
    LessonId.CountingSubtraction0,
    LessonId.HorizontalSubtraction0,
    LessonId.VerticalSubtraction0,
    LessonId.NumberLineSubtraction0,
    // Subtraction L1 (counting only)
    LessonId.CountingSubtraction1,
    // Multiplication equations (tap the product), operands 0..4
    LessonId.HorizontalMultiplication0,
    LessonId.VerticalMultiplication0,
    LessonId.NumberLineMultiplication0,
    // Multiplication equations Level 1 (type the product), operands 0..9
    LessonId.HorizontalMultiplication1,
    LessonId.VerticalMultiplication1,
    LessonId.NumberLineMultiplication1,
    // Division equations, both levels
    LessonId.HorizontalDivision0,
    LessonId.VerticalDivision0,
    LessonId.NumberLineDivision0,
    LessonId.HorizontalDivision1,
    LessonId.VerticalDivision1,
    LessonId.NumberLineDivision1,
)

private fun lessonOperator(id: LessonId): MathOperator = when (id) {
    LessonId.CountingSubtraction0,
    LessonId.HorizontalSubtraction0,
    LessonId.VerticalSubtraction0,
    LessonId.NumberLineSubtraction0,
    LessonId.CountingSubtraction1 -> MathOperator.Minus
    LessonId.HorizontalMultiplication0,
    LessonId.VerticalMultiplication0,
    LessonId.NumberLineMultiplication0,
    LessonId.HorizontalMultiplication1,
    LessonId.VerticalMultiplication1,
    LessonId.NumberLineMultiplication1 -> MathOperator.Times
    LessonId.HorizontalDivision0,
    LessonId.VerticalDivision0,
    LessonId.NumberLineDivision0,
    LessonId.HorizontalDivision1,
    LessonId.VerticalDivision1,
    LessonId.NumberLineDivision1 -> MathOperator.DividedBy
    else -> MathOperator.Plus
}

/**
 * Division level: the symbolic presentations mirror the counting
 * lesson's two levels, so they take their cells from the same place.
 */
internal fun divisionLevel(id: LessonId): Int = when (id) {
    LessonId.HorizontalDivision1,
    LessonId.VerticalDivision1,
    LessonId.NumberLineDivision1 -> 1
    else -> 0
}

/**
 * The lessons that count a problem out on screen once it is answered: a
 * number lands beside each animal, or each raised finger, in turn.
 */
private val COUNTED_OUT = setOf(
    LessonId.MathPictures,
    LessonId.Math0,
    LessonId.HorizontalAddition0,
)

/** The lessons where the learner marks a number line before answering. */
internal val MARKED_LINE_LESSONS = setOf(
    LessonId.NumberLineHorizontal,
    LessonId.NumberLineVertical,
)

/** The grid policy's name for a [MathOperator]. */
private fun gridOperation(op: MathOperator): GridOperation = when (op) {
    MathOperator.Plus -> GridOperation.Add
    MathOperator.Minus -> GridOperation.Subtract
    MathOperator.Times -> GridOperation.Multiply
    MathOperator.DividedBy -> GridOperation.Divide
}

/**
 * The standard operand range for a lesson's family and difficulty
 * (docs/lessons.md § Standard operand ranges). What a lesson can ask is
 * built from this by [lessonCells], which differs per operation — the
 * range does not.
 */
internal fun lessonRange(id: LessonId): IntRange = when (id) {
    LessonId.MathPictures,
    LessonId.Math0,
    LessonId.HorizontalAddition0,
    LessonId.CountingSubtraction0,
    LessonId.HorizontalSubtraction0,
    LessonId.VerticalSubtraction0,
    LessonId.NumberLineSubtraction0,
    LessonId.HorizontalMultiplication0,
    LessonId.VerticalMultiplication0,
    LessonId.NumberLineMultiplication0 -> 0..4
    LessonId.CountingAddition1,
    LessonId.Math1,
    LessonId.HorizontalAddition1,
    LessonId.CountingSubtraction1,
    LessonId.HorizontalMultiplication1,
    LessonId.VerticalMultiplication1,
    LessonId.NumberLineMultiplication1 -> 0..8
    // The one pair off the standard ranges: hopping on by nothing or by one
    // is no work for a number line.
    LessonId.NumberLineHorizontal,
    LessonId.NumberLineVertical -> 2..9
    else -> 0..4
}

/**
 * Every (op1, op2) a lesson may ask.
 *
 * Each operation builds its cells from the two values the learner is
 * meant to be working in, and derives the third:
 *
 * - **Addition** takes both operands from the range; the sum falls out
 *   and runs to twice the ceiling.
 * - **Subtraction** is addition read backwards, the way division is
 *   multiplication read backwards: the *second operand and the answer*
 *   come from the range and the first operand is their sum. So the
 *   number being subtracted from runs to twice the ceiling — 8 at
 *   Difficulty 0, 16 at Difficulty 1 — while the answer stays inside the
 *   range and can never go negative.
 * - **Multiplication** takes both operands from the range and drops any
 *   pair whose product passes [MAX_PRODUCT_L1].
 *
 * The problem picker asks here, so these are exactly the cells a lesson
 * can show, and the ones it takes to complete it.
 */
private fun lessonCells(id: LessonId): List<Pair<Int, Int>> {
    val range = lessonRange(id)
    return when (lessonOperator(id)) {
        MathOperator.DividedBy -> divisionCells(divisionLevel(id))
        MathOperator.Plus -> range.flatMap { a -> range.map { b -> a to b } }
        MathOperator.Minus ->
            range.flatMap { op2 -> range.map { answer -> (op2 + answer) to op2 } }
        MathOperator.Times -> range.flatMap { a -> range.map { b -> a to b } }
            .filter { (a, b) -> a * b <= MAX_PRODUCT_L1 }
    }
}

private fun isPictureLesson(id: LessonId): Boolean = when (id) {
    LessonId.MathPictures,
    LessonId.CountingAddition1,
    LessonId.CountingSubtraction0,
    LessonId.CountingSubtraction1 -> true
    else -> false
}

class MathViewModel : ViewModel(), LessonRunner {

    override val lessons: Set<LessonId> get() = SUPPORTED_LESSONS

    private val _activeLesson = MutableStateFlow(LessonId.MathPictures)
    val activeLesson: StateFlow<LessonId> = _activeLesson.asStateFlow()

    private val _state: MutableStateFlow<MathState>
    val state: StateFlow<MathState>

    init {
        val (correct, wrong) = Storage.loadMathCounts()
        _state = MutableStateFlow(
            MathState(
                problem = chooseProblem(previous = null, lesson = _activeLesson.value),
                correctCount = correct,
                wrongCount = wrong,
            ),
        )
        state = _state.asStateFlow()
    }

    override fun startLesson(id: LessonId) {
        require(id in SUPPORTED_LESSONS) { "MathViewModel does not run $id" }
        _activeLesson.value = id
        nextProblem()
    }

    override fun questionsLeft(id: LessonId): Int = gridFor(id).left(lessonCells(id))

    /**
     * The learner tapped [n] on the number line. The first mark has to be
     * on the first number, and the second somewhere past it; any other tap
     * does nothing. The second can be moved until the problem is answered,
     * and is not checked: it is the answer they pick that counts.
     */
    fun onMark(n: Int) {
        val current = _state.value
        val marks = current.marks ?: return
        if (current.feedback != MathFeedback.None) return
        val start = current.problem.left
        val next = when {
            !marks.start -> if (n == start) marks.copy(start = true) else return
            n > start -> marks.copy(end = n)
            else -> return
        }
        _state.update { it.copy(marks = next) }
    }

    fun onAnswer(choice: Int) {
        val current = _state.value
        if (current.feedback != MathFeedback.None || current.answerLocked) return
        val problem = current.problem
        val lesson = _activeLesson.value
        val correct = choice == problem.answer
        gridFor(lesson).record(problem.left, problem.right, correct)

        // Judged on where the lesson stood when the question was asked, so
        // the answer that tentatively completes it is still counted out.
        // The number line is always worked through.
        val showWorking = lesson in MARKED_LINE_LESSONS || lesson in COUNTED_OUT &&
            (!correct || !ProgressStore.of(lesson).tentativelyComplete)
        ProgressStore.record(lesson, correct)

        _state.update {
            it.copy(
                feedback = if (correct) MathFeedback.Correct else MathFeedback.Wrong,
                selected = choice,
                showWorking = showWorking,
                correctCount = it.correctCount + if (correct) 1 else 0,
                wrongCount = it.wrongCount + if (correct) 0 else 1,
            )
        }
        Storage.saveMathCounts(_state.value.correctCount, _state.value.wrongCount)
    }

    fun giveUp() {
        val current = _state.value
        if (current.feedback != MathFeedback.None) return
        val problem = current.problem
        val lesson = _activeLesson.value
        gridFor(lesson).record(problem.left, problem.right, correct = false)
        ProgressStore.record(lesson, correct = false)

        _state.update {
            it.copy(
                feedback = MathFeedback.Revealed,
                selected = problem.answer,
                showWorking = lesson in COUNTED_OUT || lesson in MARKED_LINE_LESSONS,
                wrongCount = it.wrongCount + 1,
            )
        }
        Storage.saveMathCounts(_state.value.correctCount, _state.value.wrongCount)
    }

    fun nextProblem() {
        _state.update {
            it.copy(
                problem = chooseProblem(previous = it.problem, lesson = _activeLesson.value),
                feedback = MathFeedback.None,
                selected = null,
                marks = if (_activeLesson.value in MARKED_LINE_LESSONS) LineMarks() else null,
                showWorking = false,
            )
        }
    }

    /** Where the runs for a lesson's questions are kept. */
    private fun gridFor(id: LessonId): QuestionGrid = when (lessonOperator(id)) {
        MathOperator.Plus -> QuestionGrids.addition
        MathOperator.Minus -> QuestionGrids.subtraction
        MathOperator.Times -> QuestionGrids.multiplication
        MathOperator.DividedBy -> QuestionGrids.division
    }

    private fun chooseProblem(previous: MathProblem?, lesson: LessonId): MathProblem {
        val operator = lessonOperator(lesson)
        val grid = gridFor(lesson)
        val allCells = lessonCells(lesson)

        val (left, right) = PracticeGrid.choose(
            cells = allCells,
            operation = gridOperation(operator),
            value = grid::run,
            previous = previous?.let { it.left to it.right },
            // Division balances on the divisor for the same reason the
            // counting lesson does: the small divisors own far more cells
            // than the big ones, so left alone they crowd them out.
            balanceBy = if (operator == MathOperator.DividedBy) {
                { _, divisor -> divisor }
            } else {
                null
            },
        )
        return if (isPictureLesson(lesson)) {
            val animal = Animals.all[Random.nextInt(Animals.all.size)]
            MathProblem(
                left = left,
                right = right,
                operator = operator,
                leftAnimal = animal,
                rightAnimal = animal,
            )
        } else {
            MathProblem(left = left, right = right, operator = operator)
        }
    }
}
