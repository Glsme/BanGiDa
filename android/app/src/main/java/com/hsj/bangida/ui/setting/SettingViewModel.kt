package com.hsj.bangida.ui.setting

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hsj.bangida.AppContainer
import com.hsj.bangida.data.local.ImageRepositoryImpl
import com.hsj.bangida.ui.common.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

class SettingViewModel(private val container: AppContainer) : ViewModel() {
    val petName: StateFlow<String?> = container.preferences.observePetName()
        .stateIn(viewModelScope, SharingStarted.Eagerly, container.preferences.getPetName())

    /** 프로필 이미지를 바꿀 때마다 올려서 화면이 다시 읽게 한다. */
    var profileVersion by mutableIntStateOf(0)
        private set
    var isCommentNotificationEnabled by mutableStateOf(true)
        private set
    var message by mutableStateOf<String?>(null)
    var isWorking by mutableStateOf(false)
        private set

    val isFirebaseAvailable get() = container.isFirebaseAvailable
    val profileFile: File get() = container.imageRepository.imageFile(ImageRepositoryImpl.PROFILE_IMAGE)

    fun loadCommentNotificationEnabled() {
        if (!container.isFirebaseAvailable) return
        viewModelScope.launch {
            runCatching { container.commentNotificationSettingsUseCase.fetchEnabled() }
                .onSuccess { isCommentNotificationEnabled = it }
        }
    }

    fun changeCommentNotificationEnabled(enabled: Boolean) {
        val previous = isCommentNotificationEnabled
        isCommentNotificationEnabled = enabled
        viewModelScope.launch {
            runCatching { container.commentNotificationSettingsUseCase.update(enabled) }
                .onFailure {
                    if (isCommentNotificationEnabled == enabled) isCommentNotificationEnabled = previous
                    message = "댓글 알림 설정을 저장하지 못했어요. 다시 시도해 주세요."
                }
        }
    }

    fun saveProfileImage(bitmap: Bitmap) = viewModelScope.launch {
        runCatching {
            withContext(Dispatchers.IO) {
                container.imageRepository.saveImage(ImageRepositoryImpl.PROFILE_IMAGE, ImageUtils.jpeg(bitmap, 80))
            }
        }.onSuccess { profileVersion++ }
            .onFailure { message = "프로필 이미지 저장에 실패했습니다." }
    }

    fun rename(name: String) {
        container.preferences.setPetName(name)
        container.appScope.launch { runCatching { container.updateNicknameUseCase(name) } }
    }

    suspend fun createBackup(): File? = try {
        isWorking = true
        container.backupRepository.createBackup()
    } catch (error: Exception) {
        message = "백업 파일 생성에 실패했습니다.\n${error.message.orEmpty()}"
        null
    } finally {
        isWorking = false
    }

    /** 복구 성공 시 true. */
    suspend fun restore(open: () -> InputStream?): Boolean = try {
        isWorking = true
        val stream = withContext(Dispatchers.IO) { open() } ?: error("선택하신 파일에 오류가 있습니다.")
        stream.use { container.backupRepository.restore(it) }
        withContext(Dispatchers.IO) { container.restoreNotificationsUseCase() }
        profileVersion++
        true
    } catch (error: Exception) {
        container.analyticsRepository.recordError(error, mapOf("function" to "restore"))
        message = "${error.message.orEmpty()}\n복구에 실패하였습니다.\n다시 시도해 주세요.\n계속 실패 시 관리자에게 문의해주세요."
        false
    } finally {
        isWorking = false
    }

    suspend fun reset() {
        withContext(Dispatchers.IO) { container.resetDataUseCase() }
        profileVersion++
    }
}
