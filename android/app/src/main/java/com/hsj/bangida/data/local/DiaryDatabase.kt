package com.hsj.bangida.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import com.hsj.bangida.domain.model.AlarmRepeat
import com.hsj.bangida.domain.model.Category
import com.hsj.bangida.domain.model.DiaryEntry
import kotlinx.coroutines.flow.Flow

/** iOS Realm `Diary` 객체와 같은 필드 구성. */
@Entity(tableName = "diary")
data class DiaryEntity(
    @PrimaryKey val objectId: String,
    val type: Int?,
    val date: Long,
    val regDate: Long,
    val animalName: String,
    val content: String,
    val photo: String?,
    val alarmTitle: String?,
    val repeatRule: Int,
) {
    fun toDomain() = DiaryEntry(
        id = objectId,
        category = Category.fromRaw(type),
        date = date,
        registeredDate = regDate,
        animalName = animalName,
        content = content,
        photoFileName = resolvePhotoFileName(photo, objectId),
        alarmTitle = alarmTitle,
        repeatRule = AlarmRepeat.fromRaw(repeatRule),
    )

    companion object {
        fun fromDomain(entry: DiaryEntry) = DiaryEntity(
            objectId = entry.id,
            type = entry.category.raw,
            date = entry.date,
            regDate = entry.registeredDate,
            animalName = entry.animalName,
            content = entry.content,
            photo = entry.photoFileName,
            alarmTitle = entry.alarmTitle,
            repeatRule = entry.repeatRule.raw,
        )

        /** 오래된 iOS 백업은 photo가 비어 있고 "<objectId>.jpg"로 저장돼 있다. */
        fun resolvePhotoFileName(stored: String?, objectId: String): String =
            if (!stored.isNullOrEmpty()) stored else "$objectId.jpg"
    }
}

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diary WHERE date >= :start AND date < :end ORDER BY regDate DESC")
    fun observeRange(start: Long, end: Long): Flow<List<DiaryEntity>>

    @Query("SELECT * FROM diary WHERE type = :type ORDER BY regDate DESC")
    fun observeByType(type: Int): Flow<List<DiaryEntity>>

    @Query("SELECT * FROM diary WHERE type = :type ORDER BY regDate DESC")
    suspend fun fetchByType(type: Int): List<DiaryEntity>

    @Query("SELECT date FROM diary")
    fun observeDates(): Flow<List<Long>>

    @Query("SELECT * FROM diary ORDER BY regDate DESC")
    suspend fun fetchAll(): List<DiaryEntity>

    @Query("SELECT * FROM diary WHERE objectId = :id")
    suspend fun findById(id: String): DiaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DiaryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<DiaryEntity>)

    @Update
    suspend fun update(entity: DiaryEntity)

    @Delete
    suspend fun delete(entity: DiaryEntity)

    @Query("DELETE FROM diary")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(entities: List<DiaryEntity>) {
        deleteAll()
        insertAll(entities)
    }
}

@Database(entities = [DiaryEntity::class], version = 1, exportSchema = true)
abstract class DiaryDatabase : RoomDatabase() {
    abstract fun diaryDao(): DiaryDao

    companion object {
        fun create(context: Context): DiaryDatabase =
            Room.databaseBuilder(context, DiaryDatabase::class.java, "bangida.db").build()
    }
}
