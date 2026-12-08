package com.atomic.workbench.core

import android.annotation.SuppressLint
import android.hardware.input.InputManager
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View

/**
 * 将主窗口 SurfaceView 上的触摸坐标按比例映射到 VirtualDisplay 分辨率并注入。
 * 注：跨应用注入事件在非 Root 设备上需配合 Shizuku (shell 权限) 调用 IInputManager。
 */
object InputInjector {

    @SuppressLint("PrivateApi")
    fun dispatchTouchToDisplay(
        view: View,
        event: MotionEvent,
        targetDisplayId: Int,
        targetWidth: Int,
        targetHeight: Int
    ) {
        if (targetDisplayId <= 0 || view.width == 0 || view.height == 0) return

        val scaleX = targetWidth.toFloat() / view.width.toFloat()
        val scaleY = targetHeight.toFloat() / view.height.toFloat()

        val mappedX = event.x * scaleX
        val mappedY = event.y * scaleY

        val now = SystemClock.uptimeMillis()
        val injected = MotionEvent.obtain(
            event.downTime,
            now,
            event.action,
            mappedX,
            mappedY,
            0
        ).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }

        try {
            val setDisplayMethod = MotionEvent::class.java.getMethod(
                "setDisplayId",
                Int::class.javaPrimitiveType
            )
            setDisplayMethod.invoke(injected, targetDisplayId)

            val im = InputManager::class.java
                .getMethod("getInstance")
                .invoke(null) as InputManager
            val injectMethod = InputManager::class.java.getMethod(
                "injectInputEvent",
                android.view.InputEvent::class.java,
                Int::class.javaPrimitiveType
            )
            injectMethod.invoke(im, injected, 0)
        } catch (_: Throwable) {
            // 非特权模式下静默降级，避免崩溃
        } finally {
            injected.recycle()
        }
    }
}
