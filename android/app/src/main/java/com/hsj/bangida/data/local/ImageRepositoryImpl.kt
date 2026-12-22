package com.hsj.bangida.data.local

import com.hsj.bangida.domain.repository.ImageRepository
import java.io.File

/** 앱 내부 저장소의 `images/` 폴더. iOS Documents/images와 같은 역할. */
class ImageRepositoryImpl(baseDir: File) : ImageRepository {
    val imagesDir: File = File(baseDir, "images")

    private fun fileFor(fileName: String): File? =
        fileName.takeIf { it.isNotEmpty() && !it.contains('/') }?.let { File(imagesDir, it) }

    override fun imageFile(fileName: String): File = File(imagesDir, fileName)

    override fun loadImage(fileName: String): ByteArray? =
        fileFor(fileName)?.takeIf { it.isFile }?.readBytes()

    override fun saveImage(fileName: String, data: ByteArray) {
        imagesDir.mkdirs()
        fileFor(fileName)?.writeBytes(data)
    }

    override fun removeImage(fileName: String) {
        fileFor(fileName)?.takeIf { it.isFile }?.delete()
    }

    override fun removeAll() {
        imagesDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    companion object {
        const val PROFILE_IMAGE = "UserProfile.jpg"
    }
}
