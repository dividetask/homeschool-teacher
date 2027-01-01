package com.dividetask.homeschoolteacher.lesson

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonRouletteTest {

    private val learning = LessonProgress()
    private val tentative = LessonProgress(tentativelyComplete = true)
    private val complete = LessonProgress(tentativelyComplete = true, complete = true)
    private val struggling = LessonProgress(wrongStreak = LessonProgress.STRUGGLING_AT)

    private val counting = LessonId.MathPictures
    private val vertical = LessonId.Math0
    private val horizontal = LessonId.HorizontalAddition0
    private val numberLine = LessonId.NumberLineHorizontal

    /** Share of draws each lesson takes, with no memory of the last one. */
    private fun shares(
        progress: Map<LessonId, LessonProgress>,
        previous: LessonId? = null,
    ): Map<LessonId, Double> {
        val unlocked = progress.keys.map { Lessons.get(it) }
        val random = Random(seed = 42)
        val draws = 20_000
        return List(draws) {
            LessonRoulette.choose(unlocked, progress, previous, random)!!.id
        }.groupingBy { it }.eachCount().mapValues { (_, n) -> n.toDouble() / draws }
    }

    private fun assertShare(expected: Double, actual: Double?) =
        assertEquals(expected, actual ?: 0.0, 0.02)

    @Test
    fun `the only unlocked lesson is picked every time`() {
        assertEquals(mapOf(counting to 1.0), shares(mapOf(counting to learning), previous = counting))
    }

    @Test
    fun `tentative lessons are infrequent and complete ones rare`() {
        val shares = shares(
            mapOf(counting to complete, vertical to tentative, horizontal to learning),
        )
        assertShare(0.80, shares[horizontal])
        assertShare(0.15, shares[vertical])
        assertShare(0.05, shares[counting])
    }

    @Test
    fun `an empty group's share goes to the others`() {
        val shares = shares(mapOf(counting to complete, vertical to tentative))
        assertShare(0.75, shares[vertical])
        assertShare(0.25, shares[counting])
    }

    @Test
    fun `lessons in the same group are equally likely`() {
        val shares = shares(mapOf(vertical to learning, horizontal to learning))
        assertShare(0.5, shares[vertical])
        assertShare(0.5, shares[horizontal])
    }

    @Test
    fun `the lesson just played is not repeated when its group has another`() {
        val shares = shares(
            mapOf(vertical to learning, horizontal to learning),
            previous = vertical,
        )
        assertEquals(mapOf(horizontal to 1.0), shares)
    }

    @Test
    fun `struggling sends most draws to earlier incomplete lessons`() {
        val shares = shares(mapOf(counting to tentative, vertical to struggling))
        // Three quarters straight to counting, plus its ordinary share of
        // what is left.
        val ordinary = LessonRoulette.TENTATIVE_SHARE /
            (LessonRoulette.TENTATIVE_SHARE + LessonRoulette.LEARNING_SHARE)
        assertShare(0.75 + 0.25 * ordinary, shares[counting])
        assertTrue("the hard lesson still gets a try", shares.getValue(vertical) > 0.15)
    }

    @Test
    fun `struggling reaches back past the direct parents`() {
        val unlocked = listOf(counting, vertical, horizontal, numberLine).map { Lessons.get(it) }
        val earlier = LessonRoulette.earlierIncomplete(
            unlocked,
            mapOf(
                counting to tentative,
                vertical to complete,
                horizontal to tentative,
                numberLine to struggling,
            ),
        )
        // Vertical is earlier too, but complete, so there is nothing to
        // firm up there.
        assertEquals(listOf(counting, horizontal), earlier.map { it.id })
    }

    @Test
    fun `struggling with the first lesson changes nothing`() {
        assertEquals(mapOf(counting to 1.0), shares(mapOf(counting to struggling)))
    }

    @Test
    fun `a struggle does not pull in lessons that are not earlier`() {
        // Vertical and horizontal sit side by side; neither is earlier.
        val unlocked = listOf(vertical, horizontal).map { Lessons.get(it) }
        assertEquals(
            emptyList<LessonDefinition>(),
            LessonRoulette.earlierIncomplete(
                unlocked,
                mapOf(vertical to struggling, horizontal to learning),
            ),
        )
    }

    @Test
    fun `nothing unlocked picks nothing`() {
        assertNull(LessonRoulette.choose(emptyList(), emptyMap(), previous = null))
    }
}
