package com.hsj.bangida.domain.model

enum class AlarmRepeat(val raw: Int, val title: String) {
    NONE(0, "반복 안함"),
    DAILY(1, "매일"),
    WEEKLY(2, "매주"),
    MONTHLY(3, "매월"),
    YEARLY(4, "매년");

    companion object {
        fun fromRaw(raw: Int?): AlarmRepeat = entries.firstOrNull { it.raw == raw } ?: NONE
    }
}
