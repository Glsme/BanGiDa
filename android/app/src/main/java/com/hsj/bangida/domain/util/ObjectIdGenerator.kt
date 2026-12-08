package com.hsj.bangida.domain.util

import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicInteger

/**
 * MongoDB/Realm ObjectId와 같은 24자리 16진수 ID를 만든다.
 * iOS는 백업 JSON의 `objectId`를 Realm ObjectId로 디코딩하므로,
 * 안드로이드에서 만든 백업도 iOS에서 복구할 수 있도록 같은 형식을 쓴다.
 */
object ObjectIdGenerator {
    private val random = SecureRandom()
    private val processUnique = ByteArray(5).also { random.nextBytes(it) }
    private val counter = AtomicInteger(random.nextInt(0xFFFFFF))

    fun generate(epochSeconds: Long = System.currentTimeMillis() / 1000): String {
        val bytes = ByteArray(12)
        val time = epochSeconds.toInt()
        bytes[0] = (time ushr 24).toByte()
        bytes[1] = (time ushr 16).toByte()
        bytes[2] = (time ushr 8).toByte()
        bytes[3] = time.toByte()
        processUnique.copyInto(bytes, 4)
        val count = counter.getAndIncrement() and 0xFFFFFF
        bytes[9] = (count ushr 16).toByte()
        bytes[10] = (count ushr 8).toByte()
        bytes[11] = count.toByte()
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun isValid(id: String): Boolean = id.length == 24 && id.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
}
