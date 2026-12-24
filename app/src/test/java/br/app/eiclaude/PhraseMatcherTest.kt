package br.app.eiclaude

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhraseMatcherTest {
    /** Uma fala começando em [at], com meio segundo por palavra. */
    private fun say(text: String, at: Double = 0.0) =
        text.split(" ").filter { it.isNotEmpty() }.mapIndexed { i, w -> Word(w, at + i * 0.5, at + (i + 1) * 0.5) }

    private fun match(text: String) = PhraseMatcher().onUtterance(say(text), 5.0)

    @Test fun `aceita a frase e as formas como o modelo a ouve`() {
        listOf("ei claude", "e claude", "e code", "eclode", "eclodir", "e eclode", "ai claude", "aí claude")
            .forEach { assertTrue(it, match(it)) }
    }

    @Test fun `recusa nomes parecidos e a frase dentro de outra fala`() {
        listOf("", "ei", "claude", "code", "o claude", "ei cláudio", "ei cláudia", "claro", "que ei claude", "e code você pode")
            .forEach { assertFalse(it, match(it)) }
    }

    @Test fun `claudio so ativa quando o usuario liga a opcao`() {
        listOf("cláudio", "ei cláudio").forEach {
            assertFalse(it, match(it))
            assertTrue(it, PhraseMatcher(acceptClaudio = true).onUtterance(say(it), 5.0))
        }
        assertFalse(PhraseMatcher(acceptClaudio = true).onUtterance(say("cláudia"), 5.0))
    }

    @Test fun `so vale depois de uma pausa`() {
        val matcher = PhraseMatcher()
        assertFalse(matcher.onUtterance(say("hoje"), 5.0))
        assertFalse(matcher.onUtterance(say("e code", at = 1.1), 5.0))
        assertTrue(matcher.onUtterance(say("e code", at = 3.2), 5.0))
        assertFalse(matcher.onUtterance(emptyList(), 6.0)) // alguém falou algo desconhecido
        assertFalse(matcher.onUtterance(say("e code", at = 6.2), 7.7))
        matcher.reset()
        assertTrue(matcher.onUtterance(say("ei claude"), 5.0))
    }
}
