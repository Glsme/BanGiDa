package com.hsj.bangida.domain.model

/** 원격 설정(`app_icon_name`) 값은 iOS와 동일한 문자열을 쓴다. */
enum class AppIcon(val remoteValue: String) {
    DEFAULT("AppIconDefault"),
    WINTER("AppIconWinter"),
    AUTUMN("AppIconAutumn");

    companion object {
        fun fromRemoteValue(value: String?): AppIcon = entries.firstOrNull { it.remoteValue == value } ?: DEFAULT
    }
}
