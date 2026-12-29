package com.myinventory.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myinventory.app.domain.Item
import com.myinventory.app.domain.Location
import com.myinventory.app.domain.QuickFilter
import com.myinventory.app.domain.Status
import com.myinventory.app.domain.attention
import com.myinventory.app.domain.count
import com.myinventory.app.domain.filterItems
import com.myinventory.app.domain.groupByLocation
import com.myinventory.app.domain.isCheckDue
import com.myinventory.app.domain.summary
import com.myinventory.app.ui.theme.Palette
import com.myinventory.app.ui.theme.color
import java.time.LocalDate

private val QuickFilter.tint: Color
    get() = when (this) {
        QuickFilter.TO_BUY -> Palette.Amber
        QuickFilter.USE_FIRST -> Palette.Purple
        QuickFilter.CHECK_DUE -> Palette.Cyan
    }

@Composable
fun InventoryScreen(
    items: List<Item>,
    today: LocalDate,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onStatus: (Long, Status) -> Unit,
    onClearCheck: (Long) -> Unit,
    onSave: (Item) -> Unit,
    onDelete: (Long) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filterName by rememberSaveable { mutableStateOf<String?>(null) }
    val filter = filterName?.let { QuickFilter.valueOf(it) }
    var editing by remember { mutableStateOf<Item?>(null) }
    val haptics = LocalHapticFeedback.current

    val needs = attention(items, today)
    val groups = groupByLocation(filterItems(items, filter, query, today))
    val browsing = filter == null && query.isBlank()
    fun setStatus(id: Long, s: Status) {
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onStatus(id, s)
    }

    LazyColumn(
        Modifier.fillMaxSize().testTag("inventory_list"),
        contentPadding = PaddingValues(bottom = bottomPadding + 24.dp),
    ) {
        item(key = "header") {
            LargeHeader("Inventory", summary(items, today)) {
                CircleIconButton(Icons.Default.Add, "Add item", "add_item") {
                    editing = Item(name = "", location = Location.FRIDGE)
                }
            }
        }
        item(key = "search") { SearchField(query) { query = it } }
        if (items.isNotEmpty()) {
            item(key = "tiles") {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp).height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickFilter.entries.forEach { f ->
                        Tile(f, f.count(items, today), selected = filter == f, Modifier.weight(1f).fillMaxHeight()) {
                            filterName = if (filter == f) null else f.name
                        }
                    }
                }
            }
        }
        if (browsing && needs.isNotEmpty()) {
            item(key = "h_attention") { SectionTitle("Needs attention", needs.size.toString(), listMotion()) }
            itemsIndexed(needs, key = { _, it -> "a${it.id}" }) { i, item ->
                AttentionRow(
                    item, today, first = i == 0, last = i == needs.lastIndex, modifier = listMotion(),
                    onOpen = { editing = item }, onChecked = { onClearCheck(item.id) },
                )
            }
        }
        groups.forEach { (loc, its) ->
            item(key = "h${loc.name}") { SectionTitle(loc.label, its.size.toString(), listMotion()) }
            itemsIndexed(its, key = { _, it -> it.id }) { i, item ->
                ItemRow(
                    item, today, first = i == 0, last = i == its.lastIndex, modifier = listMotion(),
                    onOpen = { editing = item }, onStatus = { setStatus(item.id, it) },
                )
            }
        }
        if (groups.isEmpty()) {
            item(key = "empty") {
                Text(
                    if (items.isEmpty()) "No items yet. Tap + to add one." else "No items match.",
                    Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
                    color = Palette.TextDim,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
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
    FilledField(
        value = value,
        onValueChange = onChange,
        placeholder = "Search",
        tag = "search",
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        background = Palette.Surface,
        height = 44,
        leading = { Icon(Icons.Default.Search, null, tint = Palette.TextFaint, modifier = Modifier.size(20.dp)) },
        trailing = if (value.isEmpty()) null else {
            { IconButton(onClick = { onChange("") }) { Icon(Icons.Default.Close, "Clear search", tint = Palette.TextDim, modifier = Modifier.size(18.dp)) } }
        },
    )
}

/** A shortcut tile: tap to show only these items, tap again to show everything. */
@Composable
private fun Tile(f: QuickFilter, n: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source, 0.95f)
    val bg by animateColorAsState(if (selected) Palette.SurfaceHigh else Palette.Surface, tween(160), label = "tile")
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.5.dp, if (selected) f.tint else Color.Transparent, RoundedCornerShape(14.dp))
            .toggleable(selected, interactionSource = source, indication = ripple(), role = Role.Switch) { onClick() }
            .testTag("filter_${f.name}")
            .padding(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(f.tint), contentAlignment = Alignment.Center) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Palette.Black))
            }
            Spacer(Modifier.weight(1f))
            Text("$n", style = MaterialTheme.typography.headlineMedium.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize * 1.2f))
        }
        Spacer(Modifier.height(8.dp))
        Text(f.label, style = MaterialTheme.typography.labelLarge, color = Palette.TextDim, maxLines = linesForFont(), overflow = TextOverflow.Ellipsis)
    }
}

/** "Low", "Enough · 500 g left · Check due 27 Dec": the status in words, so colour is never the only clue. */
@Composable
private fun StatusLine(item: Item, today: LocalDate, detailsTag: String?) {
    val due = isCheckDue(item, today)
    val details = listOfNotNull(
        item.quantity?.let { "$it left" },
        item.checkDate?.let { d -> if (due) "Check due ${d.short(today)}" else "Check ${d.short(today)}" },
    )
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = item.status.color, fontWeight = FontWeight.SemiBold)) { append(item.status.label) }
            details.forEach { append(" · $it") }
        },
        style = MaterialTheme.typography.bodySmall,
        color = Palette.TextDim,
        maxLines = linesForFont(),
        overflow = TextOverflow.Ellipsis,
        modifier = if (detailsTag != null && details.isNotEmpty()) Modifier.testTag(detailsTag) else Modifier,
    )
}

@Composable
private fun ItemRow(
    item: Item,
    today: LocalDate,
    first: Boolean,
    last: Boolean,
    modifier: Modifier,
    onOpen: () -> Unit,
    onStatus: (Status) -> Unit,
) {
    GroupRow(first, last, modifier.testTag("row_${item.id}")) {
        Column(
            Modifier.weight(1f).clickable(role = Role.Button, onClick = onOpen).padding(start = 16.dp, top = 9.dp, bottom = 9.dp, end = 4.dp),
        ) {
            Text(item.name, style = MaterialTheme.typography.bodyLarge, maxLines = linesForFont(), overflow = TextOverflow.Ellipsis)
            StatusLine(item, today, "details_${item.id}")
        }
        Box(Modifier.padding(end = 4.dp)) { StatusDots(item.id, item.name, item.status, onStatus) }
    }
}

@Composable
private fun AttentionRow(
    item: Item,
    today: LocalDate,
    first: Boolean,
    last: Boolean,
    modifier: Modifier,
    onOpen: () -> Unit,
    onChecked: () -> Unit,
) {
    val due = isCheckDue(item, today)
    GroupRow(first, last, modifier.testTag("attention_${item.id}")) {
        Row(
            Modifier.weight(1f).clickable(role = Role.Button, onClick = onOpen).padding(start = 16.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Dot(if (item.status == Status.USE_FIRST) Status.USE_FIRST.color else Palette.Cyan, size = 10)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(item.name, style = MaterialTheme.typography.bodyLarge, maxLines = linesForFont(), overflow = TextOverflow.Ellipsis)
                StatusLine(item, today, detailsTag = null)
            }
        }
        if (due) {
            Capsule("Checked", Modifier.padding(horizontal = 12.dp).testTag("checked_${item.id}"), onClick = onChecked)
        }
    }
}
