package acme.mousechording

import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.command.undo.BasicUndoableAction
import com.intellij.openapi.command.undo.UndoManager
import com.intellij.openapi.editor.event.EditorMouseEvent
import com.intellij.openapi.editor.event.EditorMouseEventArea
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.event.MouseEvent

class ChordUndoTest : BasePlatformTestCase() {
    private val listener = MouseChordListener()
    private val editor get() = myFixture.editor
    private val clipboard get() = CopyPasteManager.getInstance()

    private fun button(number: Int, pressed: Boolean) {
        val id = if (pressed) MouseEvent.MOUSE_PRESSED else MouseEvent.MOUSE_RELEASED
        val event = MouseEvent(editor.contentComponent, id, 0, 0, 0, 0, 1, false, number)
        val input = EditorMouseEvent(editor, event, EditorMouseEventArea.EDITING_AREA)
        if (pressed) listener.mousePressed(input) else listener.mouseReleased(input)
    }

    private fun click(number: Int) {
        button(number, true)
        button(number, false)
    }

    private fun begin() {
        myFixture.configureByText("sample.txt", "a<selection>bc</selection>d")
        clipboard.setContents(StringSelection("X"))
        button(1, true)
    }

    fun testSnarf() {
        begin()
        click(2)
        assertEquals("ad", editor.document.text)
        click(3)
        assertEquals("abcd", editor.document.text)
        assertEquals("bc", clipboard.getContents<String>(DataFlavor.stringFlavor))
    }

    fun testUndoReplacement() {
        begin()
        click(3)
        assertEquals("aXd", editor.document.text)
        click(2)
        assertEquals("abcd", editor.document.text)
        assertEquals("X", clipboard.getContents<String>(DataFlavor.stringFlavor))
    }

    fun testOnlyLastPaste() {
        begin()
        click(3)
        click(3)
        assertEquals("aXXd", editor.document.text)
        click(2)
        assertEquals("aXd", editor.document.text)
    }

    fun testForeignEditIsLeftAlone() {
        begin()
        click(3)
        WriteCommandAction.runWriteCommandAction(project) { editor.document.insertString(0, "!") }
        click(2)
        assertEquals("!aXd", editor.document.text)
    }

    fun testReleaseEndsGesture() {
        begin()
        click(3)
        button(1, false)
        button(1, true)
        click(2)
        assertEquals("aXd", editor.document.text)
    }

    fun testForeignUndoEntryWithSameNameAndUnchangedText() {
        begin()
        click(3)
        val stamp = editor.document.modificationStamp
        var undone = false
        val other = object : BasicUndoableAction(editor.document) {
            override fun undo() { undone = true }
            override fun redo() { undone = false }
        }
        WriteCommandAction.runWriteCommandAction(project, "Acme PASTE", "other", {
            UndoManager.getInstance(project).undoableActionPerformed(other)
        })
        assertEquals(stamp, editor.document.modificationStamp)
        click(2)
        assertFalse(undone)
        assertEquals("aXd", editor.document.text)
    }
}
