package com.dividetask.homeschoolteacher.multiplication

import androidx.lifecycle.ViewModel
import com.dividetask.homeschoolteacher.Storage
import com.dividetask.homeschoolteacher.lesson.LessonId
import com.dividetask.homeschoolteacher.lesson.LessonRunner
import com.dividetask.homeschoolteacher.lesson.ProgressStore
import com.dividetask.homeschoolteacher.practice.GridOperation
import com.dividetask.homeschoolteacher.practice.PracticeGrid
import com.dividetask.homeschoolteacher.practice.QuestionGrids
import com.dividetask.homeschoolteacher.reading.Animal
import com.dividetask.homeschoolteacher.reading.Animals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random

data class MultiplicationProblem(
    val op1: Int,
    val op2: Int,
    val animal: Animal,
) {
    val answer: Int get() = op1 * op2
}

enum class MultiplicationFeedback { None, Correct, Wrong, Revealed }

data class MultiplicationState(
    val problem: MultiplicationProblem,
    val feedback: MultiplicationFeedback = MultiplicationFeedback.None,
    val selected: Int? = null,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
)

private const val MAX_OPERAND = 4

/** Largest product the lesson can ask — the answer grid runs 0..this. */
internal const val MAX_PRODUCT = MAX_OPERAND * MAX_OPERAND

/** Every problem this lesson can ask. */
private val ALL_CELLS: List<Pair<Int, Int>> =
    (0..MAX_OPERAND).flatMap { op1 -> (0..MAX_OPERAND).map { op2 -> op1 to op2 } }

class CountingMultiplicationViewModel : ViewModel(), LessonRunner {

    override val lessons: Set<LessonId> = setOf(LessonId.CountingMultiplication0)

    private val grid = QuestionGrids.multiplication

    private val _state: MutableStateFlow<MultiplicationState>
    val state: StateFlow<MultiplicationState>

    init {
        val (correct, wrong) = Storage.loadMultiplicationCounts()
        _state = MutableStateFlow(
            MultiplicationState(
                problem = chooseProblem(previous = null),
                correctCount = correct,
                wrongCount = wrong,
            ),
        )
        state = _state.asStateFlow()
    }

    override fun startLesson(id: LessonId) {
        nextProblem()
    }

    override fun questionsLeft(id: LessonId): Int = grid.left(ALL_CELLS)

    fun onAnswer(choice: Int) {
        val current = _state.value
        if (current.feedback != MultiplicationFeedback.None) return
        val problem = current.problem
        val correct = choice == problem.answer
        grid.record(problem.op1, problem.op2, correct)
        ProgressStore.record(LessonId.CountingMultiplication0, correct)
        _state.update {
            it.copy(
                feedback = if (correct) MultiplicationFeedback.Correct else MultiplicationFeedback.Wrong,
                selected = choice,
                correctCount = it.correctCount + if (correct) 1 else 0,
                wrongCount = it.wrongCount + if (correct) 0 else 1,
            )
        }
        Storage.saveMultiplicationCounts(_state.value.correctCount, _state.value.wrongCount)
    }

    fun giveUp() {
        val current = _state.value
        if (current.feedback != MultiplicationFeedback.None) return
        val problem = current.problem
        grid.record(problem.op1, problem.op2, correct = false)
        ProgressStore.record(LessonId.CountingMultiplication0, correct = false)
        _state.update {
            it.copy(
                feedback = MultiplicationFeedback.Revealed,
                selected = problem.answer,
                wrongCount = it.wrongCount + 1,
            )
        }
        Storage.saveMultiplicationCounts(_state.value.correctCount, _state.value.wrongCount)
    }

    fun nextProblem() {
        _state.update {
            it.copy(
                problem = chooseProblem(previous = it.problem),
                feedback = MultiplicationFeedback.None,
                selected = null,
            )
        }
    }

    private fun chooseProblem(previous: MultiplicationProblem?): MultiplicationProblem {
        val (op1, op2) = PracticeGrid.choose(
            cells = ALL_CELLS,
            operation = GridOperation.Multiply,
            value = grid::run,
            previous = previous?.let { it.op1 to it.op2 },
        )
        val animal = Animals.all[Random.nextInt(Animals.all.size)]
        return MultiplicationProblem(op1 = op1, op2 = op2, animal = animal)
    }
}
