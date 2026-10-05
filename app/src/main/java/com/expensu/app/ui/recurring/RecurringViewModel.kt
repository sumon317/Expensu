package com.expensu.app.ui.recurring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.dao.CategoryDao
import com.expensu.app.data.local.entity.CategoryEntity
import com.expensu.app.data.local.entity.RecurringEntity
import com.expensu.app.data.recurring.RecurringSchedule
import com.expensu.app.data.repository.RecurringRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RecurringViewModel @Inject constructor(
    private val recurrings: RecurringRepository,
    categoryDao: CategoryDao
) : ViewModel() {

    val items: StateFlow<List<RecurringEntity>> = recurrings.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = categoryDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun nextDueOf(item: RecurringEntity): Long = RecurringSchedule.nextDue(item)

    fun save(item: RecurringEntity) {
        viewModelScope.launch { recurrings.upsert(item) }
    }

    fun toggleActive(item: RecurringEntity) {
        viewModelScope.launch { recurrings.update(item.copy(isActive = !item.isActive)) }
    }

    fun delete(item: RecurringEntity) {
        viewModelScope.launch { recurrings.delete(item) }
    }
}
