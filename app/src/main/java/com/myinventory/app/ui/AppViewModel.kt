package com.myinventory.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.myinventory.app.InventoryApp
import com.myinventory.app.data.Repository
import com.myinventory.app.domain.Item
import com.myinventory.app.domain.Reminder
import com.myinventory.app.domain.Status
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class AppViewModel(private val repo: Repository) : ViewModel() {
    val items: StateFlow<List<Item>?> =
        repo.items.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val reminders: StateFlow<List<Reminder>> =
        repo.reminders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _today = MutableStateFlow(LocalDate.now())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    /** Called on every resume so check dates are flagged when the app is opened. */
    fun refresh() {
        _today.value = LocalDate.now()
        viewModelScope.launch { repo.rescheduleAll() }
    }

    fun setStatus(id: Long, status: Status) = launch { repo.setStatus(id, status) }
    fun markBought(id: Long) = setStatus(id, Status.ENOUGH)
    fun markAllBought() = launch { repo.markAllBought() }
    fun setCheckDate(id: Long, date: LocalDate?) = launch { repo.setCheckDate(id, date) }
    fun saveItem(item: Item) = launch { repo.saveItem(item) }
    fun deleteItem(id: Long) = launch { repo.deleteItem(id) }
    fun deleteAllItems() = launch { repo.deleteAllItems() }
    fun resetInventory() = launch { repo.resetInventory() }
    fun saveReminder(r: Reminder) = launch { repo.saveReminder(r) }
    fun deleteReminder(id: Long) = launch { repo.deleteReminder(id) }

    private fun launch(block: suspend () -> Unit) { viewModelScope.launch { block() } }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as InventoryApp
                AppViewModel(app.repository)
            }
        }
    }
}
