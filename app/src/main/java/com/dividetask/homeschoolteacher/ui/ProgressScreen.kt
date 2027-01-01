package com.dividetask.homeschoolteacher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dividetask.homeschoolteacher.binary.BinaryOperationsViewModel
import com.dividetask.homeschoolteacher.binary.BinaryOperator
import com.dividetask.homeschoolteacher.division.CountingDivisionViewModel
import com.dividetask.homeschoolteacher.division.MAX_DIVISOR
import com.dividetask.homeschoolteacher.division.divisionCells
import com.dividetask.homeschoolteacher.multiplication.CountingMultiplicationViewModel
import com.dividetask.homeschoolteacher.multiplication.MultiplicationConstructionViewModel
import com.dividetask.homeschoolteacher.practice.GridOperation
import com.dividetask.homeschoolteacher.practice.PracticeGrid
import com.dividetask.homeschoolteacher.lesson.LessonDefinition
import com.dividetask.homeschoolteacher.lesson.LessonId
import com.dividetask.homeschoolteacher.lesson.LessonProgress
import com.dividetask.homeschoolteacher.lesson.Lessons
import com.dividetask.homeschoolteacher.lesson.of
import com.dividetask.homeschoolteacher.math.MathViewModel

/**
 * Every lesson in order: where the learner stands with it, two switches
 * for a grown-up, and the coverage grid where a family of lessons keeps
 * one.
 */
@Composable
fun ProgressScreen(
    math: MathViewModel,
    binary: BinaryOperationsViewModel,
    multiplication: CountingMultiplicationViewModel,
    multiplicationConstruction: MultiplicationConstructionViewModel,
    division: CountingDivisionViewModel,
    progress: Map<LessonId, LessonProgress>,
    manualUnlockMap: Map<LessonId, Boolean>,
    onToggleManualUnlock: (LessonId, Boolean) -> Unit,
    onSetComplete: (LessonId, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mathState by math.state.collectAsStateWithLifecycle()
    val additionGrid by math.streaks.collectAsStateWithLifecycle()
    val subtractionGrid by math.subtractionGrid.collectAsStateWithLifecycle()
    val multiplicationGrid by math.multiplicationGrid.collectAsStateWithLifecycle()
    val divisionGrid by math.divisionGrid.collectAsStateWithLifecycle()

    val binaryState by binary.state.collectAsStateWithLifecycle()
    val binaryGrid by binary.streaksSnapshot.collectAsStateWithLifecycle()

    val countingState by multiplication.state.collectAsStateWithLifecycle()
    val countingGrid by multiplication.streaks.collectAsStateWithLifecycle()

    val operandsState by multiplicationConstruction.state.collectAsStateWithLifecycle()
    val operandsGrid by multiplicationConstruction.streaks.collectAsStateWithLifecycle()

    val pensState by division.state.collectAsStateWithLifecycle()
    val pensGrid by division.streaks.collectAsStateWithLifecycle()

    /** What a lesson shows beyond its progress, if anything. */
    @Composable
    fun Details(id: LessonId) {
        when (id) {
            LessonId.MathPictures -> {
                LifetimeCounts(mathState.correctCount, mathState.wrongCount)
                Note(
                    "The counts above cover every addition, subtraction, and " +
                        "written multiplication and division lesson. The grid " +
                        "is addition (rows = left, columns = right), shared by " +
                        "every addition lesson. It decides which problems come " +
                        "up, not whether a lesson is complete." + EASY_CELL_NOTE,
                )
                MathStreakGrid(additionGrid, GridOperation.Add, rows = 8, cols = 8)
            }
            LessonId.CountingSubtraction0 -> {
                Note(
                    "Subtraction grid (rows = first number, columns = number " +
                        "taken away), shared by every subtraction lesson." + EASY_CELL_NOTE,
                )
                MathStreakGrid(subtractionGrid, GridOperation.Subtract, rows = 16, cols = 8)
            }
            LessonId.BinaryOps0 -> {
                LifetimeCounts(binaryState.correctCount, binaryState.wrongCount)
                BinaryStreakTable(level = 0, maxOperand = 1, streaks = binaryGrid)
            }
            LessonId.BinaryOps1 ->
                BinaryStreakTable(level = 1, maxOperand = 7, streaks = binaryGrid)
            LessonId.CountingMultiplication0 -> {
                LifetimeCounts(countingState.correctCount, countingState.wrongCount)
                MultiplicationStreakGrid(countingGrid)
            }
            LessonId.MultiplicationConstruction0 -> {
                LifetimeCounts(operandsState.correctCount, operandsState.wrongCount)
                MultiplicationStreakGrid(operandsGrid, minOperand = 1)
            }
            LessonId.NumberLineMultiplication0 -> {
                Note("Shared by the three written multiplication lessons." + EASY_CELL_NOTE)
                MultiplicationStreakGrid(multiplicationGrid)
            }
            LessonId.CountingDivision0 -> {
                LifetimeCounts(pensState.correctCount, pensState.wrongCount)
                Note(
                    "Rows = dividend, columns = divisor. Only problems that " +
                        "divide evenly are ever asked, so the blanks are " +
                        "expected." + EASY_CELL_NOTE,
                )
                DivisionStreakGrid(pensGrid.getOrNull(0).orEmpty(), level = 0)
            }
            LessonId.CountingDivision1 ->
                DivisionStreakGrid(pensGrid.getOrNull(1).orEmpty(), level = 1)
            LessonId.NumberLineDivision0 -> {
                Note("Shared by the three written division lessons at this level.")
                DivisionStreakGrid(divisionGrid.getOrNull(0).orEmpty(), level = 0)
            }
            LessonId.NumberLineDivision1 -> {
                Note("Shared by the three written division lessons at this level.")
                DivisionStreakGrid(divisionGrid.getOrNull(1).orEmpty(), level = 1)
            }
            else -> Unit
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Note(
            "${LessonProgress.TENTATIVE_AT} correct in a row tentatively " +
                "completes a lesson: the next one unlocks and this one comes " +
                "up less. ${LessonProgress.COMPLETE_AT} in a row completes it, " +
                "and it only rarely comes back. ${LessonProgress.STRUGGLING_AT} " +
                "wrong in a row marks it as a struggle, and earlier lessons " +
                "that are not complete take priority until one is answered " +
                "right.",
        )
        Note(
            "Unlocked makes a lesson available right away, whatever comes " +
                "before it. Complete marks it done by hand, for a lesson the " +
                "learner already knows; turning it off starts the lesson over.",
        )
        Lessons.all.forEach { def ->
            LessonSection(
                def = def,
                progress = progress.of(def.id),
                manuallyUnlocked = manualUnlockMap[def.id] == true,
                unlocked = Lessons.isUnlocked(def.id, progress, manualUnlockMap),
                onManualUnlockChange = { onToggleManualUnlock(def.id, it) },
                onCompleteChange = { onSetComplete(def.id, it) },
            ) { Details(def.id) }
        }
    }
}

@Composable
private fun LifetimeCounts(correct: Int, wrong: Int) {
    InfoRow("Correct (lifetime)", correct.toString())
    InfoRow("Wrong (lifetime)", wrong.toString())
}

@Composable
private fun Note(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
    )
}

@Composable
private fun LessonSection(
    def: LessonDefinition,
    progress: LessonProgress,
    manuallyUnlocked: Boolean,
    unlocked: Boolean,
    onManualUnlockChange: (Boolean) -> Unit,
    onCompleteChange: (Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    val stage = when {
        progress.complete -> "⭐ complete"
        progress.tentativelyComplete -> "✓ tentatively complete"
        unlocked -> "available"
        else -> "🔒 locked"
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = def.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Note(if (progress.struggling) "$stage · struggling" else stage)
            }
            LabeledSwitch(
                label = "Unlocked",
                checked = manuallyUnlocked,
                // A lesson with no parents is always available, so the
                // switch can't change anything for it.
                enabled = def.parents.isNotEmpty(),
                onCheckedChange = onManualUnlockChange,
            )
            LabeledSwitch(
                label = "Complete",
                checked = progress.complete,
                enabled = true,
                onCheckedChange = onCompleteChange,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        HorizontalDivider()
        if (progress.wrongStreak > 0) {
            InfoRow("Wrong in a row", progress.wrongStreak.toString())
        } else {
            InfoRow("Correct in a row", progress.correctStreak.toString())
        }
        content()
    }
}

@Composable
private fun LabeledSwitch(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

/**
 * Appended to every coverage-grid caption: the easy cells (a zero
 * operand, multiplying or dividing by one) are damped both in how much
 * they have to be answered and in how often they come up.
 */
private const val EASY_CELL_NOTE =
    " Easy cells — the ones a learner gets right on sight — go green " +
        "after one correct answer instead of two, and come up half as often."

/**
 * Coverage for one arithmetic grid. [rows] and [cols] bound it to the
 * cells the lessons can actually reach — the stored array is wider than
 * any lesson needs, and drawing all of it would be a wall of zeros.
 */
@Composable
private fun MathStreakGrid(
    streaks: List<List<Int>>,
    operation: GridOperation,
    rows: Int,
    cols: Int,
) {
    if (streaks.isEmpty()) return
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(modifier = Modifier.heightIn(min = 22.dp).padding(end = 2.dp))
            (0..cols).forEach { c ->
                HeaderCell(c.toString(), modifier = Modifier.weight(1f))
            }
        }
        (0..rows).forEach { r ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                HeaderCell(r.toString())
                (0..cols).forEach { c ->
                    StreakCell(
                        streaks.getOrNull(r)?.getOrNull(c) ?: 0,
                        modifier = Modifier.weight(1f),
                        target = PracticeGrid.target(operation, r, c),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = 18.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
        )
    }
}

/**
 * One coverage cell. Green once it has reached [target] — which is 1 for
 * the easy cells (a zero operand, multiplying by one, dividing by one)
 * and 2 for the rest — amber part-way there, red at zero.
 */
@Composable
private fun StreakCell(
    value: Int,
    modifier: Modifier = Modifier,
    target: Int = PracticeGrid.CELL_TARGET,
) {
    val bg = when {
        value >= target -> Color(0xFF22C55E).copy(alpha = 0.35f)
        value == 0 -> Color(0xFFEF4444).copy(alpha = 0.35f)
        else -> Color(0xFFF59E0B).copy(alpha = 0.35f)
    }
    Box(
        modifier = modifier
            .heightIn(min = 18.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = value.toString(),
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

/**
 * Coverage for dividend ÷ divisor at one level. Rows are the dividends
 * that level can ask, columns are divisors, and any pair the level never
 * asks is drawn as a blank.
 */
@Composable
private fun DivisionStreakGrid(streaks: List<List<Int>>, level: Int) {
    if (streaks.isEmpty()) return
    val askable = divisionCells(level).toSet()
    val dividends = askable.map { it.first }.distinct().sorted()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(modifier = Modifier.heightIn(min = 22.dp).padding(end = 2.dp))
            (1..MAX_DIVISOR).forEach { c ->
                HeaderCell(c.toString(), modifier = Modifier.weight(1f))
            }
        }
        dividends.forEach { dividend ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                HeaderCell(dividend.toString())
                (1..MAX_DIVISOR).forEach { divisor ->
                    if (dividend to divisor in askable) {
                        StreakCell(
                            streaks.getOrNull(dividend)?.getOrNull(divisor) ?: 0,
                            modifier = Modifier.weight(1f),
                            target = PracticeGrid.target(
                                GridOperation.Divide, dividend, divisor,
                            ),
                        )
                    } else {
                        Box(modifier = Modifier.weight(1f).heightIn(min = 22.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiplicationStreakGrid(streaks: List<List<Int>>, minOperand: Int = 0) {
    if (streaks.isEmpty()) return
    val maxOperand = 4
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(modifier = Modifier.heightIn(min = 22.dp).padding(end = 2.dp))
            (minOperand..maxOperand).forEach { c ->
                HeaderCell(c.toString(), modifier = Modifier.weight(1f))
            }
        }
        (minOperand..maxOperand).forEach { r ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                HeaderCell(r.toString())
                (minOperand..maxOperand).forEach { c ->
                    StreakCell(
                        streaks.getOrNull(r)?.getOrNull(c) ?: 0,
                        modifier = Modifier.weight(1f),
                        target = PracticeGrid.target(GridOperation.Multiply, r, c),
                    )
                }
            }
        }
    }
}

@Composable
private fun BinaryStreakTable(
    level: Int,
    maxOperand: Int,
    streaks: List<List<List<List<Int>>>>,
) {
    if (streaks.size <= level) return
    val perLevel = streaks[level]
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BinaryOperator.entries.forEach { op ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${op.verbalName} (${op.symbol})",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier.widthIn(min = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {}
                    (0..maxOperand).forEach { c ->
                        HeaderCell(
                            text = c.toString(2).padStart(if (level == 0) 1 else 3, '0'),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                (0..maxOperand).forEach { r ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        HeaderCell(
                            text = r.toString(2).padStart(if (level == 0) 1 else 3, '0'),
                            modifier = Modifier.widthIn(min = 28.dp),
                        )
                        (0..maxOperand).forEach { c ->
                            StreakCell(
                                perLevel[op.ordinal][r][c],
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}
