package com.hsj.bangida.domain.model

/**
 * 기록 카테고리. `raw` 값은 iOS(Realm `type`)와 동일하게 저장되므로
 * 백업 파일을 두 플랫폼에서 주고받을 수 있다. 순서를 바꾸면 안 된다.
 */
enum class Category(val raw: Int, val title: String, val placeholder: String) {
    MEMO(0, "메모", "오늘 있었던 일을 적어주세요."),
    ALARM(1, "알람", "알람 메모를 적어주세요."),
    GROWTH(2, "성장 일기", "반려동물의 성장을 기록해주세요."),
    SHOWER(3, "목욕", "오늘 목욕할 때 있었던 일을 적어주세요."),
    HOSPITAL(4, "진료 기록/ 약", "진료 기록 / 약 복용 기록을 적어주세요."),
    ABNORMAL(5, "이상 증상", "이상 증상을 적어주세요.");

    companion object {
        fun fromRaw(raw: Int?): Category = entries.firstOrNull { it.raw == raw } ?: MEMO
    }
}
