package com.auradock.ben

/**
 * Finds what the user meant among a short list of names (today's task titles, the dock's templates, contact names) (0.5.0). It is written for
 * speech and quick typing: case, accents' leftovers and punctuation do not matter, word order does not matter, and a word that is a prefix of
 * another or one slip away still counts. Nothing here touches Android.
 */
object FuzzyMatch {
    /** One candidate and how well it fits, 0 (not at all) to 1 (the same). */
    data class Scored<T>(val item: T, val score: Double)

    /** What the match found: nothing, one clear winner, or several the app must ask about. */
    sealed interface Result<out T> {
        data object None : Result<Nothing>
        data class One<T>(val item: T) : Result<T>
        data class Many<T>(val items: List<T>) : Result<T>
    }

    /** The lowest score that counts as a match at all. */
    const val MIN_SCORE = 0.6

    /** A best score this far above the next one is a clear winner; closer than that, the user is asked. */
    const val CLEAR_MARGIN = 0.15

    /** The most choices ever offered. */
    const val MAX_CHOICES = 3

    fun <T> find(query: String, items: List<T>, name: (T) -> String): Result<T> {
        val scored = items.map { Scored(it, score(query, name(it))) }.filter { it.score >= MIN_SCORE }.sortedByDescending { it.score }
        return when {
            scored.isEmpty() -> Result.None
            scored.size == 1 || scored[0].score - scored[1].score >= CLEAR_MARGIN || scored[0].score >= 0.999 && scored[1].score < 0.999 -> Result.One(scored[0].item)
            else -> Result.Many(scored.take(MAX_CHOICES).map { it.item })
        }
    }

    /** How well [query] names [candidate]: the share of the query's words found in the candidate, with a small bonus for an exact match. */
    fun score(query: String, candidate: String): Double {
        val q = words(query)
        val c = words(candidate)
        if (q.isEmpty() || c.isEmpty()) return 0.0
        if (q == c) return 1.0
        val perWord = q.map { w -> c.maxOf { wordScore(w, it) } }
        val coverage = perWord.average()
        // A short query that is all of the candidate's words is better than one that matches a word of a long title.
        val spread = if (c.size > q.size) 1.0 - 0.05 * (c.size - q.size).coerceAtMost(4) else 1.0
        return (coverage * spread).coerceIn(0.0, 0.998)
    }

    internal fun words(text: String): List<String> =
        text.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim().split(' ').filter { it.isNotEmpty() && it !in STOP_WORDS }

    private fun wordScore(a: String, b: String): Double = when {
        a == b -> 1.0
        a.length >= 3 && (b.startsWith(a) || a.startsWith(b) && b.length >= 3) -> 0.9
        a.length >= 4 && b.length >= 4 && distance(a, b) == 1 -> 0.85
        a.length >= 6 && b.length >= 6 && distance(a, b) == 2 -> 0.7
        else -> 0.0
    }

    private fun distance(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val row = IntArray(b.length + 1)
            row[0] = i
            for (j in 1..b.length) {
                row[j] = minOf(previous[j] + 1, row[j - 1] + 1, previous[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            previous = row
        }
        return previous[b.length]
    }

    private val STOP_WORDS = setOf("the", "a", "an", "my", "to", "and", "of", "task", "please", "one", "that", "this", "it", "look", "template", "face", "theme", "style")
}
