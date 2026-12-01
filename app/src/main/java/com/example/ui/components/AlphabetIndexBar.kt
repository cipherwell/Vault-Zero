package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.Haptics
import kotlinx.coroutines.delay

/**
 * A–Z scrubber for a vault list. The rail stays quiet while idle, expands while a
 * finger is on it, and shows the selected letter in a floating bubble. Unavailable
 * letters stay visible but dimmed; touching one selects the nearest available letter.
 *
 * The whole rail is the target, and every available letter is exposed as a TalkBack
 * custom action so the control is usable without a precise drag.
 */
@Composable
fun AlphabetIndexBar(
    letters: List<Char>,
    availableLetters: Set<Char>,
    selectedLetter: Char?,
    onLetterSelected: (Char) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (letters.isEmpty() || availableLetters.isEmpty()) return

    val context = LocalContext.current
    val latestOnSelected = rememberUpdatedState(onLetterSelected)
    var active by remember { mutableStateOf(false) }
    var touchedLetter by remember { mutableStateOf<Char?>(null) }
    var bubbleVisible by remember { mutableStateOf(false) }
    val displayedLetter = touchedLetter ?: selectedLetter
    val indexDescription = stringResource(R.string.vault_alphabet_index)
    val jumpTemplate = stringResource(R.string.vault_alphabet_jump)

    LaunchedEffect(active) {
        if (active) {
            bubbleVisible = true
        } else {
            delay(700)
            bubbleVisible = false
            touchedLetter = null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .width(48.dp)
            .fillMaxHeight()
            .semantics {
                contentDescription = indexDescription
                customActions = letters
                    .filter { it in availableLetters }
                    .map { letter ->
                        CustomAccessibilityAction(
                            label = String.format(jumpTemplate, letter.toString()),
                        ) {
                            latestOnSelected.value(letter)
                            true
                        }
                    }
            }
            .testTag("alphabet_index"),
        contentAlignment = Alignment.Center,
    ) {
        val boundedHeight = maxHeight.coerceAtMost(520.dp)
        val rowHeight = ((boundedHeight - 24.dp) / letters.size).coerceIn(9.dp, 15.dp)
        val railHeight = rowHeight * letters.size + 20.dp
        val selectedIndex = letters.indexOf(displayedLetter)

        Box(
            modifier = Modifier
                .width(48.dp)
                .height(railHeight),
        ) {
            val railWidth by animateDpAsState(
                targetValue = if (active) 44.dp else 34.dp,
                animationSpec = tween(180),
                label = "alphabetRailWidth",
            )
            val railAlpha by animateFloatAsState(
                targetValue = if (active) 0.96f else 0.58f,
                animationSpec = tween(180),
                label = "alphabetRailAlpha",
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(railWidth)
                    .height(railHeight)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = railAlpha))
                    .border(
                        width = 1.dp,
                        color = if (active) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        },
                        shape = CircleShape,
                    ),
            )

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(44.dp)
                    .height(rowHeight * letters.size)
                    .pointerInput(letters, availableLetters) {
                        fun letterAt(y: Float, heightPx: Float): Char? {
                            if (heightPx <= 0f) return null
                            val index = ((y / heightPx) * letters.size)
                                .toInt()
                                .coerceIn(0, letters.lastIndex)
                            return letters
                                .drop(index)
                                .firstOrNull { it in availableLetters }
                                ?: letters.take(index + 1).lastOrNull { it in availableLetters }
                        }

                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            active = true
                            bubbleVisible = true
                            var lastLetter: Char? = null
                            var lastHapticAt = 0L

                            fun selectAt(y: Float, heightPx: Float) {
                                val letter = letterAt(y, heightPx) ?: return
                                if (letter == lastLetter) return
                                lastLetter = letter
                                touchedLetter = letter
                                val now = SystemClock.uptimeMillis()
                                if (now - lastHapticAt >= 25L) {
                                    Haptics.sliderTick(context)
                                    lastHapticAt = now
                                }
                                latestOnSelected.value(letter)
                            }

                            selectAt(down.position.y, size.height.toFloat())
                            down.consume()

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                selectAt(change.position.y, size.height.toFloat())
                                change.consume()
                            }
                            active = false
                        }
                    },
            ) {
                val letterAlpha by animateFloatAsState(
                    targetValue = if (active) 1f else 0.86f,
                    animationSpec = tween(160),
                    label = "alphabetLettersAlpha",
                )
                letters.forEach { letter ->
                    val isAvailable = letter in availableLetters
                    val isSelected = letter == displayedLetter
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(rowHeight)
                            .clearAndSetSemantics {},
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .width(26.dp)
                                    .height((rowHeight - 1.dp).coerceAtLeast(7.dp))
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                            )
                        }
                        Text(
                            text = letter.toString(),
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isAvailable -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = letterAlpha)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.20f)
                            },
                            fontSize = 9.5.sp,
                            lineHeight = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }

            val bubbleLetter = displayedLetter
            if (bubbleLetter != null && selectedIndex >= 0) {
                val bubbleY = (rowHeight * selectedIndex + 10.dp - 24.dp)
                    .coerceIn(0.dp, (railHeight - 48.dp).coerceAtLeast(0.dp))
                AnimatedVisibility(
                    visible = bubbleVisible,
                    enter = fadeIn(tween(120)) + scaleIn(
                        initialScale = 0.72f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    ),
                    exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.72f, animationSpec = tween(160)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-54).dp, y = bubbleY),
                ) {
                    Surface(
                        modifier = Modifier
                            .testTag("alphabet_bubble")
                            .clearAndSetSemantics {},
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shadowElevation = 8.dp,
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = bubbleLetter.toString(),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}
