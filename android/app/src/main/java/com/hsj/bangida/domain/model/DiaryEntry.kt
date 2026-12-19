package com.hsj.bangida.domain.model

/** 로컬 다이어리 기록. 날짜는 epoch millis. */
data class DiaryEntry(
    val id: String,
    val category: Category,
    val date: Long,
    val registeredDate: Long,
    val animalName: String,
    val content: String,
    val photoFileName: String?,
    val alarmTitle: String?,
    val repeatRule: AlarmRepeat,
)
