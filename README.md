# AtomicWorkbench (仿 vivo 原子工作台 / ColorOS 极限工作台)

## 1. 功能特性
- **左右分栏实时多窗口**：左侧主工作区 + 右侧垂直多任务实时缩略图栏，顶部为应用快捷栏与状态控制。
- **实时运行与无缝切换**：基于 Android `VirtualDisplay` + `SurfaceView` 多虚拟屏幕渲染，切换窗口时仅交换 `Surface` 绑定，后台应用保持实时运行、不重载不杀进程。
- **支持双模式**：
  - **Shizuku 特权模式（推荐，真机可用）**：通过 Shizuku 调用系统 `DisplayManager` / `ActivityOptions.setLaunchDisplayId` / `InputManager` 实现任意已安装原生 App 的虚拟屏运行、触摸注入与无缝切换。
  - **无 Shizuku 演示/自由窗口模式**：未开启 Shizuku 时可调用系统 Freeform 自由窗口或内置多标签容器进行体验。

## 2. 编译生成 APK 步骤
1. 使用 **Android Studio (Jellyfish / Koala 及以上)** 打开本工程根目录。
2. 等待 Gradle Sync 自动下载依赖（Shizuku API、HiddenApiBypass、AndroidX）。
3. 点击菜单 **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**，或执行命令：
   ```bash
   ./gradlew assembleDebug
   ```
4. 生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 3. 真机运行前提（实现原生 App 实时无缝切换）
1. 在手机上安装 **Shizuku**（可通过无线调试或电脑 ADB 启动 Shizuku 服务）。
2. 打开本 App，点击右上角 **Shizuku 授权图标** 并允许授权。
3. 点击顶部 **+** 按钮选择要加入工作台的 App，点击右侧缩略图即可与左侧主窗口实时无缝互换。
