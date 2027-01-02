package com.dividetask.homeschoolteacher.lesson

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonsTest {

    private val tentative = LessonProgress(tentativelyComplete = true)

    private fun unlocked(vararg done: LessonId): Set<LessonId> =
        Lessons.unlocked(done.associateWith { tentative }).map { it.id }.toSet()

    @Test
    fun `a fresh install opens on counting animals and nothing else`() {
        assertEquals(setOf(LessonId.MathPictures), unlocked())
    }

    @Test
    fun `tentatively completing it opens vertical and horizontal together`() {
        assertEquals(
            setOf(LessonId.MathPictures, LessonId.Math0, LessonId.HorizontalAddition0),
            unlocked(LessonId.MathPictures),
        )
    }

    @Test
    fun `the number line opens both ways once both written forms are done`() {
        val lines = setOf(LessonId.NumberLineHorizontal, LessonId.NumberLineVertical)
        val one = unlocked(LessonId.MathPictures, LessonId.Math0)
        assertEquals(emptySet<LessonId>(), one intersect lines)
        val both = unlocked(LessonId.MathPictures, LessonId.Math0, LessonId.HorizontalAddition0)
        assertEquals(lines, both intersect lines)
        assertFalse("nothing skips the number line", LessonId.Math1 in both)
    }

    @Test
    fun `a lesson already worked through stays open whatever its parents say`() {
        // Someone who did the number line before it moved behind the others.
        assertTrue(LessonId.NumberLineHorizontal in unlocked(LessonId.NumberLineHorizontal))
    }

    @Test
    fun `a lesson can be unlocked by hand`() {
        assertTrue(
            Lessons.isUnlocked(
                LessonId.CountingDivision1,
                progress = emptyMap(),
                manualUnlock = mapOf(LessonId.CountingDivision1 to true),
            ),
        )
    }

    @Test
    fun `only active categories are taught`() {
        assertEquals(setOf(Category.Math), Lessons.all.map { it.category }.toSet())
    }

    @Test
    fun `only addition and subtraction are taught, however far someone had got`() {
        val everything = Lessons.definitions.keys.associateWith { tentative }
        val open = Lessons.unlocked(everything, Lessons.definitions.keys.associateWith { true })
        assertEquals(Lessons.all, open)
        open.forEach {
            assertTrue(it.title, "Addition" in it.title || "Subtraction" in it.title)
        }
    }

    @Test
    fun `no active lesson waits on a parked one`() {
        val taught = Lessons.all.map { it.id }.toSet()
        Lessons.all.forEach { def ->
            assertTrue(
                "${def.id} requires a lesson nobody can play",
                taught.containsAll(Lessons.prerequisites(def.id)),
            )
        }
    }

    @Test
    fun `every lesson can be reached by working through the chain`() {
        val done = mutableMapOf<LessonId, LessonProgress>()
        repeat(Lessons.all.size) {
            Lessons.unlocked(done).forEach { done[it.id] = tentative }
        }
        assertEquals(Lessons.all.map { it.id }.toSet(), done.keys)
    }

    @Test
    fun `prerequisites reach all the way back`() {
        assertEquals(emptySet<LessonId>(), Lessons.prerequisites(LessonId.MathPictures))
        assertEquals(
            setOf(LessonId.MathPictures, LessonId.Math0, LessonId.HorizontalAddition0),
            Lessons.prerequisites(LessonId.NumberLineHorizontal),
        )
    }
}
