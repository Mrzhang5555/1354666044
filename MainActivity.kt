package com.atomic.workbench

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.SurfaceHolder
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.atomic.workbench.core.InputInjector
import com.atomic.workbench.core.VirtualDisplayEngine
import com.atomic.workbench.databinding.ActivityMainBinding
import com.atomic.workbench.model.AppSession
import com.atomic.workbench.ui.DockAdapter
import com.atomic.workbench.ui.DockAppItem
import com.atomic.workbench.ui.SideRailAdapter
import rikka.shizuku.Shizuku
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var engine: VirtualDisplayEngine

    private var mainSession: AppSession? = null
    private val sideSessions = mutableListOf<AppSession>()
    private val dockApps = mutableListOf<DockAppItem>()

    private lateinit var sideAdapter: SideRailAdapter
    private lateinit var dockAdapter: DockAdapter

    private var mainSurfaceHolder: SurfaceHolder? = null

    private val shizukuPermissionListener =
        Shizuku.OnRequestPermissionResultListener { _, grantResult ->
            updateShizukuBadge()
            val msg = if (grantResult == PackageManager.PERMISSION_GRANTED) {
                "Shizuku 授权成功，可开启实时多窗"
            } else {
                "Shizuku 未授权"
            }
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        engine = VirtualDisplayEngine(this)
        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)

        val dateStr = SimpleDateFormat("M月d日 E", Locale.CHINA).format(Date())
        binding.tvDate.text = "$dateStr · 实时多窗"

        setupDock()
        setupSideRail()
        setupMainSurface()
        updateShizukuBadge()

        binding.btnShizuku.setOnClickListener { requestShizuku() }
        binding.btnAddApp.setOnClickListener { showAppPickerDialog() }
    }

    private fun setupDock() {
        dockAdapter = DockAdapter(dockApps) { item ->
            launchOrFocusApp(item.packageName, item.label, item.appInfo.loadIcon(packageManager))
        }
        binding.rvAppDock.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvAppDock.adapter = dockAdapter

        // 预加载常用已安装应用到顶部 Dock
        val installed = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 && it.packageName != packageName }
            .take(8)
        installed.forEach {
            dockApps.add(
                DockAppItem(
                    it.packageName,
                    it.loadLabel(packageManager).toString(),
                    it
                )
            )
        }
        dockAdapter.notifyDataSetChanged()
    }

    private fun setupSideRail() {
        sideAdapter = SideRailAdapter(
            sessions = sideSessions,
            onSurfaceAvailable = { session, holder, w, h ->
                val dpi = resources.displayMetrics.densityDpi
                if (session.virtualDisplay == null) {
                    engine.createAndLaunchSession(session, holder.surface, w, h, dpi)
                } else {
                    engine.rebindSurface(session, holder.surface, w, h, dpi)
                }
            },
            onSessionClicked = { clickedSession ->
                swapWithMainWindow(clickedSession)
            }
        )
        binding.rvSideRail.layoutManager = LinearLayoutManager(this)
        binding.rvSideRail.adapter = sideAdapter
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupMainSurface() {
        binding.mainSurfaceView.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                mainSurfaceHolder = holder
                mainSession?.let {
                    engine.rebindSurface(
                        it,
                        holder.surface,
                        binding.mainSurfaceView.width,
                        binding.mainSurfaceView.height,
                        resources.displayMetrics.densityDpi
                    )
                }
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
                mainSurfaceHolder = holder
            }

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                mainSurfaceHolder = null
            }
        })

        binding.mainSurfaceView.setOnTouchListener { v, event ->
            mainSession?.let { session ->
                InputInjector.dispatchTouchToDisplay(
                    v,
                    event,
                    session.displayId,
                    session.width,
                    session.height
                )
            }
            true
        }
    }

    /**
     * 核心无缝切换逻辑：将右侧缩略图会话与左侧主窗口会话互换 Surface 绑定
     */
    private fun swapWithMainWindow(targetSide: AppSession) {
        val index = sideSessions.indexOf(targetSide)
        if (index == -1) return

        val previousMain = mainSession
        mainSession = targetSide

        if (previousMain != null) {
            sideSessions[index] = previousMain
        } else {
            sideSessions.removeAt(index)
        }

        val dpi = resources.displayMetrics.densityDpi
        mainSurfaceHolder?.surface?.let { mainSurface ->
            engine.rebindSurface(
                targetSide,
                mainSurface,
                binding.mainSurfaceView.width.coerceAtLeast(720),
                binding.mainSurfaceView.height.coerceAtLeast(1280),
                dpi
            )
        }

        binding.tvMainPlaceholder.visibility = View.GONE
        binding.tvMainAppBadge.text = targetSide.appName
        sideAdapter.notifyDataSetChanged()
    }

    private fun launchOrFocusApp(
        packageName: String,
        appName: String,
        icon: android.graphics.drawable.Drawable?
    ) {
        val session = AppSession(
            sessionId = UUID.randomUUID().toString().take(8),
            packageName = packageName,
            appName = appName,
            icon = icon
        )
        val dpi = resources.displayMetrics.densityDpi

        if (mainSession == null) {
            mainSession = session
            binding.tvMainPlaceholder.visibility = View.GONE
            binding.tvMainAppBadge.text = appName
            mainSurfaceHolder?.surface?.let {
                engine.createAndLaunchSession(
                    session,
                    it,
                    binding.mainSurfaceView.width.coerceAtLeast(720),
                    binding.mainSurfaceView.height.coerceAtLeast(1280),
                    dpi
                )
            }
        } else {
            sideSessions.add(0, session)
            sideAdapter.notifyItemInserted(0)
        }

        dockApps.find { it.packageName == packageName }?.isRunning = true
        dockAdapter.notifyDataSetChanged()
    }

    private fun showAppPickerDialog() {
        val installed = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 && it.packageName != packageName }
            .sortedBy { it.loadLabel(packageManager).toString() }

        val labels = installed.map { it.loadLabel(packageManager).toString() }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("添加应用到工作台")
            .setItems(labels) { _, which ->
                val app = installed[which]
                launchOrFocusApp(
                    app.packageName,
                    labels[which],
                    app.loadIcon(packageManager)
                )
            }
            .show()
    }

    private fun requestShizuku() {
        try {
            if (!Shizuku.pingBinder()) {
                Toast.makeText(this, "请先启动 Shizuku 服务", Toast.LENGTH_SHORT).show()
                return
            }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(1001)
            } else {
                Toast.makeText(this, "Shizuku 已就绪", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Throwable) {
            Toast.makeText(this, "未检测到 Shizuku", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateShizukuBadge() {
        binding.btnShizuku.text = if (engine.isShizukuReady()) "Shizuku 已授权" else "授权 Shizuku"
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        mainSession?.let { engine.releaseSession(it) }
        sideSessions.forEach { engine.releaseSession(it) }
        super.onDestroy()
    }
}
