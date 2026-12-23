package com.myinventory.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myinventory.app.domain.Item
import com.myinventory.app.domain.Status
import com.myinventory.app.domain.attention
import com.myinventory.app.domain.filterItems
import com.myinventory.app.domain.groupByLocation
import com.myinventory.app.domain.isCheckDue
import com.myinventory.app.domain.summary
import com.myinventory.app.ui.theme.Palette
import com.myinventory.app.ui.theme.color
import java.time.LocalDate

@Composable
fun InventoryScreen(
    items: List<Item>,
    today: LocalDate,
    onStatus: (Long, Status) -> Unit,
    onClearCheck: (Long) -> Unit,
    onSave: (Item) -> Unit,
    onDelete: (Long) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filterName by rememberSaveable { mutableStateOf<String?>(null) }
    val filter = filterName?.let { Status.valueOf(it) }
    var editing by remember { mutableStateOf<Item?>(null) }

    val needs = attention(items, today)
    val shown = filterItems(items, filter, query)
    val groups = groupByLocation(shown)
    val browsing = filter == null && query.isBlank()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().testTag("inventory_list"),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            item { ScreenHeader("Inventory", summary(items, today)) }
            item {
                SearchField(query) { query = it }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Pill("All", filter == null, Modifier.testTag("filter_ALL")) { filterName = null }
                    Status.entries.forEach { s ->
                        Pill(s.label, filter == s, Modifier.testTag("filter_${s.name}"), dot = s.color) {
                            filterName = if (filter == s) null else s.name
                        }
                    }
                }
            }
            if (browsing && needs.isNotEmpty()) {
                item { SectionLabel("Needs attention", needs.size.toString()) }
                items(needs, key = { "a${it.id}" }) { item ->
                    AttentionRow(item, today, onOpen = { editing = item }, onChecked = { onClearCheck(item.id) })
                }
            }
            groups.forEach { (loc, its) ->
                item(key = "h${loc.name}") { SectionLabel(loc.label, its.size.toString()) }
                its.forEachIndexed { i, item ->
                    item(key = item.id) {
                        ItemRow(item, today, onOpen = { editing = item }, onStatus = { onStatus(item.id, it) })
                        if (i < its.lastIndex) Hairline()
                    }
                }
            }
            if (groups.isEmpty()) {
                item {
                    Text(
                        if (items.isEmpty()) "No items yet. Tap + to add one." else "No items match.",
                        Modifier.fillMaxWidth().padding(40.dp),
                        color = Palette.TextDim,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        FloatingActionButton(
            onClick = { editing = Item(name = "", location = com.myinventory.app.domain.Location.FRIDGE) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("add_item"),
            containerColor = Palette.Text,
            contentColor = Palette.Black,
            shape = RoundedCornerShape(18.dp),
        ) { Icon(Icons.Default.Add, contentDescription = "Add item") }
    }

    editing?.let { item ->
        ItemEditor(
            initial = item,
            today = today,
            onDismiss = { editing = null },
            onSave = { onSave(it); editing = null },
            onDelete = { onDelete(item.id); editing = null },
        )
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).testTag("search"),
        placeholder = { Text("Search", color = Palette.TextFaint) },
        leadingIcon = { Icon(Icons.Default.Search, null, tint = Palette.TextFaint) },
        trailingIcon = {
            if (value.isNotEmpty()) IconButton(onClick = { onChange("") }) {
                Icon(Icons.Default.Close, "Clear search", tint = Palette.TextDim)
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = Palette.Divider,
            focusedBorderColor = Palette.TextFaint,
            unfocusedContainerColor = Palette.Surface,
            focusedContainerColor = Palette.Surface,
            cursorColor = Palette.Text,
        ),
    )
}

@Composable
private fun ItemRow(item: Item, today: LocalDate, onOpen: () -> Unit, onStatus: (Status) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp).heightIn(min = 56.dp).testTag("row_${item.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable(onClick = onOpen).padding(vertical = 6.dp),
        ) {
            Text(item.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val due = isCheckDue(item, today)
            val details = listOfNotNull(
                item.quantity?.let { "$it left" },
                item.checkDate?.let { d -> if (due) "Check due · ${d.short(today)}" else "Check ${d.short(today)}" },
            )
            if (details.isNotEmpty()) {
                Text(
                    details.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (due) Palette.Amber else Palette.TextFaint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("details_${item.id}"),
                )
            }
        }
        StatusDots(item.id, item.name, item.status, onStatus)
    }
}

@Composable
private fun AttentionRow(item: Item, today: LocalDate, onOpen: () -> Unit, onChecked: () -> Unit) {
    val due = isCheckDue(item, today)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(start = 20.dp, end = 12.dp).height(52.dp)
            .testTag("attention_${item.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Dot(if (due) Palette.Amber else Status.USE_FIRST.color, size = 8)
        Spacer(Modifier.padding(start = 12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                buildList {
                    if (item.status == Status.USE_FIRST) add("Use first")
                    if (due) add("Check due ${item.checkDate!!.short(today)}")
                }.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.TextDim,
            )
        }
        if (due) TextButton(onClick = onChecked, modifier = Modifier.testTag("checked_${item.id}")) {
            Text("Checked", color = Palette.Text)
        }
    }
}
