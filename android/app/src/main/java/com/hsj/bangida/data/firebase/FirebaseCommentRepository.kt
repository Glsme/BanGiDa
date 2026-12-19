package com.hsj.bangida.data.firebase

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.hsj.bangida.domain.model.Comment
import com.hsj.bangida.domain.model.CommentCursor
import com.hsj.bangida.domain.model.CommentPage
import com.hsj.bangida.domain.repository.CommentRepository
import com.hsj.bangida.domain.util.RelativeTimeFormatter
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import java.util.Date

/** images/{storyID}/comments/{commentID} { authorUID, authorNickname, text, createdAt } */
class FirebaseCommentRepository(private val db: FirebaseFirestore) : CommentRepository {
    private fun story(storyID: String) = db.collection("images").document(storyID)

    override suspend fun fetchComments(storyID: String, after: CommentCursor?, limit: Int): CommentPage {
        var query = story(storyID).collection("comments")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .orderBy(FieldPath.documentId(), Query.Direction.DESCENDING)
            .limit(limit.toLong())
        if (after != null) query = query.startAfter(Timestamp(after.createdAt), after.id)
        val snapshot = query.get().await()
        val next = snapshot.documents.lastOrNull()?.let { document ->
            document.get("createdAt").asDate()?.let { CommentCursor(it, document.id) }
        }
        return CommentPage(
            comments = snapshot.documents.mapNotNull { parse(it, storyID) },
            nextCursor = next,
            isEnd = snapshot.size() < limit,
        )
    }

    override suspend fun fetchPreviewComments(storyIDs: List<String>, limit: Int): Map<String, List<Comment>> =
        coroutineScope {
            storyIDs.map { storyID ->
                async {
                    val snapshot = story(storyID).collection("comments")
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .limit(limit.toLong())
                        .get().await()
                    storyID to snapshot.documents.mapNotNull { parse(it, storyID) }
                }
            }.awaitAll().toMap()
        }

    override suspend fun writeComment(storyID: String, text: String, authorUID: String, authorNickname: String): Comment {
        val storyReference = story(storyID)
        val commentReference = storyReference.collection("comments").document()
        db.runTransaction { transaction ->
            transaction.get(storyReference)
            transaction.set(
                commentReference,
                mapOf(
                    "authorUID" to authorUID,
                    "authorNickname" to authorNickname,
                    "text" to text,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            transaction.update(storyReference, "commentCount", FieldValue.increment(1))
            null
        }.await()
        return Comment(commentReference.id, storyID, authorUID, authorNickname, text, Date(), "방금 전")
    }

    override suspend fun deleteComment(storyID: String, commentID: String) {
        val storyReference = story(storyID)
        db.runTransaction { transaction ->
            transaction.get(storyReference)
            transaction.delete(storyReference.collection("comments").document(commentID))
            transaction.update(storyReference, "commentCount", FieldValue.increment(-1))
            null
        }.await()
    }

    override suspend fun reportComment(
        storyID: String,
        commentID: String,
        reporterUID: String,
        targetAuthorUID: String,
        contentSnapshot: String,
        reason: String,
    ) {
        val subReport = mutableMapOf<String, Any>("createdAt" to FieldValue.serverTimestamp())
        if (reason.isNotEmpty()) subReport["reason"] = reason
        story(storyID).collection("comments").document(commentID)
            .collection("reports").document(reporterUID)
            .set(subReport).await()

        val topLevel = mutableMapOf<String, Any>(
            "targetType" to "comment",
            "targetPath" to "images/$storyID/comments/$commentID",
            "storyID" to storyID,
            "commentID" to commentID,
            "targetAuthorUID" to targetAuthorUID,
            "reporterUID" to reporterUID,
            "contentSnapshot" to contentSnapshot,
            "createdAt" to FieldValue.serverTimestamp(),
        )
        if (reason.isNotEmpty()) topLevel["reason"] = reason
        db.collection("reports").document().set(topLevel).await()
    }

    private fun parse(document: DocumentSnapshot, storyID: String): Comment? {
        val authorUID = document.getString("authorUID") ?: return null
        val nickname = document.getString("authorNickname") ?: return null
        val text = document.getString("text") ?: return null
        val createdAt = document.get("createdAt").asDate() ?: return null
        return Comment(document.id, storyID, authorUID, nickname, text, createdAt, RelativeTimeFormatter.format(createdAt))
    }
}
