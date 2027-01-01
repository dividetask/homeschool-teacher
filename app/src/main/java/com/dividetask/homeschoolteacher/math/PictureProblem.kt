package com.dividetask.homeschoolteacher.math

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dividetask.homeschoolteacher.intro.CountedAnimal
import com.dividetask.homeschoolteacher.reading.Animal
import kotlin.random.Random

/** Width kept for the operator, the `= ?` and the gaps around them. */
private val OPERATORS_WIDTH = 116.dp

/** Widest an animal is ever drawn. */
private val MAX_SLOT = 44.dp

/** Animals across, over both groups, before they get too small to count. */
private const val MAX_COLUMNS = 6

/**
 * The problem as two groups of animals. The first [counted] of them carry
 * their number, counting on from the left group into the right one.
 */
@Composable
internal fun PictureProblem(problem: MathProblem, counted: Int) {
    val leftAnimal = problem.leftAnimal ?: return
    val rightAnimal = problem.rightAnimal ?: return
    // Decide once per problem whether each group is arranged on one or two
    // lines, so recompositions don't reshuffle the layout mid-problem.
    val (splitLeft, splitRight) = remember(problem) { arrange(problem.left, problem.right) }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        val columns = columns(problem.left, splitLeft) + columns(problem.right, splitRight)
        val slot = minOf(MAX_SLOT, (maxWidth - OPERATORS_WIDTH) / columns)
        // Numbers sit above the animals, so drop the operators by the same
        // amount to keep them level with the animals themselves.
        val level = Modifier.padding(top = slot * 0.6f)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimalGroup(leftAnimal, problem.left, splitLeft, before = 0, counted, slot)
            Operator(problem.operator.symbol, level)
            AnimalGroup(rightAnimal, problem.right, splitRight, before = problem.left, counted, slot)
            Operator("=", level)
            Operator("?", level, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun Operator(
    symbol: String,
    modifier: Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
) {
    Text(symbol, fontSize = 36.sp, fontWeight = FontWeight.Bold, color = color, modifier = modifier)
}

/**
 * Whether the left and the right group each stack on two lines.
 *
 * Big groups always do: they are easier to count in two rows. Smaller
 * ones sometimes do, so kids learn the count doesn't depend on the
 * arrangement — and always where the two groups would otherwise be too
 * wide side by side, the larger one first.
 */
private fun arrange(left: Int, right: Int): Pair<Boolean, Boolean> {
    var splitLeft = splitGroup(left)
    var splitRight = splitGroup(right)
    fun tooWide() = columns(left, splitLeft) + columns(right, splitRight) > MAX_COLUMNS
    if (tooWide()) if (left >= right) splitLeft = true else splitRight = true
    if (tooWide()) if (left >= right) splitRight = true else splitLeft = true
    return splitLeft to splitRight
}

private fun splitGroup(count: Int): Boolean = when {
    count > 4 -> true
    count >= 2 -> Random.nextInt(10) < 3
    else -> false
}

/** Animals on the first line; an empty group still takes one space. */
private fun columns(count: Int, twoLines: Boolean): Int =
    (if (twoLines) (count + 1) / 2 else count).coerceAtLeast(1)

/** [before] is how many animals are counted ahead of this group. */
@Composable
private fun AnimalGroup(
    animal: Animal,
    count: Int,
    twoLines: Boolean,
    before: Int,
    counted: Int,
    slot: Dp,
) {
    if (count == 0) {
        // A zero operand draws as blank space — one animal wide, so the
        // equation keeps its shape and the gap reads as "none here".
        Spacer(modifier = Modifier.width(slot))
        return
    }
    val emojiSize = with(LocalDensity.current) { (slot * 0.74f).toSp() }
    val numeralSize = with(LocalDensity.current) { (slot * 0.46f).toSp() }
    Column {
        // Top row gets the larger half, e.g. 3 -> 2 over 1, 7 -> 4 over 3.
        (1..count).chunked(columns(count, twoLines)).forEach { row ->
            Row {
                row.forEach { n ->
                    CountedAnimal(animal.emoji, before + n, counted, slot, emojiSize, numeralSize)
                }
            }
        }
    }
}
