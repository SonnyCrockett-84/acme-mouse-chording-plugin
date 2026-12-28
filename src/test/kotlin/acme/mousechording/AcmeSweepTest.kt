package acme.mousechording

import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.event.EditorMouseEvent
import com.intellij.openapi.editor.event.EditorMouseEventArea
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.awt.event.MouseEvent

class AcmeSweepTest : BasePlatformTestCase() {
    private val listener = MouseChordListener()
    private val editor get() = myFixture.editor
    private val selection get() = editor.selectionModel
    private val highlights get() = editor.markupModel.allHighlighters

    private fun input(id: Int, button: Int, offset: Int, shift: Boolean = false): MouseEvent {
        val point = editor.offsetToXY(offset)
        val mask = if (id == MouseEvent.MOUSE_RELEASED) 0 else MouseEvent.getMaskForButton(button)
        return MouseEvent(editor.contentComponent, id, 0, mask or (if (shift) MouseEvent.SHIFT_DOWN_MASK else 0),
            point.x, point.y, 1, false, if (id == MouseEvent.MOUSE_DRAGGED) 0 else button)
    }

    private fun at(mouse: MouseEvent, offset: Int) = EditorMouseEvent(
        editor, mouse, EditorMouseEventArea.EDITING_AREA, offset, editor.offsetToLogicalPosition(offset),
        editor.offsetToVisualPosition(offset), true, null, null, null
    )

    private fun press(button: Int, offset: Int, shift: Boolean = false): EditorMouseEvent {
        val mouse = input(MouseEvent.MOUSE_PRESSED, button, offset, shift)
        return at(mouse, offset).also(listener::mousePressed)
    }

    private fun drag(button: Int, offset: Int) {
        val mouse = input(MouseEvent.MOUSE_DRAGGED, button, offset)
        editor.contentComponent.mouseMotionListeners.forEach { it.mouseDragged(mouse) }
        assertTrue(mouse.isConsumed)
    }

    private fun release(button: Int, offset: Int, shift: Boolean = false): EditorMouseEvent {
        val mouse = input(MouseEvent.MOUSE_RELEASED, button, offset, shift)
        return at(mouse, offset).also(listener::mouseReleased)
    }

    fun testRightSweepSearchesLiteralPhraseOnRelease() {
        myFixture.configureByText("s.txt", "a + b <selection>keep</selection> a + b")
        val count = highlights.size
        press(3, 0)
        drag(3, 5)
        assertEquals("keep", selection.selectedText)
        assertTrue(highlights.any { it.startOffset == 0 && it.endOffset == 5 })
        release(3, 5)
        assertEquals("a + b", selection.selectedText)
        assertEquals(11, selection.selectionStart)
        assertEquals(count, highlights.size)
    }

    fun testBackwardMiddleSweepExecutesInternalLook() {
        myFixture.configureByText("s.txt", "Look red fox <selection>keep</selection> red fox")
        press(2, 12)
        drag(2, 0)
        assertEquals("keep", selection.selectedText)
        release(2, 0)
        assertEquals("red fox", selection.selectedText)
        assertEquals(18, selection.selectionStart)
    }

    fun testRightClickStillCyclesOnRelease() {
        myFixture.configureByText("s.txt", "abc abc abc")
        press(3, 1)
        assertFalse(selection.hasSelection())
        release(3, 1)
        assertEquals(4, selection.selectionStart)
        press(3, 1)
        release(3, 1)
        assertEquals(8, selection.selectionStart)
    }

    fun testMiddleClickUsesPreviousSelection() {
        myFixture.configureByText("s.txt", "<selection>Look abc</selection> abc")
        press(2, 2)
        release(2, 2)
        assertEquals(9, selection.selectionStart)
    }

    fun testShiftRightStaysAvailable() {
        myFixture.configureByText("s.txt", "abc abc")
        assertFalse(press(3, 1, true).isConsumed)
        assertFalse(release(3, 1, true).isConsumed)
    }

    fun testReturningToAnchorCancels() {
        myFixture.configureByText("s.txt", "abc abc")
        press(3, 0)
        drag(3, 3)
        drag(3, 0)
        release(3, 0)
        assertFalse(selection.hasSelection())
    }

    fun testChangedDocumentCancelsSweep() {
        myFixture.configureByText("s.txt", "abc abc")
        press(3, 0)
        drag(3, 3)
        WriteCommandAction.runWriteCommandAction(project) { editor.document.insertString(7, "!") }
        release(3, 3)
        assertFalse(selection.hasSelection())
    }
}
