package acme.mousechording

enum class MouseButton {
    LEFT,
    MIDDLE,
    RIGHT
}

enum class MouseChord {
    CUT,
    PASTE
}

class MouseChordState {

    private val pressedButtons = mutableSetOf<MouseButton>()

    fun press(button: MouseButton): MouseChord? {
        val added = pressedButtons.add(button)
        if (!added) return null
        if (MouseButton.LEFT !in pressedButtons) return null
        return when (button) {
            MouseButton.MIDDLE -> MouseChord.CUT
            MouseButton.RIGHT -> MouseChord.PASTE
            else -> null
        }
    }

    fun release(button: MouseButton) {
        pressedButtons.remove(button)
    }

    fun current(): Set<MouseButton> {
        return pressedButtons.toSet()
    }

    fun clear() {
        pressedButtons.clear()
    }
}