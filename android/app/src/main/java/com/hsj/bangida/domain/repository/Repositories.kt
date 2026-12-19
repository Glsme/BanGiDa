package com.hsj.bangida.domain.repository

import com.hsj.bangida.domain.model.AlarmRepeat
import com.hsj.bangida.domain.model.AppIcon
import com.hsj.bangida.domain.model.BlockedUser
import com.hsj.bangida.domain.model.Category
import com.hsj.bangida.domain.model.Comment
import com.hsj.bangida.domain.model.CommentCursor
import com.hsj.bangida.domain.model.CommentPage
import com.hsj.bangida.domain.model.DiaryEntry
import com.hsj.bangida.domain.model.StoryCursor
import com.hsj.bangida.domain.model.StoryPage
import kotlinx.coroutines.flow.Flow
import java.io.File

interface DiaryRepository {
    fun observeByDay(dayMillis: Long): Flow<List<DiaryEntry>>
    fun observeByCategory(category: Category): Flow<List<DiaryEntry>>
    /** 기록이 있는 날짜(그날 0시 millis) 집합. 캘린더 점 표시에 쓴다. */
    fun observeEventDays(): Flow<Set<Long>>
    suspend fun fetchByCategory(category: Category): List<DiaryEntry>
    suspend fun findById(id: String): DiaryEntry?
    suspend fun save(entry: DiaryEntry)
    suspend fun update(entry: DiaryEntry)
    suspend fun delete(entry: DiaryEntry)
    suspend fun replaceAll(entries: List<DiaryEntry>)
    suspend fun deleteAll()
}

interface ImageRepository {
    fun imageFile(fileName: String): File
    fun loadImage(fileName: String): ByteArray?
    fun saveImage(fileName: String, data: ByteArray)
    fun removeImage(fileName: String)
    fun removeAll()
}

interface UserPreferencesRepository {
    fun getPetName(): String?
    fun setPetName(name: String)
    fun clearPetName()
    fun isFirstLaunchCompleted(): Boolean
    fun setFirstLaunchCompleted(completed: Boolean)
    fun storyAgreementVersion(): Int
    fun setStoryAgreementVersion(version: Int)
    fun observePetName(): Flow<String?>
}

interface NotificationRepository {
    fun isAuthorized(): Boolean
    fun canScheduleExactAlarms(): Boolean
    fun schedule(identifier: String, title: String, body: String, dateMillis: Long, repeatRule: AlarmRepeat)
    fun remove(identifier: String)
    fun removeAllPending()
    fun removeAllDelivered()
}

interface BackupRepository {
    /** 백업 zip 파일을 만들어 돌려준다. 형식은 iOS 백업과 호환된다. */
    suspend fun createBackup(): File
    suspend fun restore(zipBytes: java.io.InputStream)
}

interface AnalyticsRepository {
    fun logEvent(name: String, parameters: Map<String, Any?>? = null)
    fun recordError(error: Throwable, info: Map<String, Any?>? = null)
}

interface UserRepository {
    suspend fun signIn()
    suspend fun createUser()
    suspend fun updateLastSeenAt()
    suspend fun updateNickname(nickname: String)
    suspend fun updateFCMToken(token: String)
    suspend fun updateCommentNotificationEnabled(enabled: Boolean)
    suspend fun fetchCommentNotificationEnabled(): Boolean
    fun readNickname(): String?
    suspend fun checkRegistration(uid: String): Boolean
    fun loadUID(): String?
    suspend fun fetchBlockedUIDs(): Set<String>
    suspend fun fetchBlockedUsers(): List<BlockedUser>
    suspend fun block(uid: String, nickname: String)
    suspend fun unblock(uid: String)
}

interface StoryRepository {
    suspend fun fetchStories(after: StoryCursor?, uid: String): StoryPage
    suspend fun writeStory(image: ByteArray, text: String, nickname: String, uid: String)
    suspend fun toggleLike(storyID: String, uid: String)
    suspend fun report(storyID: String, uid: String, reason: String, targetAuthorUID: String, contentSnapshot: String)
}

interface CommentRepository {
    suspend fun fetchComments(storyID: String, after: CommentCursor?, limit: Int): CommentPage
    suspend fun fetchPreviewComments(storyIDs: List<String>, limit: Int): Map<String, List<Comment>>
    suspend fun writeComment(storyID: String, text: String, authorUID: String, authorNickname: String): Comment
    suspend fun deleteComment(storyID: String, commentID: String)
    suspend fun reportComment(
        storyID: String,
        commentID: String,
        reporterUID: String,
        targetAuthorUID: String,
        contentSnapshot: String,
        reason: String,
    )
}

interface ProfanityFilter {
    fun containsProhibitedWord(text: String): Boolean
}

interface AppIconRepository {
    val currentIcon: AppIcon
    fun apply(icon: AppIcon)
}

interface AppIconRemoteRepository {
    suspend fun activateFetchedIcon(): AppIcon
    suspend fun fetchForNextLaunch()
}

interface FcmTokenStore {
    fun pendingToken(): String?
    fun setPendingToken(token: String?)
    fun storedToken(uid: String): String?
    fun store(token: String, uid: String)
}
