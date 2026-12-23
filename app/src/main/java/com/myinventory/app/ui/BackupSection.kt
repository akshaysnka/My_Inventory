package com.myinventory.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.myinventory.app.domain.backupFileName
import com.myinventory.app.domain.markdownFileName
import com.myinventory.app.ui.theme.Palette
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val STAMP = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")

/** Export / import a JSON backup, and get the list as Markdown for AI tools. */
@Composable
fun BackupSection(
    busy: Boolean,
    today: LocalDate,
    itemCount: Int,
    reminderCount: Int,
    pendingImport: ImportPreview?,
    importError: String?,
    onExport: (Uri) -> Unit,
    onPickImport: (Uri) -> Unit,
    onConfirmImport: () -> Unit,
    onCancelImport: () -> Unit,
    onDismissError: () -> Unit,
    onShareMarkdown: () -> Unit,
    onSaveMarkdown: (Uri) -> Unit,
) {
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(onExport)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onPickImport)
    }
    val markdownLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
        uri?.let(onSaveMarkdown)
    }

    DataAction(
        "Export backup",
        "Save your list and reminders as a file. Do this before installing a new version.",
        "export_backup", enabled = !busy,
    ) { exportLauncher.launch(backupFileName(today)) }
    DataAction(
        "Import backup",
        "Load a backup file. It replaces your current list and reminders.",
        "import_backup", enabled = !busy,
    ) { importLauncher.launch(arrayOf("*/*")) }
    DataAction(
        "Share as Markdown",
        "Send the whole list to an AI tool, notes or chat.",
        "share_markdown", enabled = !busy, onClick = onShareMarkdown,
    )
    DataAction(
        "Save Markdown file",
        "Save the whole list as a .md file to upload anywhere.",
        "save_markdown", enabled = !busy,
    ) { markdownLauncher.launch(markdownFileName(today)) }

    pendingImport?.let { p ->
        AlertDialog(
            onDismissRequest = onCancelImport,
            containerColor = Palette.Surface,
            title = { Text("Replace your list?") },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    val from = buildString {
                        append(p.fileName ?: "This backup")
                        p.exportedAt?.let { append(" (exported ${it.format(STAMP)})") }
                    }
                    val has = if (p.items.isEmpty()) "has no items" else "has ${count(p.items.size, "item")}"
                    Text(
                        "$from $has and ${count(p.reminders.size, "reminder")}. " +
                            "Your current ${count(itemCount, "item")} and ${count(reminderCount, "reminder")} will be replaced.",
                        color = Palette.TextDim,
                        modifier = Modifier.testTag("import_summary"),
                    )
                    if (p.warnings.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text("Fixed while reading:", color = Palette.Amber, style = MaterialTheme.typography.bodyMedium)
                        p.warnings.take(6).forEach {
                            Text("• $it", color = Palette.TextDim, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (p.warnings.size > 6) {
                            Text("…and ${p.warnings.size - 6} more", color = Palette.TextFaint, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirmImport, modifier = Modifier.testTag("confirm_import")) {
                    Text("Replace", color = Palette.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelImport, modifier = Modifier.testTag("cancel_import")) {
                    Text("Cancel", color = Palette.TextDim)
                }
            },
        )
    }

    importError?.let { msg ->
        AlertDialog(
            onDismissRequest = onDismissError,
            containerColor = Palette.Surface,
            title = { Text("Couldn't import") },
            text = { Text(msg, color = Palette.TextDim, modifier = Modifier.testTag("import_error")) },
            confirmButton = { TextButton(onClick = onDismissError) { Text("OK", color = Palette.Text) } },
        )
    }
}

fun count(n: Int, noun: String) = "$n $noun${if (n == 1) "" else "s"}"

@Composable
private fun DataAction(title: String, subtitle: String, tag: String, enabled: Boolean, color: Color = Palette.Text, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).testTag(tag)
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = if (enabled) color else Palette.TextFaint)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Palette.TextFaint)
    }
}
