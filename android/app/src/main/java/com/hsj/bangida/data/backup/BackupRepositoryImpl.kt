package com.hsj.bangida.data.backup

import com.hsj.bangida.data.local.ImageRepositoryImpl
import com.hsj.bangida.domain.repository.BackupRepository
import com.hsj.bangida.domain.repository.DiaryRepository
import com.hsj.bangida.domain.repository.ImageRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupFormatException(message: String) : Exception(message)

/**
 * 백업 zip 구조 (iOS와 동일):
 *   encodedData.json
 *   images/<파일명>.jpg
 */
class BackupRepositoryImpl(
    private val diaryRepository: DiaryRepository,
    private val imageRepository: ImageRepository,
    private val images: ImageRepositoryImpl,
    private val cacheDir: File,
    private val fetchAll: suspend () -> List<com.hsj.bangida.domain.model.DiaryEntry>,
    private val codec: BackupCodec = BackupCodec(),
) : BackupRepository {

    override suspend fun createBackup(): File = withContext(Dispatchers.IO) {
        val json = codec.encode(fetchAll())
        val dir = File(cacheDir, "backup").apply { deleteRecursively(); mkdirs() }
        val name = "BangiDa_" + SimpleDateFormat("yyMMdd_HHmmss", Locale.US).format(Date()) + ".zip"
        val zipFile = File(dir, name)
        ZipOutputStream(zipFile.outputStream().buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(BackupCodec.DATA_FILE_NAME))
            zip.write(json.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("${BackupCodec.IMAGES_DIR}/"))
            zip.closeEntry()
            images.imagesDir.listFiles()?.filter { it.isFile }?.forEach { file ->
                zip.putNextEntry(ZipEntry("${BackupCodec.IMAGES_DIR}/${file.name}"))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        zipFile
    }

    override suspend fun restore(zipBytes: InputStream) = withContext(Dispatchers.IO) {
        val staging = File(cacheDir, "restore_staging_${UUID.randomUUID()}").apply { mkdirs() }
        try {
            unzip(zipBytes, staging)
            val dataFile = staging.walkTopDown().firstOrNull { it.isFile && it.name == BackupCodec.DATA_FILE_NAME }
                ?: throw BackupFormatException("백업 데이터를 읽지 못했습니다.")
            val entries = codec.decode(dataFile.readText(Charsets.UTF_8))
            val stagedImages = File(dataFile.parentFile, BackupCodec.IMAGES_DIR)

            imageRepository.removeAll()
            stagedImages.listFiles()?.filter { it.isFile }?.forEach { file ->
                imageRepository.saveImage(file.name, file.readBytes())
            }
            diaryRepository.replaceAll(entries)
        } finally {
            staging.deleteRecursively()
        }
    }

    private fun unzip(input: InputStream, destination: File) {
        val root = destination.canonicalPath + File.separator
        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                // macOS가 만든 zip의 메타데이터 폴더는 건너뛴다.
                if (!entry.name.startsWith("__MACOSX")) {
                    val target = File(destination, entry.name)
                    if (!target.canonicalPath.startsWith(root)) {
                        throw BackupFormatException("잘못된 백업 파일입니다.")
                    }
                    if (entry.isDirectory) {
                        target.mkdirs()
                    } else {
                        target.parentFile?.mkdirs()
                        target.outputStream().use { zip.copyTo(it) }
                    }
                }
                entry = zip.nextEntry
            }
        }
    }
}
