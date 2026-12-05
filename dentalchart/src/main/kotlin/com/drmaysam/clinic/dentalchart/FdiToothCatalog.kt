package com.drmaysam.clinic.dentalchart

object FdiToothCatalog {
    // Upper Arch (Right 18->11, Left 21->28)
    val upperPermanentRight = listOf(18, 17, 16, 15, 14, 13, 12, 11)
    val upperPermanentLeft = listOf(21, 22, 23, 24, 25, 26, 27, 28)

    // Lower Arch (Right 48->41, Left 31->38)
    val lowerPermanentRight = listOf(48, 47, 46, 45, 44, 43, 42, 41)
    val lowerPermanentLeft = listOf(31, 32, 33, 34, 35, 36, 37, 38)

    // Deciduous Arches
    val upperDeciduousRight = listOf(55, 54, 53, 52, 51)
    val upperDeciduousLeft = listOf(61, 62, 63, 64, 65)
    val lowerDeciduousRight = listOf(85, 84, 83, 82, 81)
    val lowerDeciduousLeft = listOf(71, 72, 73, 74, 75)

    val allPermanentTeeth: List<Int> =
        upperPermanentRight + upperPermanentLeft + lowerPermanentLeft + lowerPermanentRight

    val allDeciduousTeeth: List<Int> =
        upperDeciduousRight + upperDeciduousLeft + lowerDeciduousLeft + lowerDeciduousRight

    fun isDeciduous(fdiNumber: Int): Boolean = fdiNumber in 51..85

    fun isValidFdi(fdiNumber: Int): Boolean =
        fdiNumber in allPermanentTeeth || fdiNumber in allDeciduousTeeth

    fun toothLabelAr(fdiNumber: Int): String {
        val kind = if (isDeciduous(fdiNumber)) "لبني" else "دائم"
        val quadrant = when (fdiNumber / 10) {
            1, 5 -> "علوي أيمن"
            2, 6 -> "علوي أيسر"
            3, 7 -> "سفلي أيسر"
            4, 8 -> "سفلي أيمن"
            else -> ""
        }
        return "سن $fdiNumber ($kind - $quadrant)"
    }

    fun toothLabelEn(fdiNumber: Int): String {
        val kind = if (isDeciduous(fdiNumber)) "Deciduous" else "Permanent"
        val quadrant = when (fdiNumber / 10) {
            1, 5 -> "Upper Right"
            2, 6 -> "Upper Left"
            3, 7 -> "Lower Left"
            4, 8 -> "Lower Right"
            else -> ""
        }
        return "Tooth #$fdiNumber ($kind - $quadrant)"
    }
}
