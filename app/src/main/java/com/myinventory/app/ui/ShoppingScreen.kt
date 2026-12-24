package com.myinventory.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import com.myinventory.app.domain.Item
import com.myinventory.app.domain.shoppingList
import com.myinventory.app.ui.theme.Palette
import com.myinventory.app.ui.theme.color

@Composable
fun ShoppingScreen(
    items: List<Item>,
    onBought: (Long) -> Unit,
    onAllBought: () -> Unit,
    onShare: () -> Unit,
) {
    val list = shoppingList(items)
    var confirmAll by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize().testTag("shopping_list"), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            ScreenHeader(
                "Shopping",
                if (list.isEmpty()) "Nothing to buy" else "${list.size} item${if (list.size == 1) "" else "s"} low or out",
            ) {
                if (list.isNotEmpty()) IconButton(onClick = onShare, modifier = Modifier.testTag("share")) {
                    Icon(Icons.Default.Share, "Share list", tint = Palette.TextDim)
                }
            }
        }
        if (list.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 48.dp)) {
                    // With nothing tracked yet, "Everything's stocked" would be wrong.
                    Text(if (items.isEmpty()) "No items yet." else "Everything's stocked.", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (items.isEmpty()) "Add groceries in Inventory. Anything you mark Low or Out will show up here."
                        else "Mark items Low or Out in Inventory and they'll show up here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.TextDim,
                    )
                }
            }
        }
        list.groupBy { it.location }.forEach { (loc, its) ->
            item(key = "h${loc.name}") { SectionLabel(loc.label, its.size.toString()) }
            its.forEachIndexed { i, item ->
                item(key = item.id) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp).height(56.dp).testTag("shop_${item.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Dot(item.status.color, size = 8)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                item.status.label + (item.quantity?.let { " · $it left" } ?: ""),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Palette.TextFaint,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("shop_details_${item.id}"),
                            )
                        }
                        OutlinedButton(
                            onClick = { onBought(item.id) },
                            modifier = Modifier.testTag("bought_${item.id}"),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.5.dp, Palette.TextFaint),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Palette.Text),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        ) { Text("Bought") }
                    }
                    if (i < its.lastIndex) Hairline()
                }
            }
        }
        if (list.size > 1) {
            item {
                TextButton(
                    onClick = { confirmAll = true },
                    modifier = Modifier.padding(start = 8.dp, top = 16.dp).testTag("all_bought"),
                ) { Text("Mark all as bought", color = Palette.TextDim) }
            }
        }
    }

    if (confirmAll) {
        AlertDialog(
            onDismissRequest = { confirmAll = false },
            containerColor = Palette.Surface,
            title = { Text("Mark all as bought?") },
            text = { Text("All ${list.size} items will be set to Enough.", color = Palette.TextDim) },
            confirmButton = {
                TextButton(onClick = { onAllBought(); confirmAll = false }, modifier = Modifier.testTag("confirm_all_bought")) {
                    Text("Mark bought", color = Palette.Text)
                }
            },
            dismissButton = { TextButton(onClick = { confirmAll = false }) { Text("Cancel", color = Palette.TextDim) } },
        )
    }
}
