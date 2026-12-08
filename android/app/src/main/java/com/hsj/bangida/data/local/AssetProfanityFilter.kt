package com.hsj.bangida.data.local

import com.hsj.bangida.domain.repository.ProfanityFilter

/** 로컬 금칙어 사전(assets/profanity-ko.txt) 기반 필터. iOS BundleProfanityFilter와 같은 규칙. */
class AssetProfanityFilter(private val loader: () -> String?) : ProfanityFilter {
    private val words: Set<String> by lazy { parse(loader()) }

    override fun containsProhibitedWord(text: String): Boolean {
        val normalized = normalize(text)
        if (normalized.isEmpty() || words.isEmpty()) return false
        return words.any { normalized.contains(it) }
    }

    companion object {
        fun parse(contents: String?): Set<String> =
            contents.orEmpty().lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .map(::normalize)
                .filter { it.isNotEmpty() }
                .toSet()

        /** 소문자화 후 글자·숫자만 남긴다 (띄어쓰기·특수문자로 우회하는 것을 막는다). */
        fun normalize(text: String): String =
            text.lowercase().filter { it.isLetterOrDigit() }
    }
}
