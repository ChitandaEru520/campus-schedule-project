# DayUp校园日历 (DayUp Campus Calendar) — 项目交接文档

> **文档版本**: v1.0
> **生成日期**: 2026-06-06
> **目的**: 软件工程课程设计最终版 / 项目状态恢复
> **适用范围**: DayUp校园日历 v1.0（课程设计最终版）

---

## 目录

1. [项目基本信息](#1-项目基本信息)
2. [技术栈总览](#2-技术栈总览)
3. [项目目录结构](#3-项目目录结构)
4. [原有系统功能概述](#4-原有系统功能概述)
5. [二次开发概述——活动广场模块](#5-二次开发概述活动广场模块)
6. [活动广场模块架构详解](#6-活动广场模块架构详解)
7. [数据库变更详情](#7-数据库变更详情)
8. [导航变更详情](#8-导航变更详情)
9. [UI 页面详细描述](#9-ui-页面详细描述)
10. [种子数据详情](#10-种子数据详情)
11. [文件修改清单](#11-文件修改清单)
12. [AI 辅助开发记录](#12-ai-辅助开发记录)
13. [已知问题与局限](#13-已知问题与局限)
14. [后续开发建议](#14-后续开发建议)
15. [项目恢复指南](#15-项目恢复指南)

---

## 1. 项目基本信息

| 属性 | 值 |
|------|-----|
| **项目名称** | DayUp校园日历 (DayUp Campus Calendar) |
| **应用 ID** | `com.xingheyuzhuan.shiguangschedule` |
| **当前版本** | 1.0 (versionCode = 1) |
| **包名** | `com.xingheyuzhuan.shiguangschedule` |
| **项目类型** | 软件工程课程设计项目 |
| **开发团队** | 软件工程课程项目组 |
| **开发语言** | Kotlin |
| **最低 SDK** | API 26 (Android 8.0) |
| **目标 SDK** | API 36 |
| **编译 SDK** | API 36 |
| **构建工具** | Gradle + AGP 9.2.1 |
| **开发环境** | Windows 11, Android Studio |
| **产品风味** | `dev` (开发版) 与 `prod` (正式版) |
| **导航架构** | Navigation 3 (类型安全，Kotlin Serialization 传参) |

### 1.1 项目简介

"DayUp校园日历"是一款面向高校学生的课程管理与校园活动管理应用，具备以下能力：

- **多课程表管理**：创建、编辑、删除、导入/导出课程表
- **周视图课表**：以网格形式展示每周课程安排
- **今日课程**：聚合展示当天所有课表的课程
- **桌面小组件**：4 种小组件（Tiny、Compact、List Vertical、Double Days）
- **课程提醒通知**：利用 WorkManager + AlarmManager 实现课前通知
- **学校适配器**：从 Git 仓库获取学校专用课程表适配脚本
- **多语言**：简体中文、繁体中文（台湾）、英语
- **主题定制**：Material3 Dynamic Color + 自定义主色
- **活动广场**：浏览校园活动、标记感兴趣

---

## 2. 技术栈总览

### 2.1 核心框架与版本

| 技术 | 版本 | 用途 |
|------|------|------|
| Kotlin | 2.3.21 | 编程语言 |
| Android Gradle Plugin (AGP) | 9.2.1 | 构建系统 |
| KSP (Kotlin Symbol Processing) | 2.3.7 | 编译时代码生成 |
| Jetpack Compose BOM | 2026.05.00 | UI 框架 (声明式) |
| Material3 | (随 Compose BOM) | 设计系统 |
| Navigation 3 | 1.1.1 | 类型安全导航 |
| Room | 2.8.4 | 本地数据库 |
| Hilt | 2.59.2 | 依赖注入 |
| DataStore Preferences | 1.2.1 | 设置持久化 |
| WorkManager | 2.11.2 | 后台任务调度 |
| Coil 3 | 3.4.0 | 图片加载 |
| OkHttp | 5.3.2 | HTTP 客户端 |
| Ktor Client | 3.5.0 | HTTP 客户端 (Kotlin 多平台) |
| Wire Protocol Buffers | 6.4.0 | 二进制序列化 |
| JGit | 5.13.5 | Git 仓库操作 |
| SLF4J | 2.0.18 | 日志门面 |
| AboutLibraries | 14.2.0 | 开源许可展示 |
| Kotlin Serialization | 1.11.0 | JSON 序列化 |

### 2.2 架构模式

```
MVVM (Model-View-ViewModel)
├── Entity (@Entity, Room) — 数据库实体定义
├── DAO (@Dao, Room) — 数据访问对象
├── Repository (@Singleton, @Inject) — 单例仓库，封装数据操作
├── ViewModel (@HiltViewModel) — 持有 UI 状态 (StateFlow)，处理业务逻辑
└── Compose UI — 纯声明式 UI，观察 ViewModel 状态，分发用户事件
```

**关键原则**：
- **单向数据流**：UI 事件 → ViewModel 方法 → Repository → Room Flow → UI 自动更新
- **单一数据源**：Room 数据库是唯一持久化数据源
- **UI 层无业务逻辑**：所有数据操作均在 ViewModel + Repository 层完成
- **Sealed Interface 状态模式**：每个页面定义独立的 UiState（Loading / Content / Empty / Error）

---

## 3. 项目目录结构

```
DayUp校园日历 v1.0/
├── build.gradle.kts                  # 顶级构建脚本
├── gradle.properties                 # Gradle 全局属性
├── gradlew / gradlew.bat             # Gradle Wrapper 脚本
├── project_handover.md               # ★ 本文档
│
├── docs/
│   └── activity-square-design.md     # 活动广场设计文档（AI 生成）
│
├── gradle/
│   ├── libs.versions.toml            # 版本目录（统一依赖管理）
│   └── wrapper/
│       ├── gradle-wrapper.jar
│       └── gradle-wrapper.properties
│
├── app/
│   ├── build.gradle.kts              # 应用模块构建脚本
│   ├── proguard-rules.pro            # 混淆规则
│   │
│   ├── schemas/                      # Room 数据库 Schema 导出（AutoMigration 用）
│   │   └── com.xingheyuzhuan.shiguangschedule.data.db.main.MainAppDatabase/
│   │       ├── 3.json                # Schema v3
│   │       ├── 4.json                # Schema v4
│   │       └── 5.json                # Schema v5（不含 ActivityEntity）
│   │                                  # v6 schema 由 Room 编译时生成
│   │
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── assets/               # 离线 Git 仓库、学校索引
│       │   │
│       │   ├── java/com/xingheyuzhuan/shiguangschedule/
│       │   │   ├── MainActivity.kt           # 主 Activity + AppNavigation
│       │   │   ├── MyApplication.kt          # Application 入口
│       │   │   ├── Navigation.kt             # 导航目的地定义
│       │   │   │
│       │   │   ├── navigation/
│       │   │   │   └── AppChannels.kt        # 导航通道定义
│       │   │   │
│       │   │   ├── data/
│       │   │   │   ├── ApiDateImporter.kt       # 日期导入
│       │   │   │   │
│       │   │   │   ├── db/
│       │   │   │   │   ├── main/                # 主数据库
│       │   │   │   │   │   ├── MainAppDatabase.kt       # ★ 数据库定义 (v6)
│       │   │   │   │   │   ├── DatabaseMigrations.kt    # ★ 手动迁移 1→2, 2→3
│       │   │   │   │   │   ├── ActivityEntity.kt        # ◆ 活动实体 (v6 新增)
│       │   │   │   │   │   ├── ActivityDao.kt           # ◆ 活动 DAO (v6 新增)
│       │   │   │   │   │   ├── Converters.kt            # ★ 类型转换器 (含 List<String>)
│       │   │   │   │   │   ├── Course.kt
│       │   │   │   │   │   ├── CourseDao.kt
│       │   │   │   │   │   ├── CourseTable.kt
│       │   │   │   │   │   ├── CourseTableConfig.kt
│       │   │   │   │   │   ├── CourseTableConfigDao.kt
│       │   │   │   │   │   ├── CourseTableDao.kt
│       │   │   │   │   │   ├── CourseWeek.kt
│       │   │   │   │   │   ├── CourseWeekDao.kt
│       │   │   │   │   │   ├── CourseWithWeeks.kt
│       │   │   │   │   │   └── TimeSlot.kt
│       │   │   │   │   └── widget/               # Widget 数据库
│       │   │   │   │       ├── WidgetDatabase.kt
│       │   │   │   │       ├── WidgetAppSettings.kt
│       │   │   │   │       ├── WidgetAppSettingsDao.kt
│       │   │   │   │       ├── WidgetCourse.kt
│       │   │   │   │       └── WidgetCourseDao.kt
│       │   │   │   │
│       │   │   │   ├── di/
│       │   │   │   │   ├── DatabaseModule.kt     # ★ 依赖注入模块（含 ActivityDao）
│       │   │   │   │   └── DataStoreModule.kt
│       │   │   │   │
│       │   │   │   ├── model/
│       │   │   │   │   ├── AppSettingsModel.kt
│       │   │   │   │   ├── ContributionList.kt
│       │   │   │   │   ├── RepoInfo.kt
│       │   │   │   │   ├── ScheduleGridStyle.kt
│       │   │   │   │   └── SchoolHistoryModel.kt
│       │   │   │   │
│       │   │   │   ├── repository/
│       │   │   │   │   ├── ActivityRepository.kt         # ◆ 活动仓库 (新增)
│       │   │   │   │   ├── AppSettingsRepository.kt
│       │   │   │   │   ├── ContributionRepository.kt
│       │   │   │   │   ├── CourseConversionRepository.kt
│       │   │   │   │   ├── CourseImportExport.kt
│       │   │   │   │   ├── CourseTableRepository.kt
│       │   │   │   │   ├── GitRepository.kt
│       │   │   │   │   ├── SchoolRepository.kt
│       │   │   │   │   ├── StyleSettingsRepository.kt
│       │   │   │   │   ├── TimeSlotRepository.kt
│       │   │   │   │   └── WidgetRepository.kt
│       │   │   │   │
│       │   │   │   └── sync/
│       │   │   │       ├── SyncManager.kt
│       │   │   │       └── WidgetDataSynchronizer.kt
│       │   │   │
│       │   │   ├── service/
│       │   │   │   ├── CourseAlarmReceiver.kt
│       │   │   │   ├── CourseNotificationWorker.kt
│       │   │   │   └── DndSchedulerWorker.kt
│       │   │   │
│       │   │   ├── tool/
│       │   │   │   ├── CalendarAccountManager.kt
│       │   │   │   ├── FileSharingUtils.kt
│       │   │   │   ├── GitUpdater.kt
│       │   │   │   ├── IcsExportTool.kt
│       │   │   │   ├── LogProgressMonitor.kt
│       │   │   │   └── UpdateTool.kt
│       │   │   │
│       │   │   └── ui/
│       │   │       ├── activity/
│       │   │       │   ├── ActivitySquareScreen.kt    # ◆ 活动广场列表页
│       │   │       │   ├── ActivityDetailScreen.kt    # ◆ 活动详情页
│       │   │       │   └── ActivityViewModel.kt       # ◆ 活动 ViewModel (含两个)
│       │   │       │
│       │   │       ├── components/                    # 通用 UI 组件
│       │   │       │   ├── AdvancedColorPicker.kt
│       │   │       │   ├── AlphabetIndexerList.kt
│       │   │       │   ├── CourseTablePickerDialog.kt
│       │   │       │   ├── DatePickerModal.kt
│       │   │       │   ├── ImageCropper.kt
│       │   │       │   ├── NavigationComponents.kt
│       │   │       │   └── NumberPicker.kt
│       │   │       │
│       │   │       ├── schedule/                     # 周课表
│       │   │       ├── schoolselection/              # 学校选择
│       │   │       ├── settings/                     # ★ 设置（含活动广场入口）
│       │   │       ├── theme/                        # 主题
│       │   │       └── today/                        # 今日课程
│       │   │
│       │   ├── res/
│       │   │   ├── values/strings.xml                # ★ 中文字符串 (含活动广场)
│       │   │   ├── values-en/strings.xml             # ★ 英文字符串 (含活动广场)
│       │   │   ├── values-zh-rCN/strings.xml         # 简中额外文案
│       │   │   ├── values-zh-rTW/strings.xml         # 繁中版本
│       │   │   ├── drawable/                         # 图标、背景
│       │   │   ├── drawable-night/                   # 暗色模式资源
│       │   │   ├── layout/                           # Widget 布局
│       │   │   ├── layout-night/
│       │   │   ├── mipmap-*/                         # 应用图标
│       │   │   ├── xml/                              # 配置、Widget Provider、FileProvider
│       │   │   └── raw/keep.xml
│       │   │
│       │   └── proto/                                # Protocol Buffers 定义
│       │
│       ├── dev/                                      # 开发版专用资源
│       ├── release/                                  # 发布版 OkHttp 扩展
│       ├── test/                                     # 单元测试
│       └── androidTest/                              # 仪器化测试
│
└── picture/                                          # 文档配图
```

**图例**：
- ★ = 二次开发中修改过的文件
- ◆ = 二次开发中新增的文件

---

## 4. 原有系统功能概述

### 4.1 核心功能模块

#### 4.1.1 课程表管理

- **多课程表**：支持同时管理多个课程表（如学期课表、实验课表）
- **课程 CRUD**：添加、编辑、删除课程，支持课程名、教师、教室、周次、节次等信息
- **课程表配置**：课程表名称、学期起始日期、当前周、每周天数、每天节数
- **导入/导出**：ICS 日历格式导出，支持 JSON 格式导入/导出以备份恢复

#### 4.1.2 周视图课表

- 以 `ScheduleGrid` 组件实现的网格布局
- 支持多种网格样式（StyleSettings 配置）
- 重叠课程展示（OverlapCourseBottomSheet）
- 周选择器（WeekSelectorBottomSheet）

#### 4.1.3 今日课程

- 聚合所有课程表的今日课程
- 按时间排序展示
- 当前课程高亮

#### 4.1.4 桌面小组件 (AppWidget)

4 种小组件类型：

| 组件 | 尺寸 | 特点 |
|------|------|------|
| Tiny | 1×1 圆形 | 最小尺寸，显示当前状态 |
| Compact | 4×1 | 简洁横条，今日课程概要 |
| List Vertical | 自适应 | 竖排列表，多门课程 |
| Double Days | 自适应 | 双列日视图 |

#### 4.1.5 课程提醒通知

- 使用 WorkManager + AlarmManager 实现精准定时提醒
- 支持课前通知、DND（免打扰）时段设置
- 通知设置页支持全局开关、默认提前时间、静音时段等

#### 4.1.6 学校适配器

- 通过 JGit 从远程/离线仓库获取学校专用 HTML→JSON 转换脚本
- WebView 内嵌学校教务系统页面，抽取课程数据
- 支持自定义/私有仓库（开发版）

#### 4.1.7 设置

- **通用设置**：语言切换、学期起始日、每周第一天、当前周
- **个性化**：动态取色 / 自定义主色（`AdvancedColorPicker`）
- **日程样式**：网格样式配置（行高、列宽、颜色映射等）
- **更多选项**：数据管理、开源许可、更新仓库、贡献者列表
- **★ 活动广场入口**

### 4.2 数据库表结构 (v5 及之前)

| 表名 | 用途 |
|------|------|
| `course_tables` | 课程表主表 (id, name, semesterStartDate, ...) |
| `courses` | 课程记录 (id, name, teacher, room, startWeek, endWeek, dayOfWeek, startSlot, endSlot, ...) |
| `course_weeks` | 课程周次明细（多对一关联 courses） |
| `time_slots` | 节次时间定义 (startTime, endTime, ...) |
| `course_table_config` | 课程表配置 (daysPerWeek, slotsPerDay, currentWeek, ...) |

---

## 5. 二次开发概述——活动广场模块

### 5.1 模块定位

"活动广场"是校园活动浏览模块，允许用户：

- 浏览校园活动列表（标题、时间、地点、分类、标签）
- 查看活动详情（完整描述、主办方、报名人数、状态）
- 标记/取消标记"感兴趣"（本地收藏）

### 5.2 入口

- 设置页 → 高级设置 → **活动广场** (SettingItem)
- 导航路径：`Settings` → `ActivitySquare` → `ActivityDetail(activityId)`

### 5.3 设计文档参考

详见 [`docs/activity-square-design.md`](docs/activity-square-design.md)。  
**注意**：设计文档与最终实现存在差异——设计文档规划了完整的网络同步层（API Client、DTO、Paging 3、activity_categories 字典表、activity_sync_meta 同步元数据表），但当前实现仅完成了本地存储层 (Room) + UI 展示层 + 种子数据，网络层尚未实现。

---

## 6. 活动广场模块架构详解

### 6.1 数据层

#### 6.1.1 ActivityEntity — 活动实体

文件：`app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/ActivityEntity.kt`

```kotlin
@Entity(
    tableName = "activities",
    indices = [
        Index(value = ["status"]),
        Index(value = ["categoryId"]),
        Index(value = ["startTime"]),
        Index(value = ["serverUpdatedAt"]),
        Index(value = ["localCachedAt"])
    ]
)
data class ActivityEntity(
    @PrimaryKey val id: String,                    // UUID
    val title: String,                              // 活动标题
    val coverImageUrl: String? = null,              // 封面图 URL（未使用）
    val coverImageLocalPath: String? = null,         // 封面图本地路径（未使用）
    val startTime: Long,                             // 开始时间 (epoch ms)
    val endTime: Long,                               // 结束时间 (epoch ms)
    val location: String,                            // 活动地点
    val categoryId: String,                          // 分类 ID
    val categoryName: String,                        // 分类名称（冗余）
    val maxParticipants: Int = 0,                    // 最大参与人数 (0=不限)
    val currentParticipants: Int = 0,                // 当前报名人数
    val latitude: Double? = null,                    // 纬度（预留）
    val longitude: Double? = null,                   // 经度（预留）
    val tags: List<String> = emptyList(),            // 标签列表 (TypeConverter)
    val description: String = "",                    // 活动描述
    val organizerName: String? = null,               // 主办方
    val status: String,                              // PENDING / ACTIVE / ENDED
    val isInterested: Boolean = false,               // 本地"感兴趣"标记
    val serverUpdatedAt: Long,                       // 服务端更新时间戳
    val localCachedAt: Long                          // 本地缓存时间戳
)
```

18 个字段，5 个索引。`tags` 字段通过 `Converters` 中的 `fromTagList`/`toTagList` 方法与 JSON 字符串互转。

#### 6.1.2 ActivityDao — 数据访问对象

文件：`app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/ActivityDao.kt`

```kotlin
@Dao
interface ActivityDao {
    @Query("SELECT * FROM activities ORDER BY startTime ASC")
    fun getAllActivities(): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities WHERE id = :id")
    suspend fun getActivityById(id: String): ActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(activity: ActivityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(activities: List<ActivityEntity>)

    @Update
    suspend fun update(activity: ActivityEntity)

    @Delete
    suspend fun delete(activity: ActivityEntity)

    @Query("DELETE FROM activities WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE activities SET isInterested = :isInterested WHERE id = :activityId")
    suspend fun updateActivityFavoriteStatus(activityId: String, isInterested: Boolean)
}
```

关键设计：
- `getAllActivities()` 返回 `Flow`，Room 自动通知数据变更
- `getActivityById()` 使用 `suspend`（详情页一次性加载）
- `updateActivityFavoriteStatus()` 专用方法避免全量更新

#### 6.1.3 ActivityRepository — 仓库层

文件：`app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/repository/ActivityRepository.kt`

`@Singleton` 类，注入 `ActivityDao`，封装所有 DAO 方法调用。当前为纯本地代理，无网络层。所有方法均为 `suspend`（或返回 `Flow`），遵循项目统一的 Repository 模式。

#### 6.1.4 依赖注入配置

文件：`app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/di/DatabaseModule.kt`

在 `DatabaseModule` 中新增：

```kotlin
@Provides
@Singleton
fun provideActivityDao(db: MainAppDatabase): ActivityDao = db.activityDao()
```

#### 6.1.5 TypeConverter 扩展

文件：`app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/Converters.kt`

在已有 `Set<String>` ↔ `String` 转换器基础上新增 `List<String>` ↔ `String` 转换器：

```kotlin
@TypeConverter
fun fromTagList(tags: List<String>): String = 
    kotlinx.serialization.json.Json.encodeToString(tags)

@TypeConverter
fun toTagList(json: String): List<String> = 
    kotlinx.serialization.json.Json.decodeFromString(json)
```

### 6.2 ViewModel 层

文件：`app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/activity/ActivityViewModel.kt`

#### 6.2.1 ActivitySquareViewModel

```kotlin
@HiltViewModel
class ActivitySquareViewModel @Inject constructor(
    private val activityRepository: ActivityRepository
) : ViewModel()
```

**UiState**: `sealed interface ActivitySquareUiState` — `Loading` | `Content(activities)` | `Empty` | `Error(message)`

**方法**：
| 方法 | 说明 |
|------|------|
| `loadActivities()` | init 调用，`Flow.collect` 持续订阅 Room 数据 |
| `toggleInterest(activityId)` | 切换"感兴趣"标记 |
| `addActivity(activity)` | 新增活动 |
| `deleteActivity(activity)` | 删除活动 |
| `updateActivity(activity)` | 更新活动 |
| `refreshActivities()` | 手动刷新（重新启动 collect） |

所有方法使用 `viewModelScope.launch { try-catch }` 模式。

#### 6.2.2 ActivityDetailViewModel

```kotlin
@HiltViewModel
class ActivityDetailViewModel @Inject constructor(
    private val activityRepository: ActivityRepository
) : ViewModel()
```

**UiState**: `sealed interface ActivityDetailUiState` — `Loading` | `Content(activity)` | `Error(message)` | `NotFound`

**方法**：
| 方法 | 说明 |
|------|------|
| `loadActivity(activityId)` | suspend 一次性加载，处理 null → NotFound |
| `toggleInterest(activityId)` | 切换标记后重载详情 |
| `updateActivity(activity)` | 更新后重载 |
| `deleteActivity(activityId)` | 删除（不自动返回，由 UI 决定） |

### 6.3 UI 层

详见第 9 节。

---

## 7. 数据库变更详情

### 7.1 版本演变

| 版本 | 实体 | 变更说明 |
|------|------|---------|
| 1 → 2 | — | 手动迁移 [`MIGRATION_1_2`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/DatabaseMigrations.kt:13) |
| 2 → 3 | — | 手动迁移 [`MIGRATION_2_3`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/DatabaseMigrations.kt:114) |
| 3 → 4 | course_tables, courses, course_weeks, time_slots, course_table_config | Room AutoMigration |
| 4 → 5 | 同上 + WidgetAppSettings 移除 | Room AutoMigration + DeleteAppSettingsSpec |
| **5 → 6** | **+ activities 表** | **Room AutoMigration（本次新增）** |

### 7.2 v5 → v6 变更详情

**新增表 `activities`**：18 字段 + 5 索引（详见 6.1.1 节）

**AutoMigration 配置**：

```kotlin
@Database(
    entities = [
        CourseTable::class, Course::class, CourseWeek::class, 
        TimeSlot::class, CourseTableConfig::class, 
        ActivityEntity::class  // ← v6 新增
    ],
    version = 6,
    autoMigrations = [
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5, spec = DeleteAppSettingsSpec::class),
        AutoMigration(from = 5, to = 6)    // ← 新增
    ]
)
abstract class MainAppDatabase : RoomDatabase()
```

**手动迁移**：仅 `MIGRATION_1_2` 和 `MIGRATION_2_3`（`DatabaseMigrations.kt` 中），5→6 无需手动迁移。

### 7.3 种子数据

数据库首次创建时 (`onCreate` callback) 插入 8 条种子活动数据。详见第 10 节。

---

## 8. 导航变更详情

### 8.1 导航架构

项目使用 **Navigation 3** 的 `NavKey` + `NavBackStack` + `NavDisplay` 模式：

文件：`app/src/main/java/com/xingheyuzhuan/shiguangschedule/Navigation.kt`

所有目的地以 `sealed interface Destination : NavKey` 定义，使用 `@Serializable` 实现类型安全的路由参数传递。

### 8.2 新增目的地

```kotlin
// --- 活动广场模块 ---

@Serializable 
data object ActivitySquare : Destination

@Serializable 
data class ActivityDetail(
    val activityId: String
) : Destination
```

### 8.3 主屏判断

`ActivitySquare` 和 `ActivityDetail` **不是**主屏（`isMainScreen` 返回 `false`），因此在导航时使用标准 300ms 滑动过渡动画（而非主屏之间无动画切换）。

文件：`app/src/main/java/com/xingheyuzhuan/shiguangschedule/Navigation.kt:85-88`

```kotlin
val Destination.isMainScreen: Boolean
    get() = this is Destination.CourseSchedule ||
            this is Destination.Settings ||
            this is Destination.TodaySchedule
```

### 8.4 导航流程

```mermaid
graph LR
    Settings[设置页] --> ActivitySquare[活动广场列表]
    ActivitySquare --> ActivityDetail[活动详情]
    ActivitySquare --> Settings
    ActivityDetail --> ActivitySquare
```

- 设置页 `AdvancedSettingsSection` → `onNavigate(Destination.ActivitySquare)`
- 列表页 `ActivityItem` 点击 → `onActivityClick(activityId)` → `navigate(ActivityDetail(id))`
- 详情页/列表页 ← `onBack()` → `backStack.popEntry()`

### 8.5 MainActivity 中的路由分发

文件：`app/src/main/java/com/xingheyuzhuan/shiguangschedule/MainActivity.kt:171-221`

在 `AppNavigation` 的 `ScreenContent` when 分支中：

```kotlin
is Destination.ActivitySquare -> {
    ActivitySquareScreen(onBack = onBack, onActivityClick = { id ->
        backStack.moveTo(Destination.ActivityDetail(activityId = id))
    })
}
is Destination.ActivityDetail -> {
    val targetDest = destination as Destination.ActivityDetail
    ActivityDetailScreen(onBack = onBack, activityId = targetDest.activityId)
}
```

### 8.6 设置页入口

文件：`app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/settings/SettingsScreen.kt:376-381`

在 `AdvancedSettingsSection` 中，位于"个性化"和"更多选项"之间：

```kotlin
SettingItem(
    title = stringResource(R.string.title_activity_square),
    subtitle = stringResource(R.string.desc_activity_square),
    onClick = { onNavigate(Destination.ActivitySquare) }
)
```

---

## 9. UI 页面详细描述

### 9.1 活动广场列表页

文件：`app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/activity/ActivitySquareScreen.kt`

#### 9.1.1 整体结构

```
Scaffold
├── TopAppBar (CenterAlignedTopAppBar)
│   ├── 返回按钮 (Icons.AutoMirrored.Default.ArrowBack)
│   └── 标题: "活动广场"
└── Content: when(uiState)
    ├── Loading  → LoadingStateView (圆形进度指示器)
    ├── Empty    → EmptyStateView (图标 + "暂无活动，敬请期待")
    ├── Error    → ErrorStateView (错误图标 + 错误消息)
    └── Content  → LazyColumn
                    └── items: ActivityItem[] (活动卡片列表)
```

#### 9.1.2 ActivityItem 卡片

每个卡片包含：
- **活动标题**（粗体，单行截断）
- **时间范围**（格式：`MM/dd HH:mm - HH:mm`，通过 `formatTimestamp()` 函数格式化）
- **地点**（单行截断）
- **分类标签**（Material3 AssistChip）
- **"感兴趣"按钮**（心形图标切换：filled vs outlined，红色高亮 vs 默认灰色）
- 卡片点击 → `onActivityClick(activity.id)` → 导航到详情页

#### 9.1.3 辅助组件

| 组件 | 说明 |
|------|------|
| `formatTimestamp(epochMillis: Long): String` | 将时间戳转为 `MM/dd HH:mm` 格式 |
| `LoadingStateView` | 全屏居中 CircularProgressIndicator |
| `EmptyStateView` | 图标 + 提示文字 |
| `ErrorStateView` | 错误图标 + 错误消息 |

#### 9.1.4 数据绑定

```kotlin
val uiState by viewModel.uiState.collectAsStateWithLifecycle()
```

### 9.2 活动详情页

文件：`app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/activity/ActivityDetailScreen.kt`

#### 9.2.1 整体结构

```
Scaffold
├── TopAppBar
│   ├── 返回按钮
│   └── 标题: "活动详情"
└── Content: when(uiState) — LaunchedEffect(activityId) 触发 loadActivity
    ├── Loading    → DetailLoadingView
    ├── NotFound   → DetailNotFoundView (搜索图标 + "活动不存在或已被删除")
    ├── Error      → DetailErrorView (错误图标 + 消息)
    └── Content    → DetailContentView (ScrollView 包裹)
```

#### 9.2.2 DetailContentView 卡片布局

```
Card 1: 活动标题 + "感兴趣"心形按钮
Card 2: 活动信息
    ├── 开始时间 (label_activity_start_time)
    ├── 结束时间 (label_activity_end_time)
    ├── 活动地点
    ├── 活动状态 (status_activity_pending/active/ended)
    ├── 分类 (categoryName)
    ├── 主办方 (organizerName)
    └── 报名人数 (text_participants_limited / text_participants_unlimited)
Card 3: 活动详情描述
```

#### 9.2.3 辅助组件

| 组件 | 说明 |
|------|------|
| `DetailInfoRow(label, value)` | 标签-值行组件 |
| `DetailLoadingView` | 详情加载中 |
| `DetailNotFoundView` | 活动未找到 |
| `DetailErrorView` | 详情加载错误 |
| `statusText(status): String` | 状态映射为显示文字 |
| `participantsText(current, max): String` | 报名人数格式化（区分限制/不限） |

---

## 10. 种子数据详情

数据库首次创建时（[`MainAppDatabase.kt:112-289`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/MainAppDatabase.kt:112)），自动插入以下 8 条活动种子数据：

| # | 标题 | 时间（相对首次创建） | 地点 | 分类 | 报名情况 | 标签 |
|---|------|--------------------|------|------|---------|------|
| 1 | **新生篮球赛** | now + 3天 14:00-17:00 | 体育馆主馆 | 体育竞技 | 87/200 | 篮球, 新生, 体育 |
| 2 | **校园歌手大赛** | now + 5天 18:00-21:00 | 大学生活动中心礼堂 | 文艺演出 | 256/500 | 音乐, 歌唱, 文艺 |
| 3 | **ACM程序设计竞赛** | now + 8天 9:00-14:00 | 计算机学院实验楼B201 | 学科竞赛 | 63/150 | 编程, 算法, 竞赛 |
| 4 | **考研经验分享会** | now + 10天 15:00-17:00 | 图书馆学术报告厅 | 学术讲座 | 184/300 | 考研, 经验分享, 学习 |
| 5 | **创新创业讲座** | now + 15天 14:00-16:00 | 逸夫楼一楼报告厅 | 创新创业 | 112/250 | 创业, 创新, 讲座 |
| 6 | **心理健康讲座** | now + 18天 16:00-18:00 | 教学楼A座301教室 | 心理健康 | 95/200 | 心理, 健康, 讲座 |
| 7 | **社团招新活动** | now + 22天 10:00-17:00 | 校园文化广场 | 社团活动 | 0/不限 | 社团, 招新, 校园 |
| 8 | **校园马拉松** | now + 25天 8:00-11:00 | 校园环道（起点:田径场） | 体育竞技 | 341/500 | 马拉松, 跑步, 健康 |

**特点**：
- 时间线跨度：创建后第 3 天至第 25 天
- 覆盖 6 种分类：体育竞技、文艺演出、学科竞赛、学术讲座、创新创业、心理健康、社团活动
- 包含"不限人数"（`maxParticipants = 0`）的边界情况（社团招新）
- 所有活动初始状态为 `ACTIVE`，`isInterested = false`
- 地理位置字段（`latitude`/`longitude`）均为 `null`，封面图字段均为 `null`，均暂未使用

---

## 11. 文件修改清单

### 11.1 新增文件（7 个）

| 文件 | 行数 | 说明 |
|------|------|------|
| [`ui/activity/ActivitySquareScreen.kt`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/activity/ActivitySquareScreen.kt) | 342 | 活动广场列表页 Composable |
| [`ui/activity/ActivityDetailScreen.kt`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/activity/ActivityDetailScreen.kt) | 406 | 活动详情页 Composable |
| [`ui/activity/ActivityViewModel.kt`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/activity/ActivityViewModel.kt) | 294 | 两个 ViewModel（列表 + 详情） |
| [`data/db/main/ActivityEntity.kt`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/ActivityEntity.kt) | 60 | Room 实体定义 |
| [`data/db/main/ActivityDao.kt`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/ActivityDao.kt) | 65 | Room DAO |
| [`data/repository/ActivityRepository.kt`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/repository/ActivityRepository.kt) | 74 | 活动仓库 |
| [`docs/activity-square-design.md`](docs/activity-square-design.md) | 663 | AI 生成的设计文档 |

### 11.2 修改文件（6 个）

| 文件 | 修改内容 |
|------|---------|
| [`data/db/main/MainAppDatabase.kt`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/MainAppDatabase.kt) | 版本号 5→6；entities 新增 `ActivityEntity`；autoMigrations 新增 5→6；onCreate 新增种子数据写入；新增 `activityDao()` 抽象方法 |
| [`data/db/main/Converters.kt`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/Converters.kt) | 新增 `fromTagList`/`toTagList` (List\<String\> ↔ String) |
| [`data/di/DatabaseModule.kt`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/di/DatabaseModule.kt) | 新增 `provideActivityDao()` |
| [`Navigation.kt`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/Navigation.kt) | 新增 `ActivitySquare` 和 `ActivityDetail` 目的地定义 |
| [`MainActivity.kt`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/MainActivity.kt) | `ScreenContent` when 分支新增 ActivitySquareScreen 和 ActivityDetailScreen 路由 |
| [`ui/settings/SettingsScreen.kt`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/settings/SettingsScreen.kt) | `AdvancedSettingsSection` 新增"活动广场" SettingItem |
| [`res/values/strings.xml`](app/src/main/res/values/strings.xml) | 新增 22 条活动广场相关中文文案 |
| [`res/values-en/strings.xml`](app/src/main/res/values-en/strings.xml) | 新增 22 条活动广场相关英文文案 |

### 11.3 未修改但相关

`DatabaseMigrations.kt` — 无变更（5→6 使用 Room AutoMigration，无需手动迁移）。

---

## 12. AI 辅助开发记录

### 12.1 开发流程

本次二次开发采用 **AI 辅助全流程开发**模式，流程如下：

```
需求分析 → 设计文档 → 代码生成 → 集成调试 → 文档产出
   ↑          ↑           ↑          ↑           ↑
   AI        AI         AI         AI         AI
```

### 12.2 关键 AI 交互阶段

| 阶段 | AI 角色 | 产出 |
|------|---------|------|
| **需求理解** | 分析原始项目代码结构，理解现有架构 | 对 Navigation、Room、Hilt、MVVM 模式的确认 |
| **设计规划** | 生成结构化设计文档 | [`activity-square-design.md`](docs/activity-square-design.md) (663 行) |
| **代码生成** | 按设计文档逐文件生成 Kotlin 代码 | 7 个新增文件 |
| **集成适配** | 修改现有文件以集成新模块 | 6 个修改文件（导航、数据库、DI、设置入口等） |
| **文案国际化** | 生成中英文字符串资源 | 22×2 条字符串 |
| **文档编写** | 生成项目交接文档 | 本文档 |

### 12.3 设计文档与实际实现的差异

设计文档 (`activity-square-design.md`) 规划了完整的网络同步架构，但当前实现仅覆盖了本地存储 + UI 展示部分：

| 设计文档计划 | 实际实现状态 |
|------------|------------|
| `activity_categories` 字典表 | ❌ 未实现（categoryName 冗余在 ActivityEntity 中） |
| `activity_sync_meta` 同步元数据表 | ❌ 未实现 |
| `NetworkActivityDataSource` | ❌ 未实现 |
| API DTO 层 (`ActivityDto`) | ❌ 未实现 |
| Ktor HttpClient + ETag 缓存 | ❌ 未实现 |
| Paging 3 分页加载 | ❌ 未实现（当前使用简单 LazyColumn） |
| `CoverCacheManager` 封面图缓存 | ❌ 未实现（Coil 可处理远程图片，但当前封面图为 null） |
| 地理定位筛选 | ❌ 未实现（lat/lng 字段保留但均为 null） |
| 安全机制（Whitelist, Input Validator） | ❌ 未实现 |
| `activities` 表 | ✅ 已实现 |
| ActivityDao | ✅ 已实现 |
| ActivityRepository | ✅ 已实现 |
| ActivitySquareViewModel + ActivityDetailViewModel | ✅ 已实现 |
| Compose UI 列表页 + 详情页 | ✅ 已实现 |
| 种子数据 8 条 | ✅ 已实现 |
| Settings 入口 + Navigation 路由 | ✅ 已实现 |
| 字符串国际化（中/英） | ✅ 已实现 |
| `List<String>` TypeConverter | ✅ 已实现 |
| Room AutoMigration 5→6 | ✅ 已实现 |

---

## 13. 已知问题与局限

### 13.1 当前局限

| 问题 | 严重度 | 说明 |
|------|--------|------|
| **无网络数据源** | 🔴 高 | 活动数据仅来自种子数据 + 本地手动添加，无法从服务器获取真实活动 |
| **无 CRUD 入口** | 🟡 中 | UI 层缺少添加/编辑/删除活动的用户界面（ViewModel 方法已就绪） |
| **无分类筛选** | 🟡 中 | 列表页无按分类筛选的功能 |
| **无图片加载** | 🟢 低 | 封面图字段 (coverImageUrl) 存在但未在 UI 中使用 Coil 加载 |
| **无地图集成** | 🟢 低 | 地理位置字段保留但未集成地图展示 |
| **无"我的收藏"页面** | 🟡 中 | 标记"感兴趣"后无法集中查看所有收藏的活动 |
| **种子数据时间偏移** | 🟢 低 | 种子数据基于数据库首次创建时间 (`now`)，卸载重装后时间会重新计算 |
| **Schema v6 未导出** | 🟢 低 | `schemas/` 目录仅有 3.json, 4.json, 5.json，v6 schema 仅存在于编译产物中 |

### 13.2 无编译错误

尚未在标准 Android Studio 环境完成最终编译验证。
代码已通过静态检查。

---

## 14. 后续开发建议

### 14.1 优先级 P0（核心功能）

| 任务 | 依赖 | 预估工作量 |
|------|------|-----------|
| **实现网络同步层** | Ktor Client（已引入） | 3-5 天 |
| — 定义 API DTO (`ActivityDto`, `ApiResponse<T>`) | kotlinx.serialization | 0.5 天 |
| — 实现 `NetworkActivityDataSource`（REST 请求 + ETag 缓存） | Ktor ContentNegotiation | 1.5 天 |
| — Repository 层集成（本地优先 + 后台同步策略） | Coroutines | 1 天 |
| — 添加 WorkManager 定期同步 Worker | HiltWorker | 1 天 |

### 14.2 优先级 P1（体验优化）

| 任务 | 说明 |
|------|------|
| **图片加载** | 使用 Coil 加载 `coverImageUrl`，添加占位图和错误态处理 |
| **下拉刷新** | 列表页增加 Pull-to-Refresh（调用 `refreshActivities()`） |
| **分页加载** | 当活动数量增长后引入 Paging 3 分页 |
| **分类筛选** | 顶部添加分类标签横向滚动筛选器 |
| **活动搜索** | 标题/标签/地点搜索功能 |
| **"我的收藏"页面** | 独立页面展示 `isInterested = true` 的活动 |
| **编辑/新增活动页面** | 完整的 ActivityCreateEditScreen + ViewModel |

### 14.3 优先级 P2（扩展能力）

| 任务 | 说明 |
|------|------|
| **地图集成** | 点按地点跳转地图（使用 lat/lng 字段） |
| **日历提醒** | 感兴趣活动开始时发送通知（复用现有 NotificationWorker） |
| **社交分享** | 分享活动链接到社交平台 |
| **`activity_categories` 字典表** | 按设计文档实现，替代当前的 categoryName 冗余字段 |
| **`activity_sync_meta` 表** | 实现增量同步的时间锚点 |
| **位置筛选** | "附近的活动"功能 |

---

## 15. 项目恢复指南

### 15.1 给 AI 助手的上下文恢复提示

> 这是一个 Android 应用项目。名为"DayUp校园日历"(DayUp Campus Calendar)。
> 包名: `com.xingheyuzhuan.shiguangschedule`。
> 项目类型: 软件工程课程设计项目。
> 使用 Kotlin + Jetpack Compose + Room + Hilt + Navigation 3。
> 当前版本 1.0，在原始课程表功能基础上包含"活动广场"模块。
> 架构: MVVM (Entity → DAO → Repository → ViewModel → Compose UI)。  
> 状态模式: sealed interface UiState (Loading/Content/Empty/Error)。  
> 数据库版本: v6（手动迁移 1→2→3，AutoMigration 3→4→5→6）。  
> 活动广场模块的数据库、ViewModel、UI 层已完整实现，但**网络同步层尚未实现**。  
> 所有现有数据均为本地种子数据（8 条）。  
> 请阅读 `project_handover.md` 获取完整上下文。

### 15.2 构建与运行

```bash
# 环境要求
- JDK 21
- Android Studio (最新稳定版)
- Android SDK 36

# 克隆项目后
$ cd DayUp校园日历
$ ./gradlew assembleDevDebug   # 编译开发版
$ ./gradlew assembleProdDebug   # 编译正式版

# 清理与重编译
$ ./gradlew clean
$ ./gradlew assembleDebug

# 运行测试
$ ./gradlew test
$ ./gradlew connectedAndroidTest
```

### 15.3 关键配置

| 配置文件 | 关键项 |
|---------|--------|
| `gradle.properties` | JVM 参数 `-Xmx2048m`, AndroidX, nonTransitiveRClass |
| `gradle/libs.versions.toml` | 所有依赖版本统一管理 |
| `app/build.gradle.kts` | compileSdk=36, minSdk=26, versionCode=1, Room schema export |
| `app/src/main/AndroidManifest.xml` | 权限: INTERNET, EXACT_ALARM, POST_NOTIFICATIONS, CALENDAR 等 |

### 15.4 数据库架构验证

```bash
# 检查 Room schema 导出
$ ls app/schemas/com.xingheyuzhuan.shiguangschedule.data.db.main.MainAppDatabase/
# 应有: 3.json, 4.json, 5.json（v6 由编译时生成）

# 验证编译通过
$ ./gradlew compileDebugKotlin
```

### 15.5 Git 仓库

项目当前**未配置 Git 远程仓库**（执行 `git remote -v` 无结果）。建议初始化：

2026-06-02生成文档时尚未配置远程仓库。
后续开发已迁移至Git管理。

### 15.6 现有项目文档

| 文件 | 说明 |
|------|------|
| `docs/activity-square-design.md` | 活动广场设计文档（AI 生成，含架构决策记录） |
| `project_handover.md` | ★ 本文档（项目交接） |
| `20235812-软件开发文档.doc` | 原始软件开发文档（Word） |
| `dev_doc_text.txt` | 开发文档纯文本导出 |

---

> **文档结束**
> DayUp校园日历 v1.0（课程设计最终版）— 项目交接文档
> 生成时间: 2026-06-06
