package com.hsj.bangida.ui.write

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hsj.bangida.AppContainer
import com.hsj.bangida.domain.model.Category
import com.hsj.bangida.domain.util.DateFormats
import com.hsj.bangida.ui.common.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class WriteViewModel(
    private val container: AppContainer,
    initialCategory: Category,
    private val editingId: String?,
    initialDate: Long,
) : ViewModel() {
    var category by mutableStateOf(initialCategory)
        private set
    var date by mutableLongStateOf(DateFormats.startOfDay(initialDate))
    var content by mutableStateOf("")
    var newImage by mutableStateOf<Bitmap?>(null)
    var existingImage by mutableStateOf<File?>(null)
        private set
    var message by mutableStateOf<String?>(null)
    var isSaved by mutableStateOf(false)
        private set
    var isSaving by mutableStateOf(false)
        private set

    val hasImage: Boolean get() = newImage != null || existingImage != null
    val isEditing: Boolean get() = editingId != null

    init {
        if (editingId != null) {
            viewModelScope.launch {
                container.diaryRepository.findById(editingId)?.let { entry ->
                    category = entry.category
                    date = entry.date
                    content = entry.content
                    existingImage = entry.photoFileName
                        ?.let(container.imageRepository::imageFile)
                        ?.takeIf { it.isFile }
                }
            }
        }
    }

    fun save() {
        if (content.isBlank()) {
            message = "텍스트를 입력해주세요"
            return
        }
        if (isSaving) return
        isSaving = true
        container.analyticsRepository.logEvent("SaveData", mapOf("name" to "BangiDaLog", "full_text" to "Save Data"))
        viewModelScope.launch {
            runCatching {
                val photo = newImage?.let { withContext(Dispatchers.Default) { ImageUtils.jpeg(it, 50) } }
                withContext(Dispatchers.IO) {
                    if (editingId != null) {
                        container.updateDiaryUseCase(editingId, date, content, photo)
                    } else {
                        container.saveDiaryUseCase(category, date, content, photo)
                    }
                }
            }.onSuccess {
                isSaved = true
            }.onFailure {
                container.analyticsRepository.recordError(it, mapOf("function" to "WriteViewModel.save", "type" to category.raw))
                message = "저장하지 못했어요. 다시 시도해 주세요."
            }
            isSaving = false
        }
    }
}
