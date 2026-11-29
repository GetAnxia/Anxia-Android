# Anxia

版本：1.0.5。包名：`com.oas.anxia`。

从本仓库 Releases 下载 `Anxia-1.0.5.apk`。支持 Android 9 及以上、arm64-v8a 和 x86_64；推荐 Android 11 及以上。首次打开先在设置中保存私库只读 Token，检查更新、安装脚本并重启；再启动 Shizuku，向应用授权，选择游戏包名并新建配置。

APK 不内置私有任务脚本。脚本安装和更新从 `GetAnxia/OAS` 私库的 `android-runtime` Release 获取。在应用更新设置中保存仅该仓库 `Contents: Read-only` 的 Token。Token 不随源码或安装包发布。脚本更新保留个人配置和日志；APK 更新通过安装包安装。公开 Release 仅提供 APK 和 SHA256 校验文件。

当前安装包使用本地调试签名，尚未进行手机或模拟器实际运行验证。

## 源码构建

需要 JDK 17+、Python 3.10、Android SDK 37 / Build Tools 36.0.0、Android NDK r27d。

私有任务脚本在安装后授权下载，构建 APK 不需要后端源码：

```powershell
.\tools\build-frames.ps1 -NdkPath <Android-NDK-r27d目录>
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug -PpythonExecutable=<Python3.10完整路径>
```

Android SDK 路径通过本机 `local.properties` 或 `ANDROID_HOME` 配置。原生库需要先生成。仓库保留两个 Android 版 pydantic-core wheel，供现有构建配置使用。`tools/export-runtime.py` 仅用于授权环境的脚本检查，输出至 `dist/update`，不会打包到 APK。新环境的完整构建尚未验证，自动 APK 发布流程尚未配置。

## 来源与许可

Android 框架来自 `kongdr418/OnmyojiAutoScript-Android` v1.0.5。上游说明见 `UPSTREAM_README.md`；许可证原文见 `LICENSE`，随包的第三方许可保留在 `app/src/main/assets/`。
