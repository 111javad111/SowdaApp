package com.example.arioonefactor.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arioonefactor.data.local.db.entities.PurchaseReminder
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import com.example.arioonefactor.repository.ReminderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReminderViewModel @Inject constructor(
    private val repo: ReminderRepository
) : ViewModel() {

    val reminders: StateFlow<List<PurchaseReminder>> =
        repo.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addReminder(
        title: String, buyerId: Int?, buyerName: String, note: String,
        checklist: List<String>, due: JalaliCalendar.JalaliDate?
    ) {
        viewModelScope.launch {
            repo.addReminder(title, buyerId, buyerName, note, checklist, due)
        }
    }

    fun toggleDone(reminder: PurchaseReminder) {
        viewModelScope.launch { repo.setDone(reminder.id, !reminder.done) }
    }

    fun delete(reminder: PurchaseReminder) {
        viewModelScope.launch { repo.delete(reminder.id) }
    }

    fun checklistOf(reminder: PurchaseReminder): List<String> =
        ReminderRepository.decodeChecklist(reminder.checklistJson)
}
