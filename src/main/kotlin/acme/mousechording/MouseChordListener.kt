package acme.mousechording

import com.intellij.openapi.command.CommandProcessor
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.command.undo.UndoManager
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.ScrollType
import com.intellij.openapi.editor.event.EditorMouseEvent
import com.intellij.openapi.editor.event.EditorMouseEventArea
import com.intellij.openapi.editor.event.EditorMouseListener
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.TextEditor
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.util.Key
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.event.MouseEvent
import java.util.UUID

class MouseChordListener : EditorMouseListener {

    private data class LastEdit(val stamp: Long, val undoTime: Long, val action: MouseChord)
    private val lastEdit = Key.create<LastEdit>("acme.lastEdit")
    private val chordState = Key.create<MouseChordState>("acme.chordState")
    private val pendingSweep = Key.create<AcmeSweep>("acme.sweep")

    private fun cancelSweep(editor: Editor) {
        val sweep = editor.getUserData(pendingSweep) ?: return
        editor.putUserData(pendingSweep, null)
        sweep.dispose()
        editor.getUserData(chordState)?.release(sweep.button)
    }

    override fun mousePressed(event: EditorMouseEvent) {
        val button = mouseButton(event.mouseEvent) ?: return
        val editor = event.editor
        cancelSweep(editor)
        if (event.area != EditorMouseEventArea.EDITING_AREA) return

        if (button == MouseButton.RIGHT && event.mouseEvent.isShiftDown) {
            return
        }

        val state = editor.getUserData(chordState) ?: MouseChordState().also {
            editor.putUserData(chordState, it)
        }
        if (button == MouseButton.LEFT) {
            state.clear()
            editor.putUserData(lastEdit, null)
        }
        if (button in state.current()) {
            event.consume()
            return
        }
        val chord = state.press(button)
        if (chord == null) {
            if (button != MouseButton.LEFT) {
                event.consume()
                editor.putUserData(pendingSweep, AcmeSweep(editor, button, event.offset) {
                    cancelSweep(editor)
                })
            }
            return
        }

        event.consume()

        val success = when (chord) {
            MouseChord.CUT -> cut(editor)
            MouseChord.PASTE -> paste(editor)
            MouseChord.SNARF -> undoLastChord(editor, MouseChord.CUT)
            MouseChord.UNDO_PASTE -> undoLastChord(editor, MouseChord.PASTE)
        }

        if (success) {
            state.chordExecuted(chord)
        }
    }

    private fun cut(editor: Editor): Boolean {
        if (editor.project == null || editor.isViewer || !editor.document.isWritable) return false
        val document = editor.document
        val selectionModel = editor.selectionModel
        val selection = selectionModel.selectedText ?: return false

        val start = selectionModel.selectionStart
        val end = selectionModel.selectionEnd

        val clipboard = CopyPasteManager.getInstance()

        clipboard.setContents(StringSelection(selection))

        return edit(editor, MouseChord.CUT) {
            document.deleteString(start, end)
        }
    }

    private fun paste(editor: Editor): Boolean {
        if (editor.isViewer || !editor.document.isWritable) return false
        val document = editor.document
        val selectionModel = editor.selectionModel

        val clipboard = CopyPasteManager.getInstance()
        val text = clipboard.getContents<String>(DataFlavor.stringFlavor) ?: return false

        val caretModel = editor.caretModel
        val start = selectionModel.selectionStart
        val end = selectionModel.selectionEnd
        val newOffset = start + text.length

        return edit(editor, MouseChord.PASTE) {
            document.replaceString(start, end, text)

            caretModel.moveToOffset(newOffset)
            selectionModel.removeSelection()
        }
    }

    private fun activeFile(editor: Editor): TextEditor? {
        val project = editor.project ?: return null
        return FileEditorManager.getInstance(project).selectedEditors
            .filterIsInstance<TextEditor>().firstOrNull { it.editor === editor }
    }

    private fun edit(editor: Editor, action: MouseChord, change: Runnable): Boolean {
        val project = editor.project ?: return false
        val document = editor.document
        val manager = UndoManager.getInstance(project)
        val processor = CommandProcessor.getInstance()
        val file = activeFile(editor)?.takeIf {
            processor.currentCommand == null && !processor.isUndoTransparentActionInProgress &&
                !manager.isUndoOrRedoInProgress
        }
        val before = file?.let { manager.getNextUndoNanoTime(it) }
        val stamp = document.modificationStamp
        // A fresh group keeps consecutive pastes in separate undo steps.
        WriteCommandAction.runWriteCommandAction(project, "Acme $action", UUID.randomUUID().toString(), change)
        if (stamp == document.modificationStamp) return false
        editor.putUserData(lastEdit, null)
        if (file != null && manager.isUndoAvailable(file)) {
            val after = manager.getNextUndoNanoTime(file)
            if (after != -1L && after != before) {
                editor.putUserData(lastEdit, LastEdit(document.modificationStamp, after, action))
            }
        }
        return true
    }

    private fun wordRange(text: CharSequence, offset: Int): IntRange? {
        if (text.getOrNull(offset)?.let(::isWordChar) != true) return null
        var start = offset
        while (start > 0 && isWordChar(text[start - 1])) {
            start--
        }
        var end = offset
        while (end < text.length && isWordChar(text[end])) {
            end++
        }
        return start until end
    }

    private fun look(editor: Editor, offset: Int, swept: IntRange) {
        val selectionModel = editor.selectionModel
        val text = editor.document.charsSequence
        val range = if (swept.isEmpty()) wordRange(text, offset) ?: return else swept
        val word = text.substring(range)
        val searchStart = if (swept.isEmpty() && selectionModel.selectedText == word) {
            selectionModel.selectionEnd
        } else {
            range.last + 1
        }
        selectNext(editor, word, searchStart)
    }

    private fun selectNext(editor: Editor, word: String, searchStart: Int) {
        val text = editor.document.charsSequence
        var nextOccurrence = text.indexOf(word, searchStart)
        if (nextOccurrence == -1) {
            nextOccurrence = text.indexOf(word)
        }

        if (nextOccurrence >= 0) {
            editor.selectionModel.setSelection(nextOccurrence, nextOccurrence + word.length)
            editor.scrollingModel.scrollTo(editor.offsetToLogicalPosition(nextOccurrence), ScrollType.MAKE_VISIBLE)
        }
    }

    private fun execute(editor: Editor, offset: Int, swept: IntRange) {
        val selection = editor.selectionModel
        val text = editor.document.charsSequence
        val selected = selection.selectionStart until selection.selectionEnd
        val range = when {
            !swept.isEmpty() -> swept
            offset in selected -> selected
            else -> wordRange(text, offset) ?: return
        }
        val command = text.substring(range)
        if (command.startsWith("Look ")) {
            val query = command.removePrefix("Look ").trim()
            if (query.isNotEmpty()) selectNext(editor, query, range.last + 1)
            return
        }
        TerminalCommand.confirmAndRun(editor.project ?: return, command)
    }

    private fun undoLastChord(editor: Editor, expected: MouseChord): Boolean {
        val edit = editor.getUserData(lastEdit) ?: return false
        editor.putUserData(lastEdit, null)
        val project = editor.project ?: return false
        val file = activeFile(editor) ?: return false
        val document = editor.document
        if (edit.action != expected || edit.stamp != document.modificationStamp) return false
        val manager = UndoManager.getInstance(project)
        if (CommandProcessor.getInstance().currentCommand != null || manager.isUndoOrRedoInProgress ||
            !manager.isUndoAvailable(file) || manager.getNextUndoNanoTime(file) != edit.undoTime ||
            manager.isNextUndoAskConfirmation(file)) return false
        manager.undo(file)
        return document.modificationStamp != edit.stamp
    }

    override fun mouseReleased(event: EditorMouseEvent) {
        val button = mouseButton(event.mouseEvent) ?: return

        val editor = event.editor
        val state = editor.getUserData(chordState) ?: return
        if (button !in state.current()) return
        state.release(button)
        if (button == MouseButton.LEFT) {
            editor.putUserData(lastEdit, null)
            return
        }
        event.consume()
        val sweep = editor.getUserData(pendingSweep) ?: return
        if (sweep.button != button) return
        editor.putUserData(pendingSweep, null)
        val range = sweep.finish(event.offset) ?: return
        when (button) {
            MouseButton.MIDDLE -> execute(editor, sweep.anchor, range)
            MouseButton.RIGHT -> look(editor, sweep.anchor, range)
            MouseButton.LEFT -> return
        }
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
