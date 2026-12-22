package com.hsj.bangida.domain.usecase

import com.hsj.bangida.domain.model.AlarmRepeat
import com.hsj.bangida.domain.model.Category
import com.hsj.bangida.domain.model.DiaryEntry
import com.hsj.bangida.domain.repository.DiaryRepository
import com.hsj.bangida.domain.repository.ImageRepository
import com.hsj.bangida.domain.repository.NotificationRepository
import com.hsj.bangida.domain.repository.UserPreferencesRepository
import com.hsj.bangida.domain.util.ObjectIdGenerator

const val UNKNOWN_ANIMAL_NAME = "신원 미상"

class SaveDiaryUseCase(
    private val diaryRepository: DiaryRepository,
    private val imageRepository: ImageRepository,
    private val preferences: UserPreferencesRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(category: Category, date: Long, content: String, photo: ByteArray?): DiaryEntry {
        val id = ObjectIdGenerator.generate()
        val fileName = photo?.let { "$id.jpg" }
        if (photo != null && fileName != null) imageRepository.saveImage(fileName, photo)
        val entry = DiaryEntry(
            id = id,
            category = category,
            date = date,
            registeredDate = now(),
            animalName = preferences.getPetName() ?: UNKNOWN_ANIMAL_NAME,
            content = content,
            photoFileName = fileName,
            alarmTitle = null,
            repeatRule = AlarmRepeat.NONE,
        )
        diaryRepository.save(entry)
        return entry
    }
}

class UpdateDiaryUseCase(
    private val diaryRepository: DiaryRepository,
    private val imageRepository: ImageRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(id: String, date: Long, content: String, newPhoto: ByteArray?) {
        val existing = diaryRepository.findById(id) ?: return
        var updated = existing.copy(date = date, registeredDate = now(), content = content)
        if (newPhoto != null) {
            val fileName = "${existing.id}.jpg"
            imageRepository.saveImage(fileName, newPhoto)
            updated = updated.copy(photoFileName = fileName)
        }
        diaryRepository.update(updated)
    }
}

class DeleteDiaryUseCase(
    private val diaryRepository: DiaryRepository,
    private val imageRepository: ImageRepository,
    private val notificationRepository: NotificationRepository,
) {
    suspend operator fun invoke(entry: DiaryEntry) {
        if (entry.category == Category.ALARM) notificationRepository.remove(entry.id)
        entry.photoFileName?.takeIf { it.isNotEmpty() }?.let(imageRepository::removeImage)
        diaryRepository.delete(entry)
    }
}

class SaveAlarmUseCase(
    private val diaryRepository: DiaryRepository,
    private val notificationRepository: NotificationRepository,
    private val preferences: UserPreferencesRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(date: Long, content: String, title: String, repeatRule: AlarmRepeat): DiaryEntry {
        val entry = DiaryEntry(
            id = ObjectIdGenerator.generate(),
            category = Category.ALARM,
            date = date,
            registeredDate = now(),
            animalName = preferences.getPetName() ?: UNKNOWN_ANIMAL_NAME,
            content = content,
            photoFileName = null,
            alarmTitle = title,
            repeatRule = repeatRule,
        )
        diaryRepository.save(entry)
        if (date > now() || repeatRule != AlarmRepeat.NONE) {
            notificationRepository.schedule(entry.id, title, content, date, repeatRule)
        }
        return entry
    }
}

class UpdateAlarmUseCase(
    private val diaryRepository: DiaryRepository,
    private val notificationRepository: NotificationRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(id: String, date: Long, content: String, title: String, repeatRule: AlarmRepeat) {
        val existing = diaryRepository.findById(id) ?: return
        val updated = existing.copy(
            date = date,
            registeredDate = now(),
            content = content,
            alarmTitle = title,
            repeatRule = repeatRule,
        )
        diaryRepository.update(updated)
        notificationRepository.remove(id)
        if (date > now() || repeatRule != AlarmRepeat.NONE) {
            notificationRepository.schedule(id, title, content, date, repeatRule)
        }
    }
}

/** 복구·재부팅 뒤 알람을 다시 예약한다. */
class RestoreNotificationsUseCase(
    private val diaryRepository: DiaryRepository,
    private val notificationRepository: NotificationRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke() {
        notificationRepository.removeAllPending()
        diaryRepository.fetchByCategory(Category.ALARM)
            .filter { it.date > now() || it.repeatRule != AlarmRepeat.NONE }
            .forEach {
                notificationRepository.schedule(it.id, it.alarmTitle ?: it.animalName, it.content, it.date, it.repeatRule)
            }
    }
}

class ResetDataUseCase(
    private val diaryRepository: DiaryRepository,
    private val notificationRepository: NotificationRepository,
    private val preferences: UserPreferencesRepository,
    private val imageRepository: ImageRepository,
) {
    suspend operator fun invoke() {
        preferences.setFirstLaunchCompleted(false)
        preferences.clearPetName()
        notificationRepository.removeAllPending()
        notificationRepository.removeAllDelivered()
        diaryRepository.deleteAll()
        imageRepository.removeAll()
    }
}
