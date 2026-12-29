package com.myinventory.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.myinventory.app.domain.backupFileName
import com.myinventory.app.domain.markdownFileName
import com.myinventory.app.ui.theme.Palette
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val STAMP = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")

/** Backup, sharing, help and the actions that replace or delete the whole list. */
@Composable
fun SettingsScreen(
    bottomPadding: Dp,
    onBack: () -> Unit,
    onShowQuickStart: () -> Unit,
    onLoadSample: () -> Unit,
    onDeleteAllItems: () -> Unit,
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

    var confirmSample by remember { mutableStateOf(false) }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = bottomPadding + 24.dp).testTag("settings")) {
        Row(
            Modifier.statusBarsPadding().padding(start = 8.dp, top = 4.dp).heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClickLabel = "Back to Routine", onClick = onBack)
                .testTag("settings_back").padding(start = 8.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Palette.Text)
            Spacer(Modifier.width(8.dp))
            Text("Routine", style = MaterialTheme.typography.bodyLarge)
        }
        Text(
            "Settings",
            Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp).semantics { heading() },
            style = MaterialTheme.typography.headlineLarge,
        )

        SectionTitle("Backup")
        ActionRow(
            "Export backup", first = true, last = false, tag = "export_backup", enabled = !busy, chevron = true,
            subtitle = "Save your list and reminders as a file",
        ) { exportLauncher.launch(backupFileName(today)) }
        ActionRow(
            "Import backup", first = false, last = true, tag = "import_backup", enabled = !busy, chevron = true,
            subtitle = "Replaces your current list and reminders",
        ) { importLauncher.launch(arrayOf("*/*")) }
        GroupFooter("Your list lives only on this phone. Export a backup before reinstalling or switching phones.")

        SectionTitle("Share")
        ActionRow("Share as Markdown", first = true, last = false, tag = "share_markdown", enabled = !busy, onClick = onShareMarkdown)
        ActionRow("Save Markdown file", first = false, last = true, tag = "save_markdown", enabled = !busy) {
            markdownLauncher.launch(markdownFileName(today))
        }
        GroupFooter("The whole list as text, ready for notes, a chat or an AI tool.")

        SectionTitle("Help")
        ActionRow("Show the quick start guide", first = true, last = false, tag = "open_quick_start", onClick = onShowQuickStart)
        ActionRow("Load sample grocery list", first = false, last = true, tag = "reset") { confirmSample = true }
        GroupFooter("The sample has 44 common Indian groceries and replaces your list.")

        Spacer(Modifier.height(32.dp))
        ActionRow("Delete all items", first = true, last = true, tag = "delete_all", enabled = itemCount > 0, color = Palette.Red) {
            confirmDeleteAll = true
        }
        GroupFooter("Reminders are kept. This can't be undone.")
    }

    if (confirmDeleteAll) {
        ConfirmDialog(
            title = "Delete all items?",
            text = "${if (itemCount == 1) "Your 1 item" else "All $itemCount items"} will be permanently removed. " +
                "Reminders are kept. This can't be undone.",
            action = "Delete all", tag = "confirm_delete_all", onDismiss = { confirmDeleteAll = false }, onConfirm = onDeleteAllItems,
        )
    }
    if (confirmSample) {
        ConfirmDialog(
            title = "Load the sample list?",
            text = "Your items are replaced with 44 common Indian groceries, all set to Enough. Reminders are kept.",
            action = "Load", tag = "confirm_reset", onDismiss = { confirmSample = false }, onConfirm = onLoadSample,
        )
    }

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

/** Only for actions that can't be undone; everything else offers Undo instead. */
@Composable
private fun ConfirmDialog(title: String, text: String, action: String, tag: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.Surface,
        title = { Text(title) },
        text = { Text(text, color = Palette.TextDim) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }, modifier = Modifier.testTag(tag)) { Text(action, color = Palette.Red) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Palette.TextDim) } },
    )
}
