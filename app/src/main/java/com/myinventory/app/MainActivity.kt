package com.myinventory.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myinventory.app.domain.FirstRun
import com.myinventory.app.domain.shareText
import com.myinventory.app.domain.shoppingList
import com.myinventory.app.ui.AppViewModel
import com.myinventory.app.ui.InventoryScreen
import com.myinventory.app.ui.QuickStart
import com.myinventory.app.ui.RoutineScreen
import com.myinventory.app.ui.SettingsScreen
import com.myinventory.app.ui.ShoppingScreen
import com.myinventory.app.ui.Toast
import com.myinventory.app.ui.theme.InventoryTheme
import com.myinventory.app.ui.theme.Palette

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels { AppViewModel.Factory }
    private val prefs by lazy { getSharedPreferences(FirstRun.PREFS, MODE_PRIVATE) }

    /** null = hidden; true = first-run guide (with "Don't show this again"); false = opened from Routine. */
    private var quickStart by mutableStateOf<Boolean?>(null)
    private var closedThisLaunch = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Palette.Black.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Palette.Black.toArgb()),
        )
        super.onCreate(savedInstanceState)
        closedThisLaunch = savedInstanceState?.getBoolean(STATE_QUICK_START_CLOSED) == true
        if (!prefs.getBoolean(FirstRun.KEY_QUICK_START_DONE, true) && !closedThisLaunch) quickStart = true
        if (savedInstanceState?.getBoolean(STATE_QUICK_START_FROM_ROUTINE) == true) quickStart = false
        setContent {
            InventoryTheme {
                Box(Modifier.fillMaxSize()) {
                    AppRoot(vm, ::share, onShowQuickStart = { quickStart = false })
                    quickStart?.let { firstRun -> QuickStart(askToHide = firstRun, onClose = ::closeQuickStart) }
                }
            }
        }
        // Asked after the guide instead, so the two don't appear on top of each other.
        if (quickStart == null) askForNotificationsOnce()
    }

    private fun closeQuickStart(dontShowAgain: Boolean) {
        if (dontShowAgain) prefs.edit().putBoolean(FirstRun.KEY_QUICK_START_DONE, true).apply()
        quickStart = null
        closedThisLaunch = true
        askForNotificationsOnce()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Rotating the phone mustn't bring back a guide that was just closed.
        outState.putBoolean(STATE_QUICK_START_CLOSED, closedThisLaunch)
        outState.putBoolean(STATE_QUICK_START_FROM_ROUTINE, quickStart == false)
    }

    /** The default Sunday reminder is on, so ask for notification permission once, after the first launch's guide. */
    private fun askForNotificationsOnce() {
        if (Build.VERSION.SDK_INT < 33) return
        if (prefs.getBoolean("asked_notifications", false)) return
        prefs.edit().putBoolean("asked_notifications", true).apply()
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
    }

    /** Returns false when the text is too big to hand to another app (Android caps intents near 1 MB). */
    private fun share(text: String, title: String): Boolean {
        if (text.length > MAX_SHARE_CHARS) return false
        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, text)
            .putExtra(Intent.EXTRA_SUBJECT, title)
        return runCatching { startActivity(Intent.createChooser(send, title)) }.isSuccess
    }

    companion object {
        /** Intent extras travel as UTF-16, so 200k characters is about 400 KB, safely under the limit. */
        const val MAX_SHARE_CHARS = 200_000
        private const val STATE_QUICK_START_CLOSED = "quick_start_closed"
        private const val STATE_QUICK_START_FROM_ROUTINE = "quick_start_from_routine"
    }
}

private enum class Tab(val label: String) { INVENTORY("Inventory"), SHOPPING("Shopping"), ROUTINE("Routine") }

@Composable
private fun AppRoot(vm: AppViewModel, share: (String, String) -> Boolean, onShowQuickStart: () -> Unit) {
    val items by vm.items.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val pendingImport by vm.pendingImport.collectAsStateWithLifecycle()
    val importError by vm.importError.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val justBought by vm.justBought.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Show first, then consume. Clearing first changed the effect's key and cancelled the snackbar at once (bug 4).
    LaunchedEffect(message) {
        val m = message ?: return@LaunchedEffect
        val result = snackbar.showSnackbar(m.text, actionLabel = if (m.undo != null) "Undo" else null, duration = SnackbarDuration.Short)
        // Before consuming: that changes this effect's key too, which would cancel it.
        if (result == SnackbarResult.ActionPerformed && m.undo != null) vm.undo(m.undo)
        vm.consumeMessage(m)
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    val loaded = items ?: return Box(Modifier.fillMaxSize())

    // Lists scroll under the bar, so they need its height as padding; with the keyboard up, the keyboard's.
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeInset = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val bottom = maxOf(BAR_HEIGHT + navInset, imeInset)

    Box(Modifier.fillMaxSize().background(Palette.Black)) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
            when (Tab.entries[tab]) {
                Tab.INVENTORY -> InventoryScreen(
                    items = loaded,
                    today = today,
                    bottomPadding = bottom,
                    onStatus = vm::setStatus,
                    onClearCheck = vm::clearCheck,
                    onSave = vm::saveItem,
                    onDelete = vm::deleteItem,
                )
                Tab.SHOPPING -> ShoppingScreen(
                    items = loaded,
                    justBought = justBought,
                    bottomPadding = bottom,
                    onBought = vm::markBought,
                    onAllBought = vm::markAllBought,
                    onShare = {
                        if (!share(shareText(loaded), "Share shopping list")) vm.showMessage("Couldn't open the share menu.")
                    },
                )
                // Settings slides in from the right and leaves the same way.
                Tab.ROUTINE -> AnimatedContent(
                    settingsOpen,
                    transitionSpec = {
                        val slide = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset(1, 1))
                        if (targetState) (slideInHorizontally(slide) { it } + fadeIn()) togetherWith (slideOutHorizontally(slide) { -it / 4 } + fadeOut())
                        else (slideInHorizontally(slide) { -it / 4 } + fadeIn()) togetherWith (slideOutHorizontally(slide) { it } + fadeOut())
                    },
                    label = "settings",
                ) { inSettings ->
                    if (!inSettings) RoutineScreen(
                        reminders = reminders,
                        bottomPadding = bottom,
                        onSaveReminder = vm::saveReminder,
                        onDeleteReminder = vm::deleteReminder,
                        onOpenSettings = { settingsOpen = true },
                    ) else SettingsScreen(
                        bottomPadding = bottom,
                        onBack = { settingsOpen = false },
                        onShowQuickStart = onShowQuickStart,
                        onLoadSample = vm::resetInventory,
                        onDeleteAllItems = vm::deleteAllItems,
                        busy = busy,
                        today = today,
                        itemCount = loaded.size,
                        reminderCount = reminders.size,
                        pendingImport = pendingImport,
                        importError = importError,
                        onExport = vm::exportBackup,
                        onPickImport = vm::pickImport,
                        onConfirmImport = vm::confirmImport,
                        onCancelImport = vm::cancelImport,
                        onDismissError = vm::dismissImportError,
                        onShareMarkdown = {
                            scope.launch {
                                if (!share(vm.markdown(), "Grocery inventory (Markdown)")) {
                                    vm.showMessage("Your list is too long to share directly. Use Save Markdown file instead.")
                                }
                            }
                        },
                        onSaveMarkdown = vm::saveMarkdown,
                    )
                }
            }
        }

        // Keeps the clock and battery readable while the list scrolls underneath.
        Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(Palette.Black.copy(alpha = 0.92f)))
        TabBar(
            selected = tab,
            toBuy = shoppingList(loaded).size,
            modifier = Modifier.align(Alignment.BottomCenter),
        ) { i ->
            // Tapping Routine again while in Settings goes back to Routine.
            if (i == tab) settingsOpen = false
            tab = i
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = bottom + 8.dp)) { Toast(it) }
    }
}

private val BAR_HEIGHT = 64.dp

@Composable
private fun TabBar(selected: Int, toBuy: Int, modifier: Modifier, onSelect: (Int) -> Unit) {
    Column(modifier.fillMaxWidth().background(Palette.Bar)) {
        HorizontalDivider(thickness = 0.5.dp, color = Palette.Divider)
        Row(
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .navigationBarsPadding().fillMaxWidth().height(BAR_HEIGHT).selectableGroup(),
        ) {
            Tab.entries.forEachIndexed { i, t ->
                val on = i == selected
                val color = if (on) Palette.Text else Palette.TextFaint
                Column(
                    Modifier.weight(1f).fillMaxHeight().selectable(selected = on, role = Role.Tab) { onSelect(i) }.testTag("tab_${t.name}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val icon = when (t) {
                        Tab.INVENTORY -> Icons.AutoMirrored.Filled.List
                        Tab.SHOPPING -> Icons.Default.ShoppingCart
                        Tab.ROUTINE -> Icons.Default.DateRange
                    }
                    BadgedBox(badge = {
                        if (t == Tab.SHOPPING && toBuy > 0) Badge(containerColor = Palette.Text, contentColor = Palette.Black) {
                            // Sized in dp: the badge is a fixed-height pill, so a scaled number would burst out of it (bug 9).
                            Text("$toBuy", fontSize = with(LocalDensity.current) { 11.dp.toSp() }, lineHeight = with(LocalDensity.current) { 14.dp.toSp() })
                        }
                    }) { Icon(icon, contentDescription = null, tint = color) }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        t.label, color = color, maxLines = 1,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium),
                    )
                }
            }
        }
    }
}
