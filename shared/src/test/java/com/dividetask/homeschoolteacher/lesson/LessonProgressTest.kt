package com.dividetask.homeschoolteacher.lesson

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonProgressTest {

    /** Plays answers in order: `+` is correct, `-` is wrong. */
    private fun play(answers: String, from: LessonProgress = LessonProgress()): LessonProgress =
        answers.fold(from) { progress, answer -> progress.afterAnswer(answer == '+') }

    @Test
    fun `four correct in a row tentatively completes a lesson`() {
        assertFalse(play("+++").tentativelyComplete)
        assertTrue(play("++++").tentativelyComplete)
        assertFalse(play("++++").complete)
    }

    @Test
    fun `the four have to be consecutive`() {
        assertFalse(play("+++-+++").tentativelyComplete)
        assertTrue(play("+++-++++").tentativelyComplete)
    }

    @Test
    fun `no run of answers completes a lesson by itself`() {
        assertFalse(play("+".repeat(40)).complete)
    }

    @Test
    fun `having no questions left completes a tentatively complete lesson`() {
        assertTrue(play("++++").withNoQuestionsLeft().complete)
    }

    @Test
    fun `questions finished elsewhere do not complete a lesson never played`() {
        assertFalse(LessonProgress().withNoQuestionsLeft().complete)
        assertFalse(play("+++").withNoQuestionsLeft().complete)
    }

    @Test
    fun `a later mistake takes neither flag away`() {
        assertTrue(play("++++--").tentativelyComplete)
        val done = play("--", from = play("++++").withNoQuestionsLeft())
        assertTrue(done.tentativelyComplete)
        assertTrue(done.complete)
    }

    @Test
    fun `two wrong in a row is a struggle, and one correct ends it`() {
        assertFalse(play("-").struggling)
        assertFalse(play("-+-").struggling)
        assertTrue(play("--").struggling)
        assertTrue(play("---").struggling)
        assertFalse(play("--+").struggling)
    }

    @Test
    fun `marking complete by hand sets both flags and ends a struggle`() {
        val marked = play("--").markedComplete()
        assertTrue(marked.tentativelyComplete)
        assertTrue(marked.complete)
        assertFalse(marked.struggling)
    }

    @Test
    fun `a lesson with no entry has not been started`() {
        assertEquals(LessonProgress(), emptyMap<LessonId, LessonProgress>().of(LessonId.Math0))
    }
}
