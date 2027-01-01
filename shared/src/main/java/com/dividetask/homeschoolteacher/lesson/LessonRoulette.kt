package com.dividetask.homeschoolteacher.lesson

import kotlin.random.Random

/**
 * Picks the next lesson in Random / Mixed mode. Pure, so it can be
 * exercised in unit tests without Android ViewModels or SharedPreferences.
 *
 * Unlocked lessons fall into three groups, each with its own share of the
 * draws. An empty group's share is split among the others in proportion,
 * and within a group every lesson is equally likely.
 *
 * While a lesson is a struggle, most draws skip all that and go to the
 * earlier lessons it builds on that are not complete yet — see
 * [earlierIncomplete].
 */
object LessonRoulette {

    /** Still being learned: not even tentatively complete. */
    const val LEARNING_SHARE = 0.80

    /** Tentatively complete: infrequent. */
    const val TENTATIVE_SHARE = 0.15

    /** Complete: rare, just enough to keep it fresh. */
    const val COMPLETE_SHARE = 0.05

    /**
     * Share of draws that go to earlier incomplete lessons while something
     * is a struggle. Not all of them, so the lesson being struggled with
     * still gets the occasional try — only a correct answer there clears
     * the flag.
     */
    const val EARLIER_SHARE = 0.75

    /**
     * The next lesson to run, or null when [unlocked] is empty.
     *
     * @param previous the lesson just played, not picked again when the
     *   group drawn from has another to offer.
     */
    fun choose(
        unlocked: List<LessonDefinition>,
        progress: Map<LessonId, LessonProgress>,
        previous: LessonId?,
        random: Random = Random,
    ): LessonDefinition? {
        if (unlocked.isEmpty()) return null

        val earlier = earlierIncomplete(unlocked, progress)
        if (earlier.isNotEmpty() && random.nextDouble() < EARLIER_SHARE) {
            return pick(earlier, previous, random)
        }

        val groups = listOf(
            LEARNING_SHARE to unlocked.filter { !progress.of(it.id).tentativelyComplete },
            TENTATIVE_SHARE to unlocked.filter {
                progress.of(it.id).tentativelyComplete && !progress.of(it.id).complete
            },
            COMPLETE_SHARE to unlocked.filter { progress.of(it.id).complete },
        ).filter { (_, lessons) -> lessons.isNotEmpty() }

        var roll = random.nextDouble(groups.sumOf { (share, _) -> share })
        for ((share, lessons) in groups) {
            if (roll < share) return pick(lessons, previous, random)
            roll -= share
        }
        return pick(groups.last().second, previous, random)
    }

    /**
     * The unlocked lessons to fall back on: everything a struggling lesson
     * builds on, directly or further back, that is not complete. They are
     * usually *tentatively* complete — that is how the harder lesson came
     * to be unlocked — which is exactly the doubt a struggle raises.
     */
    fun earlierIncomplete(
        unlocked: List<LessonDefinition>,
        progress: Map<LessonId, LessonProgress>,
    ): List<LessonDefinition> {
        val earlier = unlocked
            .filter { progress.of(it.id).struggling }
            .flatMap { Lessons.prerequisites(it.id) }
            .toSet()
        return unlocked.filter { it.id in earlier && !progress.of(it.id).complete }
    }

    private fun pick(
        lessons: List<LessonDefinition>,
        previous: LessonId?,
        random: Random,
    ): LessonDefinition = lessons.filter { it.id != previous }.ifEmpty { lessons }.random(random)
}
