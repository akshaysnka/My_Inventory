package com.myinventory.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.myinventory.app.InventoryApp
import com.myinventory.app.data.FileTooLargeException
import com.myinventory.app.data.Files
import com.myinventory.app.data.Repository
import com.myinventory.app.domain.BackupResult
import com.myinventory.app.domain.Item
import com.myinventory.app.domain.MAX_IMPORT_BYTES
import com.myinventory.app.domain.Reminder
import com.myinventory.app.domain.Status
import com.myinventory.app.domain.decodeBackup
import com.myinventory.app.domain.encodeBackup
import com.myinventory.app.domain.markdownReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

/** A parsed backup waiting for the user to confirm the replace. */
/** The id makes two identical texts in a row still count as two messages. */
data class UiMessage(val text: String, val id: Long = System.nanoTime())

data class ImportPreview(
    val items: List<Item>,
    val reminders: List<Reminder>,
    val exportedAt: LocalDateTime?,
    val warnings: List<String>,
    val fileName: String?,
)

class AppViewModel(private val app: Application, private val repo: Repository) : ViewModel() {
    val items: StateFlow<List<Item>?> =
        repo.items.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val reminders: StateFlow<List<Reminder>> =
        repo.reminders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _today = MutableStateFlow(LocalDate.now())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    private val _message = MutableStateFlow<UiMessage?>(null)
    /** One-off confirmation or error text, shown as a snackbar and then cleared. */
    val message: StateFlow<UiMessage?> = _message.asStateFlow()

    private val _pendingImport = MutableStateFlow<ImportPreview?>(null)
    val pendingImport: StateFlow<ImportPreview?> = _pendingImport.asStateFlow()

    private val _importError = MutableStateFlow<String?>(null)
    val importError: StateFlow<String?> = _importError.asStateFlow()

    /** True while a file is being read or written, so buttons can't be double-tapped. */
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    /** Called on every resume so check dates are flagged when the app is opened. */
    fun refresh() {
        _today.value = LocalDate.now()
        viewModelScope.launch { repo.rescheduleAll() }
    }

    fun setStatus(id: Long, status: Status) = launch { repo.setStatus(id, status) }
    fun markBought(id: Long) = launch { repo.markBought(id) }
    fun markAllBought() = launch { repo.markAllBought() }
    fun setCheckDate(id: Long, date: LocalDate?) = launch { repo.setCheckDate(id, date) }
    fun saveItem(item: Item) = launch { repo.saveItem(item) }
    fun deleteItem(id: Long) = launch { repo.deleteItem(id) }
    fun deleteAllItems() = launch { repo.deleteAllItems() }
    fun resetInventory() = launch { repo.resetInventory() }
    fun saveReminder(r: Reminder) = launch { repo.saveReminder(r) }
    fun deleteReminder(id: Long) = launch { repo.deleteReminder(id) }
    /** Clears [shown] only if no newer message replaced it meanwhile. */
    fun consumeMessage(shown: UiMessage) { _message.compareAndSet(shown, null) }
    fun showMessage(text: String) { _message.value = UiMessage(text) }

    suspend fun markdown(): String = markdownReport(repo.allItems(), LocalDate.now())

    fun exportBackup(uri: Uri) = io("Couldn't save the backup") {
        val text = encodeBackup(repo.allItems(), repo.allReminders(), LocalDateTime.now())
        Files.write(app, uri, text)
        val n = repo.allItems().size
        showMessage("Backup saved · $n item${if (n == 1) "" else "s"}")
    }

    fun saveMarkdown(uri: Uri) = io("Couldn't save the Markdown file") {
        Files.write(app, uri, markdown())
        showMessage("Markdown saved")
    }

    fun pickImport(uri: Uri) = io(null) {
        val text = try {
            Files.read(app, uri, MAX_IMPORT_BYTES)
        } catch (e: FileTooLargeException) {
            _importError.value = "That file is too big to be an Inventory backup (over ${MAX_IMPORT_BYTES / 1024 / 1024} MB)."
            return@io
        } catch (e: Exception) {
            _importError.value = "Couldn't open that file."
            return@io
        }
        when (val r = decodeBackup(text)) {
            is BackupResult.Failed -> _importError.value = r.message
            is BackupResult.Ok -> _pendingImport.value =
                ImportPreview(r.items, r.reminders, r.exportedAt, r.warnings, Files.displayName(app, uri))
        }
    }

    fun confirmImport() {
        val p = _pendingImport.value ?: return
        _pendingImport.value = null
        io("Import failed. Your list was not changed.") {
            repo.replaceAll(p.items, p.reminders)
            showMessage(
                "Imported ${p.items.size} item${if (p.items.size == 1) "" else "s"} and " +
                    "${p.reminders.size} reminder${if (p.reminders.size == 1) "" else "s"}",
            )
        }
    }

    fun cancelImport() { _pendingImport.value = null }
    fun dismissImportError() { _importError.value = null }

    private fun launch(block: suspend () -> Unit) { viewModelScope.launch { block() } }

    private fun io(failure: String?, block: suspend () -> Unit) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try { block() } catch (e: Exception) {
                if (failure != null) showMessage(failure) else _importError.value = "Something went wrong reading that file."
            } finally { _busy.value = false }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as InventoryApp
                AppViewModel(app, app.repository)
            }
        }
    }
}
