# Acme Mouse Chording

Cut and paste in the IntelliJ IDEA editor while keeping your left mouse button down. Inspired by the Acme editor, the plugin treats a second button press as an editing command.

## Using the mouse

Press **left first** in an editable project file. Keep it down and press a second button.

| Hold | Press | Result |
| --- | --- | --- |
| Left | Middle (wheel click) | **Cut** the selection to the clipboard. With no selection, the clipboard stays unchanged. |
| Left | Right | **Paste** plain text at the caret or replace the selection. The caret moves to the end of the inserted text. |

Release the second button before pressing it again. Release the left button to finish.

**Try it:** Copy `abc`, then hold left at an insertion point and click right twice. You should see `abcabc`. Use the editor's Undo command to step back through your edits.

## Scope

- Use a mouse or input device that sends simultaneous button presses. The bindings are fixed.
- The plugin implements Cut and Paste. Acme's Execute and Look commands are outside its scope.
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

Cut replaces the clipboard with the selected text. Paste reads text from the clipboard. The plugin logs chord names and button states locally at INFO level. It does not log clipboard text or send it to a server.

## Feedback

[Report a problem](https://github.com/SonnyCrockett-84/acme-mouse-chording-plugin/issues) with your IDE build, operating system, mouse or trackpad model, and the order in which you pressed and released the buttons. Use sample text in place of private code.

See the [changelog](CHANGELOG.md) for changes.
