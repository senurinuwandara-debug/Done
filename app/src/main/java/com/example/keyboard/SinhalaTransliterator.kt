package com.example.keyboard

/**
 * Pure Kotlin offline phonetic Singlish-to-Sinhala Unicode transliterator.
 * Handles independent vowels, dependent vowel signs (pillam), hal kirima,
 * aspirated consonants, prenasalized sounds, and common conjuncts.
 */
object SinhalaTransliterator {

    private data class Mapping(val roman: String, val sinhala: String)

    private val independentVowels: List<Mapping> = listOf(
        Mapping("aae", "ඈ"),
        Mapping("aa", "ආ"),
        Mapping("ae", "ඇ"),
        Mapping("ii", "ඊ"),
        Mapping("ee", "ඊ"),
        Mapping("uu", "ූ"),
        Mapping("oo", "ඕ"),
        Mapping("ai", "ඓ"),
        Mapping("au", "ඖ"),
        Mapping("ru", "ඍ"),
        Mapping("a", "අ"),
        Mapping("i", "ඉ"),
        Mapping("u", "උ"),
        Mapping("e", "එ"),
        Mapping("o", "ඔ"),
        Mapping("E", "ඒ"),
        Mapping("O", "ඕ"),
        Mapping("I", "ඊ"),
        Mapping("U", "ඌ"),
        Mapping("A", "ආ"),
    ).map {
        // Override oo/uu safely for independent vowel usage
        if (it.roman == "uu") Mapping("uu", "ඌ") else it
    }.sortedByDescending { it.roman.length }

    private val dependentVowels: List<Mapping> = listOf(
        Mapping("aae", "ෑ"),
        Mapping("aa", "ා"),
        Mapping("ae", "ැ"),
        Mapping("ii", "ී"),
        Mapping("ee", "ී"),
        Mapping("uu", "ූ"),
        Mapping("oo", "ෝ"),
        Mapping("ai", "ෛ"),
        Mapping("au", "ෞ"),
        Mapping("ru", "ෘ"),
        Mapping("a", ""),   // Inherent 'a' removes hal kirima
        Mapping("i", "ි"),
        Mapping("u", "ු"),
        Mapping("e", "ෙ"),
        Mapping("o", "ො"),
        Mapping("E", "ේ"),
        Mapping("O", "ෝ"),
        Mapping("I", "ී"),
        Mapping("U", "ූ"),
        Mapping("A", "ා"),
    ).sortedByDescending { it.roman.length }

    private val consonants: List<Mapping> = listOf(
        Mapping("nng", "ඟ"),
        Mapping("nnd", "ඳ"),
        Mapping("nDh", "ඬ"),
        Mapping("ndh", "ඳ"),
        Mapping("ch", "ච"),
        Mapping("kh", "ඛ"),
        Mapping("gh", "ඝ"),
        Mapping("ng", "ං"),
        Mapping("th", "ත"),
        Mapping("dh", "ද"),
        Mapping("Th", "ඨ"),
        Mapping("Dh", "ඪ"),
        Mapping("ph", "ඵ"),
        Mapping("bh", "භ"),
        Mapping("sh", "ශ"),
        Mapping("Sh", "ෂ"),
        Mapping("nd", "ඳ"),
        Mapping("mb", "ඹ"),
        Mapping("k", "ක"),
        Mapping("g", "ග"),
        Mapping("c", "ච"),
        Mapping("j", "ජ"),
        Mapping("t", "ට"),
        Mapping("d", "ඩ"),
        Mapping("T", "ට"),
        Mapping("D", "ඩ"),
        Mapping("n", "න"),
        Mapping("N", "ණ"),
        Mapping("p", "ප"),
        Mapping("b", "බ"),
        Mapping("m", "ම"),
        Mapping("y", "ය"),
        Mapping("r", "ර"),
        Mapping("l", "ල"),
        Mapping("L", "ළ"),
        Mapping("v", "ව"),
        Mapping("w", "ව"),
        Mapping("s", "ස"),
        Mapping("S", "ෂ"),
        Mapping("h", "හ"),
        Mapping("f", "ෆ"),
        Mapping("z", "ස"),
    ).sortedByDescending { it.roman.length }

    private const val HAL = "්"
    private const val ZWJ = "\u200D"

    fun transliterate(input: String): String {
        if (input.isEmpty()) return ""
        val out = StringBuilder(input.length)
        var i = 0
        val len = input.length

        while (i < len) {
            val remaining = input.substring(i)

            // Match consonant first
            val cons = matchPrefix(remaining, consonants)
            if (cons != null) {
                out.append(cons.sinhala)
                i += cons.roman.length

                // Check for Rakaranshaya (e.g. 'pr', 'kr') or Yansaya ('ky')
                if (i < len && input[i] == 'r' && cons.roman != "r" && cons.roman != "n" && cons.roman != "ng") {
                    out.append(HAL).append(ZWJ).append("ර")
                    i += 1
                    val afterR = matchPrefix(input.substring(i), dependentVowels)
                    if (afterR != null) {
                        out.append(afterR.sinhala)
                        i += afterR.roman.length
                    }
                    continue
                }
                if (i < len && input[i] == 'y' && cons.roman != "y" && cons.roman != "n") {
                    val hasVowelAfterY = i + 1 < len && matchPrefix(input.substring(i + 1), dependentVowels) != null
                    if (hasVowelAfterY) {
                        out.append(HAL).append(ZWJ).append("ය")
                        i += 1
                        val afterY = matchPrefix(input.substring(i), dependentVowels)
                        if (afterY != null) {
                            out.append(afterY.sinhala)
                            i += afterY.roman.length
                        }
                        continue
                    }
                }

                // Dependent vowel sign after consonant
                val depVowel = if (i < len) matchPrefix(input.substring(i), dependentVowels) else null
                if (depVowel != null) {
                    out.append(depVowel.sinhala)
                    i += depVowel.roman.length
                } else {
                    // No vowel -> append hal kirima unless anusvara (ං)
                    if (cons.sinhala != "ං") {
                        out.append(HAL)
                    }
                }
                continue
            }

            // Match independent vowel
            val vowel = matchPrefix(remaining, independentVowels)
            if (vowel != null) {
                out.append(vowel.sinhala)
                i += vowel.roman.length
                continue
            }

            // Pass through punctuation / digits / already-Unicode Sinhala
            out.append(input[i])
            i += 1
        }

        return out.toString()
    }

    private fun matchPrefix(text: String, table: List<Mapping>): Mapping? {
        for (entry in table) {
            if (text.startsWith(entry.roman)) return entry
        }
        return null
    }
}
