package com.hsj.bangida.ui.story

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hsj.bangida.AppContainer
import com.hsj.bangida.domain.model.Comment
import com.hsj.bangida.domain.model.CommentCursor
import com.hsj.bangida.domain.policy.CommentError
import com.hsj.bangida.domain.policy.CommentPolicy
import com.hsj.bangida.domain.policy.FirebaseNotConfiguredException
import com.hsj.bangida.domain.policy.UserError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** 댓글 시트 상태 (iOS CommentViewModel). 시트를 열 때마다 새로 만든다. */
class CommentSheetState(
    private val container: AppContainer,
    private val scope: CoroutineScope,
    private val storyID: String,
    private val storyWriterUID: String,
    initialCount: Int,
    private val onChanged: (Int, List<Comment>) -> Unit,
    private val now: () -> Long = System::currentTimeMillis,
) {
    val comments = mutableStateListOf<Comment>()
    var isLoading by mutableStateOf(false)
        private set
    var isEnd by mutableStateOf(false)
        private set
    var isSending by mutableStateOf(false)
        private set
    var inputText by mutableStateOf("")
    var errorMessage by mutableStateOf<String?>(null)
    var commentCount by mutableIntStateOf(initialCount)
        private set

    private var cursor: CommentCursor? = null
    private var hasLoaded = false
    private var lastSentAt: Long? = null

    fun isMine(comment: Comment) = comment.authorUID == container.userRepository.loadUID()

    fun loadInitial() {
        if (hasLoaded) return
        hasLoaded = true
        scope.launch { fetch(reset = true) }
    }

    fun loadMoreIfNeeded(commentID: String) {
        if (commentID != comments.lastOrNull()?.id || isEnd) return
        scope.launch { fetch(reset = false) }
    }

    fun send() {
        if (isSending || inputText.isBlank()) return
        val last = lastSentAt
        if (last != null && now() - last < CommentPolicy.WRITE_COOLDOWN_MILLIS) {
            handle(CommentError.RateLimited)
            return
        }
        val text = inputText
        scope.launch {
            isSending = true
            try {
                val comment = container.writeCommentUseCase(storyID, text)
                comments.add(0, comment)
                inputText = ""
                lastSentAt = now()
                commentCount += 1
                notifyChanged()
                container.analyticsRepository.logEvent("Write_Comment")
            } catch (error: Exception) {
                handle(error)
            } finally {
                isSending = false
            }
        }
    }

    fun delete(comment: Comment) = scope.launch {
        try {
            container.deleteCommentUseCase(comment)
            comments.removeAll { it.id == comment.id }
            commentCount = maxOf(0, commentCount - 1)
            notifyChanged()
            container.analyticsRepository.logEvent("Delete_Comment")
        } catch (error: Exception) {
            handle(error)
        }
    }

    fun block(comment: Comment) = scope.launch {
        try {
            container.blockUserUseCase(comment.authorUID, comment.authorNickname)
            comments.removeAll { it.authorUID == comment.authorUID }
            container.analyticsRepository.logEvent("Block_User")
        } catch (error: Exception) {
            handle(error)
        }
    }

    private fun notifyChanged() = onChanged(commentCount, comments.take(CommentPolicy.PREVIEW_COUNT))

    private suspend fun fetch(reset: Boolean) {
        if (isLoading) return
        isLoading = true
        try {
            val page = container.fetchCommentsUseCase(storyID, if (reset) null else cursor)
            if (reset) comments.clear()
            comments.addAll(page.comments.filter { new -> comments.none { it.id == new.id } })
            cursor = page.nextCursor
            isEnd = page.isEnd || page.nextCursor == null
        } catch (error: Exception) {
            handle(error)
        } finally {
            isLoading = false
        }
    }

    private fun handle(error: Throwable) {
        container.analyticsRepository.recordError(error, mapOf("function" to "CommentSheetState"))
        errorMessage = when (error) {
            is CommentError, is UserError, is FirebaseNotConfiguredException -> error.message
            else -> "댓글을 처리하지 못했어요. 다시 시도해 주세요."
        }
    }
}
