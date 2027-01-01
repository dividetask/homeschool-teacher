package com.dividetask.homeschoolteacher.lesson

import com.dividetask.homeschoolteacher.Storage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Every active lesson's [LessonProgress], live and persisted.
 *
 * A lesson's ViewModel reports each finished problem to [record] and has
 * no further say: what counts as tentatively complete, complete or
 * struggling is decided in [LessonProgress], the same way for all of them.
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

    /**
     * The Progress screen's Complete switch. On marks the lesson complete
     * by hand; off starts it over, so that it can be earned again.
     */
    fun setComplete(id: LessonId, value: Boolean) =
        save(id, if (value) of(id).markedComplete() else LessonProgress())

    private fun save(id: LessonId, progress: LessonProgress) {
        Storage.saveLessonProgress(id, progress)
        state.update { it + (id to progress) }
    }
}
