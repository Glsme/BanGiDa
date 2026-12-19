package com.hsj.bangida.data.firebase

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.hsj.bangida.domain.model.Story
import com.hsj.bangida.domain.model.StoryCursor
import com.hsj.bangida.domain.model.StoryPage
import com.hsj.bangida.domain.policy.StoryPolicy
import com.hsj.bangida.domain.repository.StoryRepository
import com.hsj.bangida.domain.util.RelativeTimeFormatter
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import java.util.Date

/**
 * Firestore 스키마는 iOS와 같다.
 *   images/{storyID} { writerUUID, writerNickname, imageURL, text, createdAt, likeCount, commentCount }
 *   images/{storyID}/likes/{uid}, images/{storyID}/reports/{uid}
 * 첫 페이지는 좋아요 상위 3건, 이후는 최신순 10건씩.
 */
class FirebaseStoryRepository(
    private val db: FirebaseFirestore,
    private val storage: FirebaseStorage,
) : StoryRepository {
    private fun images() = db.collection("images")

    override suspend fun fetchStories(after: StoryCursor?, uid: String): StoryPage {
        if (after == null) {
            val top = images()
                .orderBy("likeCount", Query.Direction.DESCENDING)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(StoryPolicy.TOP_STORY_COUNT.toLong())
                .get().await()
            val liked = fetchLikedIDs(top.documents.map { it.id }, uid)
            val isEnd = top.isEmpty
            return StoryPage(parse(top, liked), if (isEnd) null else StoryCursor.initialTopStories(), isEnd)
        }

        var query = images()
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .orderBy(FieldPath.documentId(), Query.Direction.DESCENDING)
            .limit(StoryPolicy.PAGE_SIZE.toLong())
        if (!after.isInitialTopStories) {
            query = query.startAfter(Timestamp(after.createdAt), after.id)
        }
        val snapshot = query.get().await()
        val liked = fetchLikedIDs(snapshot.documents.map { it.id }, uid)
        val next = snapshot.documents.lastOrNull()?.let {
            StoryCursor(it.get("createdAt").asDate() ?: Date(), it.id)
        }
        return StoryPage(parse(snapshot, liked), next, snapshot.size() < StoryPolicy.PAGE_SIZE)
    }

    override suspend fun writeStory(image: ByteArray, text: String, nickname: String, uid: String) {
        val post = images().document()
        val reference = storage.reference.child("images/${post.id}")
        reference.putBytes(image, StorageMetadata.Builder().setContentType("image/jpeg").build()).await()
        val url = reference.downloadUrl.await()
        post.set(
            mapOf(
                "writerUUID" to uid,
                "writerNickname" to nickname,
                "imageURL" to url.toString(),
                "createdAt" to FieldValue.serverTimestamp(),
                "text" to text,
                "likeCount" to 0,
                "commentCount" to 0,
            ),
        ).await()
    }

    override suspend fun toggleLike(storyID: String, uid: String) {
        val story = images().document(storyID)
        val like = story.collection("likes").document(uid)
        db.runTransaction { transaction ->
            if (transaction.get(like).exists()) {
                transaction.delete(like)
                transaction.update(story, "likeCount", FieldValue.increment(-1))
            } else {
                transaction.set(like, mapOf("createdAt" to FieldValue.serverTimestamp()))
                transaction.update(story, "likeCount", FieldValue.increment(1))
            }
            null
        }.await()
    }

    override suspend fun report(
        storyID: String,
        uid: String,
        reason: String,
        targetAuthorUID: String,
        contentSnapshot: String,
    ) {
        val subReport = mutableMapOf<String, Any>("createdAt" to FieldValue.serverTimestamp())
        if (reason.isNotEmpty()) subReport["reason"] = reason
        images().document(storyID).collection("reports").document(uid).set(subReport).await()

        val topLevel = mutableMapOf<String, Any>(
            "targetType" to "story",
            "targetPath" to "images/$storyID",
            "storyID" to storyID,
            "targetAuthorUID" to targetAuthorUID,
            "reporterUID" to uid,
            "contentSnapshot" to contentSnapshot,
            "createdAt" to FieldValue.serverTimestamp(),
        )
        if (reason.isNotEmpty()) topLevel["reason"] = reason
        db.collection("reports").document().set(topLevel).await()
    }

    private fun parse(snapshot: QuerySnapshot, liked: Set<String>): List<Story> =
        snapshot.documents.mapNotNull { document ->
            val writerUID = document.getString("writerUUID") ?: return@mapNotNull null
            val nickname = document.getString("writerNickname") ?: return@mapNotNull null
            val imageURL = document.getString("imageURL") ?: return@mapNotNull null
            val text = document.getString("text") ?: return@mapNotNull null
            val likeCount = document.getLong("likeCount") ?: return@mapNotNull null
            val createdAt = document.get("createdAt").asDate() ?: Date()
            Story(
                id = document.id,
                writerUID = writerUID,
                imageURL = imageURL,
                time = RelativeTimeFormatter.format(createdAt),
                nickname = nickname,
                text = text,
                isHearted = document.id in liked,
                heartCount = likeCount.toInt(),
                commentCount = document.getLong("commentCount")?.toInt() ?: 0,
                previewComments = emptyList(),
            )
        }

    private suspend fun fetchLikedIDs(storyIDs: List<String>, uid: String): Set<String> = coroutineScope {
        storyIDs.map { id ->
            async { id.takeIf { images().document(id).collection("likes").document(uid).get().await().exists() } }
        }.awaitAll().filterNotNull().toSet()
    }
}
