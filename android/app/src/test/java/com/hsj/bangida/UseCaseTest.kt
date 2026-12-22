package com.hsj.bangida

import com.hsj.bangida.domain.model.BlockedUser
import com.hsj.bangida.domain.model.Comment
import com.hsj.bangida.domain.model.CommentCursor
import com.hsj.bangida.domain.model.CommentPage
import com.hsj.bangida.domain.policy.CommentError
import com.hsj.bangida.domain.policy.UserError
import com.hsj.bangida.domain.repository.CommentRepository
import com.hsj.bangida.domain.repository.FcmTokenStore
import com.hsj.bangida.domain.repository.ProfanityFilter
import com.hsj.bangida.domain.repository.UserRepository
import com.hsj.bangida.domain.usecase.DeleteCommentUseCase
import com.hsj.bangida.domain.usecase.UpdateFCMTokenUseCase
import com.hsj.bangida.domain.usecase.WriteCommentUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.Date

private class FakeUserRepository(var uid: String? = "me", var nickname: String? = "초코") : UserRepository {
    var createdUsers = 0
    val uploadedTokens = mutableListOf<String>()
    override suspend fun signIn() {}
    override suspend fun createUser() { createdUsers++; if (uid == null) uid = "new-user" }
    override suspend fun updateLastSeenAt() {}
    override suspend fun updateNickname(nickname: String) { this.nickname = nickname }
    override suspend fun updateFCMToken(token: String) { uploadedTokens += token }
    override suspend fun updateCommentNotificationEnabled(enabled: Boolean) {}
    override suspend fun fetchCommentNotificationEnabled() = true
    override fun readNickname() = nickname
    override suspend fun checkRegistration(uid: String) = true
    override fun loadUID() = uid
    override suspend fun fetchBlockedUIDs() = emptySet<String>()
    override suspend fun fetchBlockedUsers() = emptyList<BlockedUser>()
    override suspend fun block(uid: String, nickname: String) {}
    override suspend fun unblock(uid: String) {}
}

private class FakeCommentRepository : CommentRepository {
    val written = mutableListOf<Pair<String, String>>()
    val deleted = mutableListOf<String>()
    override suspend fun fetchComments(storyID: String, after: CommentCursor?, limit: Int) = CommentPage(emptyList(), null, true)
    override suspend fun fetchPreviewComments(storyIDs: List<String>, limit: Int) = emptyMap<String, List<Comment>>()
    override suspend fun writeComment(storyID: String, text: String, authorUID: String, authorNickname: String): Comment {
        written += storyID to text
        return comment(storyID, authorUID, text)
    }
    override suspend fun deleteComment(storyID: String, commentID: String) { deleted += commentID }
    override suspend fun reportComment(
        storyID: String, commentID: String, reporterUID: String, targetAuthorUID: String, contentSnapshot: String, reason: String,
    ) {}
}

private fun comment(storyID: String, authorUID: String, text: String = "hi") =
    Comment("c1", storyID, authorUID, "닉네임", text, Date(), "방금 전")

private class FakeTokenStore : FcmTokenStore {
    var pending: String? = null
    val stored = mutableMapOf<String, String>()
    override fun pendingToken() = pending
    override fun setPendingToken(token: String?) { pending = token }
    override fun storedToken(uid: String) = stored[uid]
    override fun store(token: String, uid: String) { stored[uid] = token }
}

private suspend inline fun <reified E : Throwable> assertThrows(block: () -> Unit) {
    try {
        block()
        fail("Expected ${E::class.simpleName}")
    } catch (e: Throwable) {
        if (e !is E) throw e
    }
}

class WriteCommentUseCaseTest {
    private val comments = FakeCommentRepository()
    private val users = FakeUserRepository()
    private val filter = object : ProfanityFilter {
        override fun containsProhibitedWord(text: String) = text.contains("바보")
    }
    private val useCase = WriteCommentUseCase(comments, users, filter)

    @Test fun trimsAndWrites() = runTest {
        useCase("story", "  귀여워요  ")
        assertEquals(listOf("story" to "귀여워요"), comments.written)
    }

    @Test fun rejectsInvalidText() = runTest {
        assertThrows<CommentError.EmptyText> { useCase("story", "   ") }
        assertThrows<CommentError.TextTooLong> { useCase("story", "가".repeat(301)) }
        assertThrows<CommentError.ContainsProhibitedWord> { useCase("story", "바보야") }
        assertTrue(comments.written.isEmpty())
    }

    @Test fun allowsExactlyMaxLength() = runTest {
        useCase("story", "가".repeat(300))
        assertEquals(1, comments.written.size)
    }

    @Test fun requiresNickname() = runTest {
        users.nickname = null
        assertThrows<UserError.EmptyNickname> { useCase("story", "안녕") }
    }

    @Test fun createsUserWhenUidMissing() = runTest {
        users.uid = null
        useCase("story", "안녕")
        assertEquals(1, users.createdUsers)
    }
}

class DeleteCommentUseCaseTest {
    @Test fun onlyAuthorCanDelete() = runTest {
        val comments = FakeCommentRepository()
        val useCase = DeleteCommentUseCase(comments, FakeUserRepository(uid = "me"))
        assertThrows<CommentError.NotAuthor> { useCase(comment("s", authorUID = "someone-else")) }
        useCase(comment("s", authorUID = "me"))
        assertEquals(listOf("c1"), comments.deleted)
    }
}

class UpdateFCMTokenUseCaseTest {
    @Test fun keepsTokenPendingUntilSignedIn() = runTest {
        val users = FakeUserRepository(uid = null)
        val store = FakeTokenStore()
        val useCase = UpdateFCMTokenUseCase(users, store)

        useCase("token-1")
        assertEquals("token-1", store.pending)
        assertTrue(users.uploadedTokens.isEmpty())

        users.uid = "me"
        useCase.flushPendingToken()
        assertEquals(listOf("token-1"), users.uploadedTokens)
        assertNull(store.pending)
        assertEquals("token-1", store.stored["me"])
    }

    @Test fun skipsUploadWhenTokenUnchanged() = runTest {
        val users = FakeUserRepository()
        val store = FakeTokenStore().apply { stored["me"] = "token-1" }
        val useCase = UpdateFCMTokenUseCase(users, store)
        useCase("token-1")
        useCase("")
        assertTrue(users.uploadedTokens.isEmpty())
        useCase("token-2")
        assertEquals(listOf("token-2"), users.uploadedTokens)
    }
}
