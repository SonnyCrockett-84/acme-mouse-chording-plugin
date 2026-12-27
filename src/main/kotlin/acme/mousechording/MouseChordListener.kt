package acme.mousechording

import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.event.EditorMouseEvent
import com.intellij.openapi.editor.event.EditorMouseListener
import com.intellij.openapi.ide.CopyPasteManager
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.event.MouseEvent

class MouseChordListener : EditorMouseListener {

    private val log = Logger.getInstance(MouseChordListener::class.java)

    private val state = MouseChordState()

    override fun mousePressed(event: EditorMouseEvent) {
        val button = mouseButton(event.mouseEvent) ?: return

        val chord = state.press(button) ?: return

        event.consume()

        val editor = event.editor

        when (chord) {
            MouseChord.CUT -> cut(editor)
            MouseChord.PASTE -> paste(editor)
        }



        log.info("Mouse chord: $chord")
    }

    private fun cut(editor: Editor) {
        val project = editor.project ?: return
        val document = editor.document
        val selectionModel = editor.selectionModel
        val selection = editor.selectionModel.selectedText ?: return

        val start = selectionModel.selectionStart
        val end = selectionModel.selectionEnd

        val clipboard = CopyPasteManager.getInstance()

        clipboard.setContents(StringSelection(selection))


        WriteCommandAction.runWriteCommandAction(project) {
            document.deleteString(start, end)
        }
    }

    private fun paste(editor: Editor) {
        val project = editor.project ?: return
        val document = editor.document
        val selectionModel = editor.selectionModel

        val clipboard = CopyPasteManager.getInstance()
        val text = clipboard.getContents<String>(DataFlavor.stringFlavor) ?: return

        val caretModel = editor.caretModel
        val start = selectionModel.selectionStart
        val end = selectionModel.selectionEnd
        val newOffset = start + text.length

        WriteCommandAction.runWriteCommandAction(project) {
            document.replaceString(start, end, text)

            caretModel.moveToOffset(newOffset)
            selectionModel.removeSelection()
        }
    }

    override fun mouseReleased(event: EditorMouseEvent) {
        val button = mouseButton(event.mouseEvent) ?: return

        state.release(button)

        log.info("Mouse released: ${state.current()}")
    }

    private fun mouseButton(event: MouseEvent): MouseButton? {
        return when (event.button) {
            MouseEvent.BUTTON1 -> MouseButton.LEFT
            MouseEvent.BUTTON2 -> MouseButton.MIDDLE
            MouseEvent.BUTTON3 -> MouseButton.RIGHT
            else -> null
        }
    }
}