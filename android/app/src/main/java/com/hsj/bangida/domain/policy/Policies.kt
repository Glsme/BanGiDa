package com.hsj.bangida.domain.policy

object CommentPolicy {
    const val MAX_LENGTH = 300
    const val PREVIEW_COUNT = 2
    const val PAGE_SIZE = 20
    const val WRITE_COOLDOWN_MILLIS = 3_000L
}

object StoryPolicy {
    const val MAX_TEXT_LENGTH = 100
    const val TOP_STORY_COUNT = 3
    const val PAGE_SIZE = 10
}

object StoryGuidePolicy {
    /** 1: 사진 정책만, 2: 댓글 정책 포함 */
    const val CURRENT_VERSION = 2
}

sealed class CommentError(message: String) : Exception(message) {
    object EmptyText : CommentError("댓글 내용을 입력해 주세요.")
    object TextTooLong : CommentError("댓글은 300자까지 입력할 수 있어요.")
    object ContainsProhibitedWord : CommentError("사용할 수 없는 표현이 포함되어 있어요")
    object RateLimited : CommentError("잠시 후 다시 전송해 주세요.")
    object NotAuthor : CommentError("본인이 작성한 댓글만 삭제할 수 있어요.")
}

sealed class UserError(message: String) : Exception(message) {
    object EmptyUID : UserError("사용자 정보를 확인하지 못했어요.")
    object EmptyNickname : UserError("반려동물 이름을 먼저 등록해 주세요.")
}

class FirebaseNotConfiguredException :
    IllegalStateException("Firebase 설정(google-services.json)이 없어 서버 기능을 사용할 수 없어요.")
