package com.dividetask.homeschoolteacher.lesson

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.dividetask.homeschoolteacher.AppConfig
import com.dividetask.homeschoolteacher.Storage
import com.dividetask.homeschoolteacher.intro.LessonIntros
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class SelectionMode {
    Random,
    SingleLesson,
    Progress,
}

/**
 * Decides which lesson is on screen and when to move to another. What the
 * learner has achieved lives in [ProgressStore]; which lesson comes next
 * is [LessonRoulette]'s choice. Between them every active lesson must have
 * exactly one of the [runners].
 */
class LessonSelector(private val runners: List<LessonRunner>) : ViewModel() {

    private val _mode = MutableStateFlow(SelectionMode.Random)
    val mode: StateFlow<SelectionMode> = _mode.asStateFlow()

    private val _currentLesson = MutableStateFlow(Lessons.all.first().id)
    val currentLesson: StateFlow<LessonId> = _currentLesson.asStateFlow()

    /**
     * Per-lesson manual-unlock override. Persists across launches. When
     * true, the lesson appears in the menu and Random rotation whatever
     * its parents' progress. This is a learner / grown-up escape hatch for
     * skipping ahead; it doesn't mark the lesson as complete.
     */
    private val _manualUnlockMap = MutableStateFlow(
        Lessons.all.associate { it.id to Storage.loadLessonManualUnlock(it.id) },
    )
    val manualUnlockMap: StateFlow<Map<LessonId, Boolean>> = _manualUnlockMap.asStateFlow()

    fun setManualUnlock(id: LessonId, value: Boolean) {
        Storage.saveLessonManualUnlock(id, value)
        _manualUnlockMap.update { it + (id to value) }
    }

    private var remaining: Int = 1

    /**
     * The lesson whose worked example is playing, or null once it has —
     * an intro is a preamble to a round, not a lesson of its own, so it
     * lives here rather than in the catalog. Set when a round starts and
     * cleared by [onIntroFinished]; a round of four questions therefore
     * sees it once, before the first of them.
     */
    private val _intro = MutableStateFlow<LessonId?>(null)
    val intro: StateFlow<LessonId?> = _intro.asStateFlow()

    /** Called by the intro when its animation has played out. */
    fun onIntroFinished() {
        _intro.value = null
    }

    /**
     * Play the current lesson's worked example again, from the **Learn**
     * button. The lesson's problem is left as it is, waiting behind it,
     * so a learner who asks to see the method again comes back to the
     * question they were on.
     */
    fun replayIntro() {
        val id = _currentLesson.value
        if (LessonIntros.exists(id)) _intro.value = id
    }

    init {
        completeMastered()
        // Default mode is Random. Roll the first lesson immediately.
        rollRandomLesson(previous = null)
    }

    /** Pick a specific lesson from the menu. Runs that lesson indefinitely. */
    fun selectLesson(id: LessonId) {
        completeMastered()
        _mode.value = SelectionMode.SingleLesson
        startRound(id, runs = Int.MAX_VALUE)
    }

    /** Switch to Random rotation, immediately rolling a new lesson. */
    fun selectRandom() {
        completeMastered()
        _mode.value = SelectionMode.Random
        rollRandomLesson(previous = null)
    }

    /** Switch to the progress / debug view. Activity ViewModels are untouched. */
    fun selectProgress() {
        _intro.value = null
        completeMastered()
        _mode.value = SelectionMode.Progress
    }

    /** Called by a lesson screen when one instance of the lesson finishes. */
    fun onLessonInstanceCompleted() {
        completeMastered()
        val current = _currentLesson.value
        if (_mode.value == SelectionMode.Random) {
            remaining--
            if (remaining <= 0 || shouldFallBackFrom(current)) {
                rollRandomLesson(previous = current)
                return
            }
        }
        startInstance(current)
    }

    /**
     * Complete every lesson that has run out of questions. All of them are
     * checked, not just the one on screen, because lessons share questions:
     * an answer in one can be the last another was waiting for.
     */
    private fun completeMastered() = runners.forEach { runner ->
        ProgressStore.completeMastered(runner.lessons.filter { runner.questionsLeft(it) == 0 })
    }

    /**
     * Whether to cut a round short: the learner is struggling with [id]
     * and there is something earlier to go back to. Otherwise a round of
     * four would push two more problems at someone already stuck.
     */
    private fun shouldFallBackFrom(id: LessonId): Boolean {
        val progress = ProgressStore.progress.value
        return progress.of(id).struggling &&
            LessonRoulette.earlierIncomplete(unlocked(progress), progress).isNotEmpty()
    }

    private fun unlocked(progress: Map<LessonId, LessonProgress>): List<LessonDefinition> =
        Lessons.unlocked(progress, _manualUnlockMap.value)

    private fun rollRandomLesson(previous: LessonId?) {
        val progress = ProgressStore.progress.value
        val picked = LessonRoulette.choose(unlocked(progress), progress, previous) ?: return
        startRound(picked.id, runs = AppConfig.runsPerRound(picked))
    }

    private fun startRound(id: LessonId, runs: Int) {
        remaining = runs
        // Update the lesson's instance state BEFORE flipping currentLesson so
        // that when the screen mounts the first composition already sees the
        // freshly-started instance. Otherwise effects keyed on the lesson
        // state would fire twice (once for the stale state, once for the new
        // one) and any audio cue for the first item would be cut off.
        startInstance(id)
        _intro.value = if (LessonIntros.exists(id)) id else null
        _currentLesson.value = id
    }

    private fun startInstance(id: LessonId) {
        runners.first { id in it.lessons }.startLesson(id)
    }
}

class LessonSelectorFactory(
    private val runners: List<LessonRunner>,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = LessonSelector(runners) as T
}
