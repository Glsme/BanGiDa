package com.hsj.bangida.domain.model

import java.util.Date

data class Story(
    val id: String,
    val writerUID: String,
    val imageURL: String,
    val time: String,
    val nickname: String,
    val text: String,
    val isHearted: Boolean,
    val heartCount: Int,
    val commentCount: Int,
    val previewComments: List<Comment>,
)

data class StoryCursor(val createdAt: Date, val id: String) {
    val isInitialTopStories: Boolean get() = id == INITIAL_TOP_STORIES_ID

    companion object {
        const val INITIAL_TOP_STORIES_ID = "__INITIAL_TOP_STORIES__"
        fun initialTopStories() = StoryCursor(Date(0), INITIAL_TOP_STORIES_ID)
    }
}

data class StoryPage(val stories: List<Story>, val nextCursor: StoryCursor?, val isEnd: Boolean)

data class Comment(
    val id: String,
    val storyID: String,
    val authorUID: String,
    val authorNickname: String,
    val text: String,
    val createdAt: Date,
    val displayTime: String,
)

data class CommentCursor(val createdAt: Date, val id: String)

data class CommentPage(val comments: List<Comment>, val nextCursor: CommentCursor?, val isEnd: Boolean)

data class BlockedUser(
    val id: String,
    val nickname: String,
    val blockedAt: Date,
    val displayTime: String,
)

sealed interface ReportTarget {
    val storyID: String

    data class StoryTarget(override val storyID: String) : ReportTarget
    data class CommentTarget(override val storyID: String, val commentID: String) : ReportTarget
}
