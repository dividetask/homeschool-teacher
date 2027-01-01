package com.dividetask.homeschoolteacher.math

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.util.lerp

/** Most fingers one hand can show; the thumb stays folded. */
internal const val FINGERS = 4

/** One finger's rise, and how long after its neighbour it starts. */
private const val RISE_MS = 300
private const val RISE_STAGGER_MS = 120

/** From the hands appearing to the last finger being up. */
internal const val HANDS_UP_MS = (RISE_MS + RISE_STAGGER_MS * (FINGERS - 1)).toLong()

internal enum class Hand { Left, Right }

// The yellow the animal emoji's own hands come in.
private val SKIN = Color(0xFFFFCC4D)
private val OUTLINE = Color(0xFF8A5A00)

// The hand is drawn on a grid this many units wide and high.
private const val WIDTH = 100f
private const val HEIGHT = 132f

/** Width over height of a [CountingHand]. */
internal const val HAND_ASPECT = WIDTH / HEIGHT

/** Fingertip heights when raised, from the index finger outwards. */
private val FINGERTIPS = floatArrayOf(28f, 20f, 26f, 38f)
private const val FINGER_WIDTH = 19f
private const val KNUCKLES = 64f

/**
 * A hand, palm towards the learner, that starts as a fist and raises
 * [raised] fingers, index finger first. Each raised finger carries a
 * number once [counted] reaches it: they run left to right, following on
 * from [before], the fingers already counted on the other hand.
 */
@Composable
internal fun CountingHand(
    hand: Hand,
    raised: Int,
    before: Int,
    counted: Int,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { open = true }
    // How far up each finger is, from 0 (folded) to 1.
    val rise = List(FINGERS) { finger ->
        animateFloatAsState(
            targetValue = if (open && finger < raised) 1f else 0f,
            animationSpec = tween(RISE_MS, delayMillis = finger * RISE_STAGGER_MS),
            label = "finger$finger",
        )
    }
    val text = rememberTextMeasurer()
    val numberColor = MaterialTheme.colorScheme.primary

    Canvas(
        modifier = modifier
            .aspectRatio(HAND_ASPECT)
            .semantics { contentDescription = "$raised fingers" },
    ) {
        val unit = size.width / WIDTH

        // Where a finger sits across the hand. The thumb is on the outside,
        // so the left hand's index finger is leftmost and the right hand's
        // rightmost.
        fun left(finger: Int): Float {
            val place = if (hand == Hand.Left) finger else FINGERS - 1 - finger
            return 11f + place * 19.7f
        }

        block(unit, left = 30f, top = 104f, width = 40f, height = 26f, radius = 8f)
        for (finger in 0 until FINGERS) {
            val tip = lerp(KNUCKLES, FINGERTIPS[finger], rise[finger].value)
            block(unit, left(finger), tip, FINGER_WIDTH, 92f - tip)
        }
        block(unit, left = 10f, top = 72f, width = 80f, height = 46f, radius = 15f)
        // A folded finger curls down over the palm; it fades as it rises.
        for (finger in 0 until FINGERS) {
            block(unit, left(finger), KNUCKLES, FINGER_WIDTH, 27f, alpha = 1f - rise[finger].value)
        }
        // The thumb, folded across from the outside edge.
        block(unit, left = if (hand == Hand.Left) 9f else 37f, top = 90f, width = 54f, height = 18f)

        for (finger in 0 until raised) {
            val number = before + if (hand == Hand.Left) finger + 1 else raised - finger
            if (number > counted) continue
            val label = text.measure(
                number.toString(),
                TextStyle(
                    color = numberColor,
                    fontSize = (17f * unit).toSp(),
                    fontWeight = FontWeight.Bold,
                ),
            )
            drawText(
                label,
                topLeft = Offset(
                    x = (left(finger) + FINGER_WIDTH / 2) * unit - label.size.width / 2f,
                    y = (FINGERTIPS[finger] - 1f) * unit - label.size.height,
                ),
            )
        }
    }
}

/** An outlined, rounded block of hand, in hand units. Round-ended by default. */
private fun DrawScope.block(
    unit: Float,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    radius: Float = minOf(width, height) / 2,
    alpha: Float = 1f,
) {
    if (alpha <= 0f) return
    val topLeft = Offset(left * unit, top * unit)
    val size = Size(width * unit, height * unit)
    val corner = CornerRadius(radius * unit)
    drawRoundRect(SKIN, topLeft, size, corner, alpha = alpha)
    drawRoundRect(OUTLINE, topLeft, size, corner, style = Stroke(1.6f * unit), alpha = alpha)
}
