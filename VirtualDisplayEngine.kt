package com.atomic.workbench.core

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Build
import android.view.Surface
import com.atomic.workbench.model.AppSession
import rikka.shizuku.Shizuku

/**
 * 核心虚拟屏引擎：
 * 1. 为每个运行中的应用创建独立的 VirtualDisplay。
 * 2. 切换主窗与右侧缩略图时，仅调用 virtualDisplay.setSurface(newSurface)，
 *    应用进程与 Activity 任务栈完全保留在后台实时渲染，实现无缝零卡顿切换。
 */
class VirtualDisplayEngine(private val context: Context) {

    private val displayManager =
        context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager

    fun createAndLaunchSession(
        session: AppSession,
        surface: Surface,
        width: Int,
        height: Int,
        dpi: Int
    ): Boolean {
        val flags = DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC or
            DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY

        val vd: VirtualDisplay = displayManager.createVirtualDisplay(
            "AtomicWB_${session.sessionId}",
            width,
            height,
            dpi,
            surface,
            flags
        ) ?: return false

        session.virtualDisplay = vd
        session.displayId = vd.display.displayId
        session.width = width
        session.height = height

        return launchPackageOnDisplay(session.packageName, session.displayId)
    }

    fun rebindSurface(session: AppSession, newSurface: Surface?, width: Int, height: Int, dpi: Int) {
        val vd = session.virtualDisplay ?: return
        vd.setSurface(newSurface)
        if (newSurface != null && width > 0 && height > 0) {
            vd.resize(width, height, dpi)
            session.width = width
            session.height = height
        }
    }

    fun releaseSession(session: AppSession) {
        session.virtualDisplay?.release()
        session.virtualDisplay = null
        session.displayId = -1
    }

    private fun launchPackageOnDisplay(packageName: String, displayId: Int): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return false
        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        )
        val options = ActivityOptions.makeBasic()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            options.launchDisplayId = displayId
        }
        return try {
            context.startActivity(launchIntent, options.toBundle())
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun isShizukuReady(): Boolean {
        return try {
            Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
    }
}
