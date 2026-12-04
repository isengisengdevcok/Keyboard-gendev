package com.gendev.keyboard.data.repository

import kotlin.math.abs
import kotlin.math.min

data class WordSuggestion(
    val text: String,
    val isAutoCorrectCandidate: Boolean = false,
    val isUserWord: Boolean = false
)

/**
 * Pure Kotlin local prediction and spell-correction engine.
 * Supports prefix completion, Damerau-Levenshtein typo tolerance, and case preservation.
 */
class SpellEngine {

    fun suggest(
        rawPrefix: String,
        baseWords: Map<String, Int>,
        userWords: Map<String, Int>,
        includeCorrections: Boolean,
        maxSuggestions: Int = 3
    ): List<WordSuggestion> {
        val cleanPrefix = rawPrefix.trim()
        if (cleanPrefix.isEmpty() || !cleanPrefix.any { it.isLetter() }) return emptyList()

        val lower = cleanPrefix.lowercase()
        val isAllCaps = cleanPrefix.length > 1 && cleanPrefix.all { !it.isLetter() || it.isUpperCase() }
        val isCapitalized = cleanPrefix.firstOrNull()?.isUpperCase() == true

        fun applyCase(word: String): String = when {
            isAllCaps -> word.uppercase()
            isCapitalized -> word.replaceFirstChar { it.uppercase() }
            else -> word
        }

        val candidates = LinkedHashMap<String, Pair<Double, Boolean>>() // word -> (score, isUserWord)

        // 1. User dictionary prefix matches (strong personal boost)
        for ((word, freq) in userWords) {
            if (word.startsWith(lower)) {
                val exactBoost = if (word == lower) 5000.0 else 0.0
                val score = 1500.0 + freq * 45.0 + exactBoost - (word.length - lower.length) * 6.0
                candidates[word] = score to true
            }
        }

        // 2. Base dictionary prefix matches
        for ((word, freq) in baseWords) {
            if (word.startsWith(lower)) {
                val exactBoost = if (word == lower) 3000.0 else 0.0
                val lengthPenalty = (word.length - lower.length) * 8.0
                val score = freq.toDouble() + exactBoost - lengthPenalty
                val existing = candidates[word]
                if (existing == null || score > existing.first) {
                    candidates[word] = score to (existing?.second ?: false)
                }
            }
        }

        // 3. Typo / spell-correction candidates when enabled and prefix >= 2 chars
        var bestCorrection: String? = null
        if (includeCorrections && lower.length >= 2 && !baseWords.containsKey(lower) && !userWords.containsKey(lower)) {
            val maxDist = if (lower.length <= 4) 1 else 2
            var bestCorrectionScore = Double.NEGATIVE_INFINITY

            val searchSpace = sequence {
                for ((w, f) in userWords) yield(Triple(w, f * 20 + 600, true))
                for ((w, f) in baseWords) yield(Triple(w, f, false))
            }

            for ((word, weight, isUser) in searchSpace) {
                if (abs(word.length - lower.length) > maxDist) continue
                // Quick first-char or second-char filter for speed unless length <= 4
                if (lower.length > 4 && word.firstOrNull() != lower.firstOrNull() &&
                    word.getOrNull(1) != lower.getOrNull(1)
                ) continue

                val dist = damerauLevenshtein(lower, word)
                if (dist in 1..maxDist) {
                    val adjBonus = if (dist == 1 && hasAdjacentReplacement(lower, word)) 180.0 else 0.0
                    val score = weight.toDouble() - dist * 420.0 + adjBonus
                    val existing = candidates[word]
                    if (existing == null || score > existing.first) {
                        candidates[word] = score to isUser
                    }
                    if (score > bestCorrectionScore) {
                        bestCorrectionScore = score
                        bestCorrection = word
                    }
                }
            }
        }

        val sorted = candidates.entries
            .sortedByDescending { it.value.first }
            .take(maxSuggestions)
            .map { (word, meta) ->
                WordSuggestion(
                    text = applyCase(word),
                    isAutoCorrectCandidate = word == bestCorrection,
                    isUserWord = meta.second
                )
            }

        return sorted
    }

    fun findAutoCorrection(
        rawWord: String,
        baseWords: Map<String, Int>,
        userWords: Map<String, Int>
    ): String? {
        val clean = rawWord.trim()
        if (clean.length < 3 || !clean.all { it.isLetter() }) return null
        val lower = clean.lowercase()

        // Already a known valid word
        if (baseWords.containsKey(lower) || userWords.containsKey(lower)) return null

        val isAllCaps = clean.all { it.isUpperCase() }
        val isCapitalized = clean.first().isUpperCase()

        var bestWord: String? = null
        var bestScore = Double.NEGATIVE_INFINITY

        for ((word, freq) in baseWords) {
            if (freq < 90) continue
            if (abs(word.length - lower.length) > 1) continue
            val dist = damerauLevenshtein(lower, word)
            if (dist == 1) {
                val adjBonus = if (hasAdjacentReplacement(lower, word)) 220.0 else 0.0
                val score = freq.toDouble() + adjBonus
                if (score > bestScore) {
                    bestScore = score
                    bestWord = word
                }
            }
        }

        return bestWord?.let { corrected ->
            when {
                isAllCaps -> corrected.uppercase()
                isCapitalized -> corrected.replaceFirstChar { it.uppercase() }
                else -> corrected
            }
        }
    }

    private fun hasAdjacentReplacement(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diffs = 0
        var diffIdx = -1
        for (i in a.indices) {
            if (a[i] != b[i]) {
                diffs++
                diffIdx = i
                if (diffs > 1) return false
            }
        }
        if (diffs != 1) return false
        val neighbors = QWERTY_NEIGHBORS[a[diffIdx]] ?: return false
        return b[diffIdx] in neighbors
    }

    companion object {
        private val QWERTY_NEIGHBORS: Map<Char, Set<Char>> = mapOf(
            'q' to setOf('w', 'a'),
            'w' to setOf('q', 'e', 'a', 's'),
            'e' to setOf('w', 'r', 's', 'd'),
            'r' to setOf('e', 't', 'd', 'f'),
            't' to setOf('r', 'y', 'f', 'g'),
            'y' to setOf('t', 'u', 'g', 'h'),
            'u' to setOf('y', 'i', 'h', 'j'),
            'i' to setOf('u', 'o', 'j', 'k'),
            'o' to setOf('i', 'p', 'k', 'l'),
            'p' to setOf('o', 'l'),
            'a' to setOf('q', 'w', 's', 'z'),
            's' to setOf('w', 'e', 'a', 'd', 'z', 'x'),
            'd' to setOf('e', 'r', 's', 'f', 'x', 'c'),
            'f' to setOf('r', 't', 'd', 'g', 'c', 'v'),
            'g' to setOf('t', 'y', 'f', 'h', 'v', 'b'),
            'h' to setOf('y', 'u', 'g', 'j', 'b', 'n'),
            'j' to setOf('u', 'i', 'h', 'k', 'n', 'm'),
            'k' to setOf('i', 'o', 'j', 'l', 'm'),
            'l' to setOf('o', 'p', 'k'),
            'z' to setOf('a', 's', 'x'),
            'x' to setOf('z', 's', 'd', 'c'),
            'c' to setOf('x', 'd', 'f', 'v'),
            'v' to setOf('c', 'f', 'g', 'b'),
            'b' to setOf('v', 'g', 'h', 'n'),
            'n' to setOf('b', 'h', 'j', 'm'),
            'm' to setOf('n', 'j', 'k')
        )

        fun damerauLevenshtein(a: String, b: String): Int {
            val lenA = a.length
            val lenB = b.length
            if (lenA == 0) return lenB
            if (lenB == 0) return lenA

            val dp = Array(lenA + 1) { IntArray(lenB + 1) }
            for (i in 0..lenA) dp[i][0] = i
            for (j in 0..lenB) dp[0][j] = j

            for (i in 1..lenA) {
                for (j in 1..lenB) {
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    var best = min(
                        min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost
                    )
                    if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                        best = min(best, dp[i - 2][j - 2] + cost)
                    }
                    dp[i][j] = best
                }
            }
            return dp[lenA][lenB]
        }
    }
}
