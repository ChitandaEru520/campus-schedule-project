# 活动广场模块 — 结构化设计文档

> **设计原则**：严格遵循项目现有分层架构（Entity → Dao → Repository → ViewModel → Compose UI），坚持单向数据流、单一数据源原则，UI 层不持有任何业务逻辑。

---

## 1. 数据库设计

### 1.1 新增本地表

本模块需在主数据库 [`MainAppDatabase`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/MainAppDatabase.kt:18) 中新增以下 3 张表。

#### 表 1：`activities` — 活动主表

| 字段名 | 数据类型 | 约束 | 说明 |
|--------|----------|------|------|
| `id` | TEXT | PRIMARY KEY, NOT NULL | 服务端下发的活动唯一标识（UUID 或服务端 ID） |
| `title` | TEXT | NOT NULL | 活动标题 |
| `coverImageUrl` | TEXT | 可为空，DEFAULT NULL | 活动封面图远程 URL |
| `coverImageLocalPath` | TEXT | 可为空，DEFAULT NULL | 封面图本地缓存路径 |
| `startTime` | INTEGER | NOT NULL | 活动开始时间（Unix 时间戳，毫秒） |
| `endTime` | INTEGER | NOT NULL | 活动结束时间（Unix 时间戳，毫秒） |
| `location` | TEXT | NOT NULL, DEFAULT '' | 活动地点 |
| `categoryId` | TEXT | NOT NULL | 分类标识 |
| `categoryName` | TEXT | NOT NULL | 分类可读名称 |
| `maxParticipants` | INTEGER | NOT NULL, DEFAULT 0 | 报名人数上限（0 表示不限） |
| `currentParticipants` | INTEGER | NOT NULL, DEFAULT 0 | 当前报名人数 |
| `latitude` | REAL | 可为空，DEFAULT NULL | 纬度 |
| `longitude` | REAL | 可为空，DEFAULT NULL | 经度 |
| `tags` | TEXT | NOT NULL, DEFAULT '[]' | 标签列表（JSON 数组字符串，由 TypeConverter 转换） |
| `description` | TEXT | NOT NULL, DEFAULT '' | 活动详情/描述（富文本或纯文本） |
| `organizerName` | TEXT | 可为空，DEFAULT NULL | 主办方名称 |
| `status` | TEXT | NOT NULL | 服务端原始状态值（PENDING / ACTIVE / ENDED） |
| `isInterested` | INTEGER | NOT NULL, DEFAULT 0 | 本地"感兴趣"状态（0=未标记, 1=已标记） |
| `serverUpdatedAt` | INTEGER | NOT NULL | 服务端最后更新时间戳（毫秒），用于增量同步判断 |
| `localCachedAt` | INTEGER | NOT NULL | 本地缓存写入时间戳（毫秒），用于计算缓存新鲜度 |

**索引设计**：
- `PRIMARY KEY` 聚簇索引由 `id` 提供
- `INDEX idx_activities_status` ON (`status`) — 按状态筛选高频查询
- `INDEX idx_activities_categoryId` ON (`categoryId`) — 按分类筛选
- `INDEX idx_activities_startTime` ON (`startTime`) — 按开始时间排序（列表默认排序）
- `INDEX idx_activities_serverUpdatedAt` ON (`serverUpdatedAt`) — 增量同步时间锚点
- `INDEX idx_activities_localCachedAt` ON (`localCachedAt`) — 缓存过期清理

**无外键关联**：活动表与其他本地业务表（如 Course、CourseTable）无直接关联，是独立领域。

#### 表 2：`activity_categories` — 活动分类字典表

| 字段名 | 数据类型 | 约束 | 说明 |
|--------|----------|------|------|
| `id` | TEXT | PRIMARY KEY, NOT NULL | 分类唯一标识 |
| `name` | TEXT | NOT NULL | 分类可读名称 |
| `iconUrl` | TEXT | 可为空，DEFAULT NULL | 分类图标 URL |
| `sortOrder` | INTEGER | NOT NULL, DEFAULT 0 | 排序权重（越小越靠前） |

**索引设计**：
- `INDEX idx_activity_categories_sortOrder` ON (`sortOrder`)

此表为字典表，数据完全来自服务端，本地不做增删改。

#### 表 3：`activity_sync_meta` — 同步元数据表

| 字段名 | 数据类型 | 约束 | 说明 |
|--------|----------|------|------|
| `id` | INTEGER | PRIMARY KEY, NOT NULL, DEFAULT 1 | 单例行标识 |
| `lastPageFetched` | INTEGER | NOT NULL, DEFAULT 0 | 上次成功拉取的最后一页页码（用于分页续传） |
| `hasMorePages` | INTEGER | NOT NULL, DEFAULT 1 | 是否还有更多页（0=无, 1=有） |
| `lastSyncTimestamp` | INTEGER | NOT NULL, DEFAULT 0 | 上次成功全量/增量同步时间戳（毫秒） |
| `etag` | TEXT | 可为空，DEFAULT NULL | 服务端返回的 ETag，用于条件请求 |

**设计说明**：单例表（始终只有一行，id=1），记录全量分页拉取进度，避免重复拉取已完成的分页。`etag` 配合 HTTP 304 响应降低流量。

### 1.2 表间关系

```
activity_categories ──(无 FK, 通过 categoryId 逻辑关联)── activities
activity_sync_meta   ──(独立单例表，不关联其他表)
```

- `activities.categoryId` 与 `activity_categories.id` 形成逻辑引用，但**不设外键**，因为分类表可能延迟同步。
- 活动表与用户本地数据（课表等）完全解耦，属于独立领域模块。

### 1.3 数据迁移方案

- 数据库版本从 5 → 6
- 在 [`DatabaseMigrations.kt`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/DatabaseMigrations.kt:1) 中新增 `MIGRATION_5_6`，执行 3 张新表的 DDL 创建语句。
- 同步元数据表插入初始行 `(id=1, ...)`。
- 同时在 [`MainAppDatabase`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/MainAppDatabase.kt:18) 的 `@Database` 注解中将 `version` 升级为 6，`entities` 列表追加 `ActivityEntity::class, ActivityCategoryEntity::class, ActivitySyncMetaEntity::class`，补充对应的 `autoMigrations` 或手动迁移条目。

---

## 2. Entity 设计

### 2.1 ActivityEntity

```text
包路径：com.xingheyuzhuan.shiguangschedule.data.db.main

注解：
  @Entity(
      tableName = "activities",
      indices = [
          Index("status"),
          Index("categoryId"),
          Index("startTime"),
          Index("serverUpdatedAt"),
          Index("localCachedAt")
      ]
  )
  data class ActivityEntity(...)
```

**属性与注解映射**：

| 属性名 | Kotlin 类型 | 注解 | 说明 |
|--------|-------------|------|------|
| `id` | String | `@PrimaryKey` | 活动唯一标识 |
| `title` | String | `@ColumnInfo(name = "title")` | 活动标题 |
| `coverImageUrl` | String? | `@ColumnInfo(name = "coverImageUrl")` | 封面图 URL |
| `coverImageLocalPath` | String? | `@ColumnInfo(name = "coverImageLocalPath")` | 本地缓存路径 |
| `startTime` | Long | `@ColumnInfo(name = "startTime")` | 开始时间戳（毫秒） |
| `endTime` | Long | `@ColumnInfo(name = "endTime")` | 结束时间戳（毫秒） |
| `location` | String | `@ColumnInfo(name = "location")` | 活动地点 |
| `categoryId` | String | `@ColumnInfo(name = "categoryId")` | 分类 ID |
| `categoryName` | String | `@ColumnInfo(name = "categoryName")` | 分类名称（冗余字段，避免 JOIN） |
| `maxParticipants` | Int | `@ColumnInfo(name = "maxParticipants")` | 人数上限 |
| `currentParticipants` | Int | `@ColumnInfo(name = "currentParticipants")` | 当前报名人数 |
| `latitude` | Double? | `@ColumnInfo(name = "latitude")` | 纬度 |
| `longitude` | Double? | `@ColumnInfo(name = "longitude")` | 经度 |
| `tags` | List\<String\> | `@ColumnInfo(name = "tags")` | 标签列表（需在 Converters 中新增 `List<String>` ↔ `String` 转换器） |
| `description` | String | `@ColumnInfo(name = "description")` | 活动详情 |
| `organizerName` | String? | `@ColumnInfo(name = "organizerName")` | 主办方 |
| `status` | String | `@ColumnInfo(name = "status")` | 服务端原始状态 |
| `isInterested` | Boolean | `@ColumnInfo(name = "isInterested", defaultValue = "0")` | 感兴趣标记（0/1 映射为 Boolean） |
| `serverUpdatedAt` | Long | `@ColumnInfo(name = "serverUpdatedAt")` | 服务端更新时间 |
| `localCachedAt` | Long | `@ColumnInfo(name = "localCachedAt")` | 本地缓存时间 |

**Embedded 对象**：坐标信息 `latitude` / `longitude` 可封装为 `@Embedded` 内部类 `Location`（可选优化），但当前设计直接内联两个可空字段更简洁。

**关联实体**：不设 `@Relation`，因为活动是独立实体，与分类的逻辑关联通过 `categoryId` 在 Repository 层手动组合。

### 2.2 ActivityCategoryEntity

```text
@Entity(tableName = "activity_categories")
data class ActivityCategoryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "iconUrl") val iconUrl: String?,
    @ColumnInfo(name = "sortOrder") val sortOrder: Int = 0
)
```

### 2.3 ActivitySyncMetaEntity

```text
@Entity(tableName = "activity_sync_meta")
data class ActivitySyncMetaEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "lastPageFetched") val lastPageFetched: Int = 0,
    @ColumnInfo(name = "hasMorePages") val hasMorePages: Boolean = true,
    @ColumnInfo(name = "lastSyncTimestamp") val lastSyncTimestamp: Long = 0L,
    @ColumnInfo(name = "etag") val etag: String? = null
)
```

### 2.4 Converters 扩展

在 [`Converters.kt`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/Converters.kt:6) 中新增以下 `@TypeConverter` 方法：

- `fromTagList(list: List<String>?): String?` — 将 `List<String>` 序列化为 JSON 数组字符串
- `toTagList(json: String?): List<String>?` — 将 JSON 数组字符串反序列化为 `List<String>`

---

## 3. Dao 接口设计

### 3.1 ActivityDao

```text
包路径：com.xingheyuzhuan.shiguangschedule.data.db.main
接口名：ActivityDao
注解：@Dao
```

| 方法签名语义 | 功能描述 | 返回类型 | 参数说明 | 冲突策略与备注 |
|-------------|----------|----------|----------|----------------|
| `getActivitiesPaging(...)` | 分页查询活动列表（配合 Paging 3 使用），支持按状态/分类/关键词过滤，默认按 startTime ASC 排序 | `PagingSource<Int, ActivityEntity>` | `statusFilter: String?`（null=全部）、`categoryIdFilter: String?`、`keyword: String?` | 使用 Room 原生 PagingSource，SQL 中 `WHERE (:status IS NULL OR status = :status)` 等动态条件 |
| `getActivityById(id)` | 按主键获取单条活动 | `Flow<ActivityEntity?>` | `id: String` | 返回 Flow 以保证数据变更时 UI 自动更新 |
| `getInterestedActivities()` | 获取本地标记为"感兴趣"的活动列表 | `Flow<List<ActivityEntity>>` | 无 | `WHERE isInterested = 1 ORDER BY startTime DESC` |
| `upsertAll(activities)` | 批量插入或替换（用于全量同步覆盖） | `suspend fun` | `activities: List<ActivityEntity>` | `@Insert(onConflict = OnConflictStrategy.REPLACE)` |
| `upsert(activity)` | 单条插入或替换 | `suspend fun` | `activity: ActivityEntity` | `@Insert(onConflict = OnConflictStrategy.REPLACE)` |
| `updateInterestedStatus(id, isInterested)` | 仅更新指定活动的感兴趣状态 | `suspend fun` | `id: String, isInterested: Boolean` | 使用 `@Query("UPDATE activities SET isInterested = ... WHERE id = ...")` 精确更新，避免 REPLACE 覆盖服务端字段 |
| `deleteAllOlderThan(timestamp)` | 清理超过指定时间缓存的过期活动（缓存清理策略） | `suspend fun` | `timestamp: Long` | `@Query("DELETE FROM activities WHERE localCachedAt < :timestamp")` |
| `searchActivities(keyword)` | 按关键词搜索活动标题与描述 | `Flow<List<ActivityEntity>>` | `keyword: String` | `WHERE title LIKE '%' || :keyword || '%' OR description LIKE ...`，配合 PagingSource 版本也可支持 |

**排序规则**：默认主列表按 `startTime ASC`（即将开始排前）；搜索按 `startTime ASC`；感兴趣列表按 `startTime DESC`（最近开始排前）。

**事务需求**：
- `upsertAll` 配合后续同步元数据更新需在同一事务内完成（Repository 层通过 `@Transaction` 函数编排）。
- 清理过期缓存可在后台协程中静默执行，无需事务。

### 3.2 ActivityCategoryDao

| 方法签名语义 | 功能描述 | 返回类型 |
|-------------|----------|----------|
| `getAllCategories()` | 获取全部分类，按 sortOrder ASC 排序 | `Flow<List<ActivityCategoryEntity>>` |
| `upsertAll(categories)` | 批量覆盖写入（全量同步） | `suspend fun`（`REPLACE`） |
| `getCategoryById(id)` | 按 ID 获取单个分类 | `suspend fun` 返回 `ActivityCategoryEntity?` |

### 3.3 ActivitySyncMetaDao

| 方法签名语义 | 功能描述 | 返回类型 |
|-------------|----------|----------|
| `getSyncMeta()` | 获取唯一的同步元数据行 | `Flow<ActivitySyncMetaEntity?>` |
| `getSyncMetaOnce()` | 一次性读取（用于同步逻辑内部判断） | `suspend fun` 返回 `ActivitySyncMetaEntity?` |
| `upsertSyncMeta(meta)` | 插入或更新元数据 | `suspend fun`（`REPLACE`） |

---

## 4. Repository 设计

### 4.1 ActivityRepository

```text
包路径：com.xingheyuzhuan.shiguangschedule.data.repository
注解：@Singleton, class ActivityRepository @Inject constructor(...)
依赖注入：ActivityDao, ActivityCategoryDao, ActivitySyncMetaDao, 以及网络层抽象 ActivityApiService
```

#### 4.1.1 核心职责

ActivityRepository 是活动广场模块的**唯一数据源仲裁者**，负责编排本地数据库（Room）与远程 API 之间的数据同步。

#### 4.1.2 网络同步策略

```
                    ┌──────────────────────────────┐
                    │       ActivityRepository      │
                    │                              │
  ViewModel  ◄──────┤  getActivityList(...)         │
                    │  getActivityDetail(id)        │
                    │  toggleInterest(id)           │
                    │                              │
                    │  ┌──────────┐  ┌───────────┐  │
                    │  │ Dao 读取  │  │ API 拉取  │  │
                    │  │ (本地)   │  │ (远程)    │  │
                    │  └────┬─────┘  └─────┬─────┘  │
                    │       │              │         │
                    │       ▼              ▼         │
                    │  Room Database    Ktor/OkHttp  │
                    └──────────────────────────────┘
```

**数据获取流程（列表）**：

1. ViewModel 调用 `getActivityListFlow(status, categoryId, keyword)`。
2. Repository 立即返回 `ActivityDao.getActivitiesPaging()` 的 `PagingSource`（或 Flow），UI 先展示本地缓存。
3. 同时触发后台同步协程：
   - 读取 `ActivitySyncMetaDao.getSyncMetaOnce()`。
   - 若 `lastSyncTimestamp == 0`（无缓存），执行**全量首屏拉取**：从第 1 页开始分页拉取，直到 `hasMorePages == false`，每拉完一页立即 `ActivityDao.upsertAll(pageData)` 写入并更新 `ActivitySyncMetaDao` 的 `lastPageFetched` 和 `lastSyncTimestamp`。
   - 若已有缓存但 `now - lastSyncTimestamp > CACHE_TTL`（超过缓存有效期），执行**增量/条件拉取**：将 `etag` 放入 HTTP 请求头 `If-None-Match`，若服务端返回 304 则跳过更新仅刷新 `lastSyncTimestamp`；若返回 200 则覆盖本地数据。
   - 若缓存未过期（`now - lastSyncTimestamp <= CACHE_TTL`），**仅从本地读取**，不发起网络请求。
4. 全量同步完成后，触发过期缓存清理（删除 `localCachedAt < now - MAX_CACHE_AGE` 的记录）。

**缓存有效期常量**：
| 常量名 | 建议值 | 说明 |
|--------|--------|------|
| `CACHE_TTL` | 5 分钟 | 列表数据视为"新鲜"的时长，此时间内不发起网络请求 |
| `MAX_CACHE_AGE` | 7 天 | 本地缓存最大保留时间，超期活动将被清理 |
| `PAGE_SIZE` | 20 | 每页活动数量 |

**数据获取流程（详情）**：
1. 调用 `getActivityDetailFlow(id)`，直接返回 `ActivityDao.getActivityById(id)` 的 Flow。
2. 同时后台异步拉取最新详情（GET `/api/activities/{id}`），拉取成功后 `ActivityDao.upsert(updatedEntity)`，Flow 自动通知 UI 更新。

**"感兴趣"状态切换**：
1. 调用 `toggleInterest(id)`。
2. 先本地**乐观更新**：`ActivityDao.updateInterestedStatus(id, !currentStatus)`，UI 即时响应。
3. 后台异步发送 POST/DELETE `/api/activities/{id}/interest` 到服务端。
4. 若服务端返回错误，回滚本地状态并在 UI 层以 Snackbar 提示失败。
5. 若操作期间用户离线，仅更新本地状态，待网络恢复后按合并策略同步（以本地为准）。

#### 4.1.3 错误与异常处理

| 场景 | 处理策略 |
|------|----------|
| 网络不可达 | 静默失败，仅展示本地缓存数据；若本地无缓存则 UI 显示 EmptyState |
| API 返回 4xx | 记录日志，不破坏已有本地数据；如果是 404 则标记活动可能已下架 |
| API 返回 5xx | 记录日志，保留本地数据，等待下次同步重试 |
| 数据库写入失败 | 捕获异常并通过回调或事件通知 ViewModel |
| JSON 解析失败 | 跳过损坏数据条目，记录异常日志，继续处理其余条目 |

#### 4.1.4 数据转换（DTO → Entity）

假设远程 API 返回的 JSON DTO 字段与 Entity 不完全一致，需要在 Repository 内进行映射转换。映射逻辑封装为私有扩展函数：

```text
fun ActivityDto.toEntity(): ActivityEntity = ActivityEntity(
    id = this.id,
    title = this.title,
    coverImageUrl = this.cover,
    coverImageLocalPath = null,        // 图片下载后由 Coil 或其他缓存层填充
    startTime = parseIsoToEpochMillis(this.startTimeIso),  // ISO 8601 → 毫秒时间戳
    endTime = parseIsoToEpochMillis(this.endTimeIso),
    location = this.location ?: "",
    categoryId = this.category.id,
    categoryName = this.category.name,
    maxParticipants = this.maxParticipants,
    currentParticipants = this.currentParticipants,
    latitude = this.lat,
    longitude = this.lng,
    tags = this.tags ?: emptyList(),
    description = this.description ?: "",
    organizerName = this.organizer?.name,
    status = this.status,
    isInterested = false,              // 新拉取的活动默认未标记
    serverUpdatedAt = parseIsoToEpochMillis(this.updatedAt),
    localCachedAt = System.currentTimeMillis()
)
```

#### 4.1.5 提供给 ViewModel 的抽象方法签名语义

| 方法签名 | 语义说明 |
|----------|----------|
| `fun getActivityPagingSource(status: String?, categoryId: String?, keyword: String?): PagingSource<Int, ActivityEntity>` | 返回 Room PagingSource，供 Pager 创建 Flow\<PagingData\<ActivityUiModel\>\> |
| `fun getActivityDetailFlow(id: String): Flow<ActivityEntity?>` | 返回指定活动详情的 Flow |
| `suspend fun refreshActivities()` | 强制拉取最新列表数据（下拉刷新触发） |
| `suspend fun toggleInterest(id: String): Result<Boolean>` | 切换感兴趣状态，返回操作结果 |
| `fun getInterestedActivitiesFlow(): Flow<List<ActivityEntity>>` | 返回感兴趣活动列表 |
| `fun getCategoriesFlow(): Flow<List<ActivityCategoryEntity>>` | 返回分类列表 Flow |
| `suspend fun preloadCoverImage(url: String)` | 预加载封面图到本地缓存（非阻塞） |

---

## 5. 页面设计

### 5.1 活动列表页（ActivitySquareScreen）

#### 5.1.1 整体组件树

```
Scaffold
├── TopAppBar（Sticky）
│   ├── 标题："活动广场"
│   └── 搜索图标按钮（点击展开搜索栏或导航到搜索页）
├── FilterBar（可横向滚动 Chip 行）
│   ├── Chip: "全部状态 ▼"（下拉菜单选择：全部 / 即将开始 / 进行中 / 已结束）
│   ├── Chip: "全部分类 ▼"（下拉菜单选择分类）
│   └── 已选筛选 Chip 高亮，可点击取消
├── ContentArea
│   └── when(state) {
│       Loading   → ShimmerLoadingList（骨架屏占位）
│       Empty     → EmptyStateView（插画 + "暂无活动，敬请期待" + 刷新按钮）
│       Error     → ErrorStateView（图标 + 错误信息 + 重试按钮）
│       Content   → SwipeRefreshLayout
│                    └── LazyColumn
│                         └── items: ActivityCard × N
│                              └── Footer: "— 已加载全部活动 —" 或 上拉加载更多指示器
│       }
└── BottomNavigationBar（复用现有底部三 Tab：今日/课表/设置）
```

#### 5.1.2 状态定义（UiState）

参照现有 [`TodayUiState`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/today/TodayScheduleViewModel.kt:123) 风格：

```text
sealed class ActivitySquareUiState {
    data object Loading : ActivitySquareUiState()
    data class Content(
        val activities: LazyPagingItems<ActivityUiModel>,  // 来自 Paging 3
        val isRefreshing: Boolean,                         // 下拉刷新中
        val selectedStatusFilter: ActivityStatusFilter?,   // 当前状态筛选
        val selectedCategoryId: String?                     // 当前分类筛选
    ) : ActivitySquareUiState()
    data class Empty(val message: String) : ActivitySquareUiState()
    data class Error(val message: String, val retry: () -> Unit) : ActivitySquareUiState()
}

enum class ActivityStatusFilter { UPCOMING, ONGOING, ENDED }
```

#### 5.1.3 活动卡片（ActivityCard）Composable

每张卡片展示以下信息，按视觉层级从上到下：

| 视觉层级 | 信息字段 | 样式描述 |
|----------|----------|----------|
| 主视觉 | 封面图 `coverImageUrl` | `AsyncImage`（Coil），圆角矩形，16:9 或 4:3 裁剪，失败时显示占位图 |
| 核心信息 | 标题 `title` | 单行/双行，fontWeight=Bold，溢出省略 |
| 次行 | 起止时间 | `"12月20日 14:00 - 12月22日 18:00"` 格式化文本，带日历小图标 |
| 次行 | 地点 `location` | 带定位小图标，单行溢出省略 |
| 标签行 | `tags` | 水平排列的 Material `AssistChip`，最多展示前 3 个标签 |
| 底部行 | 报名人数 / 上限 | 带人物图标：`"已报名 128/200 人"`；不限时显示 `"已报名 128 人 / 不限"` |
| 底部行 | 距离 | 若 `latitude/longitude` 存在且权限允许，展示相对距离（如 "1.2km"） |
| 右上角 | 状态标签 | 小徽章：即将开始（蓝色）/ 进行中（绿色脉冲动画）/ 已结束（灰色） |
| 右下角 | "感兴趣"按钮 | `IconToggleButton`（心形），选中时填充红色，带动画过渡 |

**状态动态计算规则（不涉及 UI 逻辑本身，但影响视觉）**：
- 列表展示的每条活动由 ViewModel 在映射 `ActivityUiModel` 时根据 `当前系统时间` 与 `startTime` / `endTime` 比对动态计算 `displayStatus`，而非直接使用服务端 `status`。
- 规则：`now < startTime → UPCOMING`；`startTime <= now <= endTime → ONGOING`；`now > endTime → ENDED`。

#### 5.1.4 交互行为

| 交互 | 触发方式 | 行为 |
|------|----------|------|
| 进入详情 | 点击卡片 | 导航到活动详情页，带共享元素过渡动画（封面图） |
| 下拉刷新 | SwipeRefresh 手势 | 触发 `refreshActivities()`，顶部显示 Material 圆形刷新指示器 |
| 加载更多 | 滚动到 LazyColumn 底部 | Paging 3 自动触发加载下一页（`LazyPagingItems` 自动管理） |
| 状态筛选 | 点击"全部状态" Chip → 弹出下拉菜单 → 选择 | 更新 ViewModel 中的 filter，重新查询 |
| 分类筛选 | 点击"全部分类" Chip → 弹出下拉菜单 → 选择 | 更新 ViewModel 中的 filter，重新查询 |
| 感兴趣切换 | 点击卡片上心形按钮 | 乐观更新，触发动画（心形缩放弹性动画），Toast/Snackbar 提示 |
| 搜索 | 点击 TopAppBar 搜索图标 | 进入搜索模式：TopAppBar 变为搜索输入框，实时防抖（300ms）查询 |
| 分享 | 长按卡片 → 弹出上下文菜单 → 分享 | 调用系统 `ShareSheet`（Intent），分享活动标题+链接 |

#### 5.1.5 动画过渡

| 动画场景 | 描述 |
|----------|------|
| 卡片入场 | LazyColumn item 使用 `AnimatedVisibility` + `fadeIn` + `slideInVertically` 错峰入场 |
| 感兴趣按钮 | 点击时 `animateFloatAsState` 缩放变换（1.0 → 1.3 → 1.0），配合颜色渐变 |
| 筛选切换 | LazyColumn 使用 `animateContentSize()` 实现列表项平滑重排 |
| 状态标签 | "进行中"标签使用 `InfiniteTransition` 实现呼吸脉冲效果 |

---

### 5.2 活动详情页（ActivityDetailScreen）

#### 5.2.1 组件树

```
Scaffold
├── TopAppBar
│   ├── 返回导航图标（←）
│   ├── 标题：活动名称（滚动后渐入，collapsing 效果可选）
│   └── 右侧操作：分享图标按钮 + 溢出菜单（举报等）
├── Content（可垂直滚动 Column）
│   ├── Hero Image：封面图（全宽，最大高度 280dp）
│   ├── 状态标签 + 分类标签（悬浮/叠加在封面图底部）
│   ├── 标题（大字号，Bold）
│   ├── InfoRow：日历图标 + 格式化起止时间
│   ├── InfoRow：定位图标 + 地点（可点击跳转地图应用）
│   ├── InfoRow：人物图标 + 报名人数 / 上限
│   ├── InfoRow：距离图标 + 距离
│   ├── TagRow：水平排列 Chip
│   ├── Divider
│   ├── SectionTitle："活动详情"
│   ├── DescriptionText：富文本/纯文本描述（可折叠展开）
│   ├── Divider
│   ├── SectionTitle："主办方"
│   └── OrganizerInfo：主办方名称
└── BottomBar（固定在底部）
    └── Row
        ├── 感兴趣按钮：`FilledTonalButton` 或 `OutlinedButton`，心形图标 + "感兴趣" / "已感兴趣"
        └── 报名/参与按钮：`Button`（Filled），"立即报名" / "已报满"
```

#### 5.2.2 状态

```text
sealed class ActivityDetailUiState {
    data object Loading : ActivityDetailUiState()
    data class Content(
        val activity: ActivityUiModel,
        val isInterested: Boolean,
        val descriptionExpanded: Boolean
    ) : ActivityDetailUiState()
    data class Error(val message: String, val retry: () -> Unit) : ActivityDetailUiState()
    data object NotFound : ActivityDetailUiState()
}
```

#### 5.2.3 交互

| 交互 | 行为 |
|------|------|
| 返回 | 系统返回键 / TopAppBar 返回箭头，返回列表页 |
| 分享 | 点击分享按钮，调起系统分享面板 |
| 切换感兴趣 | 点击 BottomBar 感兴趣按钮，同列表页逻辑 |
| 展开描述 | 点击"展开全部"按钮，`animateContentSize()` 展开 |
| 地点点击 | 调起外部地图应用（Intent）导航 |
| 图片预览 | 点击封面图全屏预览（可选） |

---

### 5.3 搜索页（ActivitySearchScreen）

可独立为全屏搜索页，或在列表页中以内联模式集成。独立页面设计：

```
Scaffold
├── TopAppBar（搜索模式）
│   ├── 返回图标
│   ├── TextField（自动聚焦，hint="搜索活动..."）
│   └── 清除按钮（输入不为空时显示）
├── Content
│   ├── 搜索前：搜索历史（本地 DataStore 存储最近 10 条）+ 热门搜索标签
│   └── 搜索中/结果：
│       ├── Loading → 搜索指示器
│       ├── Empty  → "未找到相关活动"
│       ├── Error  → 错误 + 重试
│       └── Content → LazyColumn（复用 ActivityCard）
└── KeyboardAware 区域
```

---

## 6. 导航设计

### 6.1 导航图

基于项目现有的 Navigation 3 架构（[`Navigation.kt`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/Navigation.kt:1)），在 [`Destination`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/Navigation.kt:20) sealed interface 中新增以下路由：

```text
// === 活动广场模块路由 ===

// 活动列表页（作为一级导航 Tab 或二级入口，见 6.3 讨论）
@Serializable data object ActivitySquare : Destination

// 活动详情页（需要活动 ID 参数）
@Serializable
data class ActivityDetail(
    val activityId: String
) : Destination

// 活动搜索页（可选独立路由）
@Serializable data object ActivitySearch : Destination
```

### 6.2 路由参数与深层链接

| 路由 | 参数 | 深层链接格式 | 说明 |
|------|------|-------------|------|
| `ActivitySquare` | 无 | `shiguangschedule://activity` | 活动列表 |
| `ActivityDetail` | `activityId: String` | `shiguangschedule://activity/{activityId}` | 活动详情 |
| `ActivitySearch` | 可选 `initialQuery: String?` | `shiguangschedule://activity/search?q={query}` | 搜索页 |

**从通知或外部链接进入详情**：
1. 外部链接 `shiguangschedule://activity/{activityId}` 由 AndroidManifest 的 `<intent-filter>` 捕获。
2. `MainActivity` 解析 deep link，提取 `activityId`。
3. 调用 `navController.navigate(ActivityDetail(activityId))` 直达详情页。
4. 若应用首次启动且本地无该活动缓存，详情页 ViewModel 会触发 `Repository.getActivityDetailFlow(id)` 立即从网络拉取。

### 6.3 全局导航栏集成

**方案 A（推荐）**：活动广场作为**二级页面**，从底部"设置"Tab 中的菜单项或主页新增入口进入。

- 底部导航栏保持现有三 Tab（今日/课表/设置），不做修改。
- 在设置页中新增一行入口："活动广场"（带右箭头图标），点击导航到 `ActivitySquare`。
- 或者在 TodaySchedule 页面顶部新增 Banner 入口引流到活动广场。

**方案 B**：活动广场作为**一级 Tab**，加入现有底部三 Tab，成为第四个 Tab。

- 需修改 [`BottomNavigationBar`](app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/components/NavigationComponents.kt:30)，新增活动 Tab（图标建议 `Icons.Filled.Explore` / `Icons.Outlined.Explore`）。
- 同时修改 `Destination.isMainScreen` 判断逻辑。

> 建议优先采用方案 A，后续可根据用户反馈升级为方案 B。

### 6.4 转场动画

| 源页面 → 目标页面 | 动画方向 |
|-------------------|----------|
| 列表 → 详情 | 从右向左滑入 + 共享元素（封面图 `sharedElement`） |
| 详情 → 列表 | 从左向右滑出 + 共享元素返回 |
| 列表 → 搜索 | 从下向上滑入（搜索页为单独页面时） |
| 深层链接 → 详情 | 无过渡动画（直接显示）或 FadeIn |

### 6.5 导航元数据

`ActivitySquare` 若设为一级 Tab，需在 `ShiguangNavMetadata` 中标记 `IsMainScreenKey = true`；若为二级页面则不标记，使用默认滑动动画。

---

## 7. 需要新增和修改的文件列表

### 7.1 需要新建的文件

| # | 完整路径 | 文件用途 |
|---|----------|----------|
| 1 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/ActivityEntity.kt` | Room Entity：活动主表 `activities`，定义所有字段、索引与注解 |
| 2 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/ActivityCategoryEntity.kt` | Room Entity：分类字典表 `activity_categories` |
| 3 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/ActivitySyncMetaEntity.kt` | Room Entity：同步元数据表 `activity_sync_meta`（单例表） |
| 4 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/ActivityDao.kt` | Room DAO 接口：活动表的所有查询、插入、更新、删除操作 |
| 5 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/ActivityCategoryDao.kt` | Room DAO 接口：分类表的查询与同步写入 |
| 6 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/ActivitySyncMetaDao.kt` | Room DAO 接口：同步元数据的读写 |
| 7 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/remote/ActivityApiService.kt` | 网络层接口/实现：定义活动广场相关的远程 API 调用（Ktor HttpClient），包含列表拉取、详情获取、感兴趣状态同步等 |
| 8 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/remote/dto/ActivityDto.kt` | 远程 API 返回的 DTO 数据类（与 JSON 结构对应） |
| 9 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/repository/ActivityRepository.kt` | 仓库层：编排本地 DAO 与远程 API，实现缓存策略与数据转换 |
| 10 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/activity/ActivitySquareScreen.kt` | Compose UI：活动列表页面（含筛选栏、搜索入口、下拉刷新、分页加载） |
| 11 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/activity/ActivitySquareViewModel.kt` | ViewModel：活动列表页的状态管理、筛选状态、分页数据流 |
| 12 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/activity/ActivityDetailScreen.kt` | Compose UI：活动详情页面（含封面图、信息展示、感兴趣按钮） |
| 13 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/activity/ActivityDetailViewModel.kt` | ViewModel：活动详情页的状态管理、感兴趣状态同步 |
| 14 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/activity/ActivitySearchScreen.kt` | Compose UI：活动搜索页面（搜索框、搜索历史、搜索结果列表） |
| 15 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/activity/ActivitySearchViewModel.kt` | ViewModel：搜索页的状态管理与防抖搜索逻辑 |
| 16 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/activity/components/ActivityCard.kt` | Compose 组件：活动列表卡片（可复用，列表页与搜索页共享） |
| 17 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/activity/components/ActivityFilterBar.kt` | Compose 组件：筛选栏（状态 Chip + 分类 Chip + 下拉菜单） |
| 18 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/activity/components/ShimmerActivityCard.kt` | Compose 组件：骨架屏占位卡片（用于加载态） |
| 19 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/model/ActivityUiModel.kt` | UI 层数据模型：将 Entity 映射为 UI 展示所需的格式化字段（如格式化时间字符串、计算后的显示状态枚举） |

### 7.2 需要修改的现有文件

| # | 完整路径 | 修改目的 |
|---|----------|----------|
| 1 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/MainAppDatabase.kt` | （1）`version` 从 5 升级为 6；（2）`entities` 列表追加 `ActivityEntity::class, ActivityCategoryEntity::class, ActivitySyncMetaEntity::class`；（3）新增 3 个抽象 DAO 方法：`activityDao()`, `activityCategoryDao()`, `activitySyncMetaDao()`；（4）根据迁移方式选择添加 `autoMigrations` 条目或手动 migration 引用 |
| 2 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/DatabaseMigrations.kt` | 新增 `MIGRATION_5_6` 对象：创建 `activities`、`activity_categories`、`activity_sync_meta` 三张表 DDL，插入 `activity_sync_meta` 初始行；将新 Migration 加入 `ALL_MIGRATIONS` 数组 |
| 3 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/db/main/Converters.kt` | 新增 `List<String>` ↔ `String` 的 TypeConverter 方法，供 ActivityEntity 的 `tags` 字段使用 |
| 4 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/data/di/DatabaseModule.kt` | 新增 3 个 `@Provides` 方法：`provideActivityDao(db)`, `provideActivityCategoryDao(db)`, `provideActivitySyncMetaDao(db)` |
| 5 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/Navigation.kt` | 在 `Destination` sealed interface 中新增 `ActivitySquare`、`ActivityDetail(activityId)`、`ActivitySearch` 路由定义；更新 `isMainScreen` 判断逻辑（若活动广场为一级 Tab） |
| 6 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/MainActivity.kt` 或导航宿主 Composable | 在导航图中注册新增路由，配置 `composable(...)` 对应的 Screen，处理深层链接 intent |
| 7 | `app/src/main/java/com/xingheyuzhuan/shiguangschedule/ui/components/NavigationComponents.kt` | 若活动广场作为一级 Tab（方案 B），需在 `BottomNavigationBar` 中新增第 4 个 Tab 项；若为二级入口（方案 A），此文件可不变 |
| 8 | `app/src/main/res/values/strings.xml` | 新增活动广场模块所需的字符串资源（如标题、提示文案、筛选选项标签等） |
| 9 | `app/src/main/res/values-zh-rCN/strings.xml` | 同步新增中文字符串 |
| 10 | `app/src/main/res/values-en/strings.xml` | 同步新增英文字符串 |
| 11 | `app/src/main/AndroidManifest.xml` | 新增深层链接 `<intent-filter>`（`shiguangschedule://activity/...`），若需要 |

### 7.3 可选修改文件

| # | 完整路径 | 修改目的 |
|---|----------|----------|
| 1 | `gradle/libs.versions.toml` | 若使用 Paging 3 需要添加依赖声明（`androidx.paging:paging-runtime` 和 `androidx.paging:paging-compose`），当前项目可能尚未依赖 |
| 2 | `app/build.gradle.kts` | 补充 Paging 3 和 Coil Compose 的 `implementation` 依赖（Coil 已有，见 [build.gradle.kts:141](app/build.gradle.kts:141)） |

---

## 附录：架构总览图

```
┌─────────────────────────────────────────────────────────────────┐
│                        UI Layer (Compose)                       │
│                                                                 │
│  ActivitySquareScreen  ActivityDetailScreen  ActivitySearchScreen │
│         │                      │                     │           │
│         ▼                      ▼                     ▼           │
│  ActivitySquareVM      ActivityDetailVM      ActivitySearchVM   │
│         │                      │                     │           │
│         └──────────────────────┼─────────────────────┘           │
│                                │                                 │
├────────────────────────────────┼─────────────────────────────────┤
│                     Data Layer  │                                 │
│                                ▼                                 │
│                      ActivityRepository                          │
│                     (Single Source of Truth)                     │
│                    ┌──────────┴──────────┐                       │
│                    │                     │                       │
│              Room (Local)        Ktor (Remote)                    │
│              ┌──┴──┐             ┌──┴──┐                        │
│              │ Dao │             │ API │                         │
│              └─────┘             └─────┘                         │
│                                                                   │
│  数据流向：ViewModel ← Flow ← Repository ← Flow ← Dao ← Room     │
│  用户操作：ViewModel → suspend → Repository → Dao/API             │
└─────────────────────────────────────────────────────────────────┘
```

---

> **文档版本**：v1.0
> **设计日期**：2026-06-02
> **适用范围**：DayUp校园日历 v1.0（课程设计最终版）活动广场模块
