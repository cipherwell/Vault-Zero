package com.example.core

import com.example.model.VaultItem
import java.text.Normalizer
import java.util.Locale

/** One alphabetical section in a title-sorted vault list. */
data class VaultAlphabetSection(
    val letter: Char,
    val items: List<VaultItem>,
)

/**
 * Builds the A–Z index used by the vault list. Indexing is locale-independent, strips
 * diacritics (Á → A, Ñ → N) and skips leading punctuation so a title such as
 * "[Work] Email" is indexed under W. Anything without a Latin letter or digit falls
 * into the trailing "#" bucket.
 */
object VaultAlphabetIndex {

    val letters: List<Char> = ('A'..'Z').toList() + '#'

    private val combiningMarks = Regex("\\p{M}+")

    fun indexLetter(title: String): Char {
        val first = normalized(title).firstOrNull { it in 'a'..'z' || it in '0'..'9' }
        return when {
            first == null -> '#'
            first in 'a'..'z' -> first.uppercaseChar()
            else -> '#'
        }
    }

    /** Case- and accent-insensitive sort key used for both sections and row order. */
    fun sortKey(title: String): String = normalized(title)

    fun sections(items: List<VaultItem>): List<VaultAlphabetSection> {
        if (items.isEmpty()) return emptyList()
        val grouped = items
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { sortKey(it.title) })
            .groupBy { indexLetter(it.title) }
        return letters.mapNotNull { letter ->
            grouped[letter]?.let { VaultAlphabetSection(letter, it) }
        }
    }

    fun availableLetters(items: List<VaultItem>): Set<Char> =
        items.mapTo(linkedSetOf()) { indexLetter(it.title) }

    private fun normalized(value: String): String =
        Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
            .replace(combiningMarks, "")
            .lowercase(Locale.ROOT)
}
