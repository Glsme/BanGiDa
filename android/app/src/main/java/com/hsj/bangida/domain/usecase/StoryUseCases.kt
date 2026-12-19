package com.hsj.bangida.domain.usecase

import com.hsj.bangida.domain.model.BlockedUser
import com.hsj.bangida.domain.model.Comment
import com.hsj.bangida.domain.model.CommentCursor
import com.hsj.bangida.domain.model.CommentPage
import com.hsj.bangida.domain.model.ReportTarget
import com.hsj.bangida.domain.model.StoryCursor
import com.hsj.bangida.domain.model.StoryPage
import com.hsj.bangida.domain.policy.CommentError
import com.hsj.bangida.domain.policy.CommentPolicy
import com.hsj.bangida.domain.policy.UserError
import com.hsj.bangida.domain.repository.CommentRepository
import com.hsj.bangida.domain.repository.FcmTokenStore
import com.hsj.bangida.domain.repository.ProfanityFilter
import com.hsj.bangida.domain.repository.StoryRepository
import com.hsj.bangida.domain.repository.UserRepository

/** UID가 없으면 사용자 문서를 만들고 UID를 돌려준다. iOS UseCase들의 공통 전처리. */
internal suspend fun UserRepository.requireUID(): String {
    if (loadUID().isNullOrEmpty()) createUser()
    return loadUID()?.takeIf { it.isNotEmpty() } ?: throw UserError.EmptyUID
}

class FetchStoriesUseCase(
    private val storyRepository: StoryRepository,
    private val commentRepository: CommentRepository,
    private val userRepository: UserRepository,
) {
    suspend operator fun invoke(after: StoryCursor?): StoryPage {
        val uid = userRepository.requireUID()
        val page = storyRepository.fetchStories(after, uid)
        val blocked = userRepository.fetchBlockedUIDs()
        val visible = page.stories.filterNot { it.writerUID in blocked }
        val previews = commentRepository.fetchPreviewComments(visible.map { it.id }, CommentPolicy.PREVIEW_COUNT)
        val merged = visible.map { story ->
            story.copy(previewComments = previews[story.id].orEmpty().filterNot { it.authorUID in blocked })
        }
        return StoryPage(merged, page.nextCursor, page.isEnd)
    }
}

class WriteStoryUseCase(
    private val storyRepository: StoryRepository,
    private val userRepository: UserRepository,
) {
    suspend operator fun invoke(image: ByteArray, text: String) {
        val uid = userRepository.requireUID()
        val nickname = userRepository.readNickname() ?: throw UserError.EmptyNickname
        storyRepository.writeStory(image, text, nickname, uid)
    }
}

class ToggleStoryLikeUseCase(
    private val storyRepository: StoryRepository,
    private val userRepository: UserRepository,
) {
    suspend operator fun invoke(storyID: String) {
        storyRepository.toggleLike(storyID, userRepository.requireUID())
    }
}

class ReportUseCase(
    private val storyRepository: StoryRepository,
    private val commentRepository: CommentRepository,
    private val userRepository: UserRepository,
) {
    suspend operator fun invoke(target: ReportTarget, reason: String, targetAuthorUID: String, contentSnapshot: String) {
        val uid = userRepository.requireUID()
        when (target) {
            is ReportTarget.StoryTarget ->
                storyRepository.report(target.storyID, uid, reason, targetAuthorUID, contentSnapshot)
            is ReportTarget.CommentTarget ->
                commentRepository.reportComment(
                    storyID = target.storyID,
                    commentID = target.commentID,
                    reporterUID = uid,
                    targetAuthorUID = targetAuthorUID,
                    contentSnapshot = contentSnapshot,
                    reason = reason,
                )
        }
    }
}

class FetchCommentsUseCase(
    private val commentRepository: CommentRepository,
    private val userRepository: UserRepository,
) {
    suspend operator fun invoke(storyID: String, after: CommentCursor?): CommentPage {
        val page = commentRepository.fetchComments(storyID, after, CommentPolicy.PAGE_SIZE)
        val blocked = userRepository.fetchBlockedUIDs()
        return page.copy(comments = page.comments.filterNot { it.authorUID in blocked })
    }
}

class WriteCommentUseCase(
    private val commentRepository: CommentRepository,
    private val userRepository: UserRepository,
    private val profanityFilter: ProfanityFilter,
) {
    suspend operator fun invoke(storyID: String, text: String): Comment {
        val uid = userRepository.requireUID()
        val nickname = userRepository.readNickname() ?: throw UserError.EmptyNickname
        val trimmed = text.trim()
        if (trimmed.isEmpty()) throw CommentError.EmptyText
        if (trimmed.length > CommentPolicy.MAX_LENGTH) throw CommentError.TextTooLong
        if (profanityFilter.containsProhibitedWord(trimmed)) throw CommentError.ContainsProhibitedWord
        return commentRepository.writeComment(storyID, trimmed, uid, nickname)
    }
}

class DeleteCommentUseCase(
    private val commentRepository: CommentRepository,
    private val userRepository: UserRepository,
) {
    suspend operator fun invoke(comment: Comment) {
        val uid = userRepository.requireUID()
        if (comment.authorUID != uid) throw CommentError.NotAuthor
        commentRepository.deleteComment(comment.storyID, comment.id)
    }
}

class BlockUserUseCase(private val userRepository: UserRepository) {
    suspend operator fun invoke(targetUID: String, nickname: String) {
        userRepository.requireUID()
        userRepository.block(targetUID, nickname)
    }
}

class UnblockUserUseCase(private val userRepository: UserRepository) {
    suspend operator fun invoke(targetUID: String) {
        userRepository.requireUID()
        userRepository.unblock(targetUID)
    }
}

class FetchBlockedUsersUseCase(private val userRepository: UserRepository) {
    suspend operator fun invoke(): List<BlockedUser> {
        userRepository.requireUID()
        return userRepository.fetchBlockedUsers().map {
            if (it.nickname.isEmpty()) it.copy(nickname = "알 수 없는 사용자") else it
        }
    }
}

class CommentNotificationSettingsUseCase(private val userRepository: UserRepository) {
    suspend fun fetchEnabled(): Boolean {
        userRepository.requireUID()
        return userRepository.fetchCommentNotificationEnabled()
    }

    suspend fun update(enabled: Boolean) {
        userRepository.requireUID()
        userRepository.updateCommentNotificationEnabled(enabled)
    }
}

/** 앱 시작 시: 등록 여부 확인 → 미등록이면 익명 로그인 + 사용자 문서 생성. */
class EnsureUserRegisteredUseCase(private val userRepository: UserRepository) {
    suspend operator fun invoke() {
        val uid = userRepository.loadUID()
        val registered = uid != null && userRepository.checkRegistration(uid)
        if (registered) {
            userRepository.updateLastSeenAt()
        } else {
            userRepository.signIn()
            userRepository.createUser()
        }
    }
}

class UpdateNicknameUseCase(private val userRepository: UserRepository) {
    suspend operator fun invoke(nickname: String) = userRepository.updateNickname(nickname)
}

/** FCM 토큰은 UID가 생기기 전이면 보류했다가 등록 후 저장한다. 같은 토큰은 다시 쓰지 않는다. */
class UpdateFCMTokenUseCase(
    private val userRepository: UserRepository,
    private val store: FcmTokenStore,
) {
    suspend operator fun invoke(token: String) {
        if (token.isEmpty()) return
        val uid = userRepository.loadUID()
        if (uid.isNullOrEmpty()) {
            store.setPendingToken(token)
            return
        }
        saveIfNeeded(token, uid)
    }

    suspend fun flushPendingToken() {
        val token = store.pendingToken()?.takeIf { it.isNotEmpty() } ?: return
        val uid = userRepository.loadUID()?.takeIf { it.isNotEmpty() } ?: return
        saveIfNeeded(token, uid)
        store.setPendingToken(null)
    }

    private suspend fun saveIfNeeded(token: String, uid: String) {
        if (store.storedToken(uid) == token) return
        userRepository.updateFCMToken(token)
        store.store(token, uid)
    }
}
