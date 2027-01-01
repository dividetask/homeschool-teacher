package com.dividetask.homeschoolteacher.lesson

/** A ViewModel that runs one or more lessons. */
interface LessonRunner {
    /** The lessons this runner knows how to run. */
    val lessons: Set<LessonId>

    /** Put a fresh problem for [id] on screen. [id] is one of [lessons]. */
    fun startLesson(id: LessonId)
}
