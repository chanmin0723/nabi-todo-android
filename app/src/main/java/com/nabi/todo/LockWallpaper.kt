package com.nabi.todo

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import java.util.concurrent.Executors

/**
 * 예전 버전은 잠금 화면 배경을 그림으로 바꿨어요. 이제는 위젯을 쓰기 때문에
 * 그때 바꾼 배경이 남아 있으면 기본 잠금 화면으로 한 번 되돌려 줍니다.
 */
object LockWallpaper {
    private val exec = Executors.newSingleThreadExecutor()

    fun restoreDefault(ctx: Context) {
        if (!Store.lockApplied(ctx)) return
        val app = ctx.applicationContext
        exec.execute { restoreNow(app) }
    }

    private fun restoreNow(ctx: Context) {
        try {
            val wm = WallpaperManager.getInstance(ctx)
            if (!wm.isWallpaperSupported || !wm.isSetWallpaperAllowed) return
            try {
                wm.clear(WallpaperManager.FLAG_LOCK) // 시스템 기본 잠금 화면으로
            } catch (e: Throwable) {
                val dm = ctx.resources.displayMetrics
                val bmp = Bitmap.createBitmap(dm.widthPixels, dm.heightPixels, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                try {
                    wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_LOCK)
                } finally {
                    bmp.recycle()
                }
            }
            Store.setLockApplied(ctx, false)
            Store.setLockWpHash(ctx, 0)
        } catch (e: Throwable) {
        }
    }
}
