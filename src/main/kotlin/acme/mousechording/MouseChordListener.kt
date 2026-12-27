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

        if (button == MouseButton.RIGHT && event.mouseEvent.isShiftDown) {
            return
        }

        val chord = state.press(button)
        val editor = event.editor

        if (chord == null) {
            if (button == MouseButton.RIGHT) {
                event.consume()
                val offset = event.offset
                look(editor, offset)
            }
            return
        }

        event.consume()

        when (chord) {
            MouseChord.CUT -> cut(editor)
            MouseChord.PASTE -> paste(editor)
        }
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

    private fun look(editor: Editor, offset: Int) {
        val selectionModel = editor.selectionModel
        val document = editor.document
        val text = document.text
        val character = text.getOrNull(offset) ?: return
        if (!isWordChar(character)) return
        var start = offset
        while (start > 0 && isWordChar(text[start - 1])) {
            start--
        }
        var end = offset
        while (end < text.length && isWordChar(text[end])) {
            end++
        }
        val word = text.substring(start, end)
        val searchStart = if (selectionModel.selectedText == word) {
            selectionModel.selectionEnd
        } else {
            end
        }
        var nextOccurrence = text.indexOf(word, searchStart)
        if (nextOccurrence == -1) {
            nextOccurrence = text.indexOf(word)
        }

        selectionModel.setSelection(nextOccurrence, nextOccurrence + word.length)
    }

    override fun mouseReleased(event: EditorMouseEvent) {
        val button = mouseButton(event.mouseEvent) ?: return

        state.release(button)

        if (button == MouseButton.RIGHT && !event.mouseEvent.isShiftDown) {
            event.consume()
        }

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

    private fun isWordChar(char: Char): Boolean {
        return char.isLetterOrDigit() || char == '_'
    }
}
