package com.myinventory.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.myinventory.app.domain.Item
import com.myinventory.app.domain.Location
import com.myinventory.app.domain.MAX_NAME_LENGTH
import com.myinventory.app.domain.MAX_QUANTITY_LENGTH
import com.myinventory.app.domain.Status
import com.myinventory.app.domain.capCodePoints
import com.myinventory.app.ui.theme.Palette
import com.myinventory.app.ui.theme.color
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemEditor(
    initial: Item,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (Item) -> Unit,
    onDelete: () -> Unit,
) {
    val isNew = initial.id == 0L
    var name by remember { mutableStateOf(initial.name) }
    var location by remember { mutableStateOf(initial.location) }
    var status by remember { mutableStateOf(initial.status) }
    var checkDate by remember { mutableStateOf(initial.checkDate) }
    var quantity by remember { mutableStateOf(initial.quantity.orEmpty()) }
    var pickingDate by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Palette.Surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color(0xFF5A5A5E)) },
    ) {
        Column(Modifier.navigationBarsPadding().imePadding()) {
            // Read these inside the sheet: it is its own window with its own focus. Read outside, they
            // pointed at the main screen and the keyboard's ✓ did nothing (bug 6).
            val focusManager = LocalFocusManager.current
            val keyboard = LocalSoftwareKeyboardController.current
            fun hideKeyboard() { keyboard?.hide(); focusManager.clearFocus() }
            val canSave = name.isNotBlank()
            // Cancel left, title centred, Save right. Pinned above the scrolling form, so neither the keyboard
            // (bug 6) nor scrolling (bug 10) can take Save away.
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    TextButton(onClick = onDismiss, modifier = Modifier.testTag("editor_cancel")) {
                        Text("Cancel", style = MaterialTheme.typography.bodyLarge, color = Palette.Text)
                    }
                }
                Text(if (isNew) "Add item" else "Edit item", style = MaterialTheme.typography.titleMedium)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    TextButton(
                        onClick = {
                            onSave(initial.copy(name = name.trim(), location = location, status = status, checkDate = checkDate, quantity = quantity))
                        },
                        enabled = canSave,
                        modifier = Modifier.testTag("editor_save"),
                    ) {
                        Text(
                            "Save",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (canSave) Palette.Text else Palette.TextFaint,
                        )
                    }
                }
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            ) {
                FilledField(
                    value = name,
                    onValueChange = { name = capCodePoints(it, MAX_NAME_LENGTH) },
                    placeholder = "Name",
                    tag = "editor_name",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { hideKeyboard() }),
                )
                EditorLabel("Where")
                Segmented(Location.entries, location, { it.label }, { "editor_loc_${it.name}" }, { location = it })
                EditorLabel("Status")
                Segmented(Status.entries, status, { it.label }, { "editor_status_${it.name}" }, { status = it }, dot = { it.color })
                EditorLabel("Quantity left (optional)")
                FilledField(
                    value = if (status == Status.OUT) "" else quantity,
                    onValueChange = { quantity = capCodePoints(it, MAX_QUANTITY_LENGTH) },
                    enabled = status != Status.OUT,
                    placeholder = if (status == Status.OUT) "Nothing left (Out)" else "e.g. 500 g, 2 packets, half tub",
                    tag = "editor_quantity",
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { hideKeyboard() }),
                )
                Text(
                    "Cleared when the item runs out or you buy more.",
                    Modifier.padding(start = 4.dp, top = 6.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.TextDim,
                )
                EditorLabel("Check date")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Capsule("None", Modifier.testTag("editor_check_none"), selected = checkDate == null) { checkDate = null }
                    Capsule("2 days", Modifier.testTag("editor_check_2d"), selected = checkDate == today.plusDays(2)) { checkDate = today.plusDays(2) }
                    Capsule("1 week", Modifier.testTag("editor_check_1w"), selected = checkDate == today.plusWeeks(1)) { checkDate = today.plusWeeks(1) }
                    val custom = checkDate?.takeIf { it != today.plusDays(2) && it != today.plusWeeks(1) }
                    Capsule(custom?.short(today) ?: "Pick date…", Modifier.testTag("editor_check_pick"), selected = custom != null) { pickingDate = true }
                }
                if (!isNew) {
                    Spacer(Modifier.height(28.dp))
                    WideButton("Delete item", "editor_delete", color = Palette.Red, background = Palette.SurfaceHigh, onClick = onDelete)
                }
            }
        }
    }

    if (pickingDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (checkDate ?: today).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { checkDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    pickingDate = false
                }) { Text("OK", color = Palette.Text) }
            },
            dismissButton = { TextButton(onClick = { pickingDate = false }) { Text("Cancel", color = Palette.TextDim) } },
            colors = DatePickerDefaults.colors(containerColor = Palette.Surface),
        ) {
            DatePicker(
                state = state,
                colors = DatePickerDefaults.colors(
                    containerColor = Palette.Surface,
                    selectedDayContainerColor = Palette.Text,
                    selectedDayContentColor = Palette.Black,
                    todayDateBorderColor = Palette.TextDim,
                    todayContentColor = Palette.Text,
                ),
            )
        }
    }
}

@Composable
private fun EditorLabel(text: String) {
    Spacer(Modifier.height(20.dp))
    Text(text, Modifier.padding(start = 4.dp), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = Palette.TextDim)
    Spacer(Modifier.height(8.dp))
}
