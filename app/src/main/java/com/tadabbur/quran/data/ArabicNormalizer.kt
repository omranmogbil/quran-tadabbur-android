package com.tadabbur.quran.data

object ArabicNormalizer {
    private val diacriticsRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\uFEFF]")
    private val multiSpaceRegex = Regex("\\s+")

    fun normalizeForSearch(input: String): String {
        if (input.isBlank()) return ""
        val noMarks = diacriticsRegex.replace(input, "")
        val sb = StringBuilder(noMarks.length)
        for (c in noMarks) {
            when (c) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                else -> sb.append(c)
            }
        }
        return multiSpaceRegex.replace(sb.toString(), " ").trim().lowercase()
    }

    fun toArabicDigits(number: Int): String {
        val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return number.toString().map { ch ->
            if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
        }.joinToString("")
    }

    fun ayahEndOrnament(ayahNumber: Int): String = " ﴿${toArabicDigits(ayahNumber)}﴾ "

    /** Non-breaking compact ornament so Justify never stretches a gap before the ayah rosette or orphans it on a new line. */
    fun ayahEndOrnamentTight(ayahNumber: Int): String = "\u00A0﴿${toArabicDigits(ayahNumber)}﴾ "
}
