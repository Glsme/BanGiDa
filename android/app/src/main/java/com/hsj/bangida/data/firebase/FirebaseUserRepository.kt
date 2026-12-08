package com.hsj.bangida.data.firebase

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.hsj.bangida.domain.model.BlockedUser
import com.hsj.bangida.domain.policy.UserError
import com.hsj.bangida.domain.repository.UserPreferencesRepository
import com.hsj.bangida.domain.repository.UserRepository
import com.hsj.bangida.domain.util.RelativeTimeFormatter
import kotlinx.coroutines.tasks.await
import java.util.Date

class FirebaseUserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val preferences: UserPreferencesRepository,
) : UserRepository {
    private fun users() = db.collection("users")
    private fun requireUid() = loadUID() ?: throw UserError.EmptyUID

    override suspend fun signIn() {
        auth.signInAnonymously().await()
    }

    override suspend fun createUser() {
        val reference = users().document(requireUid())
        val snapshot = reference.get().await()
        if (snapshot.exists()) {
            reference.update("lastSeenAt", Date()).await()
            return
        }
        reference.set(
            mapOf(
                "nickname" to (preferences.getPetName() ?: ""),
                "createAt" to Date(),
                "lastSeenAt" to Date(),
                "commentNotificationEnabled" to true,
            ),
        ).await()
    }

    override suspend fun updateLastSeenAt() {
        users().document(requireUid()).update("lastSeenAt", Date()).await()
    }

    override suspend fun updateNickname(nickname: String) {
        users().document(requireUid()).update("nickname", nickname).await()
    }

    override suspend fun updateFCMToken(token: String) {
        users().document(requireUid()).set(
            mapOf("fcmToken" to token, "fcmTokenUpdatedAt" to FieldValue.serverTimestamp()),
            SetOptions.merge(),
        ).await()
    }

    override suspend fun updateCommentNotificationEnabled(enabled: Boolean) {
        users().document(requireUid())
            .set(mapOf("commentNotificationEnabled" to enabled), SetOptions.merge())
            .await()
    }

    override suspend fun fetchCommentNotificationEnabled(): Boolean =
        users().document(requireUid()).get().await().getBoolean("commentNotificationEnabled") ?: true

    override fun readNickname(): String? = preferences.getPetName()

    override suspend fun checkRegistration(uid: String): Boolean =
        users().document(uid).get().await().data != null

    override fun loadUID(): String? = auth.currentUser?.uid

    override suspend fun fetchBlockedUIDs(): Set<String> =
        users().document(requireUid()).collection("blocks").get().await().documents.mapTo(HashSet()) { it.id }

    override suspend fun fetchBlockedUsers(): List<BlockedUser> =
        users().document(requireUid()).collection("blocks")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get().await().documents
            .map { document ->
                val blockedAt = document.getTimestamp("createdAt")?.toDate() ?: Date()
                val nickname = document.getString("nickname").orEmpty().ifEmpty { "알 수 없는 사용자" }
                BlockedUser(document.id, nickname, blockedAt, RelativeTimeFormatter.format(blockedAt))
            }

    override suspend fun block(uid: String, nickname: String) {
        users().document(requireUid()).collection("blocks").document(uid)
            .set(mapOf("nickname" to nickname, "createdAt" to FieldValue.serverTimestamp()))
            .await()
    }

    override suspend fun unblock(uid: String) {
        users().document(requireUid()).collection("blocks").document(uid).delete().await()
    }
}

internal fun Any?.asDate(): Date? = when (this) {
    is Timestamp -> toDate()
    is Date -> this
    else -> null
}
