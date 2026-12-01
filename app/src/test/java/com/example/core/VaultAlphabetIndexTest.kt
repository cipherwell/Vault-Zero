package com.example.core

import com.example.model.LoginPayload
import com.example.model.VaultItem
import com.example.model.VaultType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultAlphabetIndexTest {

    private fun item(title: String) = VaultItem(
        id = title,
        title = title,
        type = VaultType.LOGIN,
        payload = LoginPayload(username = "", password = "x", url = ""),
    )

    @Test
    fun `letters are A through Z plus hash`() {
        assertEquals(27, VaultAlphabetIndex.letters.size)
        assertEquals('A', VaultAlphabetIndex.letters.first())
        assertEquals('#', VaultAlphabetIndex.letters.last())
    }

    @Test
    fun `indexing strips diacritics and ignores case`() {
        assertEquals('A', VaultAlphabetIndex.indexLetter("árbol"))
        assertEquals('N', VaultAlphabetIndex.indexLetter("ÑANDÚ"))
        assertEquals('U', VaultAlphabetIndex.indexLetter("über"))
        assertEquals('E', VaultAlphabetIndex.indexLetter("Écija"))
    }

    @Test
    fun `leading punctuation is skipped when a title has a letter`() {
        assertEquals('W', VaultAlphabetIndex.indexLetter("[Work] Email"))
        assertEquals('G', VaultAlphabetIndex.indexLetter("-- GitHub"))
    }

    @Test
    fun `digits punctuation and blank titles fall into hash`() {
        assertEquals('#', VaultAlphabetIndex.indexLetter("123 Bank"))
        assertEquals('#', VaultAlphabetIndex.indexLetter("!@#"))
        assertEquals('#', VaultAlphabetIndex.indexLetter("   "))
    }

    @Test
    fun `sections are title-sorted and hash is last`() {
        val sections = VaultAlphabetIndex.sections(
            listOf(
                item("123 Bank"),
                item("Zebra"),
                item("árbol"),
                item("Beta"),
                item("Ñandú"),
            )
        )
        assertEquals(listOf('A', 'B', 'N', 'Z', '#'), sections.map { it.letter })
        assertEquals(listOf("árbol"), sections.first().items.map { it.title })
        assertEquals(listOf("123 Bank"), sections.last().items.map { it.title })
    }

    @Test
    fun `section items keep accent-insensitive title order`() {
        val sections = VaultAlphabetIndex.sections(
            listOf(item("Ámbar"), item("Alfa"), item("Aurora"), item("azul"))
        )
        assertEquals(1, sections.size)
        assertEquals(listOf("Alfa", "Ámbar", "Aurora", "azul"), sections.single().items.map { it.title })
    }

    @Test
    fun `available letters reflect titles and include hash`() {
        val available = VaultAlphabetIndex.availableLetters(
            listOf(item("GitHub"), item("1Password"), item("Ñandú"))
        )
        assertEquals(setOf('G', 'N', '#'), available)
        assertTrue(available.contains('#'))
    }
}
