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
import com.dividetask.homeschoolteacher.practice.PracticeGrid
import com.dividetask.homeschoolteacher.practice.QuestionGrids
import com.dividetask.homeschoolteacher.lesson.LessonDefinition
import com.dividetask.homeschoolteacher.lesson.LessonId
import com.dividetask.homeschoolteacher.lesson.LessonProgress
import com.dividetask.homeschoolteacher.lesson.LessonRunner
import com.dividetask.homeschoolteacher.lesson.Lessons
import com.dividetask.homeschoolteacher.lesson.of
import com.dividetask.homeschoolteacher.math.MathViewModel

/**
 * Every lesson in order: where the learner stands with it, two switches
 * for a grown-up, and the grid of questions the lessons share at the first of
 * them.
 */
@Composable
fun ProgressScreen(
    math: MathViewModel,
    runners: List<LessonRunner>,
    progress: Map<LessonId, LessonProgress>,
    manualUnlockMap: Map<LessonId, Boolean>,
    onToggleManualUnlock: (LessonId, Boolean) -> Unit,
    onSetComplete: (LessonId, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mathState by math.state.collectAsStateWithLifecycle()
    val additionGrid by QuestionGrids.addition.runs.collectAsStateWithLifecycle()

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
            ) {
                if (def.id == LessonId.MathPictures) {
                    LifetimeCounts(mathState.correctCount, mathState.wrongCount)
                    Note(
                        "The counts above cover every lesson. The grid is addition " +
                            "(rows = left, columns = right), shared by every lesson. " +
                            "Each number is how many times running that question was " +
                            "answered right: green at two, and until then it is asked " +
                            "before the others.",
                    )
                    MathStreakGrid(additionGrid, rows = 9, cols = 9)
                }
            }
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
