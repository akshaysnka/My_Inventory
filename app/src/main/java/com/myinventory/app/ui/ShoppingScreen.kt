package com.myinventory.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myinventory.app.domain.Item
import com.myinventory.app.domain.shoppingList
import com.myinventory.app.ui.theme.Palette
import com.myinventory.app.ui.theme.color

@Composable
fun ShoppingScreen(
    items: List<Item>,
    justBought: Map<Long, Item>,
    bottomPadding: Dp,
    onBought: (Long) -> Unit,
    onAllBought: () -> Unit,
    onShare: () -> Unit,
) {
    val toBuy = shoppingList(items).size
    // Just-bought items stay in place, ticked, for a moment before they leave.
    val list = shoppingList(items.map { justBought[it.id] ?: it })
    val haptics = LocalHapticFeedback.current

    LazyColumn(Modifier.fillMaxSize().testTag("shopping_list"), contentPadding = PaddingValues(bottom = bottomPadding + 24.dp)) {
        item(key = "header") {
            LargeHeader(
                "Shopping",
                if (toBuy == 0) "Nothing to buy" else "${count(toBuy, "item")} low or out",
            ) {
                if (toBuy > 0) CircleIconButton(Icons.Default.Share, "Share list", "share", onShare)
            }
        }
        if (list.isEmpty()) {
            item(key = "empty") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    // With nothing tracked yet, "Everything's stocked" would be wrong.
                    Text(if (items.isEmpty()) "No items yet." else "Everything's stocked.", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (items.isEmpty()) "Add groceries in Inventory. Anything you mark Low or Out will show up here."
                        else "Mark items Low or Out in Inventory and they'll show up here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.TextDim,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        list.groupBy { it.location }.forEach { (loc, its) ->
            item(key = "h${loc.name}") { SectionTitle(loc.label, its.count { it.id !in justBought }.toString(), listMotion()) }
            itemsIndexed(its, key = { _, it -> it.id }) { i, item ->
                ShopRow(
                    item, done = item.id in justBought, first = i == 0, last = i == its.lastIndex, modifier = listMotion(),
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onBought(item.id)
                }
            }
        }
        if (toBuy > 1) {
            item(key = "all") {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp).then(listMotion())) {
                    WideButton("Mark all as bought", "all_bought") {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onAllBought()
                    }
                    Text(
                        "Bought items go back to Enough. You can undo for a few seconds.",
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.TextDim,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShopRow(item: Item, done: Boolean, first: Boolean, last: Boolean, modifier: Modifier, onBought: () -> Unit) {
    GroupRow(first, last, modifier.testTag("shop_${item.id}")) {
        CheckCircle(item.name, done, Modifier.padding(start = 4.dp).testTag("bought_${item.id}")) { if (!done) onBought() }
        Column(Modifier.weight(1f).padding(start = 2.dp, end = 16.dp, top = 9.dp, bottom = 9.dp)) {
            val nameColor by animateColorAsState(if (done) Palette.TextFaint else Palette.Text, tween(180), label = "name")
            Text(
                item.name,
                style = MaterialTheme.typography.bodyLarge.copy(textDecoration = if (done) TextDecoration.LineThrough else null),
                color = nameColor,
                maxLines = linesForFont(),
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                buildAnnotatedString {
                    if (done) append("Bought")
                    else {
                        withStyle(SpanStyle(color = item.status.color, fontWeight = FontWeight.SemiBold)) { append(item.status.label) }
                        item.quantity?.let { append(" · $it left") }
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = Palette.TextDim,
                maxLines = linesForFont(),
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("shop_details_${item.id}"),
            )
        }
    }
}

/** A round checkbox: an empty ring that fills green with a tick when the item is bought. */
@Composable
private fun CheckCircle(name: String, checked: Boolean, modifier: Modifier, onCheck: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.8f else 1f, Settle, label = "check")
    val fill by animateColorAsState(if (checked) Palette.Green else Color.Transparent, tween(180), label = "checkFill")
    val tick by animateFloatAsState(if (checked) 1f else 0f, Settle, label = "tick")
    Box(
        modifier.size(48.dp)
            .toggleable(checked, interactionSource = source, indication = ripple(bounded = false, radius = 22.dp), role = Role.Checkbox) { onCheck() }
            .semantics { contentDescription = "Bought $name" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(24.dp).graphicsLayer { scaleX = scale; scaleY = scale }
                .border(2.dp, if (checked) Palette.Green else Palette.TextFaint, CircleShape)
                .background(fill, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Check, null, tint = Palette.Black,
                modifier = Modifier.size(16.dp).graphicsLayer { scaleX = tick; scaleY = tick; alpha = tick },
            )
        }
    }
}
