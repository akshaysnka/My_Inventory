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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.myinventory.app.ui.BackupSection
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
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
import com.myinventory.app.ui.ShoppingScreen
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
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Show first, then consume. Clearing first changed the effect's key and cancelled the snackbar at once (bug 4).
    LaunchedEffect(message) {
        val m = message ?: return@LaunchedEffect
        snackbar.showSnackbar(m.text)
        vm.consumeMessage(m)
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val loaded = items ?: return Box(Modifier.fillMaxSize())
    val toBuy = shoppingList(loaded).size

    Scaffold(
        containerColor = Palette.Black,
        snackbarHost = {
            SnackbarHost(snackbar) { data ->
                Snackbar(data, containerColor = Palette.SurfaceHigh, contentColor = Palette.Text, modifier = Modifier.testTag("snackbar"))
            }
        },
        bottomBar = {
            HorizontalDivider(thickness = 0.5.dp, color = Palette.Divider)
            NavigationBar(containerColor = Palette.Black, tonalElevation = 0.dp) {
                Tab.entries.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        modifier = Modifier.testTag("tab_${t.name}"),
                        label = { Text(t.label) },
                        icon = {
                            when (t) {
                                Tab.INVENTORY -> Icon(Icons.AutoMirrored.Filled.List, null)
                                Tab.SHOPPING -> BadgedBox(badge = {
                                    if (toBuy > 0) Badge(containerColor = Palette.Text, contentColor = Palette.Black) { Text("$toBuy") }
                                }) { Icon(Icons.Default.ShoppingCart, null) }
                                Tab.ROUTINE -> Icon(Icons.Default.DateRange, null)
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Palette.Text,
                            selectedTextColor = Palette.Text,
                            unselectedIconColor = Palette.TextFaint,
                            unselectedTextColor = Palette.TextFaint,
                            indicatorColor = Palette.SurfaceHigh,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (Tab.entries[tab]) {
                Tab.INVENTORY -> InventoryScreen(
                    items = loaded,
                    today = today,
                    onStatus = vm::setStatus,
                    onClearCheck = { vm.setCheckDate(it, null) },
                    onSave = vm::saveItem,
                    onDelete = vm::deleteItem,
                )
                Tab.SHOPPING -> ShoppingScreen(
                    items = loaded,
                    onBought = vm::markBought,
                    onAllBought = vm::markAllBought,
                    onShare = {
                        if (!share(shareText(loaded), "Share shopping list")) vm.showMessage("Couldn't open the share menu.")
                    },
                )
                Tab.ROUTINE -> RoutineScreen(
                    reminders = reminders,
                    itemCount = loaded.size,
                    onDeleteAllItems = vm::deleteAllItems,
                    onSaveReminder = vm::saveReminder,
                    onDeleteReminder = vm::deleteReminder,
                    onResetInventory = vm::resetInventory,
                    onShowQuickStart = onShowQuickStart,
                    backupSection = {
                        BackupSection(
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
                    },
                )
            }
        }
    }
}
