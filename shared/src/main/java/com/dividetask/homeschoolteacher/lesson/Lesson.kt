package com.dividetask.homeschoolteacher.lesson

enum class Category(val title: String) {
    Game("Games"),
    Math("Math"),
    Reading("Reading"),
}

/**
 * The categories the app teaches. It is math only for now: games and
 * reading keep their definitions, screens and ViewModels, but are in
 * neither the menu nor the rotation. docs/code.md § Parked lessons
 * says what bringing one back takes.
 */
val ACTIVE_CATEGORIES: Set<Category> = setOf(Category.Math)

enum class LessonId {
    TicTacToe0,
    TicTacToeWinBlock,
    TicTacToe1,
    TicTacToe2,
    Chess0,
    Chess1,
    Chess2,
    Chess3,
    MathPictures,
    Math0,
    HorizontalAddition0,
    NumberLineHorizontal,
    NumberLineVertical,
    CountingAddition1,
    Math1,
    HorizontalAddition1,
    BinaryOps0,
    BinaryOps1,
    CountingSubtraction0,
    HorizontalSubtraction0,
    VerticalSubtraction0,
    NumberLineSubtraction0,
    CountingSubtraction1,
    CountingMultiplication0,
    // Fill-in-the-operands lessons. One per operation and level as they are
    // written; only multiplication has one so far.
    MultiplicationConstruction0,
    HorizontalMultiplication0,
    VerticalMultiplication0,
    NumberLineMultiplication0,
    HorizontalMultiplication1,
    VerticalMultiplication1,
    NumberLineMultiplication1,
    CountingDivision0,
    CountingDivision1,
    HorizontalDivision0,
    VerticalDivision0,
    NumberLineDivision0,
    HorizontalDivision1,
    VerticalDivision1,
    NumberLineDivision1,
    LetterSounds0,
    Phonemes0,
    Reading0,
    SightWords0,
    SightWords1,
    RhymingWords0,
    RhymingWords1,
    PositionWords0,
    PositionWords1,
    PositionWords2,
}

data class LessonDefinition(
    val id: LessonId,
    val title: String,
    val category: Category,
    /**
     * Lessons that must be at least tentatively complete before this one
     * unlocks. An empty list means the lesson is at the head of its chain
     * (always unlocked). Multiple parents express the docs' "All <Subject>
     * Difficulty N" gate — e.g. Horizontal Addition Level 1 requires all
     * of the earlier addition lessons first.
     */
    val parents: List<LessonId> = emptyList(),
)

/**
 * Math lessons that are parked as well. They can't be played, however far a
 * learner had got with them, but their saved progress is kept for when they
 * come back. Division is here because it builds on multiplication.
 */
private val PARKED_LESSONS: Set<LessonId> = setOf(
    LessonId.BinaryOps0,
    LessonId.BinaryOps1,
    LessonId.CountingMultiplication0,
    LessonId.MultiplicationConstruction0,
    LessonId.HorizontalMultiplication0,
    LessonId.VerticalMultiplication0,
    LessonId.NumberLineMultiplication0,
    LessonId.HorizontalMultiplication1,
    LessonId.VerticalMultiplication1,
    LessonId.NumberLineMultiplication1,
    LessonId.CountingDivision0,
    LessonId.CountingDivision1,
    LessonId.HorizontalDivision0,
    LessonId.VerticalDivision0,
    LessonId.NumberLineDivision0,
    LessonId.HorizontalDivision1,
    LessonId.VerticalDivision1,
    LessonId.NumberLineDivision1,
)

object Lessons {
    // Named gates re-used in multiple lesson definitions.
    private val ADDITION_L0 = listOf(
        LessonId.MathPictures,
        LessonId.Math0,
        LessonId.HorizontalAddition0,
        LessonId.NumberLineHorizontal,
        LessonId.NumberLineVertical,
    )
    private val ADDITION_L1 = listOf(
        LessonId.CountingAddition1,
        LessonId.Math1,
        LessonId.HorizontalAddition1,
    )
    private val SUBTRACTION_L0 = listOf(
        LessonId.CountingSubtraction0,
        LessonId.HorizontalSubtraction0,
        LessonId.VerticalSubtraction0,
        LessonId.NumberLineSubtraction0,
    )
    private val MULTIPLICATION_EQ_L0 = listOf(
        LessonId.HorizontalMultiplication0,
        LessonId.VerticalMultiplication0,
        LessonId.NumberLineMultiplication0,
    )
    private val MULTIPLICATION_EQ_L1 = listOf(
        LessonId.HorizontalMultiplication1,
        LessonId.VerticalMultiplication1,
        LessonId.NumberLineMultiplication1,
    )

    /** The three symbolic Division presentations at Level 0. */
    private val DIVISION_EQ_L0 = listOf(
        LessonId.HorizontalDivision0,
        LessonId.VerticalDivision0,
        LessonId.NumberLineDivision0,
    )

    /** Everything past the multiplication basics — the gate for Division. */
    private val MULTIPLICATION_L1 = MULTIPLICATION_EQ_L1 + LessonId.MultiplicationConstruction0

    val definitions: Map<LessonId, LessonDefinition> = listOf(
        LessonDefinition(LessonId.TicTacToe0, "Tic Tac Toe — Level 0", Category.Game),
        // Single-move puzzle between Level 0 and Level 1: the board is one
        // move from a decision — take the winning move, or block the
        // opponent's. Any other move loses.
        LessonDefinition(LessonId.TicTacToeWinBlock, "Tic Tac Toe — Win or Block", Category.Game, listOf(LessonId.TicTacToe0)),
        LessonDefinition(LessonId.TicTacToe1, "Tic Tac Toe — Level 1", Category.Game, listOf(LessonId.TicTacToeWinBlock)),
        LessonDefinition(LessonId.TicTacToe2, "Tic Tac Toe — Level 2", Category.Game, listOf(LessonId.TicTacToe1)),
        LessonDefinition(LessonId.Chess0, "Chess — Level 0", Category.Game, listOf(LessonId.TicTacToe0)),
        LessonDefinition(LessonId.Chess1, "Chess — Level 1", Category.Game, listOf(LessonId.Chess0)),
        LessonDefinition(LessonId.Chess2, "Chess — Level 2", Category.Game, listOf(LessonId.Chess1)),
        LessonDefinition(LessonId.Chess3, "Chess — Level 3", Category.Game, listOf(LessonId.Chess2)),
        // Addition — Level 0 group. Counting animals comes first and is the
        // only lesson open on a fresh install. The two written forms open
        // together behind it, all three asking 0..4. The number line opens
        // behind both of those, again written both ways, and asks 2..9.
        LessonDefinition(LessonId.MathPictures, "Counting Addition — Level 0", Category.Math),
        LessonDefinition(LessonId.Math0, "Vertical Addition — Level 0", Category.Math, listOf(LessonId.MathPictures)),
        LessonDefinition(LessonId.HorizontalAddition0, "Horizontal Addition — Level 0", Category.Math, listOf(LessonId.MathPictures)),
        LessonDefinition(LessonId.NumberLineHorizontal, "Number Line Addition — Horizontal", Category.Math, listOf(LessonId.Math0, LessonId.HorizontalAddition0)),
        LessonDefinition(LessonId.NumberLineVertical, "Number Line Addition — Vertical", Category.Math, listOf(LessonId.Math0, LessonId.HorizontalAddition0)),
        // Addition — Level 1 group: 0..8, behind the whole Level 0 group.
        LessonDefinition(LessonId.CountingAddition1, "Counting Addition — Level 1", Category.Math, ADDITION_L0),
        LessonDefinition(LessonId.Math1, "Vertical Addition — Level 1", Category.Math, ADDITION_L0),
        LessonDefinition(LessonId.HorizontalAddition1, "Horizontal Addition — Level 1", Category.Math, ADDITION_L0),
        // Binary unlocks behind the whole Addition L0 group;
        // Level 1 additionally requires Binary 0.
        LessonDefinition(LessonId.BinaryOps0, "Binary — Level 0", Category.Math, ADDITION_L0),
        LessonDefinition(LessonId.BinaryOps1, "Binary — Level 1", Category.Math, ADDITION_L0 + LessonId.BinaryOps0),
        // Subtraction — Level 0 group. Four parallel presentations of
        // op1 - op2 with op1 ∈ 4..9, op2 ∈ 0..4 (answer always
        // non-negative). All gated on the full Addition L1 group.
        LessonDefinition(LessonId.CountingSubtraction0, "Counting Subtraction — Level 0", Category.Math, ADDITION_L1),
        LessonDefinition(LessonId.HorizontalSubtraction0, "Horizontal Subtraction — Level 0", Category.Math, ADDITION_L1),
        LessonDefinition(LessonId.VerticalSubtraction0, "Vertical Subtraction — Level 0", Category.Math, ADDITION_L1),
        LessonDefinition(LessonId.NumberLineSubtraction0, "Number Line Subtraction — Level 0", Category.Math, ADDITION_L1),
        // Subtraction — Level 1. The inverse of Addition Level 1: that tier
        // adds operands 0..8 to reach 0..16, this one takes 0..8 back off a
        // number in 8..16, so it is the same family of facts read the other
        // way round. Counting only for now — the symbolic presentations stay
        // at Level 0.
        LessonDefinition(LessonId.CountingSubtraction1, "Counting Subtraction — Level 1", Category.Math, SUBTRACTION_L0),
        // Counting Multiplication unlocks behind the whole Subtraction
        // L0 group. The Level 0 presentations then run in a fixed
        // order: Counting 0 first, then Number Line 0, then the remaining
        // two (Horizontal / Vertical). Counting 1 (identify the operands)
        // opens alongside Number Line 0, off Counting 0.
        LessonDefinition(LessonId.CountingMultiplication0, "Counting Multiplication — Level 0", Category.Math, SUBTRACTION_L0),
        // Filling in the operands is its own exercise, not a harder level of
        // Counting Multiplication: the same boxed groups are shown, but the
        // question is which two numbers are being multiplied rather than
        // what they come to. Operands 1..4. Each operation will get one of
        // these, at each level, as they are written.
        LessonDefinition(LessonId.MultiplicationConstruction0, "Multiplication Construction — Level 0", Category.Math, listOf(LessonId.CountingMultiplication0)),
        // Number Line Multiplication 0 is offered only after Counting 0.
        LessonDefinition(LessonId.NumberLineMultiplication0, "Number Line Multiplication — Level 0", Category.Math, listOf(LessonId.CountingMultiplication0)),
        // The rest of the Level 0 presentations are offered only after
        // Number Line 0. They share one question grid but each keeps
        // its own progress.
        LessonDefinition(LessonId.HorizontalMultiplication0, "Horizontal Multiplication — Level 0", Category.Math, listOf(LessonId.NumberLineMultiplication0)),
        LessonDefinition(LessonId.VerticalMultiplication0, "Vertical Multiplication — Level 0", Category.Math, listOf(LessonId.NumberLineMultiplication0)),
        // Level 1: same three presentations at operands 0..9 (products to
        // 81). The answer is typed on a number pad (Enter to submit) rather
        // than tapped from a grid. Unlocks behind all three Level 0 symbolic
        // multiplication lessons.
        LessonDefinition(LessonId.HorizontalMultiplication1, "Horizontal Multiplication — Level 1", Category.Math, MULTIPLICATION_EQ_L0),
        LessonDefinition(LessonId.VerticalMultiplication1, "Vertical Multiplication — Level 1", Category.Math, MULTIPLICATION_EQ_L0),
        LessonDefinition(LessonId.NumberLineMultiplication1, "Number Line Multiplication — Level 1", Category.Math, MULTIPLICATION_EQ_L0),
        // Division. Both levels ask the same question — share X animals
        // into Y equal groups and say how many land in each — and differ
        // only in how much the screen scaffolds it: Level 0 puts out
        // exactly Y pens, Level 1 always puts out six. Level 0 opens at the
        // end of the multiplication chain: every symbolic Multiplication
        // Level 1 lesson plus Multiplication Construction.
        LessonDefinition(LessonId.CountingDivision0, "Counting Division — Level 0", Category.Math, MULTIPLICATION_L1),
        LessonDefinition(LessonId.CountingDivision1, "Counting Division — Level 1", Category.Math, listOf(LessonId.CountingDivision0)),
        // The symbolic division presentations, following the same order the
        // multiplication ones do: the number line first, off the counting
        // lesson, then the other two off it, then the whole Level 1 tier
        // behind all three Level 0 presentations. They share one
        // question grid but keep their own progress.
        LessonDefinition(LessonId.NumberLineDivision0, "Number Line Division — Level 0", Category.Math, listOf(LessonId.CountingDivision0)),
        LessonDefinition(LessonId.HorizontalDivision0, "Horizontal Division — Level 0", Category.Math, listOf(LessonId.NumberLineDivision0)),
        LessonDefinition(LessonId.VerticalDivision0, "Vertical Division — Level 0", Category.Math, listOf(LessonId.NumberLineDivision0)),
        LessonDefinition(LessonId.HorizontalDivision1, "Horizontal Division — Level 1", Category.Math, DIVISION_EQ_L0),
        LessonDefinition(LessonId.VerticalDivision1, "Vertical Division — Level 1", Category.Math, DIVISION_EQ_L0),
        LessonDefinition(LessonId.NumberLineDivision1, "Number Line Division — Level 1", Category.Math, DIVISION_EQ_L0),
        // Letter Sounds is the head of the Reading chain: a recorded word
        // clip plays and the learner taps the letter it starts with.
        // Everything else in Reading now sits behind it (Phonemes requires
        // it, and the rest follow Phonemes transitively).
        LessonDefinition(LessonId.LetterSounds0, "Letter Sounds — Level 0", Category.Reading),
        LessonDefinition(LessonId.Phonemes0, "Phonemes — Level 0", Category.Reading, listOf(LessonId.LetterSounds0)),
        LessonDefinition(LessonId.Reading0, "Animals — Level 0", Category.Reading, listOf(LessonId.Phonemes0)),
        LessonDefinition(LessonId.SightWords0, "Sight Words — Level 0", Category.Reading, listOf(LessonId.Reading0)),
        LessonDefinition(LessonId.SightWords1, "Sight Words — Level 1", Category.Reading, listOf(LessonId.SightWords0)),
        // Rhyming Words. Level 0 = pick the word that rhymes with a spoken
        // target; Level 1 = pick the word that does NOT rhyme (odd one out).
        LessonDefinition(LessonId.RhymingWords0, "Rhyming Words — Level 0", Category.Reading, listOf(LessonId.SightWords1)),
        LessonDefinition(LessonId.RhymingWords1, "Rhyming Words — Level 1", Category.Reading, listOf(LessonId.RhymingWords0)),
        // Position Words: spatial prepositions (on/in/over/under). A scene
        // shows an animal placed relative to an object; the sentence has one
        // blank. Level 0 blanks the animal, Level 1 the preposition, Level 2
        // the object.
        LessonDefinition(LessonId.PositionWords0, "Position Words — Level 0", Category.Reading, listOf(LessonId.RhymingWords1)),
        LessonDefinition(LessonId.PositionWords1, "Position Words — Level 1", Category.Reading, listOf(LessonId.PositionWords0)),
        LessonDefinition(LessonId.PositionWords2, "Position Words — Level 2", Category.Reading, listOf(LessonId.PositionWords1)),
    ).associateBy { it.id }

    /** Every lesson the app teaches, in menu order. */
    val all: List<LessonDefinition> =
        definitions.values.filter {
            it.category in ACTIVE_CATEGORIES && it.id !in PARKED_LESSONS
        }

    fun get(id: LessonId): LessonDefinition = definitions.getValue(id)

    /** Everything [id] builds on: its parents, their parents, and so on. */
    fun prerequisites(id: LessonId): Set<LessonId> {
        val found = linkedSetOf<LessonId>()
        fun visit(lesson: LessonId) {
            get(lesson).parents.forEach { if (found.add(it)) visit(it) }
        }
        visit(id)
        return found
    }

    /** Whether everything [id] directly requires is tentatively complete. */
    fun parentsMet(id: LessonId, progress: Map<LessonId, LessonProgress>): Boolean =
        get(id).parents.all { progress.of(it).tentativelyComplete }

    /**
     * Whether [id] is available to play:
     *  - its parents are all tentatively complete, OR
     *  - it has been unlocked by hand from the Progress screen, OR
     *  - it is tentatively complete itself. Re-ordering the chain must not
     *    take away a lesson someone has already worked through.
     */
    fun isUnlocked(
        id: LessonId,
        progress: Map<LessonId, LessonProgress>,
        manualUnlock: Map<LessonId, Boolean> = emptyMap(),
    ): Boolean =
        manualUnlock[id] == true ||
            progress.of(id).tentativelyComplete ||
            parentsMet(id, progress)

    /** Every lesson currently available to play. */
    fun unlocked(
        progress: Map<LessonId, LessonProgress>,
        manualUnlock: Map<LessonId, Boolean> = emptyMap(),
    ): List<LessonDefinition> = all.filter { isUnlocked(it.id, progress, manualUnlock) }
}
