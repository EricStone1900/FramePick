# FramePick 开发资源索引

[开发版 PRD](../FramePick-PRD.md) · [技术架构](../FramePick-Architecture.md) · [UI 与交互](../FramePick-UI.md) · [实施清单](../FramePick-Tasks.md)

把整个 `docs/` 复制到新仓库，即可离线查阅四份文档及其本地资料。外部规范和服务商网站需联网访问。下列原版文件按原内容保存，FramePick 的界面和行为以 [PRD 的开发版要求](../FramePick-PRD.md#goals)为准。

[截图与录屏](#previews) · [品牌与文案](#copy) · [许可页正文](#licenses) · [实现依据](#reference) · [图标与图片](#images)

<a id="previews"></a>
## 截图与录屏

| 场景 | 简体中文 | English |
|---|---|---|
| M03 首页展开态 | [海报](previews/screens_cn/poster.png) | [Poster](previews/screens_en/poster.png) |
| M03 首页收起态 | [照片流](previews/screens_cn/screen-shot-1.png) | [Feed](previews/screens_en/screen-shot-1.png) |
| M04 大图与操作栏 | [照片详情](previews/screens_cn/screen-shot-2.png) | [Photo](previews/screens_en/screen-shot-2.png) |
| M09 侧栏展开态 | [侧栏](previews/screens_cn/screen-shot-3.png) | [Side menu](previews/screens_en/screen-shot-3.png) |
| M15 作品分类 | [周边制作](previews/screens_cn/screen-shot-4.png) | [Showcase](previews/screens_en/screen-shot-4.png) |
| M16、M17 底栏与商店 | [商店](previews/screens_cn/screen-shot-5.png) | [Store](previews/screens_en/screen-shot-5.png) |
| M06 分享面板 | [分享](previews/screens_cn/screen-shot-6.png) | [Share](previews/screens_en/screen-shot-6.png) |
| M20 公共收藏 | [合集列表](previews/screens_cn/screen-shot-7.png) | [Collections](previews/screens_en/screen-shot-7.png) |
| M07 收藏面板 | [添加到收藏](previews/screens_cn/screen-shot-8.png) | [Add to collection](previews/screens_en/screen-shot-8.png) |
| 交互与动效 | [录屏一](previews/screens_cn/screen-record-1.gif) · [录屏二](previews/screens_cn/screen-record-2.gif) | [Demo 1](previews/screens_en/screen-record-1.gif) · [Demo 2](previews/screens_en/screen-record-2.gif) |

<a id="copy"></a>
## 品牌与文案

[简体中文界面](localization/zh-Hans.lproj/Localizable.strings) · [英文界面](localization/en.lproj/Localizable.strings) · [中文权限说明](localization/zh-Hans.lproj/InfoPlist.strings) · [英文权限说明](localization/en.lproj/InfoPlist.strings)

| 原版位置 | FramePick 迁移要求 |
|---|---|
| [登录页](reference/swift/ViewControllers/LoginViewController.swift)中的硬编码标题 | 双端应用显示名、登录标题均使用 FramePick。原版标志与图标只供布局参考 |
| [首页](reference/swift/Components/Views/PhotoList/PhotoListJumbotronView.swift)的 `uns_home_title` 和[侧栏](reference/swift/ViewControllers/SideMenu/SideMenuViewController.swift)的 `uns_upper_case` | 使用 FramePick，检查窄屏和大字号下的标题宽度、侧栏竖排文字位置 |
| `uns_photo_ablum_no_authoration_description` 和 `NSPhotoLibraryUsageDescription` | 按实际权限改写双语说明。[保存逻辑](reference/swift/Utils/PhotoAlbum.swift)中的专辑名改为 FramePick，保存到系统照片库时提示实际位置 |
| 帮助、商店、探索及署名 | 应用自称改为 FramePick。第三方服务、作品、作者和许可名称按来源保留。发布前复核示例文案与所用服务的关系 |

<a id="licenses"></a>
## M13 许可页正文

| 选项 | 简体中文 | English |
|---|---|---|
| 许可证 | [中文](licenses/CN/license_cn.html) | [License](licenses/EN/license_en.html) |
| 声明 | 暂无内容 | No content available |
| 隐私政策 | [中文](licenses/CN/privacy_policy_cn.html) | [Privacy policy](licenses/EN/privacy_policy_en.html) |
| 规则与条例 | [中文](licenses/CN/terms_and_conditions_cn.html) | [Terms and conditions](licenses/EN/terms_and_conditions_en.html) |
| API 条款 | [中文](licenses/CN/api_terms_cn.html) | [API terms](licenses/EN/api_terms_en.html) |

[原版枚举](reference/swift/Enums/Unsplash/UnsplashAgreement.swift)列出五项，两种语言均缺少 `manifesto` 正文。选中“声明”时清空旧正文并显示空态。其余 HTML 仅供还原阅读界面，正式版需按实际服务准备相应内容。

<a id="reference"></a>
## 实现依据与来源

资料取自[原版 iOS 客户端说明（原文存档）](reference/README_CN.txt)对应的 1.0（Build 1）工程。原作者 Xueliang Chen，见 [MIT 许可原文](reference/LICENSE)。[工程配置](reference/project.pbxproj)和[应用配置](reference/Info.plist)用于核对版本、权限与入口。FramePick 使用自己的应用标识、图标和授权回调。

[Swift 摘录](reference/swift/)覆盖 PRD 引用的文件、目录和相关枚举，保留原始命名与署名，仅供查阅。可从以下入口按场景追踪。

| 场景 | 对照文件 |
|---|---|
| M01–M03 启动与导航 | [场景路由](reference/swift/Coordinators/SceneCoordinator.swift) · [首页容器](reference/swift/ViewControllers/HomeViewController.swift) · [排序](reference/swift/Enums/Photo/ListOrderBy.swift) · [主题](reference/swift/Enums/Unsplash/UnsplashTopic.swift) |
| M04–M08 详情与收藏 | [详情](reference/swift/ViewControllers/PhotoDetails/PhotoDetailsViewController.swift) · [缩放](reference/swift/Components/ScrollView/PhotoZoomableScrollView.swift) · [收藏归属](reference/swift/ViewModels/Collection/PhotoAddToCollectionViewModel.swift) |
| M09–M15 侧栏 | [菜单项](reference/swift/Enums/Page/SideMenuPage.swift) · [个人中心](reference/swift/ViewModels/SideMenu/MyProfileViewModel.swift) · [帮助](reference/swift/Enums/Unsplash/UnsplashHelpCategory.swift) · [周边](reference/swift/Enums/Unsplash/MadeWithUnsplashCategory.swift) |
| M16–M21 底栏与发现 | [底栏](reference/swift/Components/TabBarControllers/MTTabBarController.swift) · [商品](reference/swift/Enums/Unsplash/UnsplashStoreCategory.swift) · [壁纸筛选](reference/swift/Enums/Wallpaper/WallpaperSize.swift) · [公共收藏](reference/swift/ViewModels/TabBars/CollectionsViewModel.swift) |
| M22 探索 | [分区](reference/swift/Enums/Unsplash/UnsplashExploreType.swift) · [照片主题](reference/swift/Enums/Type/ExplorePhotoType.swift) · [收藏主题](reference/swift/Enums/Type/ExploreCollectionType.swift) · [抽样](reference/swift/ViewModels/TabBars/ExploreViewModel.swift) |

<a id="images"></a>
## 图标与图片

共 77 组图像，含 [通用控件与插图](Assets.xcassets/common/) 和 [内容样例](Assets.xcassets/items/)。另有[原应用图标规格](Assets.xcassets/AppIcon.appiconset/Contents.json)、[强调色配置](Assets.xcassets/AccentColor.colorset/Contents.json)和[代码色板](reference/swift/Utils/ColorPalette.swift)。照片流的在线图片需单独准备有权使用的测试素材，见 [PRD 验收数据](../FramePick-PRD.md#acceptance)。

点击资源名查看原始配置，点击倍率打开对应文件。深色列为空时使用通用版本。M03 的 `header-search` 在原图集中拼作 `hedaer-search`，已按实际文件名链接。导入 Compose 时优先使用现有组件，需复用原图时先核实使用范围，再将该键统一为 `header_search`。

### 通用导航与装饰

| 资源名 | 通用 | 深色 |
|---|---|---|
| [list-top-gradient](Assets.xcassets/common/list-top-gradient.imageset/Contents.json) | [1×](Assets.xcassets/common/list-top-gradient.imageset/list-top-gradient.png) · [2×](Assets.xcassets/common/list-top-gradient.imageset/list-top-gradient@2x.png) · [3×](Assets.xcassets/common/list-top-gradient.imageset/list-top-gradient@3x.png) | [1×](Assets.xcassets/common/list-top-gradient.imageset/list-top-gradient-dark.png) · [2×](Assets.xcassets/common/list-top-gradient.imageset/list-top-gradient-dark@2x.png) · [3×](Assets.xcassets/common/list-top-gradient.imageset/list-top-gradient-dark@3x.png) |
| [nav-btn-back](Assets.xcassets/common/nav-btn-back.imageset/Contents.json) | [1×](Assets.xcassets/common/nav-btn-back.imageset/navi-btn-back.png) · [2×](Assets.xcassets/common/nav-btn-back.imageset/navi-btn-back@2x.png) · [3×](Assets.xcassets/common/nav-btn-back.imageset/navi-btn-back@3x.png) | — |
| [nav-btn-close](Assets.xcassets/common/nav-btn-close.imageset/Contents.json) | [1×](Assets.xcassets/common/nav-btn-close.imageset/nav-btn-close.png) · [2×](Assets.xcassets/common/nav-btn-close.imageset/nav-btn-close@2x.png) · [3×](Assets.xcassets/common/nav-btn-close.imageset/nav-btn-close@3x.png) | — |
| [unsplash-logo](Assets.xcassets/common/unsplash-logo.imageset/Contents.json) | [1×](Assets.xcassets/common/unsplash-logo.imageset/unsplash-logo.png) · [2×](Assets.xcassets/common/unsplash-logo.imageset/unsplash-logo@2x.png) · [3×](Assets.xcassets/common/unsplash-logo.imageset/unsplash-logo@3x.png) | [1×](Assets.xcassets/common/unsplash-logo.imageset/unsplash-logo-dark.png) · [2×](Assets.xcassets/common/unsplash-logo.imageset/unsplash-logo-dark@2x.png) · [3×](Assets.xcassets/common/unsplash-logo.imageset/unsplash-logo-dark@3x.png) |

### M03 首页与搜索

| 资源名 | 通用 | 深色 |
|---|---|---|
| [header-input-search](Assets.xcassets/common/header-input-search.imageset/Contents.json) | [1×](Assets.xcassets/common/header-input-search.imageset/header-input-search.png) · [2×](Assets.xcassets/common/header-input-search.imageset/header-input-search@2x.png) · [3×](Assets.xcassets/common/header-input-search.imageset/header-input-search@3x.png) | — |
| [header-menu](Assets.xcassets/common/header-menu.imageset/Contents.json) | [1×](Assets.xcassets/common/header-menu.imageset/header-menu.png) · [2×](Assets.xcassets/common/header-menu.imageset/header-menu@2x.png) · [3×](Assets.xcassets/common/header-menu.imageset/header-menu@3x.png) | [1×](Assets.xcassets/common/header-menu.imageset/header-menu-dark.png) · [2×](Assets.xcassets/common/header-menu.imageset/header-menu-dark@2x.png) · [3×](Assets.xcassets/common/header-menu.imageset/header-menu-dark@3x.png) |
| [hedaer-search](Assets.xcassets/common/hedaer-search.imageset/Contents.json) | [1×](Assets.xcassets/common/hedaer-search.imageset/hedaer-search.png) · [2×](Assets.xcassets/common/hedaer-search.imageset/hedaer-search@2x.png) · [3×](Assets.xcassets/common/hedaer-search.imageset/hedaer-search@3x.png) | — |
| [to-tabbar-btn](Assets.xcassets/common/to-tabbar-btn.imageset/Contents.json) | [1×](Assets.xcassets/common/to-tabbar-btn.imageset/to-tabbar-btn.png) · [2×](Assets.xcassets/common/to-tabbar-btn.imageset/to-tabbar-btn@2x.png) · [3×](Assets.xcassets/common/to-tabbar-btn.imageset/to-tabbar-btn@3x.png) | [1×](Assets.xcassets/common/to-tabbar-btn.imageset/to-tabbar-btn-dark.png) · [2×](Assets.xcassets/common/to-tabbar-btn.imageset/to-tabbar-btn-dark@2x.png) · [3×](Assets.xcassets/common/to-tabbar-btn.imageset/to-tabbar-btn-dark@3x.png) |

### M04–M06 详情、信息与分享

| 资源名 | 通用 | 深色 |
|---|---|---|
| [bar-btn-download](Assets.xcassets/common/bar-btn-download.imageset/Contents.json) | [1×](Assets.xcassets/common/bar-btn-download.imageset/bar-btn-download.png) · [2×](Assets.xcassets/common/bar-btn-download.imageset/bar-btn-download@2x.png) · [3×](Assets.xcassets/common/bar-btn-download.imageset/bar-btn-download@3x.png) | — |
| [bar-btn-info](Assets.xcassets/common/bar-btn-info.imageset/Contents.json) | [1×](Assets.xcassets/common/bar-btn-info.imageset/bar-btn-info.png) · [2×](Assets.xcassets/common/bar-btn-info.imageset/bar-btn-info@2x.png) · [3×](Assets.xcassets/common/bar-btn-info.imageset/bar-btn-info@3x.png) | — |
| [bar-btn-share](Assets.xcassets/common/bar-btn-share.imageset/Contents.json) | [1×](Assets.xcassets/common/bar-btn-share.imageset/bar-btn-share.png) · [2×](Assets.xcassets/common/bar-btn-share.imageset/bar-btn-share@2x.png) · [3×](Assets.xcassets/common/bar-btn-share.imageset/bar-btn-share@3x.png) | — |
| [details-btn-collapse](Assets.xcassets/common/details-btn-collapse.imageset/Contents.json) | [1×](Assets.xcassets/common/details-btn-collapse.imageset/details-btn-collapse.png) · [2×](Assets.xcassets/common/details-btn-collapse.imageset/details-btn-collapse@2x.png) · [3×](Assets.xcassets/common/details-btn-collapse.imageset/details-btn-collapse@3x.png) | — |
| [details-btn-collect](Assets.xcassets/common/details-btn-collect.imageset/Contents.json) | [1×](Assets.xcassets/common/details-btn-collect.imageset/details-btn-collect.png) · [2×](Assets.xcassets/common/details-btn-collect.imageset/details-btn-collect@2x.png) · [3×](Assets.xcassets/common/details-btn-collect.imageset/details-btn-collect@3x.png) | — |
| [details-btn-expand](Assets.xcassets/common/details-btn-expand.imageset/Contents.json) | [1×](Assets.xcassets/common/details-btn-expand.imageset/details-btn-expand.png) · [2×](Assets.xcassets/common/details-btn-expand.imageset/details-btn-expand@2x.png) · [3×](Assets.xcassets/common/details-btn-expand.imageset/details-btn-expand@3x.png) | — |
| [details-btn-like](Assets.xcassets/common/details-btn-like.imageset/Contents.json) | [1×](Assets.xcassets/common/details-btn-like.imageset/details-btn-like.png) · [2×](Assets.xcassets/common/details-btn-like.imageset/details-btn-like@2x.png) · [3×](Assets.xcassets/common/details-btn-like.imageset/details-btn-like@3x.png) | — |
| [details-btn-unlike](Assets.xcassets/common/details-btn-unlike.imageset/Contents.json) | [1×](Assets.xcassets/common/details-btn-unlike.imageset/details-btn-unlike.png) · [2×](Assets.xcassets/common/details-btn-unlike.imageset/details-btn-unlike@2x.png) · [3×](Assets.xcassets/common/details-btn-unlike.imageset/details-btn-unlike@3x.png) | — |
| [info-camera](Assets.xcassets/common/info-camera.imageset/Contents.json) | [1×](Assets.xcassets/common/info-camera.imageset/info-camera.png) · [2×](Assets.xcassets/common/info-camera.imageset/info-camera@2x.png) · [3×](Assets.xcassets/common/info-camera.imageset/info-camera@3x.png) | [1×](Assets.xcassets/common/info-camera.imageset/info-camera-1.png) · [2×](Assets.xcassets/common/info-camera.imageset/info-camera@2x-1.png) · [3×](Assets.xcassets/common/info-camera.imageset/info-camera@3x-1.png) |
| [info-download](Assets.xcassets/common/info-download.imageset/Contents.json) | [1×](Assets.xcassets/common/info-download.imageset/info-download.png) · [2×](Assets.xcassets/common/info-download.imageset/info-download@2x.png) · [3×](Assets.xcassets/common/info-download.imageset/info-download@3x.png) | [1×](Assets.xcassets/common/info-download.imageset/info-download-1.png) · [2×](Assets.xcassets/common/info-download.imageset/info-download@2x-1.png) · [3×](Assets.xcassets/common/info-download.imageset/info-download@3x-1.png) |
| [info-like](Assets.xcassets/common/info-like.imageset/Contents.json) | [1×](Assets.xcassets/common/info-like.imageset/info-like.png) · [2×](Assets.xcassets/common/info-like.imageset/info-like@2x.png) · [3×](Assets.xcassets/common/info-like.imageset/info-like@3x.png) | [1×](Assets.xcassets/common/info-like.imageset/info-like-1.png) · [2×](Assets.xcassets/common/info-like.imageset/info-like@2x-1.png) · [3×](Assets.xcassets/common/info-like.imageset/info-like@3x-1.png) |
| [info-view](Assets.xcassets/common/info-view.imageset/Contents.json) | [1×](Assets.xcassets/common/info-view.imageset/info-view.png) · [2×](Assets.xcassets/common/info-view.imageset/info-view@2x.png) · [3×](Assets.xcassets/common/info-view.imageset/info-view@3x.png) | [1×](Assets.xcassets/common/info-view.imageset/info-view-1.png) · [2×](Assets.xcassets/common/info-view.imageset/info-view@2x-1.png) · [3×](Assets.xcassets/common/info-view.imageset/info-view@3x-1.png) |
| [social-email](Assets.xcassets/common/social-email.imageset/Contents.json) | [1×](Assets.xcassets/common/social-email.imageset/social-email.png) · [2×](Assets.xcassets/common/social-email.imageset/social-email@2x.png) · [3×](Assets.xcassets/common/social-email.imageset/social-email@3x.png) | — |
| [social-facebook](Assets.xcassets/common/social-facebook.imageset/Contents.json) | [1×](Assets.xcassets/common/social-facebook.imageset/social-facebook.png) · [2×](Assets.xcassets/common/social-facebook.imageset/social-facebook@2x.png) · [3×](Assets.xcassets/common/social-facebook.imageset/social-facebook@3x.png) | — |
| [social-instagram](Assets.xcassets/common/social-instagram.imageset/Contents.json) | [1×](Assets.xcassets/common/social-instagram.imageset/social-instagram.png) · [2×](Assets.xcassets/common/social-instagram.imageset/social-instagram@2x.png) · [3×](Assets.xcassets/common/social-instagram.imageset/social-instagram@3x.png) | — |
| [social-pinterest](Assets.xcassets/common/social-pinterest.imageset/Contents.json) | [1×](Assets.xcassets/common/social-pinterest.imageset/social-pinterest.png) · [2×](Assets.xcassets/common/social-pinterest.imageset/social-pinterest@2x.png) · [3×](Assets.xcassets/common/social-pinterest.imageset/social-pinterest@3x.png) | — |
| [social-twitter](Assets.xcassets/common/social-twitter.imageset/Contents.json) | [1×](Assets.xcassets/common/social-twitter.imageset/social-twitter.png) · [2×](Assets.xcassets/common/social-twitter.imageset/social-twitter@2x.png) · [3×](Assets.xcassets/common/social-twitter.imageset/social-twitter@3x.png) | — |

### M07–M08 收藏面板

| 资源名 | 通用 | 深色 |
|---|---|---|
| [collection-lock](Assets.xcassets/common/collection-lock.imageset/Contents.json) | [1×](Assets.xcassets/common/collection-lock.imageset/collection-lock.png) · [2×](Assets.xcassets/common/collection-lock.imageset/collection-lock@2x.png) · [3×](Assets.xcassets/common/collection-lock.imageset/collection-lock@3x.png) | — |
| [collection-plus](Assets.xcassets/common/collection-plus.imageset/Contents.json) | [1×](Assets.xcassets/common/collection-plus.imageset/collection-plus.png) · [2×](Assets.xcassets/common/collection-plus.imageset/collection-plus@2x.png) · [3×](Assets.xcassets/common/collection-plus.imageset/collection-plus@3x.png) | — |

### M09–M11 侧栏与个人中心

| 资源名 | 通用 | 深色 |
|---|---|---|
| [profile-arrow](Assets.xcassets/common/profile-arrow.imageset/Contents.json) | [1×](Assets.xcassets/common/profile-arrow.imageset/profile-arrow.png) · [2×](Assets.xcassets/common/profile-arrow.imageset/profile-arrow@2x.png) · [3×](Assets.xcassets/common/profile-arrow.imageset/profile-arrow@3x.png) | — |
| [profile-collection](Assets.xcassets/common/profile-collection.imageset/Contents.json) | [1×](Assets.xcassets/common/profile-collection.imageset/profile-collection.png) · [2×](Assets.xcassets/common/profile-collection.imageset/profile-collection@2x.png) · [3×](Assets.xcassets/common/profile-collection.imageset/profile-collection@3x.png) | — |
| [profile-collection-selected](Assets.xcassets/common/profile-collection-selected.imageset/Contents.json) | [1×](Assets.xcassets/common/profile-collection-selected.imageset/profile-collection-selected.png) · [2×](Assets.xcassets/common/profile-collection-selected.imageset/profile-collection-selected@2x.png) · [3×](Assets.xcassets/common/profile-collection-selected.imageset/profile-collection-selected@3x.png) | [1×](Assets.xcassets/common/profile-collection-selected.imageset/profile-collection-selected-dark.png) · [2×](Assets.xcassets/common/profile-collection-selected.imageset/profile-collection-selected-dark@2x.png) · [3×](Assets.xcassets/common/profile-collection-selected.imageset/profile-collection-selected-dark@3x.png) |
| [profile-details-collection](Assets.xcassets/common/profile-details-collection.imageset/Contents.json) | [1×](Assets.xcassets/common/profile-details-collection.imageset/profile-details-collection.png) · [2×](Assets.xcassets/common/profile-details-collection.imageset/profile-details-collection@2x.png) · [3×](Assets.xcassets/common/profile-details-collection.imageset/profile-details-collection@3x.png) | — |
| [profile-details-collection-selected](Assets.xcassets/common/profile-details-collection-selected.imageset/Contents.json) | [1×](Assets.xcassets/common/profile-details-collection-selected.imageset/profile-details-collection-selected.png) · [2×](Assets.xcassets/common/profile-details-collection-selected.imageset/profile-details-collection-selected@2x.png) · [3×](Assets.xcassets/common/profile-details-collection-selected.imageset/profile-details-collection-selected@3x.png) | [1×](Assets.xcassets/common/profile-details-collection-selected.imageset/profile-details-collection-selected-dark.png) · [2×](Assets.xcassets/common/profile-details-collection-selected.imageset/profile-details-collection-selected-dark@2x.png) · [3×](Assets.xcassets/common/profile-details-collection-selected.imageset/profile-details-collection-selected-dark@3x.png) |
| [profile-details-like](Assets.xcassets/common/profile-details-like.imageset/Contents.json) | [1×](Assets.xcassets/common/profile-details-like.imageset/profile-details-like.png) · [2×](Assets.xcassets/common/profile-details-like.imageset/profile-details-like@2x.png) · [3×](Assets.xcassets/common/profile-details-like.imageset/profile-details-like@3x.png) | — |
| [profile-details-like-selected](Assets.xcassets/common/profile-details-like-selected.imageset/Contents.json) | [1×](Assets.xcassets/common/profile-details-like-selected.imageset/profile-details-like-selected.png) · [2×](Assets.xcassets/common/profile-details-like-selected.imageset/profile-details-like-selected@2x.png) · [3×](Assets.xcassets/common/profile-details-like-selected.imageset/profile-details-like-selected@3x.png) | — |
| [profile-details-photo](Assets.xcassets/common/profile-details-photo.imageset/Contents.json) | [1×](Assets.xcassets/common/profile-details-photo.imageset/profile-details-photo.png) · [2×](Assets.xcassets/common/profile-details-photo.imageset/profile-details-photo@2x.png) · [3×](Assets.xcassets/common/profile-details-photo.imageset/profile-details-photo@3x.png) | — |
| [profile-details-photo-selected](Assets.xcassets/common/profile-details-photo-selected.imageset/Contents.json) | [1×](Assets.xcassets/common/profile-details-photo-selected.imageset/profile-details-photo-selected.png) · [2×](Assets.xcassets/common/profile-details-photo-selected.imageset/profile-details-photo-selected@2x.png) · [3×](Assets.xcassets/common/profile-details-photo-selected.imageset/profile-details-photo-selected@3x.png) | [1×](Assets.xcassets/common/profile-details-photo-selected.imageset/profile-details-photo-selected-dark.png) · [2×](Assets.xcassets/common/profile-details-photo-selected.imageset/profile-details-photo-selected-dark@2x.png) · [3×](Assets.xcassets/common/profile-details-photo-selected.imageset/profile-details-photo-selected-dark@3x.png) |
| [profile-like](Assets.xcassets/common/profile-like.imageset/Contents.json) | [1×](Assets.xcassets/common/profile-like.imageset/profile-like.png) · [2×](Assets.xcassets/common/profile-like.imageset/profile-like@2x.png) · [3×](Assets.xcassets/common/profile-like.imageset/profile-like@3x.png) | — |
| [profile-like-selected](Assets.xcassets/common/profile-like-selected.imageset/Contents.json) | [1×](Assets.xcassets/common/profile-like-selected.imageset/profile-like-selected.png) · [2×](Assets.xcassets/common/profile-like-selected.imageset/profile-like-selected@2x.png) · [3×](Assets.xcassets/common/profile-like-selected.imageset/profile-like-selected@3x.png) | — |
| [profile-sign-out](Assets.xcassets/common/profile-sign-out.imageset/Contents.json) | [1×](Assets.xcassets/common/profile-sign-out.imageset/profile-sign-out.png) · [2×](Assets.xcassets/common/profile-sign-out.imageset/profile-sign-out@2x.png) · [3×](Assets.xcassets/common/profile-sign-out.imageset/profile-sign-out@3x.png) | [1×](Assets.xcassets/common/profile-sign-out.imageset/profile-sign-out-dark.png) · [2×](Assets.xcassets/common/profile-sign-out.imageset/profile-sign-out-dark@2x.png) · [3×](Assets.xcassets/common/profile-sign-out.imageset/profile-sign-out-dark@3x.png) |

### M12、M14、M15 应募、帮助与周边

| 资源名 | 通用 | 深色 |
|---|---|---|
| [help-articles-made-item-a](Assets.xcassets/items/help-articles-made-item-a.imageset/Contents.json) | [1×](Assets.xcassets/items/help-articles-made-item-a.imageset/help-articles-made-item-a.png) · [2×](Assets.xcassets/items/help-articles-made-item-a.imageset/help-articles-made-item-a@2x.png) · [3×](Assets.xcassets/items/help-articles-made-item-a.imageset/help-articles-made-item-a@3x.png) | — |
| [help-articles-made-item-b](Assets.xcassets/items/help-articles-made-item-b.imageset/Contents.json) | [1×](Assets.xcassets/items/help-articles-made-item-b.imageset/help-articles-made-item-b.png) · [2×](Assets.xcassets/items/help-articles-made-item-b.imageset/help-articles-made-item-b@2x.png) · [3×](Assets.xcassets/items/help-articles-made-item-b.imageset/help-articles-made-item-b@3x.png) | — |
| [help-category-account](Assets.xcassets/common/help-category-account.imageset/Contents.json) | [1×](Assets.xcassets/common/help-category-account.imageset/help-category-account.png) · [2×](Assets.xcassets/common/help-category-account.imageset/help-category-account@2x.png) · [3×](Assets.xcassets/common/help-category-account.imageset/help-category-account@3x.png) | — |
| [help-category-licenses](Assets.xcassets/common/help-category-licenses.imageset/Contents.json) | [1×](Assets.xcassets/common/help-category-licenses.imageset/help-category-licenses.png) · [2×](Assets.xcassets/common/help-category-licenses.imageset/help-category-licenses@2x.png) · [3×](Assets.xcassets/common/help-category-licenses.imageset/help-category-licenses@3x.png) | — |
| [help-made-item-play](Assets.xcassets/common/help-made-item-play.imageset/Contents.json) | [1×](Assets.xcassets/common/help-made-item-play.imageset/help-made-item-play.png) · [2×](Assets.xcassets/common/help-made-item-play.imageset/help-made-item-play@2x.png) · [3×](Assets.xcassets/common/help-made-item-play.imageset/help-made-item-play@3x.png) | — |
| [hiring-sample-a](Assets.xcassets/common/hiring-sample-a.imageset/Contents.json) | [1×](Assets.xcassets/common/hiring-sample-a.imageset/hiring-sample-a.png) | — |
| [hiring-sample-b](Assets.xcassets/common/hiring-sample-b.imageset/Contents.json) | [1×](Assets.xcassets/common/hiring-sample-b.imageset/hiring-sample-b.png) | — |

### M16 底栏

| 资源名 | 通用 | 深色 |
|---|---|---|
| [add-item-btn](Assets.xcassets/common/add-item-btn.imageset/Contents.json) | [1×](Assets.xcassets/common/add-item-btn.imageset/add-item-btn.png) · [2×](Assets.xcassets/common/add-item-btn.imageset/add-item-btn@2x.png) · [3×](Assets.xcassets/common/add-item-btn.imageset/add-item-btn@3x.png) | [1×](Assets.xcassets/common/add-item-btn.imageset/add-item-btn-dark.png) · [2×](Assets.xcassets/common/add-item-btn.imageset/add-item-btn-dark@2x.png) · [3×](Assets.xcassets/common/add-item-btn.imageset/add-item-btn-dark@3x.png) |
| [tabbar-collection](Assets.xcassets/common/tabbar-collection.imageset/Contents.json) | [1×](Assets.xcassets/common/tabbar-collection.imageset/tabbar-collection.png) · [2×](Assets.xcassets/common/tabbar-collection.imageset/tabbar-collection@2x.png) · [3×](Assets.xcassets/common/tabbar-collection.imageset/tabbar-collection@3x.png) | — |
| [tabbar-collection-selected](Assets.xcassets/common/tabbar-collection-selected.imageset/Contents.json) | [1×](Assets.xcassets/common/tabbar-collection-selected.imageset/tabbar-collection-selected.png) · [2×](Assets.xcassets/common/tabbar-collection-selected.imageset/tabbar-collection-selected@2x.png) · [3×](Assets.xcassets/common/tabbar-collection-selected.imageset/tabbar-collection-selected@3x.png) | — |
| [tabbar-explore](Assets.xcassets/common/tabbar-explore.imageset/Contents.json) | [1×](Assets.xcassets/common/tabbar-explore.imageset/tabbar-explore.png) · [2×](Assets.xcassets/common/tabbar-explore.imageset/tabbar-explore@2x.png) · [3×](Assets.xcassets/common/tabbar-explore.imageset/tabbar-explore@3x.png) | — |
| [tabbar-explore-selected](Assets.xcassets/common/tabbar-explore-selected.imageset/Contents.json) | [1×](Assets.xcassets/common/tabbar-explore-selected.imageset/tabbar-explore-selected.png) · [2×](Assets.xcassets/common/tabbar-explore-selected.imageset/tabbar-explore-selected@2x.png) · [3×](Assets.xcassets/common/tabbar-explore-selected.imageset/tabbar-explore-selected@3x.png) | — |
| [tabbar-shop](Assets.xcassets/common/tabbar-shop.imageset/Contents.json) | [1×](Assets.xcassets/common/tabbar-shop.imageset/tabbar-shop.png) · [2×](Assets.xcassets/common/tabbar-shop.imageset/tabbar-shop@2x.png) · [3×](Assets.xcassets/common/tabbar-shop.imageset/tabbar-shop@3x.png) | — |
| [tabbar-shop-selected](Assets.xcassets/common/tabbar-shop-selected.imageset/Contents.json) | [1×](Assets.xcassets/common/tabbar-shop-selected.imageset/tabbar-shop-selected.png) · [2×](Assets.xcassets/common/tabbar-shop-selected.imageset/tabbar-shop-selected@2x.png) · [3×](Assets.xcassets/common/tabbar-shop-selected.imageset/tabbar-shop-selected@3x.png) | — |
| [tabbar-wallpaper](Assets.xcassets/common/tabbar-wallpaper.imageset/Contents.json) | [1×](Assets.xcassets/common/tabbar-wallpaper.imageset/tabbar-wallpaper.png) · [2×](Assets.xcassets/common/tabbar-wallpaper.imageset/tabbar-wallpaper@2x.png) · [3×](Assets.xcassets/common/tabbar-wallpaper.imageset/tabbar-wallpaper@3x.png) | — |
| [tabbar-wallpaper-selected](Assets.xcassets/common/tabbar-wallpaper-selected.imageset/Contents.json) | [1×](Assets.xcassets/common/tabbar-wallpaper-selected.imageset/tabbar-wallpaper-selected.png) · [2×](Assets.xcassets/common/tabbar-wallpaper-selected.imageset/tabbar-wallpaper-selected@2x.png) · [3×](Assets.xcassets/common/tabbar-wallpaper-selected.imageset/tabbar-wallpaper-selected@3x.png) | — |

### M17–M18 商店与商品

| 资源名 | 通用 | 深色 |
|---|---|---|
| [store-details-item-a-image-1](Assets.xcassets/items/store-details-item-a-image-1.imageset/Contents.json) | [1×](Assets.xcassets/items/store-details-item-a-image-1.imageset/store-details-item-a-image-1.png) · [2×](Assets.xcassets/items/store-details-item-a-image-1.imageset/store-details-item-a-image-1@2x.png) · [3×](Assets.xcassets/items/store-details-item-a-image-1.imageset/store-details-item-a-image-1@3x.png) | — |
| [store-details-item-a-image-2](Assets.xcassets/items/store-details-item-a-image-2.imageset/Contents.json) | [1×](Assets.xcassets/items/store-details-item-a-image-2.imageset/store-details-item-a-image-2.png) · [2×](Assets.xcassets/items/store-details-item-a-image-2.imageset/store-details-item-a-image-2@2x.png) · [3×](Assets.xcassets/items/store-details-item-a-image-2.imageset/store-details-item-a-image-2@3x.png) | — |
| [store-details-item-a-image-3](Assets.xcassets/items/store-details-item-a-image-3.imageset/Contents.json) | [1×](Assets.xcassets/items/store-details-item-a-image-3.imageset/store-details-item-a-image-3.png) · [2×](Assets.xcassets/items/store-details-item-a-image-3.imageset/store-details-item-a-image-3@2x.png) · [3×](Assets.xcassets/items/store-details-item-a-image-3.imageset/store-details-item-a-image-3@3x.png) | — |
| [store-details-item-a-image-4](Assets.xcassets/items/store-details-item-a-image-4.imageset/Contents.json) | [1×](Assets.xcassets/items/store-details-item-a-image-4.imageset/store-details-item-a-image-4.png) · [2×](Assets.xcassets/items/store-details-item-a-image-4.imageset/store-details-item-a-image-4@2x.png) · [3×](Assets.xcassets/items/store-details-item-a-image-4.imageset/store-details-item-a-image-4@3x.png) | — |
| [store-details-quantity-minus](Assets.xcassets/common/store-details-quantity-minus.imageset/Contents.json) | [1×](Assets.xcassets/common/store-details-quantity-minus.imageset/store-details-quantity-minus.png) · [2×](Assets.xcassets/common/store-details-quantity-minus.imageset/store-details-quantity-minus@2x.png) · [3×](Assets.xcassets/common/store-details-quantity-minus.imageset/store-details-quantity-minus@3x.png) | — |
| [store-details-quantity-plus](Assets.xcassets/common/store-details-quantity-plus.imageset/Contents.json) | [1×](Assets.xcassets/common/store-details-quantity-plus.imageset/store-details-quantity-plus.png) · [2×](Assets.xcassets/common/store-details-quantity-plus.imageset/store-details-quantity-plus@2x.png) · [3×](Assets.xcassets/common/store-details-quantity-plus.imageset/store-details-quantity-plus@3x.png) | — |
| [store-home-banner-item](Assets.xcassets/items/store-home-banner-item.imageset/Contents.json) | [1×](Assets.xcassets/items/store-home-banner-item.imageset/store-home-banner-item.png) · [2×](Assets.xcassets/items/store-home-banner-item.imageset/store-home-banner-item@2x.png) · [3×](Assets.xcassets/items/store-home-banner-item.imageset/store-home-banner-item@3x.png) | — |
| [store-home-list-item-a](Assets.xcassets/items/store-home-list-item-a.imageset/Contents.json) | [1×](Assets.xcassets/items/store-home-list-item-a.imageset/store-home-list-item-a.png) · [2×](Assets.xcassets/items/store-home-list-item-a.imageset/store-home-list-item-a@2x.png) · [3×](Assets.xcassets/items/store-home-list-item-a.imageset/store-home-list-item-a@3x.png) | — |
| [store-home-list-item-b](Assets.xcassets/items/store-home-list-item-b.imageset/Contents.json) | [1×](Assets.xcassets/items/store-home-list-item-b.imageset/store-home-list-item-b.png) · [2×](Assets.xcassets/items/store-home-list-item-b.imageset/store-home-list-item-b@2x.png) · [3×](Assets.xcassets/items/store-home-list-item-b.imageset/store-home-list-item-b@3x.png) | — |

### M19 壁纸筛选

| 资源名 | 通用 | 深色 |
|---|---|---|
| [wallpaper-size-selection-4k](Assets.xcassets/common/wallpaper-size-selection-4k.imageset/Contents.json) | [1×](Assets.xcassets/common/wallpaper-size-selection-4k.imageset/wallpaper-size-selection-4k.png) · [2×](Assets.xcassets/common/wallpaper-size-selection-4k.imageset/wallpaper-size-selection-4k@2x.png) · [3×](Assets.xcassets/common/wallpaper-size-selection-4k.imageset/wallpaper-size-selection-4k@3x.png) | — |
| [wallpaper-size-selection-all](Assets.xcassets/common/wallpaper-size-selection-all.imageset/Contents.json) | [1×](Assets.xcassets/common/wallpaper-size-selection-all.imageset/wallpaper-size-selection-all.png) · [2×](Assets.xcassets/common/wallpaper-size-selection-all.imageset/wallpaper-size-selection-all@2x.png) · [3×](Assets.xcassets/common/wallpaper-size-selection-all.imageset/wallpaper-size-selection-all@3x.png) | — |
| [wallpaper-size-selection-android](Assets.xcassets/common/wallpaper-size-selection-android.imageset/Contents.json) | [1×](Assets.xcassets/common/wallpaper-size-selection-android.imageset/wallpaper-size-selection-android.png) · [2×](Assets.xcassets/common/wallpaper-size-selection-android.imageset/wallpaper-size-selection-android@2x.png) · [3×](Assets.xcassets/common/wallpaper-size-selection-android.imageset/wallpaper-size-selection-android@3x.png) | — |
| [wallpaper-size-selection-ipad](Assets.xcassets/common/wallpaper-size-selection-ipad.imageset/Contents.json) | [1×](Assets.xcassets/common/wallpaper-size-selection-ipad.imageset/wallpaper-size-selection-ipad.png) · [2×](Assets.xcassets/common/wallpaper-size-selection-ipad.imageset/wallpaper-size-selection-ipad@2x.png) · [3×](Assets.xcassets/common/wallpaper-size-selection-ipad.imageset/wallpaper-size-selection-ipad@3x.png) | — |
| [wallpaper-size-selection-iphone](Assets.xcassets/common/wallpaper-size-selection-iphone.imageset/Contents.json) | [1×](Assets.xcassets/common/wallpaper-size-selection-iphone.imageset/wallpaper-size-selection-iphone.png) · [2×](Assets.xcassets/common/wallpaper-size-selection-iphone.imageset/wallpaper-size-selection-iphone@2x.png) · [3×](Assets.xcassets/common/wallpaper-size-selection-iphone.imageset/wallpaper-size-selection-iphone@3x.png) | — |
| [wallpaper-size-selection-lock](Assets.xcassets/common/wallpaper-size-selection-lock.imageset/Contents.json) | [1×](Assets.xcassets/common/wallpaper-size-selection-lock.imageset/wallpaper-size-selection-lock.png) · [2×](Assets.xcassets/common/wallpaper-size-selection-lock.imageset/wallpaper-size-selection-lock@2x.png) · [3×](Assets.xcassets/common/wallpaper-size-selection-lock.imageset/wallpaper-size-selection-lock@3x.png) | — |
| [wallpaper-size-selection-mac](Assets.xcassets/common/wallpaper-size-selection-mac.imageset/Contents.json) | [1×](Assets.xcassets/common/wallpaper-size-selection-mac.imageset/wallpaper-size-selection-mac.png) · [2×](Assets.xcassets/common/wallpaper-size-selection-mac.imageset/wallpaper-size-selection-mac@2x.png) · [3×](Assets.xcassets/common/wallpaper-size-selection-mac.imageset/wallpaper-size-selection-mac@3x.png) | — |

### M20–M21 公共收藏

| 资源名 | 通用 | 深色 |
|---|---|---|
| [collections-btn-left-arrow](Assets.xcassets/common/collections-btn-left-arrow.imageset/Contents.json) | [1×](Assets.xcassets/common/collections-btn-left-arrow.imageset/collections-btn-left-arrow.png) · [2×](Assets.xcassets/common/collections-btn-left-arrow.imageset/collections-btn-left-arrow@2x.png) · [3×](Assets.xcassets/common/collections-btn-left-arrow.imageset/collections-btn-left-arrow@3x.png) | [1×](Assets.xcassets/common/collections-btn-left-arrow.imageset/collections-btn-left-arrow-1.png) · [2×](Assets.xcassets/common/collections-btn-left-arrow.imageset/collections-btn-left-arrow@2x-1.png) · [3×](Assets.xcassets/common/collections-btn-left-arrow.imageset/collections-btn-left-arrow@3x-1.png) |
| [collections-btn-right-arrow](Assets.xcassets/common/collections-btn-right-arrow.imageset/Contents.json) | [1×](Assets.xcassets/common/collections-btn-right-arrow.imageset/collections-btn-right-arrow.png) · [2×](Assets.xcassets/common/collections-btn-right-arrow.imageset/collections-btn-right-arrow@2x.png) · [3×](Assets.xcassets/common/collections-btn-right-arrow.imageset/collections-btn-right-arrow@3x.png) | [1×](Assets.xcassets/common/collections-btn-right-arrow.imageset/collections-btn-right-arrow-1.png) · [2×](Assets.xcassets/common/collections-btn-right-arrow.imageset/collections-btn-right-arrow@2x-1.png) · [3×](Assets.xcassets/common/collections-btn-right-arrow.imageset/collections-btn-right-arrow@3x-1.png) |

### M22 探索

| 资源名 | 通用 | 深色 |
|---|---|---|
| [explore-photo-type-business-item-1](Assets.xcassets/items/explore-photo-type-business-item-1.imageset/Contents.json) | [1×](Assets.xcassets/items/explore-photo-type-business-item-1.imageset/explore-photo-type-business-item-1.png) | — |
| [explore-photo-type-business-item-2](Assets.xcassets/items/explore-photo-type-business-item-2.imageset/Contents.json) | [1×](Assets.xcassets/items/explore-photo-type-business-item-2.imageset/explore-photo-type-business-item-2.jpg) | — |
| [explore-photo-type-technology-item-1](Assets.xcassets/items/explore-photo-type-technology-item-1.imageset/Contents.json) | [1×](Assets.xcassets/items/explore-photo-type-technology-item-1.imageset/explore-photo-type-technology-item-1.png) | — |
| [explore-photo-type-technology-item-2](Assets.xcassets/items/explore-photo-type-technology-item-2.imageset/Contents.json) | [1×](Assets.xcassets/items/explore-photo-type-technology-item-2.imageset/explore-photo-type-technology-item-2.png) | — |
