package acme.mousechording

import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.event.EditorMouseEvent
import com.intellij.openapi.editor.event.EditorMouseMotionListener
import com.intellij.openapi.editor.markup.HighlighterLayer
import com.intellij.openapi.editor.markup.HighlighterTargetArea
import com.intellij.openapi.editor.markup.RangeHighlighter
import com.intellij.openapi.editor.markup.TextAttributes
import com.intellij.ui.JBColor
import java.awt.event.FocusAdapter
import java.awt.event.FocusEvent

/** A temporary selection independent of the editor's primary selection. */
internal class AcmeSweep(
    private val editor: Editor,
    val button: MouseButton,
    val anchor: Int,
    private val cancel: () -> Unit
) : FocusAdapter(), EditorMouseMotionListener {
    private val stamp = editor.document.modificationStamp
    private var highlight: RangeHighlighter? = null
    private var lastOffset = anchor
    private var moved = false
    private val attributes = TextAttributes().apply {
        backgroundColor = if (button == MouseButton.MIDDLE) {
            JBColor(0xFFB9AA, 0x853F38)
        } else {
            JBColor(0xA7DBFF, 0x245880)
        }
    }

    init {
        editor.addEditorMouseMotionListener(this)
        editor.contentComponent.addFocusListener(this)
    }

    override fun focusLost(event: FocusEvent) = cancel()

    override fun mouseDragged(event: EditorMouseEvent) {
        event.consume()
        if (editor.document.modificationStamp != stamp) return cancel()
        val offset = event.offset
        if (offset == lastOffset) return
        lastOffset = offset
        moved = true
        highlight?.dispose()
        highlight = if (offset == anchor) null else editor.markupModel.addRangeHighlighter(
            minOf(anchor, offset), maxOf(anchor, offset), HighlighterLayer.SELECTION + 1,
            attributes, HighlighterTargetArea.EXACT_RANGE
        )
    }

    // null cancels, an empty range is a click, a nonempty range is a sweep.
    fun finish(offset: Int): IntRange? {
        dispose()
        if (editor.document.modificationStamp != stamp || (moved && offset == anchor)) return null
        return minOf(anchor, offset) until maxOf(anchor, offset)
    }

    fun dispose() {
        highlight?.dispose()
        editor.removeEditorMouseMotionListener(this)
        editor.contentComponent.removeFocusListener(this)
    }
}
