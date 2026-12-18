# FramePick

FramePick 是一款运行在 Android 和 iOS 上的照片浏览与收藏应用。你可以按主题找图，放大查看细节，把喜欢的照片整理到多个收藏集，或按设备尺寸挑选壁纸。

两个平台通过 **Kotlin Multiplatform** 和 **Compose Multiplatform** 共享业务逻辑和界面。当前可体验的是离线 Debug 版，使用本地样图和演示账号，无需注册或配置 API 密钥。

[快速运行](#快速运行) · [体验指南](#体验指南) · [项目结构](#项目结构) · [测试](#测试)

<p align="center">
  <img src="assets/framepick-demo.gif" width="268" alt="FramePick 中文界面演示：滑动照片流，切换到自然主题，展开泳池边的照片，查看拍摄参数并返回首页">
</p>
<p align="center"><sub>Android 模拟器实录 · 浏览照片流 → 切换主题 → 展开大图 → 查看照片信息</sub></p>

## 快速运行

首次构建需要联网下载依赖。克隆仓库后，在项目根目录执行下方命令。

```bash
git clone https://github.com/EricStone1900/FramePick.git
cd FramePick
```

| 环境 | 要求 |
| --- | --- |
| Java 与 Gradle | 使用仓库自带的 Gradle Wrapper 9.9.3。Gradle 守护进程使用 JDK 21，本地验证时用 JDK 25 启动 |
| Android SDK | 安装 Platform 37.1 和 Build Tools 36.0.0。设置 `ANDROID_HOME`，或在根目录的 `local.properties` 中配置 `sdk.dir` |
| iOS | 已验证环境为 Apple Silicon Mac、Xcode 27.3 和 iOS 模拟器。Xcode 构建脚本也需要能找到 Java 和 Android SDK |

### Android

用 Android Studio 打开项目，选择 API 24 或更高版本的模拟器或真机，运行 `androidApp`。也可以在只连接一台设备时执行以下命令。

```bash
./gradlew :androidApp:installDebug
adb shell am start -n com.song.framepick/.MainActivity
```

只需生成 APK 时，运行 `./gradlew :androidApp:assembleDebug`。产物位于 `androidApp/build/outputs/apk/debug/`。

### iOS

```bash
open iosApp/iosApp.xcodeproj
```

在 Xcode 里选择 `iosApp` 方案和 iOS 18.2 或更高版本的模拟器，按 ⌘R 运行。使用真机时，先在 **Signing & Capabilities** 中配置签名。

## 体验指南

首次启动点 **登录 / 注册**，选择 **Demo A**。这个账号已有照片和收藏集，适合直接浏览。想从空账号开始可以选 **Demo B**。

- **找照片**　上滑收起页头，切换「最新」「人气」或「自然」。搜索 `耳机` 或 `tablet` 可以快速找到样图。
- **看细节**　打开照片，双指缩放或点「展开」铺满屏幕。点「信息」查看尺寸、相机参数和统计数据。
- **整理收藏**　点「收藏」→「新建收藏集」，创建后再点选新集合，出现勾选标记即已加入。重启应用后，可从侧栏的「个人中心」找回它。
- **挑壁纸**　点首页右下角的菱形按钮，进入「壁纸」，按设备或 4K 筛选。这里也能浏览公共收藏集和探索主题。

### 保存与分享

保存会写入完整的本地图片，即使当前已放大，也不会裁掉画面。Android 保存到 `Pictures/FramePick`。iOS 默认请求仅添加照片的权限，已有完整照片库权限时会使用 FramePick 相册。

分享面板可以复制样图的 GitHub 公开链接。社交分享渠道和商店商品仅供展示，无法直接发送或下单。

> **演示范围**
> 4 张本地样图用于模拟 41 条照片记录，其中一条故意模拟图片缺失。喜爱、收藏和登录状态保存在当前安装内，不跨设备同步。Release 版尚未接入正式服务，启动后会提示服务不可用。

## 项目结构

| 目录 | 职责 |
| --- | --- |
| [androidApp](androidApp/) | Android 入口、应用配置和宿主资源 |
| [iosApp](iosApp/) | Xcode 工程、SwiftUI 宿主和系统照片库接入 |
| [shared/src/commonMain/kotlin/com/song/framepick](shared/src/commonMain/kotlin/com/song/framepick/) | `app` 负责启动和导航，`feature` 组织各功能页面，`domain` 定义业务契约，`data` 提供数据实现，`core` 提供通用组件 |
| [composeResources](shared/src/commonMain/composeResources/) | 本地样图、简体中文和英文文案 |
| [androidMain](shared/src/androidMain/) · [iosMain](shared/src/iosMain/) | 各平台的存储、剪贴板等系统能力 |

阅读源码可以从 [App.kt](shared/src/commonMain/kotlin/com/song/framepick/app/App.kt) 开始。依赖版本集中在 [libs.versions.toml](gradle/libs.versions.toml)。

## 测试

```bash
# 共享逻辑和 Android 主机测试，无需模拟器
./gradlew :shared:testAndroidHostTest

# 共享逻辑和 iOS 模拟器测试，需要 Apple Silicon Mac 和 Xcode
./gradlew :shared:iosSimulatorArm64Test
```

测试报告生成在 `shared/build/reports/tests/`。共享测试见 [commonTest](shared/src/commonTest/)，平台测试见 [androidHostTest](shared/src/androidHostTest/) 和 [iosTest](shared/src/iosTest/)。

<details>
<summary>完整构建、手动回归与排错</summary>

在 macOS 上跳过构建缓存，重新构建 Android 应用并执行两端测试。

```bash
./gradlew :androidApp:assembleDebug :shared:testAndroidHostTest \
  :shared:iosSimulatorArm64Test --no-build-cache --rerun-tasks
```

用以下命令构建 iOS 模拟器应用，或单独验证真机框架能否链接。

```bash
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -derivedDataPath build/ios -destination 'generic/platform=iOS Simulator' build
./gradlew :shared:linkDebugFrameworkIosArm64
```

在全新安装中，可以用以下操作检查关键流程。

1. 用 Demo A 打开泳池边的平板电脑照片，点喜爱再取消，确认数量从 7 变为 8，再回到 7。
2. 将照片加入新的私有收藏集，重启后确认仍在。切换到 Demo B，确认看不到 A 的私有收藏集。
3. 搜索 `photo`，在侧栏选择「模拟下一页加载失败」，滚动到底部并重试，检查已加载内容是否保留。
4. 在未登录的浏览器中打开复制的链接，在系统相册里核对保存的照片。

记录提交版本、设备、系统、语言和外观。模拟器结果、真机权限检查和正式账号联调分开记录。

移动项目后，若 DEX 合并仍引用旧路径，先执行 `./gradlew :androidApp:clean :shared:clean` 再构建。

</details>
