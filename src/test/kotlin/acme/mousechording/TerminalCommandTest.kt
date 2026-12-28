package acme.mousechording

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TerminalCommandTest {
    @Test fun acceptsSingleLineIncludingArguments() {
        assertTrue(TerminalCommand.isSingleLine("git status"))
        assertTrue(TerminalCommand.isSingleLine("echo \"Grüße Welt\""))
    }

    @Test fun rejectsEmptyInput() {
        assertFalse(TerminalCommand.isSingleLine(""))
        assertFalse(TerminalCommand.isSingleLine("   "))
    }

    @Test fun rejectsLineBreaksAndControlCharacters() {
        for (separator in listOf("\n", "\r", "\t", "\u001b", "\u2028", "\u2029", "\u202e")) {
            assertFalse(TerminalCommand.isSingleLine("first" + separator + "second"))
        }
    }
}
