package com.dividetask.homeschoolteacher.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dividetask.homeschoolteacher.binary.BinaryOperationsScreen
import com.dividetask.homeschoolteacher.binary.BinaryOperationsViewModel
import com.dividetask.homeschoolteacher.multiplication.CountingMultiplicationScreen
import com.dividetask.homeschoolteacher.multiplication.CountingMultiplicationViewModel
import com.dividetask.homeschoolteacher.multiplication.MultiplicationConstructionScreen
import com.dividetask.homeschoolteacher.multiplication.MultiplicationConstructionViewModel
import com.dividetask.homeschoolteacher.division.CountingDivisionScreen
import com.dividetask.homeschoolteacher.division.CountingDivisionViewModel
import com.dividetask.homeschoolteacher.lesson.LessonId
import com.dividetask.homeschoolteacher.lesson.LessonSelector
import com.dividetask.homeschoolteacher.lesson.LessonSelectorFactory
import com.dividetask.homeschoolteacher.lesson.Lessons
import com.dividetask.homeschoolteacher.lesson.ProgressStore
import com.dividetask.homeschoolteacher.lesson.SelectionMode
import com.dividetask.homeschoolteacher.lesson.of
import com.dividetask.homeschoolteacher.math.MathScreen
import com.dividetask.homeschoolteacher.math.MathViewModel
import com.dividetask.homeschoolteacher.intro.LessonIntros
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeschoolTeacherApp() {
    val math: MathViewModel = viewModel()
    val binary: BinaryOperationsViewModel = viewModel()
    val multiplication: CountingMultiplicationViewModel = viewModel()
    val multiplicationConstruction: MultiplicationConstructionViewModel = viewModel()
    val division: CountingDivisionViewModel = viewModel()
    val selector: LessonSelector = viewModel(
        factory = LessonSelectorFactory(
            listOf(math, binary, multiplication, multiplicationConstruction, division),
        ),
    )

    val mode by selector.mode.collectAsStateWithLifecycle()
    val current by selector.currentLesson.collectAsStateWithLifecycle()
    val intro by selector.intro.collectAsStateWithLifecycle()
    // Held in a local so the null check below narrows the type.
    val playing: LessonId? = intro
    val progress by ProgressStore.progress.collectAsStateWithLifecycle()
    val manualUnlock by selector.manualUnlockMap.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val topBarTitle = when (mode) {
        SelectionMode.Progress -> "Progress"
        else -> Lessons.get(current).title
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        // Swipe-to-open is too easy for kids to trigger accidentally. Allow
        // gestures only when the drawer is already open (so a swipe can
        // close it). The 5-second hold below is the only way to open it.
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            ModalDrawerSheet {
                // The lesson list is taller than most screens; without this
                // the items below the fold are simply unreachable.
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Homeschool Teacher",
                        modifier = Modifier.padding(24.dp),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    NavigationDrawerItem(
                        label = { Text("Random / Mixed") },
                        selected = mode == SelectionMode.Random,
                        onClick = {
                            selector.selectRandom()
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text(
                        text = "Lessons",
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    )
                    Lessons.all.forEach { def ->
                        val isUnlocked = Lessons.isUnlocked(def.id, progress, manualUnlock)
                        val status = progress.of(def.id)
                        val mark = when {
                            status.complete -> "  ⭐"
                            status.tentativelyComplete -> "  ✓"
                            isUnlocked -> ""
                            else -> "  🔒"
                        }
                        NavigationDrawerItem(
                            label = { Text(def.title + mark) },
                            selected = mode == SelectionMode.SingleLesson && current == def.id,
                            onClick = {
                                if (isUnlocked) {
                                    selector.selectLesson(def.id)
                                    scope.launch { drawerState.close() }
                                }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        label = { Text("Progress") },
                        selected = mode == SelectionMode.Progress,
                        onClick = {
                            selector.selectProgress()
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(topBarTitle) },
                    navigationIcon = {
                        HoldToOpenMenu(
                            holdMillis = 500L,
                            onTriggered = { scope.launch { drawerState.open() } },
                        )
                    },
                    actions = {
                        // Replays the lesson's worked example. Only on the
                        // lessons that have one, and not while one is
                        // already playing.
                        if (mode != SelectionMode.Progress &&
                            playing == null &&
                            LessonIntros.exists(current)
                        ) {
                            TextButton(onClick = selector::replayIntro) {
                                Text("Learn", fontSize = 16.sp)
                            }
                        }
                    },
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) { padding ->
            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                if (mode == SelectionMode.Progress) {
                    ProgressScreen(
                        math = math,
                        binary = binary,
                        multiplication = multiplication,
                        multiplicationConstruction = multiplicationConstruction,
                        division = division,
                        progress = progress,
                        manualUnlockMap = manualUnlock,
                        onToggleManualUnlock = selector::setManualUnlock,
                        onSetComplete = ProgressStore::setComplete,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else if (playing != null) {
                    // A round opens with its worked example, if it has one.
                    // The lesson's first problem is already prepared behind
                    // this; it appears when the animation finishes.
                    LessonIntros.Play(
                        id = playing,
                        onFinished = selector::onIntroFinished,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    val onCompleted = selector::onLessonInstanceCompleted
                    when (current) {
                        in math.lessons -> MathScreen(math, onCompleted)
                        in binary.lessons -> BinaryOperationsScreen(binary, onCompleted)
                        in multiplication.lessons ->
                            CountingMultiplicationScreen(multiplication, onCompleted)
                        in multiplicationConstruction.lessons ->
                            MultiplicationConstructionScreen(multiplicationConstruction, onCompleted)
                        in division.lessons -> CountingDivisionScreen(division, onCompleted)
                        // No runner: a parked lesson, which the selector never picks.
                        else -> Unit
                    }
                }
            }
        }
    }
}

/**
 * Hamburger icon that opens the menu only after being held for `holdMillis`.
 * A circular progress ring fills up around the icon while the press is in
 * progress so the gesture is visibly registering. Releasing before the
 * timeout cancels without opening the menu.
 */
@Composable
private fun HoldToOpenMenu(
    holdMillis: Long,
    onTriggered: () -> Unit,
) {
    var pressing by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }

    LaunchedEffect(pressing) {
        if (pressing) {
            val start = System.currentTimeMillis()
            while (pressing) {
                val elapsed = System.currentTimeMillis() - start
                progress = (elapsed.toFloat() / holdMillis.toFloat()).coerceAtMost(1f)
                if (elapsed >= holdMillis) {
                    onTriggered()
                    pressing = false
                    break
                }
                delay(50)
            }
            progress = 0f
        } else {
            progress = 0f
        }
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressing = true
                    waitForUpOrCancellation()
                    pressing = false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (progress > 0f) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(44.dp),
                strokeWidth = 3.dp,
            )
        }
        Icon(
            imageVector = Icons.Filled.Menu,
            contentDescription = "Hold for half a second to open menu",
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}
