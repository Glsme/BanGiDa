package com.hsj.bangida.data.firebase

import com.hsj.bangida.domain.model.AppIcon
import com.hsj.bangida.domain.model.BlockedUser
import com.hsj.bangida.domain.model.Comment
import com.hsj.bangida.domain.model.CommentCursor
import com.hsj.bangida.domain.model.CommentPage
import com.hsj.bangida.domain.model.StoryCursor
import com.hsj.bangida.domain.model.StoryPage
import com.hsj.bangida.domain.policy.FirebaseNotConfiguredException
import com.hsj.bangida.domain.repository.AppIconRemoteRepository
import com.hsj.bangida.domain.repository.CommentRepository
import com.hsj.bangida.domain.repository.StoryRepository
import com.hsj.bangida.domain.repository.UserPreferencesRepository
import com.hsj.bangida.domain.repository.UserRepository

/**
 * Firebase 설정 파일 없이 빌드했을 때의 대체 구현.
 * 로컬 기능(다이어리·알람·백업)은 그대로 쓰고, 서버 기능은 안내 메시지를 띄운다.
 */
class UnavailableUserRepository(private val preferences: UserPreferencesRepository) : UserRepository {
    private fun fail(): Nothing = throw FirebaseNotConfiguredException()
    override suspend fun signIn() = fail()
    override suspend fun createUser() = fail()
    override suspend fun updateLastSeenAt() = fail()
    override suspend fun updateNickname(nickname: String) = Unit
    override suspend fun updateFCMToken(token: String) = fail()
    override suspend fun updateCommentNotificationEnabled(enabled: Boolean) = fail()
    override suspend fun fetchCommentNotificationEnabled(): Boolean = fail()
    override fun readNickname(): String? = preferences.getPetName()
    override suspend fun checkRegistration(uid: String): Boolean = fail()
    override fun loadUID(): String? = null
    override suspend fun fetchBlockedUIDs(): Set<String> = fail()
    override suspend fun fetchBlockedUsers(): List<BlockedUser> = fail()
    override suspend fun block(uid: String, nickname: String) = fail()
    override suspend fun unblock(uid: String) = fail()
}

object UnavailableStoryRepository : StoryRepository {
    override suspend fun fetchStories(after: StoryCursor?, uid: String): StoryPage = throw FirebaseNotConfiguredException()
    override suspend fun writeStory(image: ByteArray, text: String, nickname: String, uid: String) =
        throw FirebaseNotConfiguredException()
    override suspend fun toggleLike(storyID: String, uid: String) = throw FirebaseNotConfiguredException()
    override suspend fun report(storyID: String, uid: String, reason: String, targetAuthorUID: String, contentSnapshot: String) =
        throw FirebaseNotConfiguredException()
}

object UnavailableCommentRepository : CommentRepository {
    override suspend fun fetchComments(storyID: String, after: CommentCursor?, limit: Int): CommentPage =
        throw FirebaseNotConfiguredException()
    override suspend fun fetchPreviewComments(storyIDs: List<String>, limit: Int): Map<String, List<Comment>> =
        throw FirebaseNotConfiguredException()
    override suspend fun writeComment(storyID: String, text: String, authorUID: String, authorNickname: String): Comment =
        throw FirebaseNotConfiguredException()
    override suspend fun deleteComment(storyID: String, commentID: String) = throw FirebaseNotConfiguredException()
    override suspend fun reportComment(
        storyID: String,
        commentID: String,
        reporterUID: String,
        targetAuthorUID: String,
        contentSnapshot: String,
        reason: String,
    ) = throw FirebaseNotConfiguredException()
}

object DefaultAppIconRemoteRepository : AppIconRemoteRepository {
    override suspend fun activateFetchedIcon(): AppIcon = AppIcon.DEFAULT
    override suspend fun fetchForNextLaunch() = Unit
}
