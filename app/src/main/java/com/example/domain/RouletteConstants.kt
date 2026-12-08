package com.example.domain

enum class RouletteColor {
    RED, BLACK, ZERO
}

enum class DozenGroup(val label: String, val range: IntRange) {
    ZERO("Zero (0)", 0..0),
    FIRST("1st Dozen (1–12)", 1..12),
    SECOND("2nd Dozen (13–24)", 13..24),
    THIRD("3rd Dozen (25–36)", 25..36)
}

object RouletteConstants {
    const val TOTAL_POCKETS = 37
    const val SINGLE_POCKET_PROB = 1.0 / 37.0 // ~0.027027
    const val ZERO_PROB = 1.0 / 37.0
    const val RED_BLACK_PROB = 18.0 / 37.0 // ~0.486486
    const val EVEN_ODD_PROB = 18.0 / 37.0
    const val LOW_HIGH_PROB = 18.0 / 37.0
    const val DOZEN_PROB = 12.0 / 37.0 // ~0.324324

    // Standard European single-zero roulette wheel order (clockwise from 0)
    val EUROPEAN_WHEEL_ORDER = listOf(
        0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10,
        5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26
    )

    val RED_NUMBERS = setOf(
        1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36
    )

    val BLACK_NUMBERS = setOf(
        2, 4, 6, 8, 10, 11, 13, 15, 17, 20, 22, 24, 26, 28, 29, 31, 33, 35
    )

    // Classic European Wheel Sectors (Board/Wheel Families)
    val VOISINS_DU_ZERO = listOf(22, 18, 29, 7, 28, 12, 35, 3, 26, 0, 32, 15, 19, 4, 21, 2, 25)
    val TIERS_DU_CYLINDRE = listOf(27, 13, 36, 11, 30, 8, 23, 10, 5, 24, 16, 33)
    val ORPHELINS = listOf(1, 20, 14, 31, 9, 17, 34, 6)
    val JEU_ZERO = listOf(12, 35, 3, 26, 0, 32, 15)

    // Six-Number Lines (6 lines of 6 numbers)
    val SIX_LINES: List<IntRange> = listOf(
        1..6, 7..12, 13..18, 19..24, 25..30, 31..36
    )

    // Three-Number Streets (12 streets of 3 numbers)
    val THREE_STREETS: List<IntRange> = (0 until 12).map { i ->
        val start = i * 3 + 1
        start..(start + 2)
    }

    // Columns (3 columns of 12 numbers)
    val COLUMN_1 = (1..34 step 3).toList() // 1, 4, 7, ..., 34
    val COLUMN_2 = (2..35 step 3).toList() // 2, 5, 8, ..., 35
    val COLUMN_3 = (3..36 step 3).toList() // 3, 6, 9, ..., 36

    fun isValidRouletteNumber(n: Int): Boolean = n in 0..36

    fun colorOf(n: Int): RouletteColor = when {
        n == 0 -> RouletteColor.ZERO
        n in RED_NUMBERS -> RouletteColor.RED
        else -> RouletteColor.BLACK
    }

    fun isEven(n: Int): Boolean = n in 1..36 && n % 2 == 0
    fun isOdd(n: Int): Boolean = n in 1..36 && n % 2 == 1
    fun isLow(n: Int): Boolean = n in 1..18
    fun isHigh(n: Int): Boolean = n in 19..36

    fun dozenOf(n: Int): DozenGroup = when (n) {
        0 -> DozenGroup.ZERO
        in 1..12 -> DozenGroup.FIRST
        in 13..24 -> DozenGroup.SECOND
        else -> DozenGroup.THIRD
    }

    fun columnOf(n: Int): Int = when {
        n == 0 -> 0
        n % 3 == 1 -> 1
        n % 3 == 2 -> 2
        else -> 3
    }

    fun streetOf(n: Int): Int = if (n == 0) 0 else ((n - 1) / 3) + 1
    fun lineOf(n: Int): Int = if (n == 0) 0 else ((n - 1) / 6) + 1

    /**
     * Standard European wheel neighbours at radius [radius] around [n].
     */
    fun wheelNeighboursStandard(n: Int, radius: Int = 2): List<Int> {
        if (n !in 0..36) return emptyList()
        val idx = EUROPEAN_WHEEL_ORDER.indexOf(n)
        if (idx < 0) return emptyList()
        val size = EUROPEAN_WHEEL_ORDER.size
        return (-radius..radius).map { offset ->
            EUROPEAN_WHEEL_ORDER[(idx + offset + size) % size]
        }
    }

    /**
     * Documented standard roulette table layout neighbours (orthogonal + diagonal optional).
     * Layout has 12 rows (1..3 .. 34..36) and 3 columns; 0 sits above row 0 spanning cols 0..2.
     */
    fun boardNeighboursStandard(n: Int): List<Int> {
        if (n !in 0..36) return emptyList()
        if (n == 0) return listOf(1, 2, 3)
        val row = (n - 1) / 3
        val col = (n - 1) % 3
        val result = mutableListOf<Int>()
        if (row == 0) result.add(0) else result.add((row - 1) * 3 + col + 1)
        if (col > 0) result.add(row * 3 + (col - 1) + 1)
        if (col < 2) result.add(row * 3 + (col + 1) + 1)
        if (row < 11) result.add((row + 1) * 3 + col + 1)
        return result.sorted()
    }

    /**
     * Documented Wheel Opposite mapping:
     * On a 37-pocket wheel, the two pockets directly across from index i are at (i+18)%37 and (i+19)%37.
     */
    fun wheelOpposites(n: Int): List<Int> {
        val idx = EUROPEAN_WHEEL_ORDER.indexOf(n)
        if (idx < 0) return emptyList()
        return listOf(
            EUROPEAN_WHEEL_ORDER[(idx + 18) % TOTAL_POCKETS],
            EUROPEAN_WHEEL_ORDER[(idx + 19) % TOTAL_POCKETS]
        )
    }

    /**
     * Documented Board Complement mapping: 37 - n (for 1..36, 0 maps to 0).
     */
    fun boardComplement(n: Int): Int = if (n in 1..36) 37 - n else 0

    /**
     * Documented Classic Wheel/Board Family name for a number.
     */
    fun classicFamilyName(n: Int): String = when (n) {
        in JEU_ZERO -> "Jeu Zéro / Voisins"
        in VOISINS_DU_ZERO -> "Voisins du Zéro"
        in TIERS_DU_CYLINDRE -> "Tiers du Cylindre"
        in ORPHELINS -> "Orphelins"
        else -> "Terminal ${n % 10}"
    }

    /**
     * Parses single or bulk input (comma, space, newline separated).
     * Preserves repeated numbers! Rejects out-of-range or malformed tokens.
     */
    data class BulkParseResult(
        val validNumbers: List<Int>,
        val invalidTokens: List<String>
    )

    fun parseSpinInput(raw: String): BulkParseResult {
        val tokens = raw.split(',', ' ', '\n', '\r', '\t', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val valid = mutableListOf<Int>()
        val invalid = mutableListOf<String>()
        for (token in tokens) {
            val num = token.toIntOrNull()
            if (num != null && isValidRouletteNumber(num)) {
                valid.add(num)
            } else {
                invalid.add(token)
            }
        }
        return BulkParseResult(valid, invalid)
    }
}
