package acme.mousechording

enum class MouseButton {
    LEFT,
    MIDDLE,
    RIGHT
}

enum class MouseChord {
    CUT,
    PASTE,
    SNARF,
    UNDO_PASTE
}

class MouseChordState {

    private val pressedButtons = mutableSetOf<MouseButton>()
    private var lastChord: MouseChord? = null

    fun press(button: MouseButton): MouseChord? {
        val added = pressedButtons.add(button)
        if (!added) return null
        if (MouseButton.LEFT !in pressedButtons) return null
        return when (button) {
            MouseButton.MIDDLE -> {
                if (lastChord == MouseChord.PASTE) {
                    MouseChord.UNDO_PASTE
                } else {
                    MouseChord.CUT
                }
            }
            MouseButton.RIGHT ->  {
                if (lastChord == MouseChord.CUT) {
                    MouseChord.SNARF
                } else {
                    MouseChord.PASTE
                }
            }
            else -> null
        }
    }

    fun release(button: MouseButton) {
        pressedButtons.remove(button)

        if (button == MouseButton.LEFT) {
            lastChord = null
        }
    }

    fun chordExecuted(chord: MouseChord) {
        lastChord = when (chord) {
            MouseChord.CUT -> MouseChord.CUT
            MouseChord.PASTE -> MouseChord.PASTE
            MouseChord.SNARF -> null
            MouseChord.UNDO_PASTE -> null
        }
    }

    fun current(): Set<MouseButton> {
        return pressedButtons.toSet()
    }

    fun clear() {
        pressedButtons.clear()
        lastChord = null
    }
}