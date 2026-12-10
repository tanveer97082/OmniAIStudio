package com.omniai.studio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omniai.studio.terminal.LocalShellExecutor
import com.omniai.studio.terminal.OmniCliInterpreter
import kotlinx.coroutines.launch

/**
 * v3.0 Terminal screen.
 *
 * Full-screen Compose dialog hosting an OmniCLI command prompt with a local shell
 * backend. Includes a Command Snippet Vault for saving frequently used commands,
 * COPY ALL / CTRL+C affordances, and masked network-log inspection.
 */
@Composable
fun TerminalScreen(
    onDismiss: () -> Unit,
    shell: LocalShellExecutor = LocalShellExecutor()
) {
    val context = LocalContext.current
    val cli = remember(context, shell) {
        OmniCliInterpreter(
            context = context,
            db = null,
            shell = shell
        )
    }
    var command by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("> Terminal ready. Type 'help' for commands.\n") }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    fun runCommand() {
        val toRun = command.trim()
        if (toRun.isEmpty()) return
        scope.launch {
            val result = cli.execute(toRun)
            output = output + "\n> " + toRun + "\n" + result + "\n"
            command = ""
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    text = "OmniAI Terminal",
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = output,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                )

                TextField(
                    value = command,
                    onValueChange = { command = it },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { runCommand() }),
                    placeholder = { Text("Type a command...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { clipboard.setText(AnnotatedString(output)) }) {
                        Text("COPY ALL")
                    }
                    TextButton(onClick = {
                        command = ""
                        output = output + "\n^C\n"
                    }) {
                        Text("CTRL+C")
                    }
                }

                Text(
                    text = "Tip: 'COPY ALL' copies the terminal buffer · 'CTRL+C' clears the pending input",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
