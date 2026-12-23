package com.myinventory.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
        dragHandle = null,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 20.dp)
                .navigationBarsPadding().imePadding(),
        ) {
            // Read these inside the sheet: it is its own window with its own focus. Read outside, they
            // pointed at the main screen and the keyboard's ✓ did nothing (bug 6).
            val focusManager = LocalFocusManager.current
            val keyboard = LocalSoftwareKeyboardController.current
            fun hideKeyboard() { keyboard?.hide(); focusManager.clearFocus() }
            // Save sits in the header so the keyboard can never cover it (bug 6).
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (isNew) "Add item" else "Edit item", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        onSave(initial.copy(name = name.trim(), location = location, status = status, checkDate = checkDate, quantity = quantity))
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.testTag("editor_save"),
                    colors = ButtonDefaults.buttonColors(containerColor = Palette.Text, contentColor = Palette.Black),
                ) { Text("Save") }
            }
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = capCodePoints(it, MAX_NAME_LENGTH) },
                modifier = Modifier.fillMaxWidth().testTag("editor_name"),
                placeholder = { Text("Name", color = Palette.TextFaint) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { hideKeyboard() }),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Palette.Divider,
                    focusedBorderColor = Palette.TextFaint,
                    cursorColor = Palette.Text,
                ),
            )
            EditorLabel("Where")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Location.entries.forEach { l ->
                    Pill(l.label, location == l, Modifier.testTag("editor_loc_${l.name}")) { location = l }
                }
            }
            EditorLabel("Status")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Status.entries.forEach { s ->
                    Pill(s.label, status == s, Modifier.testTag("editor_status_${s.name}"), dot = s.color) { status = s }
                }
            }
            EditorLabel("Quantity left (optional)")
            OutlinedTextField(
                value = if (status == Status.OUT) "" else quantity,
                onValueChange = { quantity = capCodePoints(it, MAX_QUANTITY_LENGTH) },
                enabled = status != Status.OUT,
                modifier = Modifier.fillMaxWidth().testTag("editor_quantity"),
                placeholder = { Text(if (status == Status.OUT) "Nothing left (Out)" else "e.g. 500 g, 2 packets, half tub", color = Palette.TextFaint) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { hideKeyboard() }),
                supportingText = { Text("Cleared when marked Out or bought.", color = Palette.TextFaint) },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Palette.Divider,
                    focusedBorderColor = Palette.TextFaint,
                    disabledBorderColor = Palette.Divider,
                    cursorColor = Palette.Text,
                ),
            )
            EditorLabel("Check date")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("None", checkDate == null, Modifier.testTag("editor_check_none")) { checkDate = null }
                Pill("In 2 days", checkDate == today.plusDays(2), Modifier.testTag("editor_check_2d")) { checkDate = today.plusDays(2) }
                Pill("In 1 week", checkDate == today.plusWeeks(1), Modifier.testTag("editor_check_1w")) { checkDate = today.plusWeeks(1) }
                val custom = checkDate?.takeIf { it != today.plusDays(2) && it != today.plusWeeks(1) }
                Pill(custom?.short(today) ?: "Pick date…", custom != null, Modifier.testTag("editor_check_pick")) { pickingDate = true }
            }
            Spacer(Modifier.height(28.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!isNew) {
                    TextButton(onClick = onDelete, modifier = Modifier.testTag("editor_delete")) {
                        Text("Delete", color = Palette.Red)
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Cancel", color = Palette.TextDim) }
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
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = Palette.TextDim)
    Spacer(Modifier.height(8.dp))
}
