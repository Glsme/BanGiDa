package com.hsj.bangida.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import java.io.File

/**
 * 화면에 떠 있는 모든 윈도우(Activity + 다이얼로그)를 한 장으로 그려 build/smoke-screenshots/ 에 저장한다.
 * 다이얼로그는 반투명 딤 위에 가운데 정렬로 그린다(스모크 확인용 근사치).
 */
fun AndroidComposeTestRule<*, out ComponentActivity>.captureScreen(name: String) {
    waitForIdle()
    val dir = File("build/smoke-screenshots").apply { mkdirs() }
    val global = Class.forName("android.view.WindowManagerGlobal")
    val instance = global.getMethod("getInstance").invoke(null)
    @Suppress("UNCHECKED_CAST")
    val views = (global.getMethod("getWindowViews").invoke(instance) as List<View>).filter { it.isShown }
    val base = activity.window.decorView
    val bitmap = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    base.draw(canvas)
    views.filter { it !== base && it.width > 0 && it.height > 0 }.forEach { view ->
        canvas.drawColor(0x66000000)
        canvas.save()
        canvas.translate((base.width - view.width) / 2f, (base.height - view.height) / 2f)
        view.draw(canvas)
        canvas.restore()
    }
    File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
