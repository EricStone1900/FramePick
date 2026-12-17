# FramePick 技术架构设计

**v1.1 · 2026-12-17**　[开发版 PRD](FramePick-PRD.md) · [UI 规范](FramePick-UI.md) · [实施清单](FramePick-Tasks.md) · [资源索引](resources/README.md)

使用一个 KMP 共享模块承载 Compose 界面、状态管理、业务规则和数据访问。Android 与 iOS 各保留薄宿主，负责启动、系统生命周期和平台服务。先用可重置、可持久写入的 Mock 验证全部交互，再用同一套契约联调获授权的服务。本文描述拟建工程，当前工作区只有参考项目与规划文档。

## 1. 架构决策

| 决策 | 选择与理由 | 成本及重新评估条件 |
|---|---|---|
| 代码组织 | 共享 Compose UI，按业务包隔离 22 个场景。保留一套状态和动画定义，减少双端行为分叉 | 原生返回手势、相册、权限需实机验证。单个系统控件无法满足时再局部桥接 |
| 模块边界 | 一个共享库和两个应用入口。遵循 [AGP 9 工程结构](https://kotlinlang.org/docs/multiplatform/multiplatform-project-agp-9-migration.html)，Android 应用插件与 KMP 库插件分开 | 功能分包暂不拆分 Gradle 模块。出现独立复用、构建时间或依赖隔离需求时再拆 |
| 状态管理 | MVVM、单向数据流、Coroutines、StateFlow。按导航条目持有 ViewModel，页面只渲染状态并发出意图 | 业务状态在共享层，手势和布局保留在 UI。需要跨页面的写入结果由 Repository 分发 |
| 依赖注入 | Koin DSL 在启动时装配，领域对象使用构造函数传参。按应用、会话、导航条目区分生命周期 | 运行时装配错误需用双模式依赖图测试发现。纯函数和简单组件不访问容器 |
| 数据服务 | Mock 和 Live 实现相同业务接口。生产候选必须通过授权与能力核对 | 允许图库和用户服务分离，使用稳定的来源 ID。获准的服务尚未选定，暂不建立云后端或承诺账号迁移 |
| 本地数据 | 开发期用小型版本化快照保存演示账号的变更，图片正文交给图片缓存。正式模式以远端为准 | 需要离线队列、关系查询或大量数据时评估 Room KMP。先不增加数据库与同步复杂度 |

### 1.1 拟建目录

以仓库根为 FramePick 工程根。复制整个 `docs/` 即可保留开发文档和参考资料。`docs/resources/` 仅供对照，不纳入构建。将确认可使用的图片、文案和正文按平台要求整理后，再导入 `composeResources/` 或宿主工程。

```text
androidApp/                         Android 入口、清单、授权回跳
iosApp/                             Xcode 宿主、生命周期、权限说明
composeApp/                         KMP 共享库，输出 Android 库与 iOS framework
  src/commonMain/
    composeResources/               语言、图标、许可正文和获准样例资源
    kotlin/
      app/                          根组件、导航、Koin 装配
      core/designsystem/            主题、基础控件和动效
      core/network/                 Ktor 配置与错误解析
      core/platform/                平台服务契约
      domain/                       实体、仓库契约、筛选及校验规则
      data/                         仓库实现、DTO 映射、缓存、mock 与 remote
      feature/                      auth、home、photo、collection、profile
                                    wallpaper、explore、store、sidemenu
  src/androidMain/                  Android 适配器
  src/iosMain/                      iOS 适配器与 Compose 入口
  src/commonTest/                   共享规则、仓库、状态机和 UI 语义测试
gradle/                             版本目录、Wrapper 与校验配置
docs/                               产品、架构、UI 和任务
  resources/                        画面、图标、双语文案、协议和原版实现对照
```

### 1.2 依赖方向

```mermaid
flowchart TD
    Hosts["Android / iOS 宿主"] --> App["App · 导航与依赖装配"]
    App --> UI["Compose 页面与组件"]
    UI --> VM["按页面作用域创建的 ViewModel"]
    VM --> Domain["领域规则与 Repository 接口"]
    VM --> Ports["平台能力接口"]
    Repo["Repository 实现与会话状态"] -.-> Domain
    Repo --> Mock["Mock · 样例与本地快照"]
    Repo --> Remote["Live · Ktor 与响应映射"]
    Remote --> Provider["获授权的账号与图片服务"]
    Native["Android / iOS 适配器"] -.-> Ports
    App --> Repo
    Hosts --> Native
```

实线表示调用或装配，虚线表示实现关系。UI 经构造参数获取状态和回调，不直接解析 JSON、访问凭据或跨功能调用其他 ViewModel。公共组件只依赖主题和展示模型。涉及多个仓库的流程在确有复用时提取用例，避免给每次简单读取加一层转发。

## 2. 工具链与依赖

### 2.1 本机预检与候选组合

2026-12-16 只读检查显示本机为 Apple Silicon，Xcode 26.1.1，iOS 26.1 SDK，Android Studio 2026.2，SDK 目录有 `android-37.0`，Build Tools 36.0.0。系统 `java_home` 未发现已登记的运行时，Android Studio 自带的 JBR 25 可执行。尚未验证模拟器可启动、Gradle 依赖解析、签名或双端编译。

| 项目 | Stage 01 的验证起点 | 通过条件 |
|---|---|---|
| Android | AGP 9.2.0、Gradle Wrapper 9.4.1、compileSdk 37、Build Tools 36.0.0。以 Android API 29 为首轮最低版本候选，便于统一使用现代媒体写入路径 | 核对 [AGP 对照表](https://developer.android.com/build/releases/agp-9-2-0-release-notes) 和本地 SDK 实际标识。Gradle 运行可先试 IDE 自带 JBR 25，按 [Gradle JVM 矩阵](https://docs.gradle.org/current/userguide/compatibility.html) 复核。JVM 字节码目标统一为 17 |
| Kotlin 与 iOS | Kotlin / KMP / Compose Compiler 候选 2.4.21，目标 `iosArm64`、`iosSimulatorArm64`。优先保留原 iOS 14 最低版本，受依赖实际下限约束 | [KMP 兼容表](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html)该版本列出 Xcode 26.4，本机为 26.1.1，存在差异。先试 framework 链接、模拟器运行和真机构建，不据表格断言本机可用或必须升级 |
| Compose Multiplatform | 在上述组合内选择共同支持的稳定版，按 [Compose 兼容说明](https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html) 对齐编译器与 Kotlin，独立锁定 UI 库版本 | 同一共享界面能在两端启动，文字、图片、导航、测试均能解析。若 Native 链接失败，先验证最小工程，再按兼容表调整成套版本 |

以上为工程建议，未锁定最低系统和依赖版本。通过后在 `libs.versions.toml` 和 Wrapper 记录精确组合。仅在项目会话中配置 JDK 和 SDK 路径，不提交机器绝对路径或改全局默认。共享 Android 目标选用 `com.android.kotlin.multiplatform.library`，应用入口使用 `com.android.application`。iOS 宿主直接集成共享 framework，避免沿用原项目 Pods。

### 2.2 复用组件与依赖选择

| 场景 | 首选 | 约束 |
|---|---|---|
| UI | [Compose Foundation、Material 3](https://kotlinlang.org/docs/multiplatform/compose-multiplatform-and-jetpack-compose.html)、Compose Animation | 先验证 commonMain 可用性。实验 API 在共享组件边界隔离，保留基础控件替代路径 |
| 导航 | [Navigation Compose](https://kotlinlang.org/docs/multiplatform/compose-navigation.html) 的 `org.jetbrains.androidx.navigation:navigation-compose`，类型安全路由 | 首版用 NavHost 和 NavController。只传稳定 ID、枚举和必要筛选值，避免整张图片、令牌或完整嵌套对象进入路由 |
| 状态 | [Multiplatform ViewModel](https://kotlinlang.org/docs/multiplatform/compose-viewmodel.html)、Koin Compose、kotlinx.coroutines | 按条目清理任务。收藏面板和新建表单由详情所属流程持有，关闭后释放临时表单 |
| 网络 | [Ktor Client](https://ktor.io/docs/client-engines.html)、kotlinx.serialization，Android 选 OkHttp，iOS 选 Darwin | 集中编码、超时、错误和脱敏。业务客户端与公共图片请求隔离，禁止向图片 CDN 附带用户令牌 |
| 图片 | [Coil 3 Compose 与 Ktor 网络模块](https://coil-kt.github.io/coil/getting_started/) | 单一受控 ImageLoader，按显示尺寸解码。下载从完整资源读取，不能取屏幕截图。缩放库经手势原型验证后再锁定 |
| 资源 | [Compose Resources](https://kotlinlang.org/docs/multiplatform/compose-multiplatform-resources-setup.html) | 简中和英文共用键，校验参数。图标优先兼容的矢量 XML 或 PNG，平台权限说明仍在宿主维护 |
| 验证 | kotlin.test、协程测试、Ktor MockEngine、[Compose UI Test](https://kotlinlang.org/docs/multiplatform/compose-test.html) | 公共测试覆盖逻辑和语义，平台测试覆盖回调、手势、存储及生命周期。具体任务名从生成后的 Gradle 任务核对 |

## 3. 导航和状态归属

| 层级 | 内容 | 进入与销毁 |
|---|---|---|
| 应用根 | M01 登录或 M02 首页 | 先恢复会话，再读本人资料。成功替换登录栈。退出或确认失效后销毁账号作用域及其所有导航条目 |
| 首页 | M03 照片流 + M09 侧栏 | 侧栏是覆盖状态，打开时冻结照片流触摸。M10–M15 从侧栏进入，关掉回侧栏。M04 或 M16 从前景进入，关闭后回原列表 |
| 底栏 | M16 容器，M17 / M19 / M20 / M22 各自入口 | 保存各标签的栈和列表锚点。M18 属于商店，M21 可从公共或个人收藏进入，M04 可来自多条路径。关闭 M16 销毁四个栈，下次默认 M17 |
| 照片详情 | M04，信息 M05、分享 M06、收藏 M07、创建 M08 | 一次只显示一个面板。M07 → M08 为面板内子步骤，保留选择列表上下文。返回时只退出最上层，禁止重复 pop |

**返回优先级**　输入法 → 当前确认对话框 → M08 子步骤 → 其余面板 → 当前详情或子页 → 当前容器或侧栏 → 系统根行为。按实际显示顺序只消费一次。M04 不因缩放而额外增加一级导航。统一工具栏、系统返回、边缘手势和面板下滑的目标，交互取消时不提前改栈。

**状态分配**　应用作用域持有服务配置和资源。会话作用域持有账号资料、共享实体及写入状态。页面 ViewModel 保存查询、页码、所选分区、错误与加载状态。Compose 保存滚动锚点、键盘焦点、缩放、位移和动画进度。按条目与数据源 ID 隔离同一照片的不同浏览位置。重组不重新发起写入。进程重启恢复账号和已确认数据，重新进入首页，不恢复待提交的操作。

## 4. 共享数据契约

下表定义业务接口的输入和可观察结果，不预设新服务的 HTTP 路径。原版请求对照见 [PRD 第 6 节](FramePick-PRD.md#data)。

| 接口 | 查询或命令 | 结果与不变量 |
|---|---|---|
| SessionRepository | 恢复、开始授权、消费一次回调、取本人、退出 | 未登录 / 恢复中 / 授权中 / 已登录 / 可恢复错误。取消与失败分别处理，拿到本人资料才建立可用会话 |
| PhotoRepository | 按来源分页、按 ID 观察照片、取统计、设置目标喜爱状态 | 来源只能是排序、主题、关键词、作者、喜爱列表或集合之一。返回有序照片 ID、下一页位置和可选总量。缺失统计与零分开 |
| CollectionRepository | 公共 / 本人 / 搜索列表、查集合、创建、设置成员关系 | 创建返回新集合 ID，初始 0 张。命令携带集合 ID、照片 ID 和目标布尔值。返回确认归属与数量，禁止直接翻转布尔值重试 |
| ProfileRepository | 本人资料、作品统计与分区总数 | 作品数、创建的收藏数、我喜爱的数量、作品收到的喜爱相互独立。个人分区复用照片及集合仓库 |
| 本地内容 | 取商品、探索主题、应募、帮助、周边、协议 | 内置资源离线可读，无法读取时显示空态。随机横幅与探索抽样可注入固定随机种子，重组不重抽 |

### 4.1 列表与写入一致性

1. **实体身份**　按数据模式、来源和稳定 ID 索引照片与集合。当前账号的喜爱、归属及私有内容额外按账号 ID 隔离。列表只存有序 ID。区分公开的照片实体与“本人收藏了它”的关系，避免跨账号复用个人状态。
2. **列表请求**　按会话代次、来源、条件和页位置识别请求。切换查询丢弃旧响应，同页在途请求合并。第一页成功后替换，后续成功追加并按 ID 去重。失败不推进页码。优先使用服务端下一页标记，否则按原始分页响应判断末页，不能按本地过滤后条数判断。
3. **壁纸与探索**　壁纸共用未过滤列表，每次追加后重算当前选择。首批无匹配时保留“继续加载”。探索的两个关键词分别维护加载、错误与重试，按分组归并。切回主题页不允许延迟结果替换页面。
4. **提交**　同一实体的相同写入只允许一个在途操作。确认后一次发布成员关系、计数、封面和列表变更，未返回字段标记失效并重取。更新喜爱后检查详情、侧栏首图、个人喜爱，不能影响收藏。移出集合时若详情仍在前台，返回列表后移除该行。旧分页响应不得覆盖新写入。
5. **创建与超时**　名称去空白后校验，私有范围以服务端授权为准。创建成功优先显示新集合并刷新，不自动加图。支持幂等键时同次重试复用。写入结果未知时先回读。无法确认时提示用户刷新核对，禁止按同名猜测成功或自动重复创建。
6. **切换账号**　先停止旧会话订阅与在途任务，再清理栈和私有缓存。旧请求即使完成也不能更新新会话。已保存到系统相册的用户文件不随退出删除。

### 4.2 数据模式和故障恢复

- **Mock**　按 [PRD 第 8 节](FramePick-PRD.md#acceptance)准备 A / B 两账号、照片 P、C1 / C2、41 张首页照片与壁纸边界数据。测试授权器可模拟成功、取消、失效。只保存账号标识和非敏感演示变更，按账号串行、原子替换本地快照，写入失败不报告成功。测试重置只作用于对应演示空间。图片使用本地有权素材，网络异常可控触发。
- **Live**　由宿主构建配置注入提供方、服务地址和公开客户端标识，发布构建不暴露测试账号或模式切换入口。无授权配置时明确阻止 Live 登录，不自动使用 Mock。提供方适配层负责 DTO、ID、分页、统计口径、署名和下载事件。每次实际下载按提供方规则单独记录，重试上报不得再写一份图片。
- **错误处理**　取消不弹失败。请求超时和暂时不可用保留已读内容，提供重试。凭据失效统一要求重新登录，权限不足只限制相关动作。资源消失后使相关列表项失效。限流时尊重服务端等待时间并暂停预取。空数据用成功空列表表示。无法解析关键 ID 的记录不可点击，不能伪造业务结果。

## 5. 平台服务与安全边界

| 共享能力 | Android | iOS | 验收要点 |
|---|---|---|---|
| 外部授权 | 系统浏览器或 Custom Tabs，宿主接回跳 | 系统认证会话，宿主处理回调 | 回调地址按新提供方登记。校验回调与本次请求，重复回调只消费一次，取消可重新发起 |
| 会话存储 | 用 [Android Keystore](https://developer.android.com/privacy-and-security/keystore) 管理密钥，应用私有区只放加密后的凭据 | 通过 [Keychain](https://developer.apple.com/documentation/security/keychain-services) 存储凭据 | 日志、路由、快照、剪贴板均不出现令牌。退出删凭据。存储读取失败可重新授权 |
| 保存照片 | API 29 起优先走 [MediaStore](https://developer.android.com/training/data-storage/shared/media)，使用 Pictures/FramePick 目录，完成写入再发布，失败清理未完成条目 | [PhotoKit](https://developer.apple.com/documentation/photokit/delivering-an-enhanced-privacy-experience-in-your-photos-app) 按当前权限保存。能管理专辑才查找或创建 FramePick，仅添加或受限可写时写入照片库 | 不为保存申请全库读取。返回成功位置、拒绝、取消或失败。写入结果未知先核对，不能自动二次写入 |
| 拷贝和系统入口 | 剪贴板、应用设置、系统返回 | 剪贴板、应用设置、边缘返回 | 仅用户操作触发，不读取已有剪贴板。成功提示依实际结果。预留系统分享适配点，五个社交渠道不做直接发布 |
| 协议与外观 | 本地只读正文或受限 WebView | 本地只读正文或受限 WKWebView | 优先公共渲染。保留正文结构，禁止任意链接跳转。提供深色、字号、安全区和减少动效信息 |

正式授权采用 [原生应用 OAuth 指南](https://www.rfc-editor.org/rfc/rfc8252) 所述外部授权流程。公开客户端使用授权码和 PKCE，绑定随机 state，检查回调目标。若提供方要求保密凭据，由可信服务负责相应交换。不得将原版密钥、用户令牌或 OAuth 客户端秘密放入新应用资源。私有集合权限必须由服务端执行，客户端隐藏只负责呈现。

## 6. 首轮验证与风险处置

| 风险 | 最早验证 | 失败后如何调整 |
|---|---|---|
| 版本组合与 iOS 链接 | Stage 01 用相同共享根页面启动双端，运行一个公共断言 | 从最小模板隔离编译器、插件和 SDK 差异，记录实际可用组合后再引入业务库 |
| 图库授权和账号写操作 | Stage 03 对照查询、喜爱、收藏、统计、下载与隐私能力逐项标注，Stage 10 做 Live 验收 | 缺失项保留缺口，换用允许该用途的服务或独立用户服务。继续 Mock 开发，不以界面演示代替数据证明 |
| 多栈、手势和大图内存 | Stage 02 做导航及双指缩放原型，Stage 05 在双端用长图和大图复测 | 缩放库冲突时用 Foundation 手势和边界约束。保留同一业务接口，调整解码尺寸与预加载 |
| 跨账号或跨页串数据 | Stage 03 起用延迟响应、超时和写后重开测试。Stage 06–08 重放跨页流程 | 定位实体键、会话代次和写入版本。私有数据泄露、重复创建、丢写均阻止对应阶段通过 |

首期只交付客户端设计。将来若需自有账号服务、授权代理或离线同步，另行确定持久化、访问控制、运维及成本。代码共享率可作为维护观察指标，不以达到固定百分比为由削弱平台行为。
