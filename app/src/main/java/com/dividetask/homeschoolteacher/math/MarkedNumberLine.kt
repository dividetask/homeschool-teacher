package com.dividetask.homeschoolteacher.math

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The line runs 0 to here: past 9 + 9, and the same for every problem. */
private const val LINE_END = 20

/** Narrowest a number can be and still be easy to tap. */
private val MIN_CELL = 32.dp
private val MAX_CELL = 44.dp

/**
 * Numbers in view when the whole line doesn't fit. Nine hops from a number
 * at the left edge still land on screen.
 */
private const val CELLS_IN_VIEW = 10.25f

/** One hop's arc; shorter than the gap between hops, so each one lands. */
private const val HOP_DRAW_MS = 400

private const val FLASH_MS = 450

private val HOP_COLOR = Color(0xFFF97316)
private val FLASH_COLOR = Color(0xFFFACC15)

private val HOP_NUMBER_SPACE = 24.dp
private val LABEL_DROP = 25.dp
private val RING_RADIUS = 14.dp

/**
 * The number line a learner works an addition out on: a dot on the first
 * number, then one on the answer. Which taps count is the ViewModel's
 * decision; this draws [marks] and reports every tap to [onMark].
 *
 * @param flashing flash the first number, for a learner who is stuck.
 * @param working the problem is being worked through: the first number is
 *   circled, and the line hops on from it.
 * @param hops how many hops have been taken so far, each numbered.
 */
@Composable
internal fun MarkedNumberLine(
    problem: MathProblem,
    marks: LineMarks,
    flashing: Boolean,
    working: Boolean,
    hops: Int,
    onMark: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val whole = maxWidth / (LINE_END + 1)
        val cell = if (whole >= MIN_CELL) whole else minOf(MAX_CELL, maxWidth / CELLS_IN_VIEW)
        val lineY = HOP_NUMBER_SPACE + cell / 2

        // Any first number is in view from zero. Once it is marked, it moves
        // to the left edge so that the answer is in view as well.
        val scroll = rememberScrollState()
        val cellPx = with(LocalDensity.current) { cell.toPx() }
        val settled = marks.start || working
        val home = if (settled) (problem.left * cellPx).toInt() else 0
        LaunchedEffect(problem, settled) {
            if (settled) scroll.animateScrollTo(home) else scroll.scrollTo(0)
        }
        LaunchedEffect(flashing) { if (flashing) scroll.animateScrollTo(home) }

        Box(modifier = Modifier.horizontalScroll(scroll)) {
            Box(
                modifier = Modifier
                    .width(cell * (LINE_END + 1))
                    .height(lineY + LABEL_DROP + RING_RADIUS + 2.dp),
            ) {
                // Keyed so that one problem's hops never run back into the next.
                key(problem) {
                    if (flashing) Flash(problem.left, cell, lineY)
                    Line(problem, marks, working, hops, cell, lineY)
                }
                Row(modifier = Modifier.fillMaxSize()) {
                    for (n in 0..LINE_END) {
                        val marked = n == marks.end || (marks.start && n == problem.left)
                        Box(
                            modifier = Modifier
                                .width(cell)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { onMark(n) }
                                .semantics {
                                    contentDescription = "$n on the number line"
                                    if (marked) stateDescription = "marked"
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Flash(at: Int, cell: Dp, lineY: Dp) {
    val alpha by rememberInfiniteTransition(label = "flash").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(FLASH_MS, easing = LinearEasing),
            RepeatMode.Reverse,
        ),
        label = "flash",
    )
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .semantics { contentDescription = "$at flashing" },
    ) {
        val x = cell.toPx() * (at + 0.5f)
        val color = FLASH_COLOR.copy(alpha = alpha)
        drawCircle(color, 11.dp.toPx(), Offset(x, lineY.toPx()))
        drawCircle(color, RING_RADIUS.toPx(), Offset(x, (lineY + LABEL_DROP).toPx()))
    }
}

@Composable
private fun Line(
    problem: MathProblem,
    marks: LineMarks,
    working: Boolean,
    hops: Int,
    cell: Dp,
    lineY: Dp,
) {
    val travelled by animateFloatAsState(
        targetValue = hops.toFloat(),
        animationSpec = tween(HOP_DRAW_MS, easing = LinearEasing),
        label = "hops",
    )
    val measurer = rememberTextMeasurer()
    val lineColor = MaterialTheme.colorScheme.onBackground
    val markColor = MaterialTheme.colorScheme.primary

    Canvas(
        modifier = Modifier.fillMaxSize().semantics {
            if (working) contentDescription = "${problem.left} circled, $hops hops"
        },
    ) {
        val step = cell.toPx()
        val y = lineY.toPx()
        fun x(n: Int) = step * (n + 0.5f)

        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx())
        for (n in 0..LINE_END) {
            val tick = 6.dp.toPx()
            drawLine(lineColor, Offset(x(n), y - tick), Offset(x(n), y + tick), 2.dp.toPx())
            number(measurer, n, Offset(x(n), y + LABEL_DROP.toPx()), 15.dp, lineColor)
        }

        if (marks.start) drawCircle(markColor, 8.dp.toPx(), Offset(x(problem.left), y))
        marks.end?.let { drawCircle(markColor, 8.dp.toPx(), Offset(x(it), y)) }

        if (!working) return@Canvas
        val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(
            color = HOP_COLOR,
            radius = RING_RADIUS.toPx(),
            center = Offset(x(problem.left), y + LABEL_DROP.toPx()),
            style = stroke,
        )
        for (hop in 1..problem.right) {
            val done = (travelled - (hop - 1)).coerceIn(0f, 1f)
            if (done == 0f) break
            val from = x(problem.left + hop - 1)
            // Half a circle, over the top from one number to the next.
            drawArc(
                color = HOP_COLOR,
                startAngle = 180f,
                sweepAngle = 180f * done,
                useCenter = false,
                topLeft = Offset(from, y - step / 2),
                size = Size(step, step),
                style = stroke,
            )
            if (done >= 0.5f) {
                number(
                    measurer, hop,
                    Offset(from + step / 2, y - step / 2 - 12.dp.toPx()), 17.dp, HOP_COLOR,
                )
            }
        }
    }
}

/** [n] centred on [at]. Sized in dp: the line's spacing can't grow with the font. */
private fun DrawScope.number(measurer: TextMeasurer, n: Int, at: Offset, size: Dp, color: Color) {
    val text = measurer.measure(
        n.toString(),
        TextStyle(color = color, fontSize = size.toSp(), fontWeight = FontWeight.Bold),
    )
    drawText(text, topLeft = at - Offset(text.size.width / 2f, text.size.height / 2f))
}
