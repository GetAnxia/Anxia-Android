# Anxia

版本：1.0.5。包名：`com.oas.anxia`。

从本仓库 Releases 下载 `Anxia-1.0.5.apk`。支持 Android 9 及以上、arm64-v8a 和 x86_64；推荐 Android 11 及以上。安装并启动 Shizuku 后，向应用授权，选择游戏包名并新建配置。

脚本更新从 `GetAnxia/OAS` 私库的 `android-runtime` Release 获取。在应用更新设置中保存仅该仓库 `Contents: Read-only` 的 Token。Token 不随源码或安装包发布。脚本更新保留个人配置和日志；APK 更新通过安装包安装。

当前安装包使用本地调试签名，尚未进行手机或模拟器实际运行验证。

## 源码构建

需要 JDK 17+、Python 3.10、Android SDK 37 / Build Tools 36.0.0、Android NDK r27d。

任务引擎来自私有后端，未纳入此公开源码仓库。获取后端源码及导出依赖后，运行：

```powershell
python tools/export-runtime.py --source <后端源码目录>
.\tools\build-frames.ps1 -NdkPath <Android-NDK-r27d目录>
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug -PpythonExecutable=<Python3.10完整路径>
```

Android SDK 路径通过本机 `local.properties` 或 `ANDROID_HOME` 配置。原生库及任务包需要先生成。仓库保留两个 Android 版 pydantic-core wheel，供现有构建配置使用。新环境的完整构建尚未验证，自动 APK 发布流程尚未配置。

## 来源与许可

Android 框架来自 `kongdr418/OnmyojiAutoScript-Android` v1.0.5。上游说明见 `UPSTREAM_README.md`；许可证原文见 `LICENSE`，随包的第三方许可保留在 `app/src/main/assets/`。
