package com.example.domain

data class MasterReferenceSeedRecord(
    val n: Int,
    val wheel: List<Int>,
    val board: List<Int>,
    val extra: List<Int>,
    val family: List<Int>
) {
    /**
     * Separate deduplicated calculation dataset preserving order, filtered strictly to 0..36.
     */
    fun deduplicatedFamily(): List<Int> = family.filter { it in 0..36 }.distinct()
    fun deduplicatedWheel(): List<Int> = wheel.filter { it in 0..36 }.distinct()
    fun deduplicatedBoard(): List<Int> = board.filter { it in 0..36 }.distinct()
    fun deduplicatedExtra(): List<Int> = extra.filter { it in 0..36 }.distinct()
}

data class ReferenceTransformSeedRule(
    val id: Int,
    val source: List<Int>,
    val target: List<Int>,
    val type: String, // "mirror", "sequence", "transformation_code"
    val description: String
)

object MasterReferenceSeedData {

    const val SOURCE_STATUS_ORIGINAL = "ORIGINAL_IMAGE_DATA"
    const val VERIFICATION_PENDING = "PENDING_VISUAL_VERIFICATION"
    const val VERIFICATION_VERIFIED = "VERIFIED"

    /**
     * Exact 37-number reference dataset from v4.1 specification.
     * Preserves every original entry including duplicate values in source data.
     */
    val MASTER_RECORDS: List<MasterReferenceSeedRecord> = listOf(
        MasterReferenceSeedRecord(0, listOf(26, 0, 32), listOf(1, 2, 3), listOf(5), listOf(0, 1, 2, 3, 5, 10, 20, 26, 30, 32)),
        MasterReferenceSeedRecord(1, listOf(33, 1, 20), listOf(2, 4), listOf(6), listOf(0, 1, 2, 3, 4, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 31, 33)),
        MasterReferenceSeedRecord(2, listOf(21, 2, 25), listOf(1, 3, 5), listOf(7), listOf(0, 1, 2, 3, 4, 5, 6, 7, 11, 12, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 32)),
        MasterReferenceSeedRecord(3, listOf(35, 3, 26), listOf(2, 6), listOf(0), listOf(0, 1, 2, 3, 5, 6, 8, 12, 13, 21, 23, 26, 31, 32, 33, 35)),
        MasterReferenceSeedRecord(4, listOf(19, 4, 21), listOf(1, 5, 7), listOf(0), listOf(1, 2, 3, 4, 5, 6, 7, 9, 14, 19, 21, 22, 24, 34)),
        MasterReferenceSeedRecord(5, listOf(10, 5, 24), listOf(2, 4, 6, 8), listOf(9), listOf(0, 1, 2, 3, 4, 5, 6, 8, 10, 15, 23, 24, 25, 32, 35)),
        MasterReferenceSeedRecord(6, listOf(34, 6, 27), listOf(3, 5, 9), listOf(1), listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 15, 16, 26, 27, 33, 34, 36)),
        MasterReferenceSeedRecord(7, listOf(29, 7, 28), listOf(4, 8, 10), listOf(2), listOf(2, 4, 5, 6, 7, 8, 10, 14, 17, 27, 28, 29, 34)),
        MasterReferenceSeedRecord(8, listOf(30, 8, 23), listOf(5, 7, 9, 11), listOf(3), listOf(3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 16, 18, 23, 26, 30, 35)),
        MasterReferenceSeedRecord(9, listOf(31, 9, 22), listOf(6, 8, 12), listOf(4), listOf(4, 5, 6, 7, 8, 9, 11, 12, 18, 19, 22, 27, 29, 31, 36)),
        MasterReferenceSeedRecord(10, listOf(23, 10, 5), listOf(7, 11, 13), listOf(1, 15), listOf(10, 23, 5, 7, 11, 13, 1, 15, 0, 19)),
        MasterReferenceSeedRecord(11, listOf(36, 11, 30), listOf(8, 10, 12, 14), listOf(15), listOf(36, 11, 30, 8, 10, 12, 14, 16, 22, 33, 1)),
        MasterReferenceSeedRecord(12, listOf(28, 12, 35), listOf(9, 11, 15), listOf(17, 21), listOf(28, 12, 35, 9, 11, 15, 17, 21, 3, 1, 2)),
        MasterReferenceSeedRecord(13, listOf(27, 13, 36), listOf(10, 14, 16), listOf(18, 31), listOf(27, 13, 36, 10, 14, 16, 17, 21, 23, 31, 33, 1, 3, 4)),
        MasterReferenceSeedRecord(14, listOf(20, 14, 31), listOf(11, 13, 15, 17), listOf(19), listOf(20, 14, 31, 11, 13, 15, 17, 19, 5, 24, 28, 34)),
        MasterReferenceSeedRecord(15, listOf(32, 15, 19), listOf(12, 14, 18), listOf(10), listOf(32, 15, 19, 12, 14, 18, 10, 6, 33, 5, 15, 25, 35)),
        MasterReferenceSeedRecord(16, listOf(24, 16, 33), listOf(13, 17, 19), listOf(11), listOf(24, 16, 33, 13, 17, 19, 11, 1, 6, 7, 8, 26, 31, 32, 34)),
        MasterReferenceSeedRecord(17, listOf(25, 17, 34), listOf(14, 16, 18, 20), listOf(12), listOf(25, 17, 34, 14, 16, 18, 20, 12, 1, 7, 8, 27, 28, 35)),
        MasterReferenceSeedRecord(18, listOf(22, 18, 29), listOf(15, 17, 21), listOf(13), listOf(22, 18, 29, 15, 17, 21, 13, 1, 8, 9, 28)),
        MasterReferenceSeedRecord(19, listOf(16, 19, 4), listOf(16, 20, 22), listOf(14), listOf(15, 19, 4, 16, 20, 22, 14, 1, 9, 10, 29)),
        MasterReferenceSeedRecord(20, listOf(1, 20, 14), listOf(17, 19, 21, 23), listOf(2, 25), listOf(1, 20, 14, 33, 17, 19, 21, 23, 2, 25, 0, 10, 20, 30, 11)),
        MasterReferenceSeedRecord(21, listOf(4, 21, 2), listOf(18, 20, 24), listOf(12, 26), listOf(4, 21, 2, 18, 20, 24, 12, 26, 3, 1, 2, 13)),
        MasterReferenceSeedRecord(22, listOf(0, 22, 18), listOf(19, 23, 25), listOf(27), listOf(9, 22, 18, 19, 23, 25, 27, 2, 4, 11, 33)),
        MasterReferenceSeedRecord(23, listOf(8, 23, 10), listOf(20, 22, 24, 26), listOf(28, 32), listOf(8, 23, 10, 20, 22, 24, 26, 28, 32, 2, 3, 5, 33)),
        MasterReferenceSeedRecord(24, listOf(5, 24, 18), listOf(21, 23, 27), listOf(29), listOf(5, 24, 16, 21, 23, 27, 29, 2, 4, 6, 34)),
        MasterReferenceSeedRecord(25, listOf(2, 25, 17), listOf(22, 26, 28), listOf(30), listOf(2, 25, 17, 22, 26, 28, 20, 2, 5, 7, 35, 34)),
        MasterReferenceSeedRecord(26, listOf(1, 26, 0), listOf(23, 26, 27, 29), listOf(21), listOf(3, 26, 0, 23, 25, 27, 29, 21, 2, 6, 8, 36, 16)),
        MasterReferenceSeedRecord(27, listOf(6, 27, 13), listOf(24, 28, 30), listOf(22), listOf(6, 27, 13, 24, 26, 30, 22, 2, 7, 9, 17)),
        MasterReferenceSeedRecord(28, listOf(7, 28, 12), listOf(25, 29, 31), listOf(23), listOf(7, 28, 12, 25, 29, 31, 23, 2, 8, 10, 18)),
        MasterReferenceSeedRecord(29, listOf(18, 29, 7), listOf(26, 28, 30, 32), listOf(24), listOf(18, 29, 7, 26, 28, 30, 32, 24, 2, 9, 11, 19)),
        MasterReferenceSeedRecord(30, listOf(11, 30, 8), listOf(27, 29, 33), listOf(0, 35), listOf(11, 30, 8, 27, 29, 33, 3, 35, 0, 3, 12, 21)),
        MasterReferenceSeedRecord(31, listOf(14, 31, 0), listOf(28, 32, 34), listOf(13, 36), listOf(14, 31, 9, 28, 32, 34, 13, 36, 3, 1, 4, 12)),
        MasterReferenceSeedRecord(32, listOf(0, 32, 15), listOf(29, 31, 33, 35), listOf(23), listOf(0, 32, 15, 29, 31, 33, 35, 23, 3, 2, 5, 24, 22)),
        MasterReferenceSeedRecord(33, listOf(18, 33, 1), listOf(30, 32, 36), emptyList(), listOf(16, 33, 1, 30, 32, 36, 6, 9, 3, 13, 23)),
        MasterReferenceSeedRecord(34, listOf(17, 34, 0), listOf(31, 35), emptyList(), listOf(17, 34, 6, 31, 35, 3, 4, 7, 24, 14)),
        MasterReferenceSeedRecord(35, listOf(12, 35, 3), listOf(32, 34, 36), listOf(30), listOf(12, 35, 3, 32, 34, 36, 30, 3, 5, 8, 25, 15)),
        MasterReferenceSeedRecord(36, listOf(13, 36, 11), listOf(33, 35), listOf(31), listOf(13, 36, 11, 33, 35, 31, 26, 3, 6, 9))
    )

    /**
     * Exact 8 Mirror / Sequence / Transformation Code rules from Part 3.
     * Transformation codes (61,62,63, 51,52,53, 41,42,43) are NEVER treated as roulette numbers.
     */
    val TRANSFORM_RULES: List<ReferenceTransformSeedRule> = listOf(
        ReferenceTransformSeedRule(1, listOf(12), listOf(21), "mirror", "Direct digit mirror 12 ↔ 21"),
        ReferenceTransformSeedRule(2, listOf(13), listOf(31), "mirror", "Direct digit mirror 13 ↔ 31"),
        ReferenceTransformSeedRule(3, listOf(12, 31, 14), listOf(12, 13, 14), "sequence", "Sequential normalization [12, 31, 14] → [12, 13, 14]"),
        ReferenceTransformSeedRule(4, listOf(16, 26, 36), listOf(61, 62, 63), "transformation_code", "Symbolic index code [16, 26, 36] → [61, 62, 63] (non-pocket code)"),
        ReferenceTransformSeedRule(5, listOf(15, 25, 35), listOf(51, 52, 53), "transformation_code", "Symbolic index code [15, 25, 35] → [51, 52, 53] (non-pocket code)"),
        ReferenceTransformSeedRule(6, listOf(18, 10, 11), listOf(9, 10, 11), "sequence", "Sequence mapping [18, 10, 11] → [9, 10, 11]"),
        ReferenceTransformSeedRecordHelper.rule7,
        ReferenceTransformSeedRule(8, listOf(14, 24, 34), listOf(41, 42, 43), "transformation_code", "Symbolic index code [14, 24, 34] → [41, 42, 43] (non-pocket code)")
    )

    val MIRROR_AND_TRANSFORM_CODES = TRANSFORM_RULES.filter { it.type != "sequence" }
    val SEQUENCE_RULES = TRANSFORM_RULES.filter { it.type == "sequence" }

    val TRANSFORMATION_CODES_NON_POCKETS = setOf(41, 42, 43, 51, 52, 53, 61, 62, 63)

    fun filterValidPocketNumbers(values: List<Int>): List<Int> =
        values.filter { it in 0..36 && it !in TRANSFORMATION_CODES_NON_POCKETS }.distinct()

    fun byNumber(n: Int): MasterReferenceSeedRecord? = MASTER_RECORDS.getOrNull(n)
}

private object ReferenceTransformSeedRecordHelper {
    val rule7 = ReferenceTransformSeedRule(
        id = 7,
        source = listOf(25, 35, 18),
        target = listOf(7, 8, 9),
        type = "sequence",
        description = "Sequence mapping [25, 35, 18] → [7, 8, 9]"
    )
}
