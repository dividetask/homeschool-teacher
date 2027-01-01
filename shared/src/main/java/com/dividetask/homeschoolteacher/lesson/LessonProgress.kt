package com.dividetask.homeschoolteacher.lesson

/**
 * How far a learner has got with one lesson.
 *
 * Every lesson is judged by the same rule:
 *
 * - **Tentatively complete** after [TENTATIVE_AT] correct in a row. The
 *   lessons behind it unlock, and it starts to come up infrequently.
 * - **Complete** once it is tentatively complete and every question it can
 *   ask has been answered right twice running. It comes up only rarely, as
 *   revision. The questions are counted by `PracticeGrid`, over every
 *   lesson that asks them.
 * - **Struggling** while the last [STRUGGLING_AT] or more answers were all
 *   wrong. Earlier lessons that are not complete yet take priority.
 *
 * The first two are sticky — a later mistake does not take them away, so
 * nothing a learner has unlocked ever locks again. Struggling is not: one
 * correct answer clears it.
 *
 * Giving up counts as a wrong answer.
 */
data class LessonProgress(
    val correctStreak: Int = 0,
    val wrongStreak: Int = 0,
    val tentativelyComplete: Boolean = false,
    val complete: Boolean = false,
) {
    val struggling: Boolean get() = wrongStreak >= STRUGGLING_AT

    fun afterAnswer(correct: Boolean): LessonProgress {
        val run = if (correct) correctStreak + 1 else 0
        return LessonProgress(
            correctStreak = run,
            wrongStreak = if (correct) 0 else wrongStreak + 1,
            tentativelyComplete = tentativelyComplete || run >= TENTATIVE_AT,
            complete = complete,
        )
    }

    /**
     * None of the lesson's questions are left. That completes it, but only
     * once it is tentatively complete: its questions may all have been
     * answered in other lessons, and a learner who has never seen this way
     * of asking them still has to meet it.
     */
    fun withNoQuestionsLeft(): LessonProgress = copy(complete = complete || tentativelyComplete)

    /** Completed by hand, for a lesson the learner already knows. */
    fun markedComplete(): LessonProgress =
        copy(wrongStreak = 0, tentativelyComplete = true, complete = true)

    companion object {
        /** Correct answers in a row that tentatively complete a lesson. */
        const val TENTATIVE_AT = 4

        /** Wrong answers in a row that mark it as a struggle. */
        const val STRUGGLING_AT = 2
    }
}

/** Progress for [id]; a lesson with no entry has not been started. */
fun Map<LessonId, LessonProgress>.of(id: LessonId): LessonProgress =
    this[id] ?: LessonProgress()
