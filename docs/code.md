# Homeschool Teacher — Code architecture

This document explains how the Android app is organized so that adding
new lessons or tweaking existing ones is a small, well-scoped change.

## Module layout

The codebase has two Gradle modules:

- **`:shared`** — pure-Kotlin module. Holds all logic that doesn't depend
  on Android, Compose, or persistence. The intent is that this is the
  set of files we can move into a Kotlin Multiplatform `commonMain`
  source set when an iOS target is added: `lesson/Lesson.kt`,
  `lesson/LessonProgress.kt`, `lesson/LessonRoulette.kt`,
  `chess/ChessEngine.kt`,
  `tictactoe/GameLogic.kt`, `practice/PracticeGrid.kt`,
  `reading/Animal.kt`. The unit tests (`LessonsTest`,
  `LessonProgressTest`, `LessonRouletteTest`, `PracticeGridTest`) also
  live here.
- **`:app`** — Android application module. Compose UI, `Storage` (built
  on SharedPreferences), `Tts` (Android `TextToSpeech`), `AppConfig`
  (parses `config.yaml`), `LessonSelector` (orchestrator wiring the
  shared `LessonRoulette` to Android ViewModels), and all per-lesson
  ViewModels / screens.

`:app` `implementation(project(":shared"))` is the only wire between the
two. Adding the iOS app later means adding another module (e.g.
`:iosApp`) that consumes `:shared` and provides its own
`Storage` / `Tts` / UI in Swift.

Inside `app/src/main/java/com/dividetask/homeschoolteacher/` the source
is still split by feature:

```
homeschoolteacher/
├── MainActivity.kt          Activity entry point. Wires up the Compose
│                            tree and initializes the singletons.
├── AppConfig.kt             Loads config.yaml into typed values.
├── Storage.kt               Thin wrapper over SharedPreferences. All
│                            persistence flows through here.
├── Tts.kt                   Text-to-speech singleton (Android TTS).
├── ClipPlayer.kt            Bundled-audio-clip player (MediaPlayer),
│                            used by Letter Sounds to play word clips.
├── lesson/
│   ├── LessonSelector.kt    The orchestrator. Knows which lesson is
│   │                        active, decides what's next. (The lesson
│   │                        registry itself lives in :shared.)
│   ├── LessonRunner.kt      What a lesson ViewModel offers the selector.
│   └── ProgressStore.kt     Every lesson's progress, live and persisted.
├── ui/
│   ├── HomeschoolTeacherApp.kt   Top-level composable. Drawer, top
│   │                             bar, dispatch to the right screen.
│   ├── ProficiencyBar.kt    Passed-count-per-category header. No longer
│   │                        rendered (kept for reference).
│   ├── ProgressScreen.kt    Debug/inspection screen + per-lesson
│   │                        "Unlocked" and "Complete" switches.
│   └── theme/Theme.kt       Material3 color scheme.
├── tictactoe/               PARKED. Lessons: TicTacToe0, TicTacToe1
│   ├── GameViewModel.kt     Runs whichever TTT lesson is active.
│   └── GameScreen.kt        Compose UI for both TTT lessons.
├── chess/                   PARKED. Lessons: Chess0..Chess3
│   ├── ChessViewModel.kt    Runs whichever chess lesson is active.
│   └── ChessScreen.kt
├── math/                    Lessons: every addition and subtraction
│   │                        lesson, and written multiplication and
│   │                        division.
│   ├── MathViewModel.kt
│   ├── MathScreen.kt        The screen, and the timing of hints and
│   │                        counting out.
│   ├── PictureProblem.kt    Two groups of animals, numbered as counted.
│   ├── CountingHands.kt     A drawn hand raising 0..4 fingers.
│   └── MarkedNumberLine.kt  A line to mark before answering, then hop
│                            along. Which marks count is the ViewModel's
│                            call (`onMark`).
├── practice/QuestionGrids.kt
│                            Runs of right answers per question, shared
│                            by every lesson that asks it.
├── intro/                   PARKED. Worked examples played before a round.
│   ├── LessonIntro.kt       Which lessons have one; shared operand roll.
│   ├── IntroPieces.kt       Counted animal, group box, sizing.
│   ├── CountingAdditionIntro.kt
│   ├── CountingMultiplicationIntro.kt
│   ├── MultiplicationConstructionIntro.kt
│   └── CountingDivisionIntro.kt
│                            Not lessons: no state, no scoring. The
│                            selector shows one at the start of a round
│                            and the lesson follows when it ends.
├── division/                PARKED. Lessons: CountingDivision0/1
│   ├── CountingDivisionViewModel.kt
│   └── CountingDivisionScreen.kt
│                            Share X animals into pens to see what
│                            dividing does; the sorting is an aid only.
├── binary/                  PARKED. Lessons: BinaryOps0, BinaryOps1
│   ├── BinaryOperationsViewModel.kt
│   └── BinaryOperationsScreen.kt
├── multiplication/          PARKED. Lessons: CountingMultiplication0,
│   │                        MultiplicationConstruction0
│   ├── CountingMultiplicationViewModel.kt / CountingMultiplicationScreen.kt
│   └── MultiplicationConstructionViewModel.kt / MultiplicationConstructionScreen.kt
│                            (read the groups, pick the two operands)
└── reading/                 PARKED. Lessons: LetterSounds0, Phonemes0,
    ├── LetterSounds.kt      Reading0, SightWords0/1, RhymingWords0
    ├── LetterSoundsViewModel.kt / LetterSoundsScreen.kt
    ├── Phonemes.kt
    ├── PhonemesViewModel.kt / PhonemesScreen.kt
    ├── ReadingViewModel.kt / ReadingScreen.kt
    ├── SightWords.kt / SightWordsViewModel.kt / SightWordsScreen.kt
    └── RhymingWords.kt / RhymingWordsViewModel.kt / RhymingWordsScreen.kt
```

`shared/.../practice/PracticeGrid.kt` holds the shared grid policy: which
question a lesson asks next, and when one is finished (two right in a
row). Easy cells (adding or subtracting zero, multiplying by zero or one,
dividing by one) are drawn at half weight. A lesson may also pass `balanceBy` to make every value of
one operand come up equally often — division does, on the divisor, since
every dividend from 1 to 24 divides by one and would otherwise fill a
quarter of the round. It is pure, so `PracticeGridTest` exercises it
without Android.

Pure-Kotlin logic lives in `shared/src/main/java/...`: `lesson/Lesson.kt`
(LessonId + registry), `lesson/LessonRoulette.kt` (random selection),
`lesson/LessonProgress.kt` (what makes a lesson tentatively complete,
complete or a struggle), `practice/PracticeGrid.kt` (which question a math
lesson asks next, and when one is finished), `chess/ChessEngine.kt`,
`tictactoe/GameLogic.kt`, `reading/Animal.kt`.

`PracticeGrid` is shared by every operand-grid lesson — addition,
subtraction, both multiplication families and division. It also decides
which cells are **easy** (a zero operand; multiplying by zero or one;
dividing by one): those are drawn at half the weight of an ordinary cell
so they come up half as often. See `docs/lessons.md` §
Rules → Easy cells.

`app/src/main/assets/config.yaml` is the runtime config; it ships
inside the APK and is read on app start.

## Lessons are first-class

Every learning unit in the app is a **lesson**. Lessons are listed in
`lesson/Lesson.kt`:

```kotlin
enum class LessonId {
    TicTacToe0, TicTacToe1, TicTacToe2,
    Chess0, Chess1, Chess2, Chess3,
    MathPictures, Math0, HorizontalAddition0,
    NumberLineHorizontal, NumberLineVertical,
    CountingAddition1, Math1, HorizontalAddition1,
    BinaryOps0, BinaryOps1,
    CountingDivision0, CountingDivision1,
    CountingSubtraction0, HorizontalSubtraction0,
    VerticalSubtraction0, NumberLineSubtraction0, CountingSubtraction1,
    CountingMultiplication0, MultiplicationConstruction0,
    LetterSounds0, Phonemes0, Reading0, SightWords0, SightWords1, RhymingWords0,
}

data class LessonDefinition(
    val id: LessonId,
    val title: String,
    val category: Category,
    /** Every parent must be tentatively complete for the lesson to
     * unlock. Empty list = always unlocked. */
    val parents: List<LessonId> = emptyList(),
)
```

`Lessons.all` is every lesson the app teaches, in menu order. Lookup by
id with `Lessons.get(id)`. `Lessons.unlocked(progress, manualUnlock)`
returns the ones currently available, and `Lessons.prerequisites(id)`
everything a lesson builds on, all the way back.

`docs/lessons.md` is the human-facing spec for what each lesson does;
this file is for how the code is shaped.

## Parked lessons

`TAUGHT` in `Lesson.kt` lists the lessons that run. `Lessons.all`, and so
the menu, the rotation and the Progress screen, is exactly that list. Every
other lesson is parked: its definition, ViewModel and screen still compile,
but nothing creates or shows them. Saved progress is left alone.

To bring back a math lesson:

1. Add its id to `TAUGHT`, and whatever it waits on: `LessonsTest` fails if a
   taught lesson waits on a parked one.
2. If `MathViewModel` does not run it, add its runner to `runners` in
   `HomeschoolTeacherApp`, and choose the screen by which runner owns
   `currentLesson`.
3. If it has a worked example, call `Tts.init` in `MainActivity`.

Games and reading still use the single `lesson.<id>.passed` flag and their
own pass rules, so they need more:

1. Add its id to `TAUGHT`.
2. Make its ViewModels implement `LessonRunner`, and replace their pass
   logic with a call to `ProgressStore.record`.
3. Wire those runners up as above, and call `Tts.init` and
   `ClipPlayer.init` in `MainActivity` for the reading lessons.
4. Migrate `lesson.<id>.passed` in `Storage`, the way `migration.v8` did
   for math.

## Progress: `LessonProgress` and `ProgressStore`

`shared/.../lesson/LessonProgress.kt` is the whole rule for how a lesson
is judged: runs of right and wrong answers, and whether any questions are
left, in; three flags out (`tentativelyComplete`, `complete`,
`struggling`). It is the same for every lesson, and no ViewModel has a rule
of its own.

`ProgressStore` holds one per active lesson, as a `StateFlow` for the UI,
and persists it. A runner calls `ProgressStore.record(id, correct)` once
per finished problem.

## Questions: `QuestionGrids`

`app/.../practice/QuestionGrids.kt` holds how many times running each
question has been answered right: one `QuestionGrid` per kind of question,
live and persisted, shared by every lesson that asks it whichever runner
it belongs to. A runner calls `record(a, b, correct)` on its grid, picks the
next problem from it with `PracticeGrid.choose`, and answers
`questionsLeft(id)` from it. (The binary lessons keep their own grid in
their ViewModel, since no other lesson asks those questions.)

`LessonSelector` asks every runner for `questionsLeft` after each answer and
passes the lessons at zero to `ProgressStore.completeMastered`. It checks
all of them because an answer in one lesson can finish another.

## The orchestrator: `LessonSelector`

`lesson/LessonSelector` is a `ViewModel` and the single source of truth
for "what is the learner doing right now":

- `mode: StateFlow<SelectionMode>` — `Random`, `SingleLesson`, or
  `Progress`.
- `currentLesson: StateFlow<LessonId>` — the lesson presently on
  screen (irrelevant when `mode == Progress`).

It is driven through:

- `selectRandom()` — switch to Random rotation; immediately rolls a
  lesson.
- `selectLesson(id)` — open a specific lesson and stay there
  indefinitely.
- `selectProgress()` — show the debug screen; activity VMs untouched.
- `onLessonInstanceCompleted()` — called by each lesson screen when
  one problem finishes. The selector decrements the per-round counter
  and either runs another instance of the same lesson or re-rolls. It
  also re-rolls early when the learner has started to struggle and there
  is an earlier lesson to go back to.

### Random-rotation rules

`shared/.../lesson/LessonRoulette.kt` picks the next lesson. Its shares
(80% learning, 15% tentatively complete, 5% complete, and 75% to earlier
incomplete lessons during a struggle) are constants at the top of the
file; `docs/lessons.md` § Random / Mixed mode has the full rule. The
per-round counter is then set to `AppConfig.runsPerRound(def)`.

When `mode == SingleLesson` the per-round counter is `Int.MAX_VALUE`
and the same lesson runs over and over until the menu picks something
else.

### Per-lesson dispatch

Every runner ViewModel implements `LessonRunner`: the set of `lessons` it
runs, and `startLesson(id)`. The selector is handed the list of runners
and finds the right one by asking; `HomeschoolTeacherApp` picks the screen
the same way (`in math.lessons -> MathScreen(...)`).

The runner VM stores which lesson is active (where applicable) and
adjusts its own behaviour (range, UI variant, etc.). Adding a new "level"
of an existing family is therefore a) a new `LessonId` enum value, b) a
`LessonDefinition` entry, c) the id in the runner's `lessons` and whatever
branches it needs. No glue code changes.

## ViewModel structure

Every lesson runner VM exposes:

| Flow                                      | Purpose                          |
| ----------------------------------------- | -------------------------------- |
| `state: StateFlow<...State>`              | UI state for the active instance |

Progress is not among them: it lives in `ProgressStore`. The runner is
the only place that mutates per-lesson state, and it writes its grids and
counters to `Storage`. Compose screens are pure
view-of-state.

### Lesson "instance completion"

Each lesson has a notion of one finished instance:

- **TTT**: one game ended (win, loss, or draw).
- **Chess**: one correct capture, a wrong tap, or "Give up".
- **All quiz-style lessons (Math, Binary, Multiplication, Phonemes,
  Animals, Sight/Rhyming Words)**: one answered problem. Correct
  auto-advances after 0.9s; wrong reveals the right answer and
  advances after 2s; "Give up" reveals and advances after 1.6s.
  Phonemes overrides all three with a single 4-second hold (the
  answer reveals three words — see docs/lessons.md § Show answer
  time).

The three opening addition lessons count the problem out on screen before
that hold starts, when `MathState.showWorking` says so. `MathViewModel`
decides it as the answer comes in, before recording it, because it turns
on where the lesson stood when the question was asked. `MathScreen` owns
the timing, and the hints.

The corresponding screen runs a `LaunchedEffect` that, once the hold
elapses, calls `Tts.stopAll()` and then `onCompleted()` (a callback
the selector wires up) — so speech from the finished problem never
bleeds into the next lesson. Input is disabled for 1 second after a
new problem appears so rapid taps from the previous problem can't
leak through.

## Persistence (`Storage.kt`)

All persisted state lives in one `SharedPreferences` file named
`homeschool_teacher`. Keys are namespaced:

- `lesson.<LessonId>.tentative`      — sticky "tentatively complete".
- `lesson.<LessonId>.complete`       — sticky "complete".
- `win_streak.<LessonId>`            — correct answers in a row.
- `wrong_streak.<LessonId>`          — wrong answers in a row; 2 or more
                                        is a struggle.
- `lesson.<LessonId>.manualUnlock`   — Progress-screen "Unlocked" Switch
                                        flips this. When true, the lesson
                                        is unlocked regardless of its
                                        parents. Does not mark the lesson
                                        as complete.
- `lesson.<LessonId>.passed`,
  `lesson.<LessonId>.manualOverride` — parked lessons only: the flag the
                                        four above replaced for math.
- `win_streak.<key>`                 — THE single streak store. Every
                                        consecutive-correct / non-loss
                                        streak lives here under one
                                        namespace; `<key>` is the
                                        `LessonId` (games & math), or
                                        `<LessonId>.<letter|word|...>` for
                                        the per-item reading lessons
                                        (`SightWords.<word>.<pos>` is shared
                                        by both Sight Words levels;
                                        `LetterSounds0.run` is the across-
                                        letters run). Parked lessons also
                                        keep a `run.<LessonId>` here.
                                        Set/save through
                                        `Storage.loadWinStreak/saveWinStreak`,
                                        or `loadLessonProgress` for math.
- `ttt.{player|cpu|draw}Score`       — aggregate scoreboard.
- `math.streak.<a>.<b>`              — 20×20 addition question grid: how
                                        many times running `a + b` was
                                        answered right. Shared by every
                                        addition lesson.
- `math.{correct|wrong}`             — lifetime counters.
- `subtraction.streak.<a>.<b>`       — 20×20 subtraction question grid,
                                        shared by every subtraction lesson.
                                        Counting Subtraction 1 reaches
                                        op1 = 16.
- `divgrid.streak.<a>.<b>`           — 41×9 division question grid,
                                        dividend × divisor, shared by every
                                        division lesson. Only the cells that
                                        divide evenly are ever written.
- `division.{correct|wrong}`         — lifetime counters.
- `binary.streak.<lvl>.<op>.<a>.<b>` — binary AND/OR/XOR question grid.
- `binary.{correct|wrong}`           — lifetime counters.
- `multiplication.{correct|wrong}`   — lifetime counters.
- `multoperands.streak.<a>.<b>`      — "which two numbers?" question
                                        grid (op1, op2 ∈ 1..4).
- `multoperands.{correct|wrong}`     — lifetime counters.
- `multgrid.streak.<a>.<b>`          — 20×20 multiplication question grid,
                                        shared by every lesson that asks for
                                        the product.
- `lettersounds.{correct|wrong}`     — lifetime counters.
- `phonemes.{correct|wrong}`         — lifetime counters.
- `reading.{correct|wrong}`          — lifetime counters.
- `sightwords.{correct|wrong}`       — lifetime counters.
- `rhymingwords.{correct|wrong}`     — lifetime counters.
- `chess.{correct|wrong}`            — lifetime counters (shared across
                                        all chess levels).
- `migration.v2` … `migration.v9`    — one-shot migration sentinels. `v4`
                                        auto-passes Letter Sounds 0 for
                                        users who already reached Phonemes;
                                        `v5` folds every old per-feature
                                        streak key (`ttt.streak.*`,
                                        `chess.streak.*`,
                                        `math.lessonstreak.*`, the reading
                                        streaks, …) into `win_streak.*`;
                                        `v8` turns each math lesson's
                                        `passed` into the progress flags;
                                        `v9` drops `complete` flags set by
                                        an earlier rule and merges the old
                                        per-screen multiplication and
                                        division grids into shared ones.

When a runner mutates state, it writes to storage inline (no debouncing
or batching — SharedPreferences `apply()` is cheap). When a runner is
constructed it reads everything it needs from storage so a fresh
process resumes exactly where the previous one left off.

`Storage.init(context)` runs the v1→v2 migration on first launch after
upgrade: it derives `lesson.*.passed` flags from any older `ttt.level`
and the math streak grid, and routes the legacy `ttt.nonLossStreak`
into the right per-lesson slot.

## Config (`AppConfig.kt` + `config.yaml`)

`AppConfig.load(context)` parses `app/src/main/assets/config.yaml` on
app start. Currently:

```yaml
session:
  game_runs_per_round: 1
  math_runs_per_round: 4
  reading_runs_per_round: 2
  phonemes_runs_per_round: 3   # per-lesson override
tictactoe:
  auto_restart_seconds: 2
```

These map to typed properties (`AppConfig.gameRunsPerRound`, etc.).
The orchestrator asks `AppConfig.runsPerRound(def)`, which returns the
lesson's override if it has one (currently only Phonemes) and the
category default otherwise. Older keys (`tictactoe_games_per_round`,
`math_problems_per_round`, `reading_puzzles_per_round`) are still
accepted for backwards compatibility.

## UI structure

`HomeschoolTeacherApp` builds:

- A `ModalNavigationDrawer` whose entries are: **Random / Mixed**, one
  row per lesson (with ⭐ for complete, ✓ for tentatively complete and 🔒
  for locked), and
  **Progress**. The drawer content scrolls vertically — the lesson
  list is taller than most screens.
- A `TopAppBar` whose title is the current lesson's `title` (or
  "Progress" when in Progress mode).
- The active screen: always `MathScreen`, as `MathViewModel` runs every
  lesson that is taught.
- Opening the drawer requires holding the hamburger icon for half a
  second (a progress ring fills during the hold); drawer swipe-to-open
  is disabled so kids can't open it accidentally.

Each lesson screen takes its VM plus an `onCompleted: () -> Unit`
callback that the selector binds to `onLessonInstanceCompleted`.

The Math screen branches its presentation off `viewModel.activeLesson`:
animals, a number line, or the equation written across or down. Answers
are single-tap on a numeric grid sized to the lesson's largest answer, or
typed on a number pad for Level 1 multiplication. The Binary screen uses a
0/1/Back keypad that auto-submits when all bits are entered.

`ProgressScreen` renders one `LessonSection` per lesson in `Lessons.all`,
each with two switches on the right (`LabeledSwitch`): **Unlocked**
(drives `setManualUnlock`; disabled for lessons that are always available)
and **Complete** (drives `ProgressStore.setComplete`). Anything beyond a
lesson's progress goes in the block it is called with; the first lesson has
the lifetime counts and the addition grid they all share.

## How to add a new lesson

1. Add a new entry to `LessonId`, to the list in `Lessons` and to
   `TAUGHT`. Set
   `category` and `parents`, and place it after what it builds on.
2. Decide which runner owns the lesson (existing VM or a new one).
   - **Existing runner**: add the id to its `lessons`, and a branch to any
     behavior that varies (problem range, UI mode).
   - **New runner**: create a feature package with `XViewModel` (a
     `LessonRunner` that calls `ProgressStore.record` once per finished
     problem), `XScreen`, and any pure-logic file. Add storage keys to
     `Storage.kt`. Add it to `runners` in `HomeschoolTeacherApp`, and
     choose the screen by which runner owns `currentLesson`.
3. If the new lesson should have its own per-round count, add a key
   to `config.yaml` and `AppConfig`.
4. Update `docs/lessons.md` with the new spec.
