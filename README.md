# 待办提醒（Todo Reminder）

一个按参考界面风格实现的 Android 待办 App。底部固定三个入口：**待办**、**日历**、**设置**。每个任务提供两种互相独立的提醒方式：

- **通知提醒**：按待办日期和通知时间，由 App 通过 `AlarmManager` 精确触发通知；支持全屏通知页、直接完成任务、稍后 10 分钟提醒。
- **日历事件提醒**：单独选择事件日期和时分，通过 `CalendarContract` 写入系统日历并添加开始时刻的 `ALARM` 提醒；在 MIUI/HyperOS 上还会写入扩展属性，开启日历事件详情里的「闹钟提醒」开关。由系统日历负责提醒，需要系统日历读写权限。

任务、分组和设置只保存在本机 SQLite / SharedPreferences 中；开启日历事件提醒时会把事件写入系统日历。App 不申请网络权限，也不会上传数据。

## 界面预览

以下截图来自 Android 15 模拟器，示例待办仅用于展示：

| 待办 | 日历 | 编辑待办 |
| --- | --- | --- |
| ![待办列表](docs/screenshots/todo.png) | ![日历](docs/screenshots/calendar.png) | ![编辑待办](docs/screenshots/editor.png) |
| **设置** | **管理分组** | |
| ![设置](docs/screenshots/settings.png) | ![管理分组](docs/screenshots/groups.png) | |

## 功能

### 待办

- 分组：所有分组都可以新增和删除，不再有不可删除的固定分组；首次安装只预置一个「日常」分组。App 始终至少保留一个分组，删除分组后其中待办会移到另一个分组。
- 任务：标题、描述、分组、待办日期、通知时间、日历事件日期/时间、优先级、完成状态。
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

- 任务通知提醒总开关（只控制 App 通知，不影响系统日历事件）。
- 通知权限、日历权限、精确闹钟、通知全屏提醒的状态与系统设置入口。
- 「10 秒后测试提醒」用于安装后快速验证通知、声音和振动。
- 显示版本、本地存储和已完成待办 30 天保留规则。

### 提醒实现

**通知提醒**

- 优先使用 `AlarmManager.setAlarmClock()` 安排提醒；系统会把它视为最高优先级的用户闹钟，不会主动调整触发时间，并且可以在低电量待机时唤醒。若系统不允许精确闹钟，会安全降级为 `setAndAllowWhileIdle()`，不会崩溃。
- 每个任务一个独立闹钟，通知支持「完成」「稍后 10 分钟」和全屏通知页。
- 通知渠道为高重要性、系统闹钟提示音、振动。
- 重启手机、应用更新、手动修改系统时间/时区后，由 `BootReceiver` 重新注册提醒。
- 从应用被强行停止的状态恢复后，重新打开 App 会重新注册提醒。
- 完成或删除任务时会同时取消对应的普通闹钟、稍后提醒和通知。

**日历事件提醒**

- 使用 `CalendarContract` 写入系统日历，事件开始时间为选定的日期和时分，默认持续 30 分钟。
- 事件自带一个 `minutes = 0`、`METHOD_ALARM` 的提醒，到点由系统日历响铃/提醒；不是 App 自己发的通知。
- 同时设置 `Events.HAS_EXTENDED_PROPERTIES = 1`，并写入 `NAME = "agenda_info"`、`VALUE = "{\"need_alarm\":true}"` 的 `ExtendedProperties`，让 MIUI/HyperOS 日历详情里的「闹钟提醒」开关保持开启。其他系统日历会忽略这个厂商扩展字段。
- 写入 `ExtendedProperties` 时使用 `CalendarContract.CALLER_IS_SYNCADAPTER = true`，并带上事件所在日历的 `account_name` / `account_type`；这是 Android CalendarProvider 允许普通 App 写入扩展属性表的必要条件。
- 升级到 1.3.0 后，首次回到 App 且已有日历权限时，会为之前创建的日历事件自动补写上述扩展属性；也可以在 App 里重新保存一次任务。
- 自动选择一个可写且可见的系统日历，优先本机/本地日历；没有可写日历时会提示并关闭该任务的日历事件提醒。
- 编辑任务时更新已有事件；关闭日历事件、删除任务或把任务标记完成时，会一并删除对应的系统日历事件。
- 日历事件和通知提醒互相独立：可以只开一种，也可以同时开启。

## 技术栈

- Kotlin 2.0.21
- Jetpack Compose + Material 3（Compose BOM 2024.12.01）
- Android Gradle Plugin 8.7.3 / Gradle 8.9
- compileSdk / targetSdk 35，minSdk 26（Android 8.0 及以上）
- 原生 SQLite（`SQLiteOpenHelper`），没有 Room/KSP 注解处理
- `AlarmManager` + `BroadcastReceiver` + 通知渠道
- `CalendarContract` 系统日历事件与提醒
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
│   └── AlarmActivity.kt            # 通知全屏提醒页
├── calendar/
│   └── CalendarEventManager.kt     # 系统日历事件创建、更新、删除和 ALARM 提醒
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
3. 在「设置」里确认「任务通知提醒」开关；点一次「10 秒后测试提醒」确认能收到通知和声音。
4. 在「待办」点右下角 `+` 新建任务：选择待办日期，可以开启「通知提醒」并设置通知时间；也可以开启「日历事件提醒」，单独选择事件日期和时分。第一次开启日历事件时会弹出系统日历权限请求。
5. 保存后，系统日历里应出现该事件并在事件时间提醒；App 内「日历」页仍然按待办日期显示任务。
6. 在「设置」里可以补充日历权限、精确闹钟、通知全屏提醒权限。
7. 部分厂商系统还需要允许自启动、关闭针对本应用的省电限制，否则后台提醒可能延迟。

## 权限说明

| 权限 | 用途 |
| --- | --- |
| `POST_NOTIFICATIONS` | Android 13+ 显示提醒通知。 |
| `READ_CALENDAR` / `WRITE_CALENDAR` | 创建、更新、删除系统日历事件及其提醒。 |
| `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` | 在任务指定时间准时触发提醒。 |
| `USE_FULL_SCREEN_INTENT` | 锁屏/息屏时显示通知全屏提醒页；未授予时降级为普通通知。 |
| `RECEIVE_BOOT_COMPLETED` | 重启后恢复闹钟。 |
| `VIBRATE` | 提醒振动。 |

## 已知边界

- 没有统一的每日汇总提醒。只有设置了通知时间的任务才触发通知提醒，只有设置了日历事件时间的任务才写入系统日历；未设置对应时间的任务不会用该方式提醒。
- 系统时钟 App 里的闹钟无法由第三方 App 可靠地静默写入，因此没有接入系统时钟；「日历事件提醒」接入的是系统日历，不是系统时钟。
- 通知提醒依赖系统 `AlarmManager`，不是常驻前台服务。在正常的 Android 行为下，划掉后台或系统回收进程后，到点仍会由系统广播唤醒；但如果在系统设置里对 App 执行“强行停止”，该 App 的所有本地闹钟都会被清除，需要重新打开一次 App 才能重新安排。
- 小米/红米等系统还需要在应用信息中允许“自启动”，并把省电策略设为“无限制”；最近任务中锁定 App 只能减少被清理，不能绕过“强行停止”。可在「设置」里点“打开应用信息”查看这些选项，并用“10 秒后测试提醒”配合划掉后台验证。
- 微信/QQ 在杀后台后仍能收到消息，依赖厂商推送、长连接和系统级白名单；本应用当前不申请网络权限，也没有推送服务端，因此无法在“强行停止”后通过系统推送唤醒。如果需要这种能力，必须接入 MiPush/FCM 等推送服务和后端，这会改变现在纯本地存储的架构。
- MIUI/HyperOS 日历里的「闹钟提醒」依赖厂商扩展属性 `agenda_info`，其他厂商日历一般只展示标准的「提醒」。App 未改动系统日历里的「倒计时提醒」开关。
- 日历事件默认持续 30 分钟，提醒时间为事件开始时刻；写入目标为系统日历中第一个可写且可见的日历，优先本机日历。
- 系统日历事件在任务完成、删除任务或关闭日历事件时会被删除；再次取消完成时，如果日历事件提醒仍开启，会重新创建事件。
- 如果在系统日历里手工修改了事件，之后在 App 里再次保存任务时，App 会按任务内容更新该事件。
- 通知提醒的全屏页依赖系统的全屏 Intent 权限，部分 MIUI/HyperOS 设备还需要在通知管理中额外允许锁屏通知/悬浮通知；系统日历事件则由系统日历自己负责提醒。
- 已完成待办的 30 天清理在打开 App、加载任务列表时执行，不额外使用后台 Worker 或 JobScheduler。
- 不同厂商的省电策略、自启动限制可能影响后台准时性，App 内已给出提示。
- 通知全屏提醒页使用通知渠道的系统闹钟提示音；没有实现持续循环的自定义铃声。需要长时间响铃时，可在 `AlarmActivity` 中接入 `Ringtone`/`MediaPlayer` 并自行处理音频焦点。
- 为了在 Android 13+ 上免去手动授权，清单中同时声明了 `USE_EXACT_ALARM`。Google Play 对这个权限的审核较严格，计划上架时建议只保留 `SCHEDULE_EXACT_ALARM`，继续使用「设置 → 精确闹钟」引导用户授权。
- 暂不支持重复任务、云端同步、多人共享、农历/法定节假日显示。
- 数据保存在本机，卸载 App 会删除数据；当前没有导出/导入备份功能。
- 卸载 App 不会删除已经写入系统日历的事件；如需清理，请在系统日历中手动删除。

## 1.2.0 说明

- 新增「通知提醒」与「日历事件提醒」两种类型，替换原来的单一「闹钟提醒」。
- 日历事件通过系统日历实现，需要 `READ_CALENDAR` / `WRITE_CALENDAR` 权限。
- 数据库版本升级到 3，任务表新增日历事件开关、事件日期、事件时间、系统日历事件 ID 四个字段。
- 建议卸载旧版本后直接安装 1.2.0；旧版的通知/闹钟偏好不保证继续保留。

## 1.3.0 说明

- 修复日历事件在 MIUI/HyperOS 上「闹钟提醒」开关未开启的问题：为事件补写 `HAS_EXTENDED_PROPERTIES` 以及 `ExtendedProperties` 中的 `agenda_info = {"need_alarm":true}`。
- 扩展属性按 CalendarProvider 要求使用 sync adapter 模式写入，并携带事件所在日历的账号信息。
- 1.2.0 已创建的日历事件会在升级后首次打开 App、且已授予日历权限时自动补写；也可以在 App 里重新保存一次任务。
- 仍然不操作系统时钟闹钟，事件仍由系统日历负责提醒。

## 1.3.1 说明

- 通知提醒优先使用 `AlarmManager.setAlarmClock()`；精确闹钟不可用时仍降级为 `setAndAllowWhileIdle()`。
- 设置页补充小米/红米的后台、自启动和省电策略说明，并增加“打开应用信息”入口；测试提醒文案说明可以划掉后台验证。
- 没有接入联网推送：真正的后台推送需要厂商推送服务和后端，和当前纯本地、无网络的设计不同。

## 验证记录

- `./gradlew assembleDebug testDebugUnitTest lintDebug` 通过：11 个 JVM 单测全部通过，Lint 0 error（2 条提示：Compose BOM 有更新版本、`mipmap-anydpi-v26` 目录可合并）。
- Android 15（API 35，arm64）模拟器实测：通知权限和日历权限弹窗、通知测试、任务通知提醒、锁屏全屏通知提醒、完成与稍后 10 分钟调度。
- 系统日历实测：保存带日历事件提醒的任务后，系统日历 `events` 中出现正确标题、描述、起止时间的事件，`reminders` 中出现 `minutes=0`、`method=4`（`ALARM`）的提醒；重复保存不会产生重复事件；关闭日历事件或完成任务后，对应事件和提醒都会被删除。
- 1.3.0 扩展属性实测：已有事件的 `hasExtendedProperties=1`，`extendedproperties` 中出现 `event_id=3`、`name=agenda_info`、`value={"need_alarm":true}`；删除该扩展属性后重新保存任务会重建且只保留一条；首次启动升级时能自动补写已有事件的属性。
- 1.3.1 后台提醒实测：使用 `setAlarmClock()` 安排 10 秒测试提醒后，按 Home 并杀掉 App 进程，系统仍准时发出通知，App 进程被广播重新拉起；`dumpsys alarm` 中该提醒包含 `showIntent`。执行 `am force-stop` 后 App 进入 stopped 状态，待触发提醒被清除。
- 1.1.0 功能回归：管理分组中新增分组、删除带任务的分组后任务迁移、删除到只剩一个分组时删除按钮禁用；把完成时间改到 31 天前再重新打开 App，确认超期已完成任务被自动清理；任务卡片上的低优先级/高优先级旗帜均已验证。

## 开发说明

- 核心时间计算集中在 `ReminderTime`，不依赖 Android API，便于单测；修改闹钟逻辑时先补充 `ReminderTimeTest`。
- 修改数据库字段时需要同时更新 `TodoDatabase`、`TodoRepository` 和 `Task`，并提升 `DB_VERSION` 补充迁移。
- 修改权限或 Android 版本相关逻辑时，重点回归 Android 12（精确闹钟）、Android 13（通知权限）、Android 14（全屏 Intent）和电池优化设置。
- MIUI/HyperOS 的「闹钟提醒」开关读取 `CalendarContract.ExtendedProperties` 中 `NAME = "agenda_info"` 的 JSON，`need_alarm` 为 `true` 时开启。更新该属性时要保留 JSON 中其他已有键。
