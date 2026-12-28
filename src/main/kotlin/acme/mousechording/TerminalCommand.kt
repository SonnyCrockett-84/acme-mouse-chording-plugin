package acme.mousechording

import com.intellij.openapi.progress.ProcessCanceledException
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.ui.Messages
import com.intellij.ui.components.JBScrollPane
import org.jetbrains.plugins.terminal.TerminalToolWindowManager
import java.awt.Font
import javax.swing.JComponent
import javax.swing.JTextArea

internal object TerminalCommand {
    fun isSingleLine(command: String): Boolean =
        command.isNotBlank() && command.none {
            it.isISOControl() || it.category == CharCategory.FORMAT ||
                it == '\u2028' || it == '\u2029'
        }

    fun confirmAndRun(project: Project, command: String) {
        if (project.isDisposed || command.isBlank()) return
        if (!isSingleLine(command)) {
            Messages.showWarningDialog(project, "Select one line without tabs or control characters.", "Acme Execute")
            return
        }
        val directory = project.basePath ?: run {
            Messages.showWarningDialog(project, "Open a project with a working directory first.", "Acme Execute")
            return
        }
        if (!ConfirmCommand(project, directory, command).showAndGet() || project.isDisposed) return
        try {
            val terminal = TerminalToolWindowManager.getInstance(project)
                .createShellWidget(directory, "Acme", true, true)
            terminal.sendCommandToExecute(command)
        } catch (e: ProcessCanceledException) {
            throw e
        } catch (e: Exception) {
            Messages.showErrorDialog(project, "Could not send the command. Check the Terminal settings and the Acme tab.", "Acme Execute")
        }
    }

    private class ConfirmCommand(project: Project, val directory: String, val command: String) :
        DialogWrapper(project) {
        init {
            title = "Acme Execute"
            setOKButtonText("Run in Terminal")
            init()
            rootPane.defaultButton = getButton(cancelAction)
        }

        override fun getPreferredFocusedComponent(): JComponent? = getButton(cancelAction)

        override fun createCenterPanel(): JComponent = JBScrollPane(
            JTextArea("Working directory:\n$directory\n\nShell command:\n$command", 9, 64).apply {
                isEditable = false
                lineWrap = true
                font = Font(Font.MONOSPACED, Font.PLAIN, font.size)
                caretPosition = 0
            }
        )
    }
}
