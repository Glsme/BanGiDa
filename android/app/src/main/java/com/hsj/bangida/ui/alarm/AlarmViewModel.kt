package com.hsj.bangida.ui.alarm

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hsj.bangida.AppContainer
import com.hsj.bangida.domain.model.AlarmRepeat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AlarmViewModel(private val container: AppContainer, private val editingId: String?) : ViewModel() {
    var date by mutableLongStateOf((System.currentTimeMillis() / 60_000) * 60_000)
    var repeatRule by mutableStateOf(AlarmRepeat.NONE)
    var title by mutableStateOf("")
    var content by mutableStateOf("")
    var message by mutableStateOf<String?>(null)
    var isSaved by mutableStateOf(false)
        private set

    val canScheduleExactAlarms: Boolean get() = container.notificationRepository.canScheduleExactAlarms()

    init {
        if (editingId != null) {
            viewModelScope.launch {
                container.diaryRepository.findById(editingId)?.let {
                    date = it.date
                    repeatRule = it.repeatRule
                    title = it.alarmTitle.orEmpty()
                    content = it.content
                }
            }
        }
    }

    fun save() {
        when {
            title.isBlank() -> message = "제목을 입력해주세요."
            content.isBlank() -> message = "메모를 입력해주세요"
            else -> viewModelScope.launch {
                container.analyticsRepository.logEvent("SaveAlarm", mapOf("name" to "BangiDaLog", "full_text" to "Save Alarm"))
                runCatching {
                    withContext(Dispatchers.IO) {
                        if (editingId != null) {
                            container.updateAlarmUseCase(editingId, date, content, title, repeatRule)
                        } else {
                            container.saveAlarmUseCase(date, content, title, repeatRule)
                        }
                    }
                }.onSuccess { isSaved = true }
                    .onFailure {
                        container.analyticsRepository.recordError(it, mapOf("function" to "AlarmViewModel.save"))
                        message = "저장하지 못했어요. 다시 시도해 주세요."
                    }
            }
        }
    }
}
