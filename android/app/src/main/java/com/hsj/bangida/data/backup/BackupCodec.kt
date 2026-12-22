package com.hsj.bangida.data.backup

import com.hsj.bangida.domain.model.AlarmRepeat
import com.hsj.bangida.domain.model.Category
import com.hsj.bangida.domain.model.DiaryEntry
import com.hsj.bangida.data.local.DiaryEntity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * iOS 백업(`encodedData.json`)과 같은 JSON 형식.
 * - 날짜: "yyyy-MM-dd_HH:mm:ss" (기기 시간대)
 * - type/photo/alarmTitle: null 가능, repeatRule: 없으면 0
 */
class BackupCodec(private val timeZone: TimeZone = TimeZone.getDefault()) {
    private fun formatter() = SimpleDateFormat(DATE_PATTERN, Locale.US).apply { timeZone = this@BackupCodec.timeZone }

    fun encode(entries: List<DiaryEntry>): String {
        val format = formatter()
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject()
                    .put("objectId", entry.id)
                    .put("type", entry.category.raw)
                    .put("date", format.format(entry.date))
                    .put("regDate", format.format(entry.registeredDate))
                    .put("animalName", entry.animalName)
                    .put("content", entry.content)
                    .put("photo", entry.photoFileName ?: JSONObject.NULL)
                    .put("alarmTitle", entry.alarmTitle ?: JSONObject.NULL)
                    .put("repeatRule", entry.repeatRule.raw),
            )
        }
        return array.toString()
    }

    fun decode(json: String): List<DiaryEntry> {
        val format = formatter()
        val array = JSONArray(json)
        return (0 until array.length()).map { index ->
            val obj = array.getJSONObject(index)
            val objectId = obj.getString("objectId")
            val type = if (obj.isNull("type")) null else obj.getInt("type")
            DiaryEntry(
                id = objectId,
                category = Category.fromRaw(type),
                date = format.parse(obj.getString("date"))!!.time,
                registeredDate = format.parse(obj.getString("regDate"))!!.time,
                animalName = obj.optString("animalName"),
                content = obj.optString("content"),
                photoFileName = DiaryEntity.resolvePhotoFileName(obj.optStringOrNull("photo"), objectId),
                alarmTitle = obj.optStringOrNull("alarmTitle"),
                repeatRule = AlarmRepeat.fromRaw(if (obj.isNull("repeatRule")) 0 else obj.optInt("repeatRule", 0)),
            )
        }
    }

    private fun JSONObject.optStringOrNull(key: String): String? = if (isNull(key)) null else optString(key)

    companion object {
        const val DATE_PATTERN = "yyyy-MM-dd_HH:mm:ss"
        const val DATA_FILE_NAME = "encodedData.json"
        const val IMAGES_DIR = "images"
    }
}
