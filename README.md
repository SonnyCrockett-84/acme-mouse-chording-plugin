# Acme Mouse Chording

Cut, paste, search and run commands from the IntelliJ IDEA editor with Acme-inspired mouse gestures.

## Using the mouse

Press **left first** in an editable project file. Keep it down and press a second button.

| Hold | Press | Result |
| --- | --- | --- |
| Left | Middle (wheel click) | **Cut** the selection to the clipboard. With no selection, the clipboard stays unchanged. |
| Left | Right | **Paste** plain text at the caret or replace the selection. The caret moves to the end of the inserted text. |

Release the second button before pressing it again. Release the left button to finish.

While still holding left, click the opposite button to reverse the last edit in the same editor:

- **Middle then right (Snarf)** restores the cut text and keeps it on the clipboard.
- **Right then middle** reverses only the last paste, including any text it replaced.

This requires the original edit to remain at the top of the active editor's undo history. If another edit intervenes, release left and start a new gesture.

**Try it:** Copy `abc`, then hold left at an insertion point and click right twice. You should see `abcabc`. Use the editor's Undo command to step back through your edits.

## Look and Execute

Release the left button before using these gestures.

- **Drag with right** to highlight a literal phrase in blue. Release to find the next match, including spaces and punctuation.
- **Drag with middle** to highlight a command in red. Release to run an internal command such as `Look red fox` or review a shell command such as `git status` before running it.

Drag in either direction. The temporary highlight leaves the original selection intact until a search selects a match. To cancel, drag back to the starting point before releasing.

- **Right-click** a word to find its next occurrence. Click again in the same place to continue. Search wraps at the end of the document.
- **Shift + right-click** opens the editor context menu.
- **Middle-click** inside an existing selection to use the selected text. Outside a selection, only the word under the pointer is used. A word consists of letters, digits and underscores.

Select `Look Hello` and middle-click inside it to search for `Hello` without opening a terminal.

For a shell command, select the entire line of text, for example `git status`, without the line break. Middle-click inside it and review the command and working directory. Choose **Run in Terminal** to send it to a new Acme tab in the project directory. Cancel is the default.

Only approve commands you understand. The configured shell interprets the entire line, including pipes and command separators. Commands may appear in shell history. Tabs, line breaks and control characters are rejected.

## Scope

- Use a mouse or input device that sends simultaneous button presses. The bindings are fixed.
- Enable the bundled Terminal plugin before installing Acme Mouse Chording.
- Paste needs a text representation on the clipboard. The plugin does not paste images or preserve rich formatting.
- Use one caret in an editable document. Multi-caret editing and read-only files are untested.

## Install from a ZIP

The build targets IntelliJ IDEA 2025.3.6.1 (platform branch 253). Compatibility with other IDE versions has not been verified.

1. Get the plugin ZIP from [Releases](https://github.com/SonnyCrockett-84/acme-mouse-chording-plugin/releases) if available, or build it below. GitHub's source archive is not installable.
2. Open **Settings → Plugins**, click the gear icon and choose **Install Plugin from Disk…**.
3. Select the plugin ZIP without extracting it. Restart the IDE if prompted.

## Build and try locally

With a JDK configured, run the Gradle wrapper from the repository root. The first build downloads the platform and dependencies.

| Task | Windows PowerShell | macOS / Linux |
| --- | --- | --- |
| Launch a sandbox IDE | `.\gradlew.bat runIde` | `sh gradlew runIde` |
| Build the installable ZIP | `.\gradlew.bat buildPlugin` | `sh gradlew buildPlugin` |

Find the ZIP in `build/distributions/`. The plugin ID is `com.acme.mousechording`.

## Clipboard and logging

Cut replaces the clipboard with the selected text. Paste reads text from the clipboard. The plugin does not log clipboard contents or commands.

## Feedback

[Report a problem](https://github.com/SonnyCrockett-84/acme-mouse-chording-plugin/issues) with your IDE build, operating system, mouse or trackpad model, and the order in which you pressed and released the buttons. Use sample text in place of private code.

See the [changelog](CHANGELOG.md) for changes.
