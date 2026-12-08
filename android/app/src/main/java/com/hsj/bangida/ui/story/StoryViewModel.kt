package com.hsj.bangida.ui.story

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hsj.bangida.AppContainer
import com.hsj.bangida.domain.model.Comment
import com.hsj.bangida.domain.model.Story
import com.hsj.bangida.domain.model.StoryCursor
import com.hsj.bangida.domain.policy.CommentPolicy
import com.hsj.bangida.domain.policy.FirebaseNotConfiguredException
import com.hsj.bangida.domain.policy.StoryGuidePolicy
import kotlinx.coroutines.launch

class StoryViewModel(private val container: AppContainer) : ViewModel() {
    val stories = mutableStateListOf<Story>()
    var isEnd by mutableStateOf(false)
        private set
    var isLoading by mutableStateOf(false)
        private set
    var isRefreshing by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
    var needsAgreement by mutableStateOf(
        container.preferences.storyAgreementVersion() < StoryGuidePolicy.CURRENT_VERSION,
    )
        private set

    val isFirebaseAvailable get() = container.isFirebaseAvailable

    private var cursor: StoryCursor? = null
    private var hasLoadedOnce = false
    private val loadedIDs = HashSet<String>()

    fun agree() {
        container.preferences.setStoryAgreementVersion(StoryGuidePolicy.CURRENT_VERSION)
        needsAgreement = false
    }

    fun loadInitialIfNeeded() {
        if (hasLoadedOnce) return
        hasLoadedOnce = true
        viewModelScope.launch { fetch(reset = true) }
    }

    fun loadMoreIfNeeded(storyID: String) {
        if (storyID != stories.lastOrNull()?.id || isEnd) return
        viewModelScope.launch { fetch(reset = false) }
    }

    fun refresh() = viewModelScope.launch {
        isRefreshing = true
        cursor = null
        isEnd = false
        fetch(reset = true)
        isRefreshing = false
    }

    fun toggleLike(storyID: String) = viewModelScope.launch {
        runCatching { container.toggleStoryLikeUseCase(storyID) }
            .onSuccess {
                val index = stories.indexOfFirst { it.id == storyID }
                if (index >= 0) {
                    val story = stories[index]
                    val delta = if (story.isHearted) -1 else 1
                    stories[index] = story.copy(isHearted = !story.isHearted, heartCount = maxOf(0, story.heartCount + delta))
                }
                container.analyticsRepository.logEvent("Toggle_Heart")
            }
            .onFailure { handle(it) }
    }

    fun updateComments(storyID: String, count: Int, comments: List<Comment>) {
        val index = stories.indexOfFirst { it.id == storyID }
        if (index < 0) return
        stories[index] = stories[index].copy(
            commentCount = maxOf(0, count),
            previewComments = comments.take(CommentPolicy.PREVIEW_COUNT),
        )
    }

    private suspend fun fetch(reset: Boolean) {
        if (isLoading) return
        isLoading = true
        try {
            if (reset) loadedIDs.clear()
            val page = container.fetchStoriesUseCase(if (reset) null else cursor)
            val unique = page.stories.filter { loadedIDs.add(it.id) }
            if (reset) stories.clear()
            stories.addAll(unique)
            cursor = page.nextCursor
            isEnd = page.isEnd
        } catch (error: Exception) {
            handle(error)
        } finally {
            isLoading = false
        }
    }

    private fun handle(error: Throwable) {
        container.analyticsRepository.recordError(error, mapOf("function" to "StoryViewModel"))
        errorMessage = if (error is FirebaseNotConfiguredException) error.message else "스토리를 불러오지 못했어요. 잠시 후 다시 시도해 주세요."
    }
}
