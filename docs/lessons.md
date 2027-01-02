# Homeschool Teacher — Lessons

This file is the source of truth for how the app's lessons are organized
and how they behave. Lessons reference the shared **Variables**,
**Screens**, and **Rules** sections below so each lesson definition
stays short.

## Overview

The app teaches by stepping a learner through a list of named **lessons**.
Each lesson belongs to one **category**, uses a defined **screen** to
present problems, and reads and writes one or more defined **variables**.
It is judged on runs of right and wrong answers, by the same rule for
every lesson (see **Lesson progress**), and may be locked until the
lessons it builds on are far enough along.

All stored variables persist across app restarts.

## Lesson progress

Every lesson carries three flags:

| Flag                     | Set when                            | Effect                                             |
| ------------------------ | ----------------------------------- | -------------------------------------------------- |
| **Tentatively complete** | 4 correct answers in a row          | Unlocks the next lessons; comes up infrequently    |
| **Complete**             | 2 correct in a row on every question | Comes up only rarely, as revision                 |
| **Struggling**           | 2 or more wrong answers in a row    | Earlier lessons that are not complete take priority |

- The run of 4, and the wrong answers, are counted per lesson, whatever
  the questions. They carry over from one round, and one day, to the next.
  **Give up** counts as a wrong answer.
- The runs of 2 are counted **per question, across lessons**. `2 + 3` and
  `3 + 2` are two questions, but `2 + 3` with animals, stacked, or on a
  number line is one: right once in each of two lessons is two in a row,
  and a mistake in any of them starts it again for all. A lesson's
  questions are all the cells it can ask (see Rules § Standard operand
  ranges). Those short of 2 in a row are asked first (see Rules § Random
  problem selection).
- A lesson has to be tentatively complete before it can be complete. Its
  questions may all be finished in other lessons before it is ever played,
  and the learner still has to meet this way of asking them.
- Tentatively complete and complete are **sticky**. A later mistake takes
  neither away, so nothing a learner has unlocked ever locks again.
- Struggling is not sticky: one correct answer in that lesson clears it.
- "Earlier" means everything the lesson builds on — its unlock
  conditions, theirs, and so on back to the start. Lessons beside it in
  the chain are not earlier.

What each flag does to the rotation is in § Random / Mixed mode.

## Categories

- **Math** — math problem activities.
- **Game** — game-style activities.
- **Reading** — reading / letter-recognition activities.

The app is being rebuilt one lesson at a time, starting with math. **Only
these five lessons run**, in this order:

1. Counting Addition — Level 0
2. Vertical Addition — Level 0
3. Horizontal Addition — Level 0
4. Number Line Addition — Horizontal
5. Number Line Addition — Vertical

Every other lesson in this file is **parked**. A parked lesson is in neither
the menu nor the rotation nor the Progress screen, even for a learner who
had already unlocked or completed it; what they had done is kept. Parked
lessons stay written up below for when they return. The game and reading
write-ups still describe the single *passed* flag and per-lesson pass
criteria that Lesson progress has since replaced for math.

## Difficulty and Subject

Every lesson carries two ordering attributes:

- **Subject** — a within-category grouping (e.g. *Addition* and
  *Subtraction* are both Math subjects; *Tic Tac Toe* and *Chess* are
  both Game subjects). All variant-screens of the same operation
  share a Subject so they can be unlocked or queried as a unit.
- **Difficulty** — an integer per Subject, starting at 0. Lessons
  inside one Subject are ordered by Difficulty.

Unlock conditions reference these in the form

> All **&lt;Subject&gt;** Difficulty **N** passed.

**Passed**, in an unlock condition, means **tentatively complete**. So this
is shorthand for "every lesson in the named Subject at the named
Difficulty is at least tentatively complete." For example, the three
Addition Level 1 variants all sit at Math Subject = *Addition*,
Difficulty = 1; once each of them is tentatively complete, "All Addition
Difficulty 1 passed" holds and the next tier unlocks.

For simple chains (Tic Tac Toe Level 0 → Level 1 → Level 2, Phonemes
0 → Animals 0, etc.) you can also state the parent lesson by name —
both phrasings describe the same gate.

## Game UIDs

Groups related lessons. Used to index stored variables that span
multiple levels of the same game family (e.g. `win_streak[game][level]`).

| UID | Game family    |
| --- | -------------- |
| 0   | Tic Tac Toe    |
| 1   | Chess          |
| 2   | Addition       |
| 3   | Letter Sounds / Phonemes |
| 4   | Animals        |
| 5   | Sight Words    |
| 6   | Rhyming Words  |
| 7   | Subtraction    |
| 8   | Binary         |
| 9   | Multiplication |
| 10  | Position Words |
| 11  | Division       |

## Variables

Single canonical description of every stored variable. Lesson
definitions reference these by name. All defaults are zero unless noted.

### `win_streak[game][slot]`
The single variable that tracks **every** consecutive-correct / non-loss
streak in the app. Indexed by Game UID and a per-streak slot. A correct
answer / non-loss increments the slot; any wrong answer, loss, or
**Give up** resets it to zero. The slot's meaning depends on the game:

- **Games & math** — slot = difficulty level. The four math screens that
  share a Subject + Difficulty each keep their **own** slot, so they are
  passed independently; read e.g. `win_streak[2][1]` as "that screen's
  Level 1 slot", not one shared counter.
- **Animals & Letter Sounds** — slot = letter (`A → 0 … Z → 25`).
- **Phonemes & Rhyming Words** — slot = word.
- **Sight Words** — slot = `(word, position)`, shared between Levels 0
  and 1.
- **Letter Sounds** additionally keeps `win_streak[3][run]`, the
  across-all-letters run.

For a math lesson this is the run of correct answers that Lesson progress
is judged on, one slot per lesson.

All slots default to zero and persist across restarts.

### `binary_grid[level][operator][op1][op2]`
Integer 4D array. `level ∈ 0..1`; `operator ∈ {AND, OR, XOR}` (stored
as 0, 1, 2 in that order); `op1` and `op2` indexed `0..7`. Level 0 only
writes the `0..1` sub-grid. Default zero.

### `multiplication_grid[op1][op2]`
Integer 2D array, `op1` and `op2` indexed `0..19` (Difficulty 0 asks the
`0..4` slice, Difficulty 1 the `0..8` slice). Cell holds how many times
running that product was answered right, shared by every lesson that asks
for it: Counting, Horizontal, Vertical and Number Line. Default zero.

### `multiplication_operands_grid[op1][op2]`
Integer 2D array, `op1` and `op2` indexed `1..4`. Cell holds how
many times running the two operands were named right in Multiplication
Construction — Level 0. Separate from `multiplication_grid`, because naming
the numbers is a different question from working out their product.
Default zero.

### `addition_grid[op1][op2]`
Integer 2D array, `op1` and `op2` indexed `0..19` (length 20 each). The
row index is a first operand, which subtraction takes to 16; no operand
itself passes 8. Cell holds how many times running that sum was answered
right, shared by every addition lesson.

### `subtraction_grid[op1][op2]`
Integer 2D array, `op1` and `op2` indexed `0..19`. Cell holds how many
times running that subtraction was answered right, shared by every
subtraction lesson.

### `division_grid[dividend][divisor]`
Integer 2D array. `dividend` indexed `0..40`; `divisor` indexed `0..8`.
Cell holds how many times running `dividend ÷ divisor` was answered right,
shared by every division lesson at both levels. Only the cells where the
division comes out whole are ever asked, so the grid is **sparse by
design** — `division_grid[7][2]`, for instance, stays at zero forever and
is not one of any lesson's questions. Default zero.

### `wrong_streak[lesson]`
Integer, one per math lesson: wrong answers in a row, reset to zero by any
correct one. **Struggling** is simply `wrong_streak >= 2`, and is not
stored separately.

### `lesson_tentative[lesson]` and `lesson_complete[lesson]`
Booleans, one of each per math lesson. Sticky — see Lesson progress. A
complete lesson is always tentatively complete too.

### `lesson_manual_unlock[lesson]`
Boolean, one per lesson. Flipping the Progress screen's **Unlocked**
switch sets this. When `true`, the lesson is unlocked whatever its
parents' progress (see Manual unlock). It does not mark the lesson as
complete.

## Screens

Each screen describes one visual layout. Lessons reference a screen by
name and supply the variables and operand ranges that drive it.

### Counting Equation Screen
Two groups of identical animal emoji separated by an operator and `= ?`.
Example for `op1 = 3`, `op2 = 2`, addition:

```
🐱🐱🐱 + 🐱🐱 = ?
```

Each group is sometimes arranged on **two lines** instead of one, so the
learner sees that the count doesn't depend on the arrangement: always
when the operand is greater than 4 (a long single row is hard to count),
roughly 30% of the time for groups of 2–4, and whenever the two groups
together would be more than six animals across, the larger group first.
The top line gets the larger half (3 → 2 over 1; 7 → 4 over 3). The
animals are sized to fit the screen. Example for `op1 = 3`, `op2 = 2`
with the left group split:

```
🐱🐱
🐱    + 🐱🐱 = ?
```

The arrangement is chosen once per problem and stays fixed until the
next problem. An operand of **0** draws as blank space about one animal
wide, so the equation keeps its shape and the gap reads as "none here".
For subtraction the operator becomes `-`. The single animal species used
is chosen at random per problem.

**Counting out** (Counting Addition — Level 0): a number lands above each
animal in turn, left group then right. See Rules § Counting out.

**Answer surface:** single-tap grid covering every possible answer
within the lesson's operand range.

### Horizontal Equation Screen
The two operands and operator displayed on a single horizontal line:

```
X + Y = ?
```

Horizontal Addition — Level 0 has a pair of **counting hands** below the
equation (see Rules § Counting hands).

**Answer surface:** single-tap grid covering every possible answer.

### Vertical Equation Screen
The two operands stacked, with the operator on the second line:

```
 X
+Y
──
```

Vertical Addition — Level 0 has a **counting hand** either side of the
stack (see Rules § Counting hands).

**Answer surface:** single-tap grid covering every possible answer.

### Number Line Equation Screen
A horizontal number line drawn above the equation, with the equation
below (`X op Y = ?`). The number line:

- **always starts at 0** and runs to
  `next_multiple_of_ten(lesson_line_max + 10)`, where `lesson_line_max`
  is the largest answer the lesson can ask — except in division, where it
  is the largest **dividend**, since that is the number a learner counts
  along to work the answer out — so the
  line is the same length for every problem in a lesson (sizing it off
  the current answer instead would draw a stubby line for an easy
  problem, such as one with a zero operand, and a long one for the next),
  and every answer sits comfortably inside the range, never at the edge;
- **labels every integer** with a tick;
- **scrolls horizontally** — the learner drags it left/right with a
  finger (it is wider than the screen);
- **is markable** — tapping a number toggles a mark (a filled dot) on it,
  as a skip-counting aid. Marks are visual only (they don't affect
  correctness) and clear when the next problem appears.

The answer itself is still entered on the equation's answer surface (the
number line is a counting aid, not the answer input).

**Answer surface:** the single-tap grid (Level 0) or the Number Pad
(Level 1 multiplication), as specified per lesson.

### Marked Number Line Screen
Used by the two Number Line Addition lessons. A number line with the
addition below it, written across (Horizontal) or stacked (Vertical). The
learner works it out **on the line before the answer buttons unlock**:

1. Tap the **first number** on the line, which puts a dot there. Nothing
   else can be marked first.
2. Tap where the answer is, for a second dot. Nothing at or before the first
   number can be marked. This dot can be moved, and it is not checked: a
   wrong one still unlocks the buttons.
3. Pick the answer. That is what is right or wrong.

The buttons are faded until step 3. **Give up** works at any point.

- The line runs **0 to 20** for every problem. Where that fits with room to
  tap, as on a tablet, all of it shows. Otherwise it scrolls: it starts at 0
  with ten numbers in view, and once the first number is marked that slides
  to the left edge, so that the answer is in view too.
- **Worked through after every answer** — right, wrong or given up, and
  whatever the lesson's progress. The first number is circled, then the line
  hops to the next number in a half circle, and on, one hop every half
  second, each with its count above it: for `4 + 3`, 4 is circled and hops
  1, 2, 3 land on 5, 6, 7.
- **Hint.** After **30 seconds** without an answer the first number starts to
  flash on the line, and goes on until the problem is answered. The screen is
  kept awake for ten minutes, as it is for the counting hands.

On a phone too small for all of it the screen scrolls, and returns to the
top for each problem and when it is worked through.

**Answer surface:** single-tap grid (0..18).

### Tic Tac Toe Board Screen
Standard 3×3 board. A **large X or O sits above the board, at the left of
the score row**, showing which mark the learner is playing this game. The
learner taps an empty cell to place their mark; the CPU then plays. Game
ends on a win, draw, or loss. On any win a **large line is drawn through
the three winning cells**.

### Tic Tac Toe Puzzle Screen
Standard 3×3 board (large player X above the board, left of the scores),
pre-filled with a
single-move puzzle position and no CPU turn and no instruction text. The
learner taps one empty cell:

- **Correct win** — they complete three-in-a-row; the winning line is
  drawn.
- **Correct block** — they take the opponent's threatened cell; nobody
  wins.
- **Missed win** — the correct cell blinks a red X, then the winning line
  they missed is drawn.
- **Missed block** — the opponent moves into the threatened cell to punish
  the mistake, then the winning line is drawn.

Then the next puzzle is dealt. Used by "Win or Block".

### Chess Board Screen
8×8 board with one player piece, a number of capturable pawns, a
number of non-capturable pawns, and optionally one or more friendly
pieces. The learner taps the player piece, then taps a target. A
correct capture is landing on one of the capturable pawns; any other
tap counts as an incorrect move. On a correct capture, the player
piece animates to the captured square before advancing.

Pawns never appear on rank 1 or rank 8 — those are starting / promotion
squares in real chess and the puzzles follow the same convention. The
player piece itself may stand on any square.

### Animal Picture Screen
A single emoji shown large in the centre of the screen; the animal's
English name is spoken via TTS (see Rules § TTS playback). Tapping the
emoji replays the audio.

**Answer surface:** full A–Z keypad.

### Counting Addition Intro

The worked example that opens Counting Addition — Level 1, which is parked
(see Rules § Lesson intros). Four steps, on a screen of its own:

1. The two groups of animals with the `+` and `= ?` between them —
   exactly the picture the lesson puts up. The problem is spoken: "3
   plus 2".
2. The groups slide together and the operator and question mark clear
   away, leaving one row of animals.
3. The row is counted off one animal at a time, left to right, each
   number appearing above its animal as it is said. Those numbers are
   the only writing the intro puts on screen.
4. The whole sentence is spoken — "3 plus 2 equals 5 zebras", with the
   animal's own name — over the counted row, whose last number is the
   answer.

The animals shrink to fit as the total grows, so the biggest problem the
Level 1 range allows still counts along a single row, and the count runs
a little quicker above eight so a long one does not drag.

### Counting Multiplication Intro

The worked example that opens Counting Multiplication. `X × Y` is drawn
as X boxed groups of Y animals, the picture the lesson uses, and read out
as what it means before anything is counted. Three counts follow, each
answering a different question about the same picture:

1. "4 times 3 means 4 groups of 3."
2. "Count the groups" — 1, 2, 3, 4, with a number landing on each box.
3. "Count the zebras in the first group" — 1, 2, 3 inside that one box,
   which is outlined while it is counted.
4. "The answer is the total number of zebras, let's count them" — 1
   through 12, straight through every box.
5. "4 times 3 equals 12 zebras."

How many groups, how big a group, how many altogether: the same picture
answers all three, which is what the notation means.

### Multiplication Construction Intro

Multiplication Construction asks the question backwards — the picture is
given and the two numbers are missing — so its intro reads the picture.
The boxed groups appear above the lesson's `_ × _`, the groups are
counted first, each numbered as it is counted, and that count drops into
the first blank; then one group is outlined and its animals counted, and
that drops into the second. It closes on "3 times 4".

### Counting Division Intro

The dividend stands loose above a row of empty pens. The animals are
dealt into the pens one at a time, round and round, so the sharing
happens in view rather than off screen; the pen receiving each animal
lights as it lands. When the last one is placed, one pen is outlined and
its animals counted — that count is the answer, and the same in every
pen: "4 zebras in every pen. 12 divided by 3 equals 4."

The example is drawn from the level's own problems, and never has one
pen or one animal per pen: a share-out has to share.

### Letter Sound Clip Screen
A large tappable speaker button in the centre of the screen. On each new
problem it plays a pre-recorded clip of a word (`<x>3.mp3`); tapping the
speaker replays it. The learner taps the letter the word starts with.
After any answer the matching letter clip (`<x>1.mp3`) plays as
reinforcement, and the screen holds until it has finished (see the
lesson's **Show answer** row). A score row above shows correct, current
streak, and wrong counts.

**Answer surface:** full A–Z keypad.

### Word Display Screen
A word shown with one letter replaced by an underscore; the whole word
is spoken aloud via TTS. Tapping the word replays the audio.

**Answer surface:** full A–Z keypad.

### Rhyme Choice Screen
Used by the Rhyming Words lessons. A prompt plus a vertical list of rows,
each a word **answer button** with a separate **🔊 play button to its
left** (tapping the answer button answers; the 🔊 replays just that
word). On each new problem all the words are read aloud in sequence, and
the word currently being spoken is highlighted (yellow outline). Level 0
shows the spoken **target word** at the top ("which rhymes with X?");
Level 1 shows no target ("which does NOT rhyme?"). The correct button
turns green and a wrong pick turns red. A 🔊 Repeat button replays the
whole read-out.

**Answer surface:** the word answer buttons (one per choice).

### Position Scene Screen
Used by the Position Words lessons. A depicted scene (an animal emoji
placed on / in / over / under an object emoji) above the sentence
`The __ is __ the __.` with one blank, and a wrapping row of word-choice
buttons. Tapping a word answers; the blank fills in (green if correct,
yellow on reveal) and the correct button turns green / a wrong pick red.

**Answer surface:** the word-choice buttons.

### Phoneme Trio Screen
Three words played in sequence via TTS at the three rates. The words
are masked on screen as `🔊 1`, `🔊 2`, `🔊 3` until the learner
answers, then they are revealed alongside the green/red feedback. A
🔊 Repeat button replays the whole sequence.

**Answer surface:** A–Z Keypad.

### Counting Multiplication Screen
The equation displayed on its own line followed by `op1` groups, each
containing `op2` copies of a randomly-picked animal emoji — multiplication
is always read as "`op1` groups of `op2`". **Each group is drawn inside
its own rounded box, with a wide gap between boxes**, so the "this many
groups of this many" structure is clear. Groups flow left-to-right and
wrap to additional lines as needed; a single group is never split across
a line. Example for `op1 = 2`, `op2 = 4`:

```
2 × 4 = ?
[🐱🐱🐱🐱]  [🐱🐱🐱🐱]
```

For products that don't fit on one line (e.g. `4 × 4 = 16`), the
boxed groups wrap onto two or three lines while staying visually
grouped.

**A zero operand is drawn according to which one it is**, since `0 × 5`
and `5 × 0` are different pictures and must not look alike:

- `op1 = 0` — *no groups at all*. There is nothing to box, so the area
  shows **"(no groups)"**.
- `op2 = 0` — *`op1` groups, each empty*. The boxes are drawn as usual,
  `op1` of them, each holding **"(none)"** where its animals would be.
- `0 × 0` — no groups, so it reads as `op1 = 0` does.

Showing a single "(no 🐱)" for both cases, as the screen did before this
was written down, loses the distinction the lesson is teaching: the point
of `5 × 0` is that five groups of nothing is still nothing.

**Answer surface:** Numeric Grid (0..max).

On paper, where several of these sit on one page, each problem is ruled
off from the next: a picture with its equation above it reads as
belonging to whichever equation the eye reaches first, and children were
answering the group below rather than the one above. The screen shows one
problem at a time and needs no divider.

### Animal Division Screen
The problem stated as `X ÷ Y = ?` on its own line, with `X` animals of a
single randomly-picked species loose in the middle of the screen and a
column of empty **pens** down the side:

```
        12 ÷ 3 = ?

  ┌────┐
  │    │     🐰🐰🐰🐰🐰🐰
  ├────┤     🐰🐰🐰🐰🐰🐰
  │    │
  ├────┤
  │    │
  └────┘
```

Tapping a pen selects it (a thicker, tinted border); tapping any animal
in the middle then moves one animal into that pen. Tapping an animal
already inside a pen sends it back to the middle, and a **Start over**
button empties every pen at once. The arrangement resets on each new
problem.

Sharing the animals out is **only an aid** — the answer is graded off
the tapped number, so a learner who already knows it can answer without
moving anything, and a learner who shares them unevenly is not marked
wrong for it.

How many pens appear is what separates the two levels:

- **Level 0** puts out exactly `Y` pens, so filling them evenly makes
  the answer visible — this is the level that *shows* what dividing is.
- **Level 1** always puts out **eight** pens — as many as the widest
  divisor the level can ask — whatever the divisor actually is, so the
  count of pens never gives the answer away and the learner has to work
  out how many of them to use.

**Answer surface:** Numeric Grid (0..8) — the answer is how many
land in each pen, which never passes the level's operand ceiling, not
the dividend.

### Binary Vertical Equation Screen
Two binary operands stacked, with a bitwise operator on the second line
and a subscript `₂` after each operand and the answer line to indicate
base 2:

```
    0₂                110₂
AND 1₂      or    AND 011₂
  ──                ─────
    ?₂                ???₂
```

Each operand is zero-padded to `bits` digits. The operator is spelled
out as the word `AND`, `OR`, or `XOR`. The answer slots fill
left-to-right as the learner taps digits; while empty they render as `_`.

A **Cheat sheet** button reveals a full-screen overlay of the single-bit
truth table for **the current operator only** — the four `a OP b`
combinations for `a, b ∈ {0, 1}`, each drawn in the **same stacked layout
and size as the problem itself** (operands stacked, `₂` subscripts, rule
line, result). AND shows the AND table; OR the OR table; XOR the XOR
table. For Level 0 these four are every possible question; for Level 1
they are the per-column rule for each of the three bits. Pressing the
button again hides it; otherwise it auto-hides after 16 seconds (or on a
tap). It resets to hidden on each new problem.

**Answer surface:** Binary Keypad with `bits` slots.

## Answer Surfaces

The keyboard / button group used to capture the learner's answer.
Lessons cite a surface by name from this list rather than describing
it inline.

### Numeric Grid (0..max)
Grid of single-tap buttons, each labelled with one candidate answer
from `0` to `max`. One shared surface behind every math lesson that taps
its answer — the equation screens, Counting Multiplication and Counting
Division alike — so the button size and colours never differ between
them. Column count scales with `max` so the grid stays comfortable on a
phone (5 columns through `max = 16`, 7 columns above that). Tapping a
button submits that value as the answer.

### A–Z Keypad
Full alphabet keypad of 26 single-tap buttons arranged in rows of 7
(letters A–Z, last row padded with spacers). Used by every reading
screen. Tapping a letter submits it as the answer.

### Number Pad
Calculator-style pad — digits `1..9`, then a **⌫ (Back) / 0 / Enter**
row — with a readout above showing the digits entered so far. The learner
types the answer and presses **Enter** to submit; **⌫** deletes the last
digit. Used where the answer range is too large for a comfortable tap grid
(multiplication products up to 81, so answers are at most two digits).

### Operand Picker
Row of single-tap buttons `1..4` used by Multiplication Construction.
The displayed equation has two blanks (`▢ × ▢`); the first tap fills the
left blank, the second fills the right blank and submits. The answer is
order-independent. A **Clear** button resets the picks before the second
tap.

### Binary Keypad (N slots)
Two answer buttons (`0` and `1`) plus a `Back` button. The current
input is shown above the keypad as `N` slots filled left-to-right;
empty slots render as `_`. Tapping `0` or `1` fills the next empty
slot; `Back` clears the right-most filled slot. The answer
auto-submits the moment all `N` slots are filled. For `N = 1` the
keypad effectively behaves as a single-tap surface (one digit fills
the only slot and submits immediately).

## Rules

Shared rule sets referenced by multiple lessons.

### Counting out

Once one of the three opening lessons is answered — Counting, Vertical
and Horizontal Addition, Level 0 — the problem is counted out on screen
before the next one appears. A number lands beside each thing being added
(each animal, or each raised finger), starting from 1 in the left group
and carrying straight on into the right, so the last number is the
answer. They arrive **one at a time, half a second apart**.

It is shown when **either**:

- the answer was wrong (or given up on), whatever the lesson's progress;
- the lesson was not yet tentatively complete when the question was
  asked. The answer that tentatively completes it is therefore still
  counted out; the one after is not.

The usual Show answer time starts once the last number has landed.
`0 + 0` has nothing to count and goes straight there.

### Counting hands

Vertical and Horizontal Addition — Level 0 draw the problem on two hands,
palms towards the learner. The left hand raises as many fingers as the
first number, the right hand as many as the second, index finger first;
the thumb stays folded, as four is the most either has to show. They open
from a fist each time they appear.

- **As a hint.** They appear after **three minutes** without an answer and
  stay for **one minute**, with no numbers on them, and do so again every
  three minutes: shown from 3:00 to 4:00, 6:00 to 7:00, and so on.
- **After an answer.** They appear under the same conditions as any other
  counting out, and the numbers land on the fingertips.

Their space is kept while they are hidden, so the answer buttons never
move. A device left alone would normally lock before the first hint, so an
unanswered problem keeps the screen awake for ten minutes — long enough
for three hints — and then lets it sleep.

### Lesson intros

Some **parked** lessons open with a **worked example**: a short animation
that solves one problem end to end, narrated, before the questions start.
None of the lessons that run has one. They show the working after an answer
instead.

An intro is **not a lesson**. Nothing is asked, nothing is scored, and
nothing about it is stored — it has no entry in the catalog, no
progress of its own, and no row on the Progress screen. It is a preamble attached
to a lesson.

- **When it plays.** Once at the start of a round, whichever way the
  round began — picked from the menu, or drawn by Random / Mixed. A
  round of four questions plays it once, before the first of them, not
  before each. Coming back to the same lesson later is a new round, so
  it plays again.
- **What it shows.** Its own problem, rolled at random, independent of
  the questions that follow. Operands are drawn from the lesson's
  standard range but are **never 0 or 1**: a worked example needs
  something to work, and nothing merges into a group of zero or takes
  more than a moment to count when there is one of something. The
  questions still ask those cells.
- **Interaction.** None while it plays: no answer surface, no skip; it
  ends on its own and the lesson appears. A lesson that has an intro
  carries a **Learn** button in the top bar, which plays it again — the
  question waiting underneath is left alone, so a learner who wants to
  see the method again comes back to the problem they were on.
- **Sound.** One pass of narration at normal speed (not the three speeds
  the reading lessons use). Each step waits for its own words to finish
  before the next begins, so counting aloud is never cut off mid-number
  — a step's stated timing is a floor, not a budget. Where there is no
  speech engine the animation runs at those same timings. The narration is where the words live —
  **nothing is written on screen**. An intro shows the same picture its
  lesson shows and marks it up as it works (the numbers written over the
  animals as they are counted, say), but it never spells out the
  equation or the sentence. With the sound off, the pictures carry it.

A lesson with no intro written yet simply starts as it always has.

### Standard operand ranges

Every Math lesson outside Binary draws from one of four ranges, chosen by
its **operation family** and its **Difficulty**. A lesson states its
Difficulty and inherits the range; it does not invent its own.

`Z` is the big number in both multiplication families — the product a
multiplication asks for, and the dividend a division starts from — so a
Level 1 sheet of either never runs past 40.

| Family                     | Difficulty 0            | Difficulty 1            |
| -------------------------- | ----------------------- | ----------------------- |
| Addition / Subtraction     | `op1, op2 ∈ 0..4`       | `op1, op2 ∈ 0..8`       |
| Multiplication / Division  | `X, Y ∈ 0..4`, `Z ∈ 0..16` | `X, Y ∈ 0..8`, `Z ∈ 0..40` |

Read each pair of families as one triple seen from either side:
`X + Y = Z` for addition and `Z - X = Y` for subtraction, `X × Y = Z`
for multiplication and `Z ÷ X = Y` for division. In both cases the
forward operation takes `X` and `Y` from the range and lets `Z` fall
out; the backward one takes `X` and the **answer** `Y` from the range
and derives the `Z` it starts from.

The two **Number Line Addition** lessons are the exception: both operands run
`2..9`. Hopping on by nothing or by one is no work for a number line.

Three constraints fall out of the ranges rather than being stated per
lesson:

- **Subtraction is built from the answer, not from two operands.** The
  number being taken away and the answer both come from the family
  range, and the number they are taken from is their sum — so it runs to
  **twice** the family ceiling (8 at Difficulty 0, 16 at Difficulty 1)
  while the answer stays inside the range and can never go negative.
  This is the same construction division uses, and it makes each level
  the exact inverse of the addition level beside it: Addition Level 1
  adds two numbers up to 8 and lands in 0..16, Subtraction Level 1 takes
  a number up to 8 off something in 0..16.
- **Division excludes a zero divisor and a zero dividend.** `X` and `Y`
  each run `1..4` / `1..8`; `Z` is their product. Dividing zero by
  something is degenerate, and dividing by zero is undefined.
- **`Z` is a ceiling, not a guarantee.** Where `X × Y` would exceed it —
  `7 × 8` at Difficulty 1 — that pair is simply not asked. So the
  Difficulty 1 grids are sparse in their top-right corner, the same way
  the division grid is sparse everywhere `X` does not divide `Z`.

Those cells are a lesson's **questions**: what it takes to complete it is
counted over the ones it can actually ask, never over cells its ceiling
rules out.

### Easy cells

Some cells are right on sight and are not worth drilling like the rest.
They need 2 in a row like any other, but come up less often:

| Operation      | Easy when                                              |
| -------------- | ------------------------------------------------------ |
| Addition       | `op1 == 0` or `op2 == 0`                               |
| Subtraction    | `op1 == 0` or `op2 == 0`                               |
| Multiplication | either operand is `0` or `1`                           |
| Division       | `divisor <= 1` (or `dividend == 0`, never asked)       |

Two things follow, wherever a lesson uses an operand grid:

- Easy cells are drawn at **half the weight** of an ordinary cell in the
  same pool, so they come up about half as often.
- The easy cells **together** never take more than **one problem in six**.
  Halving each cell is not enough where most of a lesson's cells are
  easy: Multiplication Difficulty 0 has sixteen easy cells against nine
  ordinary ones, so half weight still leaves nearly half of every round
  on `× 0` and `× 1`. The cap binds only in that case — every other
  lesson already sits under it and is left exactly as it was.

Neither keeps an easy cell from being finished: once the ordinary cells
have pulled ahead, the pool is the easy ones alone. Shares once every cell
is finished:

| Lesson                          | Easy share, half weight only | With the cap |
| ------------------------------- | ---------------------------- | ------------ |
| Multiplication Difficulty 0     | 47%                          | **17%**      |
| Addition / Subtraction Diff 0   | 22%                          | **17%**      |
| Division Difficulty 0           | 14%                          | 14%          |
| Addition / Subtraction Diff 1   | 12%                          | 12%          |
| Division Difficulty 1           | 7%                           | 7%           |

Grids that are not arithmetic (the binary AND/OR/XOR grids, the per-word
reading lists) have no easy cells: every one is drawn at the same weight. The binary lessons otherwise run
the same selection as the arithmetic ones, over their own
`(operator, op1, op2)` cells.

### Balanced operands

A lesson's cells are not always spread evenly across its operands.
Division is the clear case, because the dividend has to be a whole
number of groups: at Difficulty 1 the divisors `1..5` each own eight
cells, while `÷ 6` owns six and `÷ 7` and `÷ 8` own five apiece — the
bigger the divisor, the fewer quotients fit under the `Z` ceiling. Left
alone, the small divisors crowd out exactly the ones a learner finds
hard.

Where a lesson names a **balance operand**, every distinct value of that
operand comes up equally often, however many cells it owns: a cell's pick
weight is divided by the number of cells in the pool sharing its balance
value. This multiplies with the easy-cell weight rather than replacing
it, so `÷ 1` is damped twice — once for being one divisor of several,
once for being easy.

Only the division lessons name one, and it is the **divisor**. It leaves
`÷ 1` at roughly a fifteenth of Difficulty 1 problems and the other
seven divisors level with each other.

### Random problem selection (math grid)

Questions not yet answered right 2 times in a row are asked first. The
grid that decides this is the one that says when a lesson is complete (see
Lesson progress).

For lessons that use a 2D operand grid:

1. Roll `wildcard ∈ 1..10`.
2. If `wildcard == 1`, or every cell has reached 2, draw from all the
   lesson's questions.
3. Otherwise, draw from the cells still short of 2, lowest first, so a
   question never asked, or just answered wrong, outranks one already
   answered right once.

Every draw is weighted: an easy cell counts half as much as an ordinary
one (see Rules § Easy cells), and where the lesson names a balance
operand, a cell counts for less the more cells share its value of that
operand (see Rules § Balanced operands). Ties are otherwise broken
uniformly at random.

The next-problem selection avoids repeating the previous problem when
the candidate pool has more than one entry.

### Random problem selection (per-word list)

For lessons that use a list of words / letters / animals each with its
own streak:

1. Roll `wildcard ∈ 1..10`.
2. If `wildcard == 1`, choose any entry uniformly at random.
3. Otherwise, choose any entry whose streak equals the minimum streak in
   the pool. Break ties uniformly at random.

Avoid repeating the previous entry when an alternative exists.

### CPU level slip

Tic Tac Toe above Level 0 gives the learner a way through: when a game
starts, there is a **10% chance** the CPU plays that game at a level
drawn uniformly from the levels below the lesson's own (so Level 2 may
play at Level 1 or Level 0, Level 1 at Level 0). The choice is made once
per game and holds for every move in it. Level 0 has nothing below it
and always plays its own rule.

### Chess piece movement

Movement in our chess puzzles is **single-move only**. There is no
castling, en passant, promotion, or pawn movement.

- **Pawn** — never moves in our puzzles; pawns are only ever capture
  targets.
- **Rook** — any number of squares along its rank or file. The first
  piece encountered blocks further movement (the rook may capture it
  if it is opposing colour).
- **Bishop** — any number of squares along a diagonal. Same blocking
  rule.
- **Queen** — any number of squares along rank, file, or diagonal.
  Same blocking rule.
- **Knight** — L-shape (two squares one direction then one square
  perpendicular). Cannot be blocked.

### Chess capture rule

For the lesson's player piece **P**:

- **Capturable pawn** — opposite-colour pawn that P can reach in one
  legal move (on P's movement axes and not blocked by another piece).
- **Non-capturable pawn** — pawn that P cannot reach in one move
  (off-axis or blocked).
- **Friendly piece** — same colour as P; serves as a distractor and
  may also block P's movement.

A correct answer is tapping any capturable pawn. Any other tap (a
non-capturable pawn, a friendly piece, an empty square, or P itself)
is an incorrect move.

### Show answer time

After the learner answers (or gives up) the correct answer is shown
highlighted, then the app advances. Every lesson holds for the same
times, so the pacing does not change from screen to screen:

- **Correct answer:** 0.9 seconds.
- **Wrong answer:** 2 seconds.
- **Give up / reveal:** 1.6 seconds.

Where the problem is counted out first (Rules § Counting out), the hold
begins when the last number has landed.

Two lessons wait longer because they are still playing audio when the
answer lands, and both say so in their own definition: **Phonemes**
carries a **Show answer time** row (a single value replacing all three),
and **Letter Sounds** holds until its letter clip has finished. A
**Show answer time** row appears only on a lesson that overrides these
values; its absence means the three above apply.

(Tic Tac Toe is a game rather than a single-answer problem; it instead
waits the configurable `tictactoe.auto_restart_seconds` after a game
ends. The Win-or-Block puzzle screen runs its own staged timeline —
blink the missed move, draw the winning line, let the opponent punish a
missed block — rather than a single hold.)

### Runs per round

In Random / Mixed mode, each time a lesson is drawn it runs this many
problems / games in a row before another lesson is drawn. Every lesson
definition carries a **Runs per round** row. The values come from
`app/src/main/assets/config.yaml` — one default per category
(Game 1, Math 4, Reading 2) plus per-lesson overrides such as
`phonemes_runs_per_round`.

### TTS playback

When a word is spoken (single word or each word inside a trio):

1. Play at `1.0×` speed.
2. Pause 1 second.
3. Play at `0.5×` speed.
4. Pause 1 second.
5. Play at `0.125×` speed.

For phoneme trios, within a single speed each word is followed by a
0.5-second pause before the next word. A 🔊 Repeat button on the
screen replays the whole sequence.

When a lesson instance finishes — after its show-answer hold elapses,
right before the next problem or lesson appears — **all speech is
stopped immediately**, so audio from the finished problem never plays
over the next one.

## Lesson catalog

Every lesson there is a write-up for. Only the five marked ▶ run; the rest
are parked (see Categories).

| Game UID | Lesson                              | Category | Unlock                            |
| -------- | ----------------------------------- | -------- | --------------------------------- |
| 0        | Tic Tac Toe — Level 0               | Game     | —                                 |
| 0        | Tic Tac Toe — Win or Block          | Game     | Tic Tac Toe 0                     |
| 0        | Tic Tac Toe — Level 1               | Game     | Tic Tac Toe — Win or Block        |
| 0        | Tic Tac Toe — Level 2               | Game     | Tic Tac Toe 1                     |
| 1        | Chess — Level 0                     | Game     | Tic Tac Toe 0                     |
| 1        | Chess — Level 1                     | Game     | Chess 0                           |
| 1        | Chess — Level 2                     | Game     | Chess 1                           |
| 1        | Chess — Level 3                     | Game     | Chess 2                           |
| 2        | ▶ Counting Addition — Level 0        | Math     | —                                 |
| 2        | ▶ Vertical Addition — Level 0       | Math     | Counting Addition 0 passed        |
| 2        | ▶ Horizontal Addition — Level 0     | Math     | Counting Addition 0 passed        |
| 2        | ▶ Number Line Addition — Horizontal | Math     | Vertical + Horizontal Addition 0 passed |
| 2        | ▶ Number Line Addition — Vertical   | Math     | Vertical + Horizontal Addition 0 passed |
| 2        | Counting Addition — Level 1          | Math     | All Addition Diff 0 passed        |
| 2        | Horizontal Addition — Level 1       | Math     | All Addition Diff 0 passed        |
| 2        | Vertical Addition — Level 1         | Math     | All Addition Diff 0 passed        |
| 8        | Binary — Level 0                    | Math     | All Addition Difficulty 0 passed  |
| 8        | Binary — Level 1                    | Math     | All Addition Diff 0 + Binary 0    |
| 7        | Counting Subtraction — Level 0      | Math     | All Addition Difficulty 1 passed  |
| 7        | Horizontal Subtraction — Level 0    | Math     | All Addition Difficulty 1 passed  |
| 7        | Vertical Subtraction — Level 0      | Math     | All Addition Difficulty 1 passed  |
| 7        | Number Line Subtraction — Level 0   | Math     | All Addition Difficulty 1 passed  |
| 7        | Counting Subtraction — Level 1      | Math     | All Subtraction Difficulty 0 passed |
| 9        | Counting Multiplication — Level 0   | Math     | All Subtraction Difficulty 0 passed |
| 9        | Multiplication Construction — Level 0   | Math     | Counting Multiplication 0 passed  |
| 9        | Number Line Multiplication — Level 0| Math     | Counting Multiplication 0 passed  |
| 9        | Horizontal Multiplication — Level 0 | Math     | Number Line Multiplication 0 passed |
| 9        | Vertical Multiplication — Level 0   | Math     | Number Line Multiplication 0 passed |
| 9        | Horizontal Multiplication — Level 1 | Math     | All symbolic Multiplication Diff 0 passed |
| 9        | Vertical Multiplication — Level 1   | Math     | All symbolic Multiplication Diff 0 passed |
| 9        | Number Line Multiplication — Level 1| Math     | All symbolic Multiplication Diff 0 passed |
| 11       | Counting Division — Level 0         | Math     | All symbolic Multiplication Diff 1 + Multiplication Construction 0 |
| 11       | Counting Division — Level 1         | Math     | Counting Division 0 passed        |
| 11       | Number Line Division — Level 0      | Math     | Counting Division 0 passed        |
| 11       | Horizontal Division — Level 0       | Math     | Number Line Division 0 passed     |
| 11       | Vertical Division — Level 0         | Math     | Number Line Division 0 passed     |
| 11       | Horizontal Division — Level 1       | Math     | All symbolic Division Diff 0 passed |
| 11       | Vertical Division — Level 1         | Math     | All symbolic Division Diff 0 passed |
| 11       | Number Line Division — Level 1      | Math     | All symbolic Division Diff 0 passed |
| 3        | Letter Sounds — Level 0             | Reading  | —                                 |
| 3        | Phonemes — Level 0                  | Reading  | Letter Sounds 0                   |
| 4        | Animals — Level 0                   | Reading  | Phonemes 0                        |
| 5        | Sight Words — Level 0               | Reading  | Animals 0                         |
| 5        | Sight Words — Level 1               | Reading  | Sight Words 0                     |
| 6        | Rhyming Words — Level 0             | Reading  | Sight Words 1                     |
| 6        | Rhyming Words — Level 1             | Reading  | Rhyming Words 0                   |
| 10       | Position Words — Level 0            | Reading  | Rhyming Words 1                   |
| 10       | Position Words — Level 1            | Reading  | Position Words 0                  |
| 10       | Position Words — Level 2            | Reading  | Position Words 1                  |

## Lesson definitions

### Tic Tac Toe — Level 0
- **Game UID:** 0
- **Subject:** Tic Tac Toe
- **Difficulty:** 0
- **Category:** Game
- **Runs per round:** 1
- **Unlock conditions:** always.
- **Screen:** Tic Tac Toe Board Screen
- **CPU rule:** uniformly random legal move every turn.
- **Variables:** `win_streak[0][0]`
- **Pass criteria:** `win_streak[0][0] >= 8`

### Tic Tac Toe — Level 1
- **Game UID:** 0
- **Subject:** Tic Tac Toe
- **Difficulty:** 1
- **Category:** Game
- **Runs per round:** 1
- **Unlock conditions:** Tic Tac Toe — Win or Block passed.
- **Screen:** Tic Tac Toe Board Screen
- **CPU rule:** take a winning move if one exists; else uniformly random
  legal move. In **10% of games** the CPU instead plays at a randomly
  chosen lower level for that whole game (see Rules § CPU level slip).
- **Variables:** `win_streak[0][1]`
- **Pass criteria:** `win_streak[0][1] >= 8`

### Tic Tac Toe — Level 2
- **Game UID:** 0
- **Subject:** Tic Tac Toe
- **Difficulty:** 2
- **Category:** Game
- **Runs per round:** 1
- **Unlock conditions:** Tic Tac Toe — Level 1 passed.
- **Screen:** Tic Tac Toe Board Screen
- **CPU rule:** take a winning move if one exists; else block the
  opponent's winning move if one exists; else uniformly random legal
  move. In **10% of games** the CPU instead plays at a randomly chosen
  lower level for that whole game (see Rules § CPU level slip).
- **Variables:** `win_streak[0][2]`
- **Pass criteria:** `win_streak[0][2] >= 8`

### Tic Tac Toe — Win or Block
- **Game UID:** 0
- **Subject:** Tic Tac Toe
- **Category:** Game
- **Runs per round:** 1
- **Unlock conditions:** Tic Tac Toe — Level 0 passed.
- **Screen:** Tic Tac Toe Puzzle Screen — a single pre-set board; no CPU
  turn, no "New Game" button.
- **Setup:** the board is generated so it is the learner's move (they are
  X, X/O counts equal) and **exactly one side has a winning move**: either
  X can complete three-in-a-row, or O threatens to and X must block. The
  other side has no winning move. There is exactly one correct cell (the
  win or the block).
- **Rules:** tapping the correct cell is a **Correct**; **any other tap is
  a loss** (Wrong). The consequence is then shown (see Tic Tac Toe Puzzle
  Screen: a missed win blinks the correct move red then draws the line; a
  missed block lets the opponent complete their win) before the next
  puzzle appears.
- **Variables:** `win_streak[0][WinOrBlock]`
- **Pass criteria:** `win_streak >= 8` (eight correct in a row).

### Chess — Level 0
- **Game UID:** 1
- **Subject:** Chess
- **Difficulty:** 0
- **Category:** Game
- **Runs per round:** 1
- **Unlock conditions:** Tic Tac Toe — Level 0 passed.
- **Screen:** Chess Board Screen
- **Pieces:** queen (random colour); capturable pawn ≥ 1;
  non-capturable pawn ≥ 1
- **Movement:** queen (see Rules § Chess piece movement)
- **Variables:** `win_streak[1][0]`
- **Pass criteria:** `win_streak[1][0] >= 8`

### Chess — Level 1
- **Game UID:** 1
- **Subject:** Chess
- **Difficulty:** 1
- **Category:** Game
- **Runs per round:** 1
- **Unlock conditions:** Chess — Level 0 passed.
- **Screen:** Chess Board Screen
- **Pieces:** queen (random colour); capturable opposite-colour pawn
  ≥ 1; non-capturable opposite-colour pawn ≥ 1; friendly pawn ≥ 1
- **Movement:** queen
- **Variables:** `win_streak[1][1]`
- **Pass criteria:** `win_streak[1][1] >= 8`

### Chess — Level 2
- **Game UID:** 1
- **Subject:** Chess
- **Difficulty:** 2
- **Category:** Game
- **Runs per round:** 1
- **Unlock conditions:** Chess — Level 1 passed.
- **Screen:** Chess Board Screen
- **Pieces:** rook (random colour); capturable opposite-colour pawn
  ≥ 1; non-capturable opposite-colour pawn ≥ 1; friendly pawn ≥ 1
- **Movement:** rook
- **Variables:** `win_streak[1][2]`
- **Pass criteria:** `win_streak[1][2] >= 8`

### Chess — Level 3
- **Game UID:** 1
- **Subject:** Chess
- **Difficulty:** 3
- **Category:** Game
- **Runs per round:** 1
- **Unlock conditions:** Chess — Level 2 passed.
- **Screen:** Chess Board Screen
- **Pieces:** bishop (random colour); capturable opposite-colour pawn
  ≥ 1; non-capturable opposite-colour pawn ≥ 1; friendly pawn ≥ 1
- **Movement:** bishop
- **Variables:** `win_streak[1][3]`
- **Pass criteria:** `win_streak[1][3] >= 8`

### Counting Addition — Level 0
- **Game UID:** 2
- **Subject:** Addition
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** always.
- **Screen:** Counting Equation Screen (addition operator)
- **Variables:** `addition_grid`, `win_streak[2][0]`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges)
- **Problem selection:** standard math-grid selection
  (see Rules § Random problem selection (math grid))
- **After an answer:** counted out (see Rules § Counting out)

### Horizontal Addition — Level 0
- **Game UID:** 2
- **Subject:** Addition
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** Counting Addition — Level 0 passed.
- **Screen:** Horizontal Equation Screen (addition operator)
- **Variables:** `addition_grid`, `win_streak[2][0]`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges)
- **Problem selection:** standard math-grid selection
- **Hint:** counting hands (see Rules § Counting hands)
- **After an answer:** counted out on the hands (see Rules § Counting out)

### Vertical Addition — Level 0
- **Game UID:** 2
- **Subject:** Addition
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** Counting Addition — Level 0 passed.
- **Screen:** Vertical Equation Screen (addition operator)
- **Variables:** `addition_grid`, `win_streak[2][0]`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges)
- **Problem selection:** standard math-grid selection
- **Hint:** counting hands (see Rules § Counting hands)
- **After an answer:** counted out on the hands (see Rules § Counting out)

### Number Line Addition — Horizontal / Vertical
- **Game UID:** 2
- **Subject:** Addition
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** Vertical Addition — Level 0 and
  Horizontal Addition — Level 0 passed. The two open together.
- **Screen:** Marked Number Line Screen, the addition written across or down
- **Variables:** `addition_grid`, plus each lesson's own `win_streak`
- **Random variables:** `op1, op2 ∈ 2..9`
- **Problem selection:** standard math-grid selection
- **Hint:** the first number flashes on the line
- **After an answer:** always worked through on the line

### Counting Addition — Level 1
- **Game UID:** 2
- **Subject:** Addition
- **Difficulty:** 1
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** All Addition Difficulty 0 passed.
- **Screen:** Counting Equation Screen (addition operator)
- **Variables:** `addition_grid`, `win_streak[Counting Addition 1]`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges)
- **Problem selection:** standard math-grid selection

### Horizontal Addition — Level 1
- **Game UID:** 2
- **Subject:** Addition
- **Difficulty:** 1
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** All Addition Difficulty 0 passed.
- **Screen:** Horizontal Equation Screen (addition operator)
- **Variables:** `addition_grid`, `win_streak[2][1]`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges)
- **Problem selection:** standard math-grid selection

### Vertical Addition — Level 1
- **Game UID:** 2
- **Subject:** Addition
- **Difficulty:** 1
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** All Addition Difficulty 0 passed.
- **Screen:** Vertical Equation Screen (addition operator)
- **Variables:** `addition_grid`, `win_streak[2][1]`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges)
- **Problem selection:** standard math-grid selection

### Binary — Level 0
- **Game UID:** 8
- **Subject:** Binary
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** All Addition Difficulty 0 passed.
- **Screen:** Binary Vertical Equation Screen (`bits = 1`)
- **Variables:** `binary_grid`
- **Random variables:**
  - `operator ∈ {AND, OR, XOR}` chosen uniformly at random
  - `op1, op2 ∈ 0..1`
- **Answer surface:** Binary Keypad (1 slot)
- **Problem selection:** standard math-grid selection over the 3-D
  `(operator, op1, op2)` cell space.

### Binary — Level 1
- **Game UID:** 8
- **Subject:** Binary
- **Difficulty:** 1
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** All Addition Difficulty 0 passed and Binary 0 passed.
- **Screen:** Binary Vertical Equation Screen (`bits = 3`)
- **Variables:** `binary_grid`
- **Random variables:**
  - `operator ∈ {AND, OR, XOR}` chosen uniformly at random
  - `op1, op2 ∈ 0..7` (rendered as zero-padded 3-bit binary)
- **Answer surface:** Binary Keypad (3 slots)
- **Problem selection:** standard math-grid selection over the 3-D
  `(operator, op1, op2)` cell space.

### Counting Subtraction — Level 1
- **Game UID:** 7
- **Subject:** Subtraction
- **Difficulty:** 1
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** All Subtraction Difficulty 0 passed.
- **Screen:** Counting Equation Screen (subtraction operator)
- **Variables:** `subtraction_grid`, `win_streak[7][1]`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges)
- **Answer surface:** Numeric Grid (0..9) — the largest difference is 8,
  padded to a full row
- **Problem selection:** standard math-grid selection

The number taken away and the answer both come from the same `0..8`
range as Addition Level 1, so the number they come off runs to 16 — the
exact inverse of that lesson's sums. Only the counting presentation
exists at this level; the Horizontal, Vertical and Number Line
subtraction screens stay at Level 0.

### Counting Multiplication — Level 0
- **Game UID:** 9
- **Subject:** Multiplication
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** All Subtraction Difficulty 0 passed.
- **Screen:** Counting Multiplication Screen
- **Variables:** `multiplication_grid`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges)
  - A random animal emoji per problem (independent of streak)
- **Answer surface:** Numeric Grid (0..16)
- **Problem selection:** standard math-grid selection over the
  `(op1, op2)` cell space.

### Multiplication Construction — Level 0
Building the equation is its own exercise rather than a harder level of
Counting Multiplication: the picture is the same, but the question runs
backwards — the learner reads the groups and says which two numbers made
them.

**Construction** is the name for this shape of lesson wherever it
appears: the learner is given the picture and writes the numbers, rather
than being given the numbers and writing the answer. Each operation gets
a Construction lesson at each level as they are written; multiplication
is the first. The printed sheets already cover all four operations — see
`worksheets/README.md`.

A Construction question may only be asked where **the picture pins down
both numbers**. That is a stronger requirement than the answer-first
lessons have, and for multiplication it rules out a **zero first
operand**: `0 × 5` draws no groups at all, so nothing on the page says
the second operand was 5 — every `0 × Y` is the same picture. A zero
*second* operand is fine, and worth asking: `5 × 0` draws five pens each
holding "none", so both numbers are there to be counted, and it is the
case that teaches five groups of nothing is nothing.

This lesson additionally never asks a zero operand at all, because its
Operand Picker only offers `1..4`. Widening the picker to include zero
would let it ask the `X × 0` half; the printed sheet, which has no
picker, already does.

- **Game UID:** 9
- **Subject:** Multiplication Construction
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** Counting Multiplication — Level 0 passed.
- **Screen:** Counting Multiplication Screen (same boxed animal groups),
  but the operands are hidden and the answer surface is the Operand
  Picker (below) instead of the numeric grid. The product is never shown.
- **Variables:** `multiplication_operands_grid` — its own question grid,
  cells indexed `(op1, op2) ∈ 1..4`.
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges) — the operand
  picker means neither operand is 0
  - A random animal emoji per problem
- **Answer surface:** Operand Picker — buttons `1..4`; the first tap fills
  the first operand blank, the second tap fills the second and submits.
  The answer is **order-independent** (a × b ≡ b × a). A **Clear** button
  undoes the first pick before submitting.
- **Problem selection:** standard math-grid selection over the
  `(op1, op2) ∈ 1..4` cell space.

### Horizontal Multiplication — Level 0
- **Game UID:** 9
- **Subject:** Multiplication
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** Number Line Multiplication — Level 0 passed.
- **Screen:** Horizontal Equation Screen (`×` operator)
- **Variables:** `multiplication_grid`, `win_streak[9][Horizontal]`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges)
- **Answer surface:** Numeric Grid (0..16)
- **Problem selection:** standard math-grid selection

### Vertical Multiplication — Level 0
- **Game UID:** 9
- **Subject:** Multiplication
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** Number Line Multiplication — Level 0 passed.
- **Screen:** Vertical Equation Screen (`×` operator)
- **Variables:** `multiplication_grid`, `win_streak[9][Vertical]`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges)
- **Answer surface:** Numeric Grid (0..16)
- **Problem selection:** standard math-grid selection

### Number Line Multiplication — Level 0
- **Game UID:** 9
- **Subject:** Multiplication
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** Counting Multiplication — Level 0 passed.
- **Screen:** Number Line Equation Screen (`×` operator) — the scrollable,
  markable line from 0; the learner still taps the product.
- **Variables:** `multiplication_grid`, `win_streak[9][NumberLine]`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges)
- **Answer surface:** Numeric Grid (0..16)
- **Problem selection:** standard math-grid selection

The three share `multiplication_grid` with Counting Multiplication, but
each keeps its own streak, so they pass independently — mirroring the
Addition / Subtraction Level 0 groups.

### Horizontal / Vertical / Number Line Multiplication — Level 1
- **Game UID:** 9
- **Subject:** Multiplication
- **Difficulty:** 1
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** all three symbolic Multiplication Level 0 lessons
  passed (Horizontal, Vertical, and Number Line Multiplication 0).
- **Screen:** the matching Horizontal / Vertical / Number Line Equation
  Screen (`×`). The Number Line screen scrolls; it runs 0 to 50 — the
  largest product this tier can ask, 40, plus 10, rounded to the next
  ten (see the product ceiling below).
- **Variables:** `multiplication_grid` (the same grid as Level 0,
  now covering the `0..8` slice), plus each lesson's own `win_streak`.
- **Random variables:** the standard range for this family and Difficulty
  (see Rules § Standard operand ranges) — `X, Y ∈ 0..8` with the product
  capped at **40**. All three presentations share the cap: the number
  line has to draw every integer up to the answer, and a line to 90 is an
  unreadable smear of ticks on a phone, so the ceiling that keeps that
  screen countable is the one the whole tier uses.
- **Answer surface:** **Number Pad** — the learner types the product and
  presses **Enter** (products up to 40 are too many for a tap grid).
- **Problem selection:** standard math-grid selection over the cells the
  ceiling allows.

Like Level 0, the three presentations share the grid and pass
independently.

### Counting Subtraction — Level 0
- **Game UID:** 7
- **Subject:** Subtraction
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** All Addition Difficulty 1 passed.
- **Screen:** Counting Equation Screen (subtraction operator)
- **Variables:** `subtraction_grid`, `win_streak[7][0]`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges)
- **Problem selection:** standard math-grid selection

### Horizontal Subtraction — Level 0
- **Game UID:** 7
- **Subject:** Subtraction
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** All Addition Difficulty 1 passed.
- **Screen:** Horizontal Equation Screen (subtraction operator)
- **Variables:** `subtraction_grid`, `win_streak[7][0]`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges)
- **Problem selection:** standard math-grid selection

### Vertical Subtraction — Level 0
- **Game UID:** 7
- **Subject:** Subtraction
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** All Addition Difficulty 1 passed.
- **Screen:** Vertical Equation Screen (subtraction operator)
- **Variables:** `subtraction_grid`, `win_streak[7][0]`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges)
- **Problem selection:** standard math-grid selection

### Number Line Subtraction — Level 0
- **Game UID:** 7
- **Subject:** Subtraction
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** All Addition Difficulty 1 passed.
- **Screen:** Number Line Equation Screen (subtraction operator)
- **Variables:** `subtraction_grid`, `win_streak[7][0]`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges)
- **Problem selection:** standard math-grid selection

### Counting Division — Level 0
- **Game UID:** 11
- **Subject:** Division
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** the end of the multiplication chain — all three
  symbolic Multiplication Level 1 lessons **and** Multiplication
  Operands — Level 0.
- **Screen:** Animal Division Screen, with `Y` pens
- **Variables:** `division_grid`, `win_streak[11][0]`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges) — divisor `X ∈ 1..4`,
  quotient `Y ∈ 1..4`, dividend `Z = X × Y ≤ 16`. The dividend is always
  a whole number of groups, so the answer is always an integer.
- **Problem selection:** standard math-grid selection, restricted to the
  cells above (the rest of `division_grid` is never asked), **balanced on
  the divisor** (see Rules § Balanced operands) so dividing by one does
  not crowd out the rest

### Counting Division — Level 1
- **Game UID:** 11
- **Subject:** Division
- **Difficulty:** 1
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** Counting Division 0 passed.
- **Screen:** Animal Division Screen, with eight pens always
- **Variables:** `division_grid` (shared with Level 0),
  `win_streak[11][1]`
- **Random variables:** the Difficulty 1 range — divisor `X ∈ 1..8`,
  quotient `Y ∈ 1..8`, dividend `Z = X × Y ≤ 40`
- **Problem selection:** standard math-grid selection, restricted to the
  askable cells, balanced on the divisor as at Level 0

### Horizontal / Vertical / Number Line Division — Level 0
- **Game UID:** 11
- **Subject:** Division
- **Difficulty:** 0
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** Number Line Division 0 opens off Counting
  Division 0; the Horizontal and Vertical presentations open off Number
  Line Division 0 — the same order the multiplication presentations use.
- **Screen:** the matching Horizontal / Vertical / Number Line Equation
  Screen (`÷`). The number line runs to the largest **dividend** the
  level asks, not to the answer: the dividend is what a learner counts
  along to work a division out.
- **Variables:** `division_grid`, plus each lesson's own
  `win_streak`
- **Random variables:** the standard range for this family and
  Difficulty (see Rules § Standard operand ranges) — divisor and answer
  `1..4`, dividend `≤ 16`
- **Answer surface:** Numeric Grid (0..9) — the answer is the quotient,
  at most 4 here, padded to a full row
- **Problem selection:** standard math-grid selection over the askable
  cells, **balanced on the divisor** (see Rules § Balanced operands)

### Horizontal / Vertical / Number Line Division — Level 1
- **Game UID:** 11
- **Subject:** Division
- **Difficulty:** 1
- **Category:** Math
- **Runs per round:** 4
- **Unlock conditions:** all three symbolic Division Level 0 lessons
  passed.
- **Screen:** as Level 0, with the number line running to 40.
- **Variables:** `division_grid`, plus each lesson's own
  `win_streak`
- **Random variables:** divisor and answer `1..8`, dividend `≤ 40`
- **Answer surface:** Numeric Grid (0..9) — the answer is at most 8
- **Problem selection:** as Level 0

The three presentations share the division grid but keep their own
streaks, so they pass independently — mirroring the Multiplication
Level 0 and Level 1 groups.

### Letter Sounds — Level 0
- **Game UID:** 3
- **Subject:** Letter Sounds
- **Difficulty:** 0
- **Category:** Reading
- **Runs per round:** 2 (Reading default)
- **Unlock conditions:** always (entry-level Reading lesson, and the head
  of the whole Reading chain).
- **Screen:** Letter Sound Clip Screen — a large tappable speaker plays a
  pre-recorded word clip; tapping it replays the clip.
- **Variables:** `win_streak[3]` — a per-letter slot plus the `run` slot
  (`win_streak[3][run]`).
- **Audio:** two pre-cut clips per letter, bundled under
  `app/src/main/res/raw`: `<x>3.mp3` (the word, played as the question)
  and `<x>1.mp3` (the letter, played back after the learner answers).
  E.g. `a3.mp3` / `a1.mp3`. The whole alphabet A–Z is present; the letter
  set is the list in `reading/LetterSounds.kt`.
- **Problem selection:** pick a letter that still has
  `win_streak[3][letter] < 2` where possible; avoid immediately
  repeating the previous letter when more than one is available. Play
  that letter's word clip and ask which letter it starts with (A–Z
  keypad).
- **Show answer:** after any answer (correct, wrong, or Give up) the
  letter clip (`<x>1.mp3`) plays as reinforcement. The lesson waits for
  the clip to finish in full (plus a short buffer) before advancing, so
  it is never cut off, and never less than a floor of 2 / 2.4 / 2.2
  seconds (correct / wrong / reveal) — longer than the usual holds
  because the shortest clips would otherwise flash past.
- **Pass criteria (either one):**
  - `win_streak[3][run] >= 8` (eight correct answers in a row), OR
  - `win_streak[3][letter] >= 2` for every letter that has a clip.

  Any wrong answer (or Give up) resets both the run streak and the
  current letter's streak to 0.

### Phonemes — Level 0
- **Game UID:** 3
- **Subject:** Phonemes
- **Difficulty:** 0
- **Category:** Reading
- **Runs per round:** 3
- **Show answer time:** 4 seconds (the answer reveals all three words,
  which take longer to read than a single answer).
- **Unlock conditions:** Letter Sounds — Level 0 passed.
- **Screen:** Phoneme Trio Screen
- **Variables:** `win_streak[3]` (one slot per word; the Game UID 3 slot
  space is shared with Letter Sounds, keyed separately per lesson)
- **Word bank:** `app/src/main/assets/config.yaml` under `phonemes` —
  19 letter groups: b, c, d, f, g, h, j, k, l, m, n, p, r, s, t, v, w,
  y, z. (`/k/` is split into c-words and k-words because the answer is
  a letter, not a phoneme. `/ng/` and `/zh/` are excluded because they
  don't appear word-initially in English.)
- **Problem selection:** group words by first letter; prefer a letter
  whose words still have at least one `win_streak[3][word] < 2`
  (10% wildcard for uniformly random letter); draw 3 random words from
  that letter's list.
- **Pass criteria:** `win_streak[3][word] >= 2` for every word
  in the bank.

### Animals — Level 0
- **Game UID:** 4
- **Subject:** Animals
- **Difficulty:** 0
- **Category:** Reading
- **Runs per round:** 2
- **Unlock conditions:** Phonemes — Level 0 passed.
- **Screen:** Animal Picture Screen
- **Variables:** `win_streak[4]`
- **Problem selection:** per-word list selection
  (see Rules § Random problem selection (per-word list)) over the set
  of letters with a mapped animal emoji.
- **Pass criteria:** `win_streak[4][letter] >= 2` for every mapped
  letter. letters are mapped with A -> 0, B -> 1, etc

### Sight Words — Level 0
- **Game UID:** 5
- **Subject:** Sight Words
- **Difficulty:** 0
- **Category:** Reading
- **Runs per round:** 2
- **Unlock conditions:** Animals — Level 0 passed.
- **Screen:** Word Display Screen
- **Variables:** `win_streak[5]`
- **Word bank:** `app/src/main/assets/config.yaml` under
  `sight_words.words`
- **Random variables:**
  - `position = 0` (only the first letter is ever blanked)
- **Problem selection:** per-word list selection over the word bank.
- **Pass criteria:** `win_streak[5][word][0] >= 2` for every word
  (the first-letter slot of each word).


### Sight Words — Level 1
- **Game UID:** 5
- **Subject:** Sight Words
- **Difficulty:** 1
- **Category:** Reading
- **Runs per round:** 2
- **Unlock conditions:** Sight Words — Level 0 passed.
- **Screen:** Word Display Screen
- **Variables:** `win_streak[5]` (per `(word, position)`; shared with
  Level 0)
- **Word bank:** same as Level 0
- **Random variables:**
  - `position` — any letter position within the word
- **Problem selection:** per-word list selection over the set of
  `(word, position)` pairs, so the position is driven by which pairs
  still need coverage rather than drawn uniformly.
- **Pass criteria:** `win_streak[5][word][p] >= 2` for every word
  and every letter position `p` of every word.

### Rhyming Words — Level 0 (Pick the rhyme)
- **Game UID:** 6
- **Subject:** Rhyming Words
- **Difficulty:** 0
- **Category:** Reading
- **Runs per round:** 2
- **Unlock conditions:** Sight Words — Level 1 passed.
- **Screen:** Rhyme Choice Screen.
- **Word bank:** `app/src/main/assets/config.yaml` under
  `rhyming_words.groups` (each list is a rhyme family).
- **Task:** a **target word** is spoken and shown; the learner taps the one
  of three word choices that **rhymes** with it (the other two are
  distractors drawn from other families).
- **Variables:** `win_streak[6]` — one slot per **target word**.
- **Problem selection:** prefer target words still below streak 2 (10%
  fully random); avoid repeating the previous target.
- **Pass criteria:** `win_streak[6][word] >= 2` for every word (i.e. every
  word has been correctly rhymed twice as the target).

### Rhyming Words — Level 1 (Odd one out)
- **Game UID:** 6
- **Subject:** Rhyming Words
- **Difficulty:** 1
- **Category:** Reading
- **Runs per round:** 2
- **Unlock conditions:** Rhyming Words — Level 0 passed.
- **Screen:** Rhyme Choice Screen (all four words spoken in sequence).
- **Task:** four words are shown — **three from one rhyme family plus one
  from another**; the learner taps the word that does **not** rhyme.
- **Variables:** `win_streak[6]` — one slot per **rhyme family**
  (`fam<index>`).
- **Problem selection:** prefer families still below streak 2; avoid
  repeating the previous family.
- **Pass criteria:** `win_streak` for every family `>= 2`.

### Position Words — Levels 0 / 1 / 2
- **Game UID:** 10
- **Subject:** Position Words
- **Category:** Reading
- **Runs per round:** 2
- **Unlock conditions:** Level 0 after Rhyming Words 1; Level 1 after
  Position Words 0; Level 2 after Position Words 1.
- **Screen:** Position Scene Screen.
- **Concept:** spatial prepositions — **on / in / over / under / by**. A
  scene shows a three-letter **animal** placed relative to a three-letter
  **object** (emoji), with the sentence
  `The <animal> is <prep> the <object>.` and exactly one slot blank. The
  learner taps the missing word from a few choices.
  - **Level 0** blanks the **animal** (choices = animals).
  - **Level 1** blanks the **preposition** (choices = on / in / over /
    under / by).
  - **Level 2** blanks the **object** (choices = objects).
- **Depiction:** `on` = animal resting directly on the object (touching);
  `under` = object above the animal; `over` = animal floating higher above
  the object (no arrow); `in` = for deep containers the object is drawn in
  front of the animal so it peeks out the top, for a flat pan the animal
  sits inside it; `by` = animal beside the object. Each object declares
  which prepositions read sensibly with it — `in` is limited to containers
  (box, bus, cup, jar, pot, net, tub, pan, bin); `by` works with anything.
  Objects: box, bus, hat, log, bed, cup, jar, pot, bag, net, tub, pan,
  can, bin.
- **Variables:** `win_streak[10]` — one slot per blanked item
  (`PositionWords0.<animal>`, `PositionWords1.<prep>`,
  `PositionWords2.<object>`).
- **Pass criteria:** every item of that level answered correctly at least
  twice (`>= 2`).

## Unlocking

A lesson is **unlocked** if its unlock conditions are met. Conditions
can be:

- **Always** — the lesson is at the head of its chain. Counting Addition —
  Level 0 is the only one, so a fresh install opens on it alone.
- **Single parent** — the named lesson is passed.
- **All-of** — every named lesson is passed. Used for the cross-screen
  Addition / Subtraction tiers; spelled either as "All &lt;Subject&gt;
  Difficulty N passed" (e.g. every Counting/Horizontal/Vertical/
  Number Line lesson of Addition at Difficulty 0) or, equivalently,
  as the lesson-by-lesson list.

**Passed** here means tentatively complete. A lesson that is itself
tentatively complete is always unlocked, whatever its parents say, so
re-ordering the chain never takes away something a learner has done.

### Manual unlock

The Progress screen exposes two switches beside every lesson:
**Unlocked** and **Complete**.

**Unlocked** flips `lesson_manual_unlock[lesson]`. On, the lesson appears
in the menu and the Random / Mixed rotation right away, whatever comes
before it. Off relocks it, unless its unlock conditions are met anyway. It
does **not** mark the lesson complete. The switch is disabled on a lesson
that is always unlocked.

**Complete** marks the lesson tentatively complete and complete by hand —
use it for a lesson the learner already knows — which unlocks whatever it
gates. Off clears both flags and both of the lesson's own runs, so that it
has to be earned again. Its questions keep theirs, since other lessons
share them.

## Random / Mixed mode

When the **Random / Mixed** menu option is active, after every
completed round the app draws the next activity randomly from the pool
of **all currently unlocked lessons**, by how far along they are:

| Group                                  | Share of draws |
| -------------------------------------- | -------------- |
| Still learning (not tentatively complete) | 80%         |
| Tentatively complete                   | 15%            |
| Complete                               | 5%             |

An empty group's share is split among the others in proportion. Within a
group every lesson is equally likely, except that the lesson just played
is not drawn again while its group has another.

**Struggling:** while any lesson is a struggle, **three draws in four** go
instead to the earlier lessons it builds on that are not complete yet. The
fourth is drawn as above, so the lesson itself still comes round — only a
correct answer there clears the flag. With nothing earlier left
incomplete, the draw is unchanged. A lesson that becomes a struggle
part-way through a round ends the round there, if there is something
earlier to go back to.

Each draw runs the picked lesson's **Runs per round** (see Rules §
Runs per round) problems / games before re-drawing. Counts live in
`app/src/main/assets/config.yaml`:

```yaml
session:
  math_runs_per_round: 4
  game_runs_per_round: 1
  reading_runs_per_round: 2
  # Per-lesson overrides
  phonemes_runs_per_round: 3
```

## Persistence

All variables described in the Variables section are written to the
device's app-local storage and reloaded on launch. They survive closing
the app, killing it from recents, and rebooting the device.
