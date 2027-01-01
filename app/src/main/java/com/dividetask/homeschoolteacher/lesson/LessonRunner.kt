package com.dividetask.homeschoolteacher.lesson

/** A ViewModel that runs one or more lessons. */
interface LessonRunner {
    /** The lessons this runner knows how to run. */
    val lessons: Set<LessonId>

    /** Put a fresh problem for [id] on screen. [id] is one of [lessons]. */
    fun startLesson(id: LessonId)

    /**
     * How many of the questions [id] can ask are not yet finished, i.e.
     * answered right often enough in a row. At zero the lesson can complete.
     */
    fun questionsLeft(id: LessonId): Int
}
