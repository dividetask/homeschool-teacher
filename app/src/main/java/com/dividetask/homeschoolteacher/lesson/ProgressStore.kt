package com.dividetask.homeschoolteacher.lesson

import com.dividetask.homeschoolteacher.Storage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Every active lesson's [LessonProgress], live and persisted.
 *
 * A lesson's ViewModel reports each finished problem to [record], and
 * [LessonSelector] reports lessons with no questions left to
 * [completeMastered]. What that makes of a lesson is decided in
 * [LessonProgress], the same way for all of them.
 *
 * `Storage.init()` must have run before the first use.
 */
object ProgressStore {
    private val state by lazy {
        MutableStateFlow(
            Lessons.all.associate { it.id to Storage.loadLessonProgress(it.id) },
        )
    }

    val progress: StateFlow<Map<LessonId, LessonProgress>> by lazy { state.asStateFlow() }

    fun of(id: LessonId): LessonProgress = state.value.of(id)

    /** One problem finished. Giving up is a wrong answer. */
    fun record(id: LessonId, correct: Boolean) = save(id, of(id).afterAnswer(correct))

    /** Every question the lessons in [ids] can ask is finished. */
    fun completeMastered(ids: Collection<LessonId>) = ids.forEach { id ->
        val before = of(id)
        val after = before.withNoQuestionsLeft()
        if (after != before) save(id, after)
    }

    /**
     * The Progress screen's Complete switch. On marks the lesson complete
     * by hand; off clears it, so that it has to be earned again. Its
     * questions keep their runs, which other lessons share.
     */
    fun setComplete(id: LessonId, value: Boolean) =
        save(id, if (value) of(id).markedComplete() else LessonProgress())

    private fun save(id: LessonId, progress: LessonProgress) {
        Storage.saveLessonProgress(id, progress)
        state.update { it + (id to progress) }
    }
}
