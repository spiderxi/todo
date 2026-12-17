# 待办提醒（Todo Reminder）

一个按参考界面风格实现的 Android 待办 App。底部固定三个入口：**待办**、**日历**、**设置**。在普通待办之外，重点补上了按任务设置的日历闹钟：

- **日历任务闹钟**：每个任务都可以单独设置日期、提醒时间和优先级；到点后通过系统精确闹钟触发高优先级通知，并支持全屏闹钟页、直接完成任务、稍后 10 分钟提醒。

任务和分组只保存在本机 SQLite 中，App 不申请网络权限，也不会上传数据。

## 界面预览

以下截图来自 Android 15 模拟器，示例待办仅用于展示：

| 待办 | 日历 | 编辑待办 |
| --- | --- | --- |
| ![待办列表](docs/screenshots/todo.png) | ![日历](docs/screenshots/calendar.png) | ![编辑待办](docs/screenshots/editor.png) |
| **设置** | **全屏闹钟** | **管理分组** |
| ![设置](docs/screenshots/settings.png) | ![全屏闹钟](docs/screenshots/alarm.png) | ![管理分组](docs/screenshots/groups.png) |

## 功能

### 待办

- 分组：所有分组都可以新增和删除，不再有不可删除的固定分组；首次安装只预置一个「日常」分组。App 始终至少保留一个分组，删除分组后其中待办会移到另一个分组。
- 任务：标题、描述、分组、日期、闹钟时间、优先级、完成状态。
- 视图：隐藏/显示详细、显示/隐藏已完成、三种排序方式。
- 优先级：显示详细时，高优先级和低优先级都会显示对应的小旗帜；普通优先级不显示小图标。
- 已完成：完成时记录完成时间。已完成的待办最多保留 30 天，超过期限后自动删除。
- 交互：点击圆形按钮完成/恢复，点击卡片编辑，编辑页可删除任务。
- 通知权限未开启时，在列表顶部显示明确提示。

### 日历

- 月视图采用周一开头、固定 6 行，不会因为月份切换而跳动。
- 有任务的日期显示圆点；选中日期后显示当天待办。
- 支持上个月、下个月、回到今天。
- 日历页右下角新增待办时，会自动带入当前选中日期。
- 当天无任务时显示插画和空状态文案。

### 设置

- 日历任务提醒总开关。
- 通知权限、精确闹钟、全屏闹钟的状态与系统设置入口。
- 「10 秒后测试提醒」用于安装后快速验证通知、声音和振动。
- 显示版本、本地存储和已完成待办 30 天保留规则。

### 闹钟实现

- 使用 `AlarmManager.setExactAndAllowWhileIdle()` 安排精确闹钟；若系统没有授予精确闹钟能力，会安全降级为 `setAndAllowWhileIdle()`，不会崩溃。
- 每个任务一个独立闹钟，通知支持「完成」「稍后 10 分钟」和全屏闹钟页。
- 通知渠道为高重要性、系统闹钟提示音、振动。
- 重启手机、应用更新、手动修改系统时间/时区后，由 `BootReceiver` 重新注册提醒。
- 从应用被强行停止的状态恢复后，重新打开 App 会重新注册提醒。
- 完成或删除任务时会同时取消对应的普通闹钟、稍后提醒和通知。

## 技术栈

- Kotlin 2.0.21
- Jetpack Compose + Material 3（Compose BOM 2024.12.01）
- Android Gradle Plugin 8.7.3 / Gradle 8.9
- compileSdk / targetSdk 35，minSdk 26（Android 8.0 及以上）
- 原生 SQLite（`SQLiteOpenHelper`），没有 Room/KSP 注解处理
- `AlarmManager` + `BroadcastReceiver` + 通知渠道
- 依赖仓库和 Gradle Wrapper 都使用国内镜像（阿里云 Maven、腾讯云 Gradle / Android SDK）

没有使用第三方 UI、网络、统计或广告 SDK。

## 项目结构

```text
app/src/main/java/com/spiderxi/todo/
├── MainActivity.kt                 # 单 Activity，底部三 Tab 的入口
├── TodoApp.kt                      # Application 容器（仓库、设置、调度器、通知）
├── data/
│   ├── Task.kt                     # 任务模型、优先级、初始分组
│   ├── AppSettings.kt              # 设置、权限状态、排序方式
│   ├── SettingsStore.kt            # SharedPreferences 持久化
│   ├── TodoDatabase.kt             # SQLite 表和初始数据
│   ├── GroupDeletionResult.kt      # 删除分组结果（迁移任务 / 阻止删除最后一个）
│   └── TodoRepository.kt           # 任务/分组 CRUD
├── reminders/
│   ├── ReminderContract.kt         # 广播 action、requestCode、通知 ID
│   ├── ReminderTime.kt             # 纯时间计算（可 JVM 单测）
│   ├── ReminderScheduler.kt        # AlarmManager 调度
│   ├── NotificationHelper.kt       # 通知渠道与通知内容
│   ├── AlarmReceiver.kt            # 闹钟触发、完成、稍后提醒、测试提醒
│   ├── BootReceiver.kt             # 开机/改时间/更新后重排闹钟
│   └── AlarmActivity.kt            # 锁屏全屏闹钟页
├── ui/
│   ├── TodoViewModel.kt            # 状态、数据库操作、权限检测
│   ├── TodoApp.kt                  # Scaffold、悬浮按钮、底部导航、编辑弹层
│   ├── SystemSettings.kt           # 系统权限设置跳转
│   ├── theme/Theme.kt              # 配色和字体
│   ├── components/Components.kt    # 任务卡片、分组标签、空状态插画
│   ├── screens/                    # 待办 / 日历 / 设置三个页面
│   └── editor/TaskEditorSheet.kt   # 新建/编辑待办 Bottom Sheet
└── util/                           # 日期工具、任务排序、完成保留期
```

单元测试位于 `app/src/test/`，覆盖任务提醒时间计算、月历网格、日期格式化、排序逻辑、已完成待办 30 天保留期判断。

## 本地构建

环境要求：

- JDK 17
- Android SDK Platform 35
- Android SDK Build-Tools 35.0.0
- Android SDK Platform-Tools（用于 `adb` 安装）

如果 Android SDK 不在默认位置，复制 `local.properties.example` 为 `local.properties` 并修改 `sdk.dir`，或者设置 `ANDROID_HOME`。

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/Android/sdk
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"

./gradlew testDebugUnitTest
./gradlew assembleDebug
```

生成的调试安装包：

```text
app/build/outputs/apk/debug/app-debug.apk
```

连接手机并开启 USB 调试后安装：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

也可以把 APK 发到手机上直接点击安装。当前仓库没有配置正式签名，发布使用请在 `app/build.gradle.kts` 中添加自己的 release signingConfig。

## 第一次使用

1. 安装并打开 App。
2. 按顶部提示进入系统设置，打开**允许通知**。
3. 在「设置」里确认「日历任务提醒」开关；点一次「10 秒后测试提醒」确认能收到通知和声音。
4. 在「待办」点右下角 `+` 新建任务；在编辑页选择日期，打开「闹钟提醒」，设置时间并保存。
5. 在「日历」切到对应日期，应能看到该任务；在「设置」可以补充精确闹钟、全屏闹钟权限。
6. 部分厂商系统还需要允许自启动、关闭针对本应用的省电限制，否则后台提醒可能延迟。

## 权限说明

| 权限 | 用途 |
| --- | --- |
| `POST_NOTIFICATIONS` | Android 13+ 显示提醒通知。 |
| `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` | 在任务指定时间准时触发提醒。 |
| `USE_FULL_SCREEN_INTENT` | 锁屏/息屏时显示全屏闹钟页；未授予时降级为普通通知。 |
| `RECEIVE_BOOT_COMPLETED` | 重启后恢复闹钟。 |
| `VIBRATE` | 闹钟振动。 |

## 已知边界

- 没有统一的每日汇总提醒。只有设置了日期和提醒时间的任务才会触发闹钟；未设置日期或提醒时间的任务不会提醒。
- 已完成待办的 30 天清理在打开 App、加载任务列表时执行，不额外使用后台 Worker 或 JobScheduler。
- 手机被「强行停止」后，Android 会清除所有闹钟；需要重新打开一次 App 才能恢复。普通划掉最近任务不受影响。
- 不同厂商的省电策略、自启动限制可能影响后台准时性，App 内已给出提示。
- 全屏闹钟页使用通知渠道的系统闹钟提示音；没有实现持续循环的自定义铃声。需要长时间响铃时，可在 `AlarmActivity` 中接入 `Ringtone`/`MediaPlayer` 并自行处理音频焦点。
- 为了在 Android 13+ 上免去手动授权，清单中同时声明了 `USE_EXACT_ALARM`。Google Play 对这个权限的审核较严格，计划上架时建议只保留 `SCHEDULE_EXACT_ALARM`，继续使用「设置 → 精确闹钟」引导用户授权。
- 暂不支持重复任务、云端同步、多人共享、农历/法定节假日显示。
- 数据保存在本机，卸载 App 会删除数据；当前没有导出/导入备份功能。

## 升级说明（1.0.0 → 1.1.0）

- 移除「当天待办提醒」。旧版本已经排入系统的每日汇总闹钟和通知会在应用启动或更新后自动取消。
- 数据库升级到版本 2，新增 `completed_at` 字段。旧版本中已完成的待办没有完成时间，迁移时会把升级时刻作为完成时间，再开始计算 30 天保留期。
- 旧版本已有的分组会全部保留；升级后它们都不再是受保护的固定分组，可以删除，但至少要保留一个。
- 新安装只创建一个初始分组「日常」，其余分组由用户自行添加。

## 验证记录

- `./gradlew assembleDebug testDebugUnitTest lintDebug` 通过：11 个 JVM 单测全部通过，Lint 0 error（2 条提示：Compose BOM 有更新版本、`mipmap-anydpi-v26` 目录可合并）。
- Android 15（API 35，arm64）模拟器实测：测试提醒、任务日历闹钟、锁屏全屏闹钟、完成与稍后 10 分钟调度。
- 1.0.0 → 1.1.0 升级实测：数据库从版本 1 迁移到版本 2；旧的每日汇总闹钟被取消；升级前已完成的任务成功补上 `completed_at`。
- 1.1.0 功能实测：管理分组中新增分组、删除带任务的分组后任务迁移、删除到只剩一个分组时删除按钮禁用；把完成时间改到 31 天前再重新打开 App，确认超期已完成任务被自动清理；任务卡片上的低优先级/高优先级旗帜均已验证。

## 开发说明

- 核心时间计算集中在 `ReminderTime`，不依赖 Android API，便于单测；修改闹钟逻辑时先补充 `ReminderTimeTest`。
- 修改数据库字段时需要同时更新 `TodoDatabase`、`TodoRepository` 和 `Task`，并提升 `DB_VERSION` 补充迁移。
- 修改权限或 Android 版本相关逻辑时，重点回归 Android 12（精确闹钟）、Android 13（通知权限）、Android 14（全屏 Intent）和电池优化设置。
