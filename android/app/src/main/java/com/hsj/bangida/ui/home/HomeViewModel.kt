package com.hsj.bangida.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hsj.bangida.AppContainer
import com.hsj.bangida.domain.model.Category
import com.hsj.bangida.domain.model.DiaryEntry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(private val container: AppContainer) : ViewModel() {
    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    /** 선택한 날짜의 기록을 카테고리 순서대로 묶는다 (비어 있는 카테고리는 뺀다). */
    val sections: StateFlow<List<Pair<Category, List<DiaryEntry>>>> = _selectedDate
        .flatMapLatest { container.diaryRepository.observeByDay(CalendarMath.toMillis(it)) }
        .map { entries ->
            val grouped = entries.groupBy { it.category }
            Category.entries.mapNotNull { category -> grouped[category]?.let { category to it } }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val eventDays: StateFlow<Set<LocalDate>> = container.diaryRepository.observeEventDays()
        .map { days -> days.mapTo(HashSet()) { CalendarMath.fromMillis(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun select(date: LocalDate) {
        _selectedDate.value = date
    }

    fun imageFile(name: String): File = container.imageRepository.imageFile(name)

    fun delete(entry: DiaryEntry) = viewModelScope.launch {
        runCatching { container.deleteDiaryUseCase(entry) }
            .onFailure { container.analyticsRepository.recordError(it, mapOf("function" to "HomeViewModel.delete")) }
    }

    fun logAppOpen() = container.analyticsRepository.logEvent("AppOpen")
}
