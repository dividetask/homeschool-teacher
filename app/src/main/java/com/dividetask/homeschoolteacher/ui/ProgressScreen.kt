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
import com.dividetask.homeschoolteacher.practice.PracticeGrid
import com.dividetask.homeschoolteacher.practice.QuestionGrids
import com.dividetask.homeschoolteacher.lesson.LessonDefinition
import com.dividetask.homeschoolteacher.lesson.LessonId
import com.dividetask.homeschoolteacher.lesson.LessonProgress
import com.dividetask.homeschoolteacher.lesson.Lessons
import com.dividetask.homeschoolteacher.lesson.of
import com.dividetask.homeschoolteacher.math.MAX_PRODUCT_L1
import com.dividetask.homeschoolteacher.math.MathViewModel

/**
 * Every lesson in order: where the learner stands with it, two switches
 * for a grown-up, and each grid of questions at the first lesson that uses
 * it.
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
    val additionGrid by QuestionGrids.addition.runs.collectAsStateWithLifecycle()
    val subtractionGrid by QuestionGrids.subtraction.runs.collectAsStateWithLifecycle()
    val multiplicationGrid by QuestionGrids.multiplication.runs.collectAsStateWithLifecycle()
    val divisionGrid by QuestionGrids.division.runs.collectAsStateWithLifecycle()
    val operandsGrid by QuestionGrids.multiplicationOperands.runs.collectAsStateWithLifecycle()

    val binaryState by binary.state.collectAsStateWithLifecycle()
    val binaryGrid by binary.streaksSnapshot.collectAsStateWithLifecycle()

    val countingState by multiplication.state.collectAsStateWithLifecycle()

    val operandsState by multiplicationConstruction.state.collectAsStateWithLifecycle()

    val pensState by division.state.collectAsStateWithLifecycle()

    val runners = listOf(math, binary, multiplication, multiplicationConstruction, division)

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
                        "every addition lesson." + GRID_NOTE,
                )
                MathStreakGrid(additionGrid, rows = 8, cols = 8)
            }
            LessonId.CountingSubtraction0 -> {
                Note(
                    "Subtraction grid (rows = first number, columns = number " +
                        "taken away), shared by every subtraction lesson." + GRID_NOTE,
                )
                MathStreakGrid(subtractionGrid, rows = 16, cols = 8)
            }
            LessonId.BinaryOps0 -> {
                LifetimeCounts(binaryState.correctCount, binaryState.wrongCount)
                BinaryStreakTable(level = 0, maxOperand = 1, streaks = binaryGrid)
            }
            LessonId.BinaryOps1 ->
                BinaryStreakTable(level = 1, maxOperand = 7, streaks = binaryGrid)
            LessonId.CountingMultiplication0 -> {
                LifetimeCounts(countingState.correctCount, countingState.wrongCount)
                Note(
                    "Shared by every lesson that asks for the product." + GRID_NOTE,
                )
                MultiplicationStreakGrid(multiplicationGrid, 0..8)
            }
            LessonId.MultiplicationConstruction0 -> {
                LifetimeCounts(operandsState.correctCount, operandsState.wrongCount)
                MultiplicationStreakGrid(operandsGrid, 1..4)
            }
            LessonId.CountingDivision0 -> {
                LifetimeCounts(pensState.correctCount, pensState.wrongCount)
                Note(
                    "Rows = dividend, columns = divisor, shared by every " +
                        "division lesson. Only problems that divide evenly " +
                        "are ever asked, so the blanks are expected." + GRID_NOTE,
                )
                DivisionStreakGrid(divisionGrid)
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
                "up less. It is complete, and only rarely comes back, once every " +
                "question it asks has been answered right " +
                "${PracticeGrid.CELL_TARGET} times in a row; lessons asking " +
                "the same question share the count. ${LessonProgress.STRUGGLING_AT} " +
                "wrong in a row marks it as a struggle, and earlier lessons " +
                "that are not complete take priority until one is answered " +
                "right.",
        )
        Note(
            "Unlocked makes a lesson available right away, whatever comes " +
                "before it. Complete marks it done by hand, for a lesson the " +
                "learner already knows; turning it off means it has to be earned.",
        )
        Lessons.all.forEach { def ->
            LessonSection(
                def = def,
                progress = progress.of(def.id),
                questionsLeft = runners.first { def.id in it.lessons }.questionsLeft(def.id),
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
    questionsLeft: Int,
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
        InfoRow("Questions left", questionsLeft.toString())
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

/** Appended to every question-grid caption. */
private const val GRID_NOTE =
    " Each number is how many times running that question was answered " +
        "right: green at two, and until then it is asked before the others."

/**
 * The questions of one arithmetic grid. [rows] and [cols] bound it to the
 * cells the lessons can actually reach — the stored array is wider than
 * any lesson needs, and drawing all of it would be a wall of zeros.
 */
@Composable
private fun MathStreakGrid(
    streaks: List<List<Int>>,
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
 * One question. Green once it is finished, amber part-way there, red at
 * zero.
 */
@Composable
private fun StreakCell(value: Int, modifier: Modifier = Modifier) {
    val bg = when {
        value >= PracticeGrid.CELL_TARGET -> Color(0xFF22C55E).copy(alpha = 0.35f)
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
 * Dividend ÷ divisor. Rows are the dividends that can be asked, columns are
 * divisors, and any pair that never is asked is drawn as a blank. Level 1's
 * questions include all of Level 0's.
 */
@Composable
private fun DivisionStreakGrid(streaks: List<List<Int>>) {
    if (streaks.isEmpty()) return
    val askable = divisionCells(level = 1).toSet()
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
                        )
                    } else {
                        Box(modifier = Modifier.weight(1f).heightIn(min = 22.dp))
                    }
                }
            }
        }
    }
}

/** Products over [MAX_PRODUCT_L1] are never asked, and drawn as blanks. */
@Composable
private fun MultiplicationStreakGrid(streaks: List<List<Int>>, operands: IntRange) {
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
            operands.forEach { c ->
                HeaderCell(c.toString(), modifier = Modifier.weight(1f))
            }
        }
        operands.forEach { r ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                HeaderCell(r.toString())
                operands.forEach { c ->
                    if (r * c <= MAX_PRODUCT_L1) {
                        StreakCell(
                            streaks.getOrNull(r)?.getOrNull(c) ?: 0,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Box(modifier = Modifier.weight(1f).heightIn(min = 18.dp))
                    }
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
