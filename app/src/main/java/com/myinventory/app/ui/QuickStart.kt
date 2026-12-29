package com.myinventory.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.myinventory.app.domain.Status
import com.myinventory.app.ui.theme.Palette
import com.myinventory.app.ui.theme.color

/**
 * Full-screen guide shown on a new install, or from Settings. [askToHide] shows the "Don't show this again"
 * box (first run only). [onClose] gets true when the guide should never show by itself again.
 * Back closes it for now without saving anything.
 */
@Composable
fun QuickStart(askToHide: Boolean, onClose: (dontShowAgain: Boolean) -> Unit) {
    var dontShowAgain by rememberSaveable { mutableStateOf(true) }
    BackHandler { onClose(false) }

    Surface(Modifier.fillMaxSize().testTag("quick_start"), color = Palette.Black) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
                Spacer(Modifier.height(32.dp))
                Text("Welcome to Inventory", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Know what's in your kitchen at a glance. Here's how it works.",
                    style = MaterialTheme.typography.bodyLarge, color = Palette.TextDim,
                )
                Spacer(Modifier.height(20.dp))

                Step(1, "Add your groceries", "Tap + and choose where each item is kept: Fridge, Pantry, Freezer or Spice rack.")
                Step(2, "Tap a dot to update it", "No counting or weighing. Each item has four statuses:") {
                    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Status.entries.forEach { s ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Dot(s.color)
                                Spacer(Modifier.width(10.dp))
                                Text(s.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(76.dp))
                                Text(s.meaning, style = MaterialTheme.typography.bodyMedium, color = Palette.TextDim)
                            }
                        }
                    }
                }
                Step(3, "Your shopping list builds itself", "Low and Out items appear in Shopping. Tick them off as you buy them.")
                Step(
                    4, "Stay on top of it",
                    "Add check dates to perishables and they're flagged when due. Set reminders in Routine; " +
                        "a weekly review on Sunday at 10:00 is already on.",
                )
                Step(
                    5, "Your list stays on this phone",
                    "Nothing is sent anywhere. Export a backup in Settings before reinstalling or switching phones.",
                )
                Text(
                    "Want a head start? Routine → Settings → Load sample grocery list adds 44 common Indian groceries.",
                    Modifier.padding(top = 4.dp, bottom = 16.dp),
                    style = MaterialTheme.typography.bodyMedium, color = Palette.TextFaint,
                )
            }

            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp, top = 8.dp)) {
                if (askToHide) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .toggleable(value = dontShowAgain, role = Role.Checkbox, onValueChange = { dontShowAgain = it })
                            .testTag("quick_start_dont_show"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = dontShowAgain,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = Palette.Text, checkmarkColor = Palette.Black, uncheckedColor = Palette.TextDim,
                            ),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text("Don't show this again", style = MaterialTheme.typography.bodyLarge)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Button(
                    onClick = { onClose(askToHide && dontShowAgain) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("quick_start_continue"),
                    colors = ButtonDefaults.buttonColors(containerColor = Palette.Text, contentColor = Palette.Black),
                ) { Text("Continue", style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

@Composable
private fun Step(number: Int, title: String, body: String, extra: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text("$number", style = MaterialTheme.typography.titleMedium, color = Palette.TextFaint, modifier = Modifier.width(28.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = Palette.TextDim)
            extra()
        }
    }
}
