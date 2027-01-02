package com.dividetask.homeschoolteacher.math

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dividetask.homeschoolteacher.Tts
import com.dividetask.homeschoolteacher.lesson.LessonId
import com.dividetask.homeschoolteacher.ui.FeedbackHold
import com.dividetask.homeschoolteacher.ui.NumericGrid
import kotlinx.coroutines.delay

// Lessons whose answer is typed on a number pad (Enter to submit) instead
// of tapped from a grid — used where the answer range is too large for a
// comfortable button grid (multiplication products up to 81).
private val TYPED_ANSWER_LESSONS = setOf(
    LessonId.HorizontalMultiplication1,
    LessonId.VerticalMultiplication1,
    LessonId.NumberLineMultiplication1,
)

// Lessons that show the problem on two hands, as a hint and when counting
// the answer out.
private val HAND_LESSONS = setOf(
    LessonId.Math0,
    LessonId.HorizontalAddition0,
)

/** Gap between one number and the next when a problem is counted out. */
private const val COUNT_STEP_MS = 500L

/**
 * The hands come up as a hint after every [HINT_EVERY_MS] without an
 * answer, and stay for [HINT_FOR_MS].
 */
private const val HINT_EVERY_MS = 3 * 60_000L
private const val HINT_FOR_MS = 60_000L

/**
 * On the number line, the first number starts to flash this long into an
 * unanswered problem, and goes on until it is answered.
 */
private const val FLASH_AFTER_MS = 30_000L

/**
 * How long an unanswered problem keeps the screen awake. Left to itself a
 * device dims and locks well before the first hint is due; this covers
 * three of them, then lets it sleep if nobody is there.
 */
private const val STAY_AWAKE_MS = 3 * HINT_EVERY_MS + HINT_FOR_MS

@Composable
fun MathScreen(
    viewModel: MathViewModel,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val active by viewModel.activeLesson.collectAsStateWithLifecycle()
    val problem = state.problem
    val maxAnswer = when (active) {
        LessonId.MathPictures,
        LessonId.Math0,
        LessonId.HorizontalAddition0 -> 9   // addition operands 0..4, max sum 8 (pad to 9)
        LessonId.CountingAddition1,
        LessonId.Math1,
        LessonId.HorizontalAddition1 -> 16  // addition operands 0..8, max sum 16
        LessonId.NumberLineHorizontal,
        LessonId.NumberLineVertical -> 18   // addition operands 2..9, max sum 18
        LessonId.CountingSubtraction0,
        LessonId.HorizontalSubtraction0,
        LessonId.VerticalSubtraction0,
        LessonId.NumberLineSubtraction0 -> 9 // subtraction operands 0..4, max diff 4 (pad to 9)
        LessonId.CountingSubtraction1 -> 9  // subtraction operands 0..8, max diff 8 (pad to 9)
        LessonId.HorizontalMultiplication0,
        LessonId.VerticalMultiplication0,
        LessonId.NumberLineMultiplication0 -> 16 // multiplication operands 0..4, max product 16
        // The whole Level 1 tier stops at the same product, so the number
        // line stays countable and all three screens ask the same problems.
        LessonId.HorizontalMultiplication1,
        LessonId.VerticalMultiplication1,
        LessonId.NumberLineMultiplication1 -> 40
        // Division's answer is the quotient: at most 4 at Level 0 and 8 at
        // Level 1, padded to a full row of buttons.
        LessonId.HorizontalDivision0,
        LessonId.VerticalDivision0,
        LessonId.NumberLineDivision0,
        LessonId.HorizontalDivision1,
        LessonId.VerticalDivision1,
        LessonId.NumberLineDivision1 -> 9
        else -> 9
    }

    // The number line is drawn to fit the numbers a lesson works with. For
    // division that is the dividend it counts along, not the small answer.
    val numberLineMax = when (active) {
        LessonId.NumberLineDivision0 -> 16
        LessonId.NumberLineDivision1 -> 40
        else -> maxAnswer
    }

    val isTyped = active in TYPED_ANSWER_LESSONS
    // In-progress typed answer for the number-pad lessons; resets each problem.
    var typed by remember(state.problem) { mutableStateOf("") }
    // What the equation's answer box shows: the typed digits while entering,
    // otherwise the submitted choice (once feedback is showing).
    val answerText = if (isTyped && state.feedback == MathFeedback.None) {
        typed
    } else {
        state.selected?.toString() ?: ""
    }

    var inputReady by remember { mutableStateOf(false) }
    LaunchedEffect(state.problem) {
        inputReady = false
        delay(1000)
        inputReady = true
    }

    val hasHands = active in HAND_LESSONS
    val marks = state.marks
    val hasHint = hasHands || marks != null
    val waiting = state.feedback == MathFeedback.None

    var hinting by remember(state.problem) { mutableStateOf(false) }
    LaunchedEffect(state.problem, hasHint, waiting) {
        hinting = false
        if (!hasHint || !waiting) return@LaunchedEffect
        if (marks != null) {
            delay(FLASH_AFTER_MS)
            hinting = true
            return@LaunchedEffect
        }
        delay(HINT_EVERY_MS)
        while (true) {
            hinting = true
            delay(HINT_FOR_MS)
            hinting = false
            delay(HINT_EVERY_MS - HINT_FOR_MS)
        }
    }

    val view = LocalView.current
    LaunchedEffect(state.problem, hasHint, waiting) {
        if (!hasHint || !waiting) return@LaunchedEffect
        view.keepScreenOn = true
        try {
            delay(STAY_AWAKE_MS)
        } finally {
            view.keepScreenOn = false
        }
    }

    // How far the count has got through the animals, fingers or hops.
    var counted by remember(state.problem) { mutableIntStateOf(0) }
    LaunchedEffect(state.feedback, state.problem) {
        val hold = when (state.feedback) {
            MathFeedback.None -> return@LaunchedEffect
            MathFeedback.Correct -> FeedbackHold.CORRECT_MS
            MathFeedback.Wrong -> FeedbackHold.WRONG_MS
            MathFeedback.Revealed -> FeedbackHold.REVEALED_MS
        }
        if (state.showWorking) {
            if (hasHands) delay(HANDS_UP_MS)
            // On the number line the first number is where it starts.
            val steps = if (marks != null) problem.right else problem.answer
            for (n in 1..steps) {
                delay(COUNT_STEP_MS)
                counted = n
            }
        }
        delay(hold)
        Tts.stopAll()
        onCompleted()
    }

    // Centred where it fits; on a small phone it scrolls rather than squashing
    // the last of the buttons. Back to the top for each problem, and to watch
    // it being worked through.
    val page = rememberScrollState()
    LaunchedEffect(state.problem, state.feedback) { page.animateScrollTo(0) }

    val handsUp = hasHands && (hinting || state.showWorking)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(page)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        ScoreRow(correct = state.correctCount, wrong = state.wrongCount)

        if (marks != null) {
            MarkedNumberLine(
                problem = problem,
                marks = marks,
                flashing = hinting && waiting,
                working = state.showWorking,
                hops = counted,
                onMark = viewModel::onMark,
            )
        }

        when (active) {
            LessonId.MathPictures,
            LessonId.CountingAddition1,
            LessonId.CountingSubtraction0,
            LessonId.CountingSubtraction1 -> PictureProblem(problem, counted)
            LessonId.NumberLineSubtraction0,
            LessonId.NumberLineMultiplication0,
            LessonId.NumberLineMultiplication1,
            LessonId.NumberLineDivision0,
            LessonId.NumberLineDivision1 -> NumberLineProblem(
                problem = problem,
                answerText = answerText,
                feedback = state.feedback,
                maxAnswer = numberLineMax,
            )
            LessonId.HorizontalAddition0 -> {
                HorizontalProblem(
                    problem = problem,
                    answerText = answerText,
                    feedback = state.feedback,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    ProblemHand(Hand.Left, problem, handsUp, counted, Modifier.width(116.dp))
                    ProblemHand(Hand.Right, problem, handsUp, counted, Modifier.width(116.dp))
                }
            }
            LessonId.Math0 -> Row(verticalAlignment = Alignment.CenterVertically) {
                // The stack is tall and narrow, so the hands go either side.
                ProblemHand(
                    Hand.Left, problem, handsUp, counted,
                    Modifier.weight(1f, fill = false).widthIn(max = 140.dp),
                )
                Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                    StackedProblem(problem)
                }
                ProblemHand(
                    Hand.Right, problem, handsUp, counted,
                    Modifier.weight(1f, fill = false).widthIn(max = 140.dp),
                )
            }
            LessonId.NumberLineHorizontal,
            LessonId.HorizontalAddition1,
            LessonId.HorizontalSubtraction0,
            LessonId.HorizontalMultiplication0,
            LessonId.HorizontalMultiplication1,
            LessonId.HorizontalDivision0,
            LessonId.HorizontalDivision1 -> HorizontalProblem(
                problem = problem,
                answerText = answerText,
                feedback = state.feedback,
            )
            // Smaller, to leave room for the line above it.
            LessonId.NumberLineVertical -> StackedProblem(problem, fontSize = 36.sp)
            else -> StackedProblem(problem)
        }

        Text(
            text = when (state.feedback) {
                MathFeedback.Correct -> "Correct!"
                MathFeedback.Wrong -> "Not quite — the answer was ${problem.answer}"
                MathFeedback.Revealed -> "The answer was ${problem.answer}"
                MathFeedback.None -> when {
                    marks?.start == false -> "Mark the first number on the line"
                    state.answerLocked -> "Now mark the answer on the line"
                    else -> "Pick the answer"
                }
            },
            fontSize = 16.sp,
            color = when (state.feedback) {
                MathFeedback.Correct -> Color(0xFF22C55E)
                MathFeedback.Wrong -> Color(0xFFEF4444)
                MathFeedback.Revealed -> Color(0xFFFACC15)
                MathFeedback.None -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            },
        )

        if (isTyped) {
            DecimalKeypad(
                typed = typed,
                feedback = state.feedback,
                inputEnabled = inputReady && state.feedback == MathFeedback.None,
                onDigit = { d -> if (typed.length < 2) typed += d.toString() },
                onBack = { if (typed.isNotEmpty()) typed = typed.dropLast(1) },
                onEnter = { if (typed.isNotEmpty()) viewModel.onAnswer(typed.toInt()) },
            )
        } else {
            NumericGrid(
                maxAnswer = maxAnswer,
                selected = state.selected,
                correct = problem.answer,
                answered = state.feedback != MathFeedback.None,
                inputEnabled = inputReady,
                locked = state.answerLocked,
                onChoose = viewModel::onAnswer,
            )
        }

        TextButton(onClick = viewModel::giveUp) {
            Text("Give up", fontSize = 14.sp)
        }
    }
}

@Composable
private fun ScoreRow(correct: Int, wrong: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        ScoreItem("Correct", correct, Color(0xFF22C55E))
        ScoreItem("Wrong", wrong, Color(0xFFEF4444))
    }
}

@Composable
private fun ScoreItem(label: String, value: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
        )
        Text(
            text = value.toString(),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}

@Composable
private fun StackedProblem(problem: MathProblem, fontSize: TextUnit = 48.sp) {
    val onBg = MaterialTheme.colorScheme.onBackground
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = " ${problem.left}",
            fontFamily = FontFamily.Monospace,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = onBg,
        )
        Text(
            text = "${problem.operator.symbol}${problem.right}",
            fontFamily = FontFamily.Monospace,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = onBg,
        )
        Text(
            text = "──",
            fontFamily = FontFamily.Monospace,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = onBg,
        )
    }
}

/**
 * The hand for one side of [problem]: the left hand shows the first
 * number, the right hand the second. Its space is always kept, so the
 * answer buttons don't move under the learner when it comes and goes.
 */
@Composable
private fun ProblemHand(
    hand: Hand,
    problem: MathProblem,
    visible: Boolean,
    counted: Int,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth().aspectRatio(HAND_ASPECT)) {
        // Keyed by problem so a hand fading out never turns into the next
        // problem's answer on its way.
        key(problem) {
            AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
                CountingHand(
                    hand = hand,
                    raised = if (hand == Hand.Left) problem.left else problem.right,
                    before = if (hand == Hand.Left) 0 else problem.left,
                    counted = counted,
                )
            }
        }
    }
}

@Composable
private fun HorizontalProblem(
    problem: MathProblem,
    answerText: String,
    feedback: MathFeedback,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 8.dp),
    ) {
        Text("${problem.left}", fontSize = 40.sp, fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace)
        Text(problem.operator.symbol, fontSize = 40.sp, fontWeight = FontWeight.Bold)
        Text("${problem.right}", fontSize = 40.sp, fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace)
        Text("=", fontSize = 40.sp, fontWeight = FontWeight.Bold)
        AnswerBox(answerText, feedback)
    }
}

@Composable
private fun NumberLineProblem(
    problem: MathProblem,
    answerText: String,
    feedback: MathFeedback,
    maxAnswer: Int,
) {
    // The line always starts at 0 and runs to the lesson's largest possible
    // answer + 10, rounded up to the next multiple of ten. Sizing it from the
    // lesson rather than from this problem's answer keeps the line the same
    // length for every problem in a lesson — otherwise an easy problem (say
    // one with a zero operand, whose answer is 0) would draw a stubby line
    // while the next problem drew a long one.
    val highest = nextMultipleOfTen(maxAnswer + 10)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        ScrollableNumberLine(
            highest = highest,
            resetKey = problem,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("${problem.left}", fontSize = 32.sp, fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace)
            Text(problem.operator.symbol, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text("${problem.right}", fontSize = 32.sp, fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace)
            Text("=", fontSize = 32.sp, fontWeight = FontWeight.Bold)
            AnswerBox(answerText, feedback)
        }
    }
}

/** Smallest multiple of ten that is >= [x]. */
private fun nextMultipleOfTen(x: Int): Int = ((x + 9) / 10) * 10

@Composable
private fun AnswerBox(text: String, feedback: MathFeedback) {
    val borderColor = when (feedback) {
        MathFeedback.Correct -> Color(0xFF22C55E)
        MathFeedback.Wrong -> Color(0xFFEF4444)
        MathFeedback.Revealed -> Color(0xFFFACC15)
        MathFeedback.None -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f)
    }
    Box(
        modifier = Modifier
            .widthIn(min = 64.dp, max = 96.dp)
            .heightIn(min = 56.dp)
            .background(
                MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(8.dp),
            )
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text.ifEmpty { " " },
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = borderColor,
        )
    }
}

/**
 * Horizontally-scrollable number line from 0 to [highest], every integer
 * labelled. The learner drags to scroll and taps a number to toggle a mark
 * on it (a counting aid — marks are visual only and reset each problem).
 * [resetKey] should change per problem so the marks and scroll position
 * clear when a new problem appears.
 */
@Composable
private fun ScrollableNumberLine(
    highest: Int,
    resetKey: Any,
    modifier: Modifier = Modifier,
) {
    val marks = remember(resetKey) { mutableStateListOf<Int>() }
    val scroll = rememberScrollState()
    LaunchedEffect(resetKey) { scroll.scrollTo(0) }

    val lineColor = MaterialTheme.colorScheme.onBackground
    val markColor = MaterialTheme.colorScheme.primary
    val cellWidth = 34.dp

    Row(
        modifier = modifier
            .horizontalScroll(scroll)
            .padding(vertical = 4.dp),
    ) {
        for (n in 0..highest) {
            val marked = marks.contains(n)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(cellWidth)
                    .clickable { if (marked) marks.remove(n) else marks.add(n) },
            ) {
                // Mark dot (space reserved so the row height stays steady).
                Box(modifier = Modifier.size(12.dp), contentAlignment = Alignment.Center) {
                    if (marked) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(markColor, CircleShape),
                        )
                    }
                }
                // Axis: a full-width horizontal segment (segments of adjacent
                // cells join into one line) crossed by a centred tick.
                Box(
                    modifier = Modifier.fillMaxWidth().height(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.fillMaxWidth().height(2.dp).background(lineColor))
                    Box(Modifier.width(2.dp).height(12.dp).background(lineColor))
                }
                Text(
                    text = n.toString(),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (marked) FontWeight.Bold else FontWeight.Normal,
                    color = if (marked) markColor else lineColor.copy(alpha = 0.7f),
                )
            }
        }
    }
}

/**
 * Calculator-style number pad for typed answers: digits 1–9, then a
 * Back / 0 / Enter row. A readout above shows the digits entered so far
 * (feedback-coloured once submitted). Answers are at most two digits
 * (products reach 81), enforced by the caller.
 */
@Composable
private fun DecimalKeypad(
    typed: String,
    feedback: MathFeedback,
    inputEnabled: Boolean,
    onDigit: (Int) -> Unit,
    onBack: () -> Unit,
    onEnter: () -> Unit,
) {
    val readoutColor = when (feedback) {
        MathFeedback.Correct -> Color(0xFF22C55E)
        MathFeedback.Wrong -> Color(0xFFEF4444)
        MathFeedback.Revealed -> Color(0xFFFACC15)
        MathFeedback.None -> MaterialTheme.colorScheme.primary
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 96.dp)
                .heightIn(min = 48.dp)
                .background(
                    MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(8.dp),
                )
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = typed.ifEmpty { "_" },
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = readoutColor,
            )
        }
        listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                row.forEach { d ->
                    KeypadButton(
                        label = d.toString(),
                        onTap = { onDigit(d) },
                        container = MaterialTheme.colorScheme.primary,
                        enabled = inputEnabled,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            KeypadButton(
                label = "⌫",
                onTap = onBack,
                container = MaterialTheme.colorScheme.secondary,
                enabled = inputEnabled && typed.isNotEmpty(),
                modifier = Modifier.weight(1f),
            )
            KeypadButton(
                label = "0",
                onTap = { onDigit(0) },
                container = MaterialTheme.colorScheme.primary,
                enabled = inputEnabled,
                modifier = Modifier.weight(1f),
            )
            KeypadButton(
                label = "Enter",
                onTap = onEnter,
                container = Color(0xFF22C55E),
                enabled = inputEnabled && typed.isNotEmpty(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    onTap: () -> Unit,
    container: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val effective = if (enabled) container else container.copy(alpha = 0.4f)
    Button(
        onClick = onTap,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(2.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = effective,
            disabledContainerColor = effective,
            contentColor = Color.White,
            disabledContentColor = Color.White,
        ),
        modifier = modifier.heightIn(min = 56.dp),
    ) {
        Text(text = label, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

// Numpad and NumpadButton helpers were removed when math switched to
// single-tap answers across every lesson. The shared ui/NumericGrid now
// handles the tap surface, expanding to whatever range a lesson needs.
