package com.xingheyuzhuan.shiguangschedule.data.db.main

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.AutoMigrationSpec
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Database(
    entities = [
        CourseTable::class,
        Course::class,
        CourseWeek::class,
        TimeSlot::class,
        CourseTableConfig::class,
        ActivityEntity::class
    ],
    version = 6,
    autoMigrations = [
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5, spec = MainAppDatabase.RemoveAppSettingsSpec::class),
        AutoMigration(from = 5, to = 6)
    ],
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class MainAppDatabase : RoomDatabase() {

    @androidx.room.DeleteTable(tableName = "app_settings")
    class RemoveAppSettingsSpec : AutoMigrationSpec

    abstract fun courseTableDao(): CourseTableDao
    abstract fun courseDao(): CourseDao
    abstract fun courseWeekDao(): CourseWeekDao
    abstract fun timeSlotDao(): TimeSlotDao
    abstract fun courseTableConfigDao(): CourseTableConfigDao
    abstract fun activityDao(): ActivityDao

    companion object {
        @Volatile
        private var INSTANCE: MainAppDatabase? = null

        private val _isInitialized = MutableStateFlow(false)
        val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

        fun getDatabase(context: Context): MainAppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MainAppDatabase::class.java,
                    "main_app_database"
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.let { database ->
                                    // 1. 初始化默认课表物理数据
                                    val tableId = java.util.UUID.randomUUID().toString()
                                    val defaultCourseTable = CourseTable(
                                        id = tableId,
                                        name = "我的课表",
                                        createdAt = System.currentTimeMillis()
                                    )
                                    database.courseTableDao().insert(defaultCourseTable)

                                    // 2. 初始化该课表的物理配置模板
                                    val defaultConfig = CourseTableConfig(
                                        courseTableId = tableId,
                                        showWeekends = false,
                                        semesterTotalWeeks = 20,
                                        defaultClassDuration = 45,
                                        defaultBreakDuration = 10,
                                        firstDayOfWeek = 1
                                    )
                                    database.courseTableConfigDao().insertOrUpdate(defaultConfig)

                                    // 注意：不再向 AppSettings 表写入数据，偏好设置初始化交由 DataStore 处理

                                    // 3. 初始化默认时间段
                                    val defaultTimeSlots = listOf(
                                        TimeSlot(number = 1, startTime = "08:00", endTime = "08:45", courseTableId = tableId),
                                        TimeSlot(number = 2, startTime = "08:50", endTime = "09:35", courseTableId = tableId),
                                        TimeSlot(number = 3, startTime = "09:50", endTime = "10:35", courseTableId = tableId),
                                        TimeSlot(number = 4, startTime = "10:40", endTime = "11:25", courseTableId = tableId),
                                        TimeSlot(number = 5, startTime = "11:30", endTime = "12:15", courseTableId = tableId),
                                        TimeSlot(number = 6, startTime = "14:00", endTime = "14:45", courseTableId = tableId),
                                        TimeSlot(number = 7, startTime = "14:50", endTime = "15:35", courseTableId = tableId),
                                        TimeSlot(number = 8, startTime = "15:45", endTime = "16:30", courseTableId = tableId),
                                        TimeSlot(number = 9, startTime = "16:35", endTime = "17:20", courseTableId = tableId),
                                        TimeSlot(number = 10, startTime = "18:30", endTime = "19:15", courseTableId = tableId),
                                        TimeSlot(number = 11, startTime = "19:20", endTime = "20:05", courseTableId = tableId),
                                        TimeSlot(number = 12, startTime = "20:10", endTime = "20:55", courseTableId = tableId),
                                        TimeSlot(number = 13, startTime = "21:10", endTime = "21:55", courseTableId = tableId)
                                    )
                                    database.timeSlotDao().insertAll(defaultTimeSlots)

                                    // 4. 初始化活动广场种子数据（8条校园活动）
                                    val now = System.currentTimeMillis()
                                    val oneDay = 24 * 60 * 60 * 1000L
                                    // 活动时间分散在未来 3-30 天，每天安排不同时段
                                    val seedActivities = listOf(
                                        ActivityEntity(
                                            id = java.util.UUID.randomUUID().toString(),
                                            title = "新生篮球赛",
                                            coverImageUrl = null,
                                            coverImageLocalPath = null,
                                            startTime = now + 3 * oneDay + 14 * 60 * 60 * 1000L,
                                            endTime = now + 3 * oneDay + 17 * 60 * 60 * 1000L,
                                            location = "体育馆主馆",
                                            categoryId = "sports",
                                            categoryName = "体育竞技",
                                            maxParticipants = 200,
                                            currentParticipants = 87,
                                            latitude = null,
                                            longitude = null,
                                            tags = listOf("篮球", "新生", "体育"),
                                            description = "各学院新生组成的篮球队将在体育馆主馆展开激烈角逐，展现青春活力与团队精神。欢迎全校师生前来观赛助威！",
                                            organizerName = "校学生会体育部",
                                            status = "ACTIVE",
                                            isInterested = false,
                                            serverUpdatedAt = now,
                                            localCachedAt = now
                                        ),
                                        ActivityEntity(
                                            id = java.util.UUID.randomUUID().toString(),
                                            title = "校园歌手大赛",
                                            coverImageUrl = null,
                                            coverImageLocalPath = null,
                                            startTime = now + 5 * oneDay + 18 * 60 * 60 * 1000L,
                                            endTime = now + 5 * oneDay + 21 * 60 * 60 * 1000L,
                                            location = "大学生活动中心礼堂",
                                            categoryId = "arts",
                                            categoryName = "文艺演出",
                                            maxParticipants = 500,
                                            currentParticipants = 256,
                                            latitude = null,
                                            longitude = null,
                                            tags = listOf("音乐", "歌唱", "文艺"),
                                            description = "一年一度的校园歌手大赛重磅来袭！无论你是流行、民谣还是摇滚爱好者，这里都有属于你的舞台。决赛之夜，谁将摘得桂冠？",
                                            organizerName = "校团委文艺部",
                                            status = "ACTIVE",
                                            isInterested = false,
                                            serverUpdatedAt = now,
                                            localCachedAt = now
                                        ),
                                        ActivityEntity(
                                            id = java.util.UUID.randomUUID().toString(),
                                            title = "ACM程序设计竞赛",
                                            coverImageUrl = null,
                                            coverImageLocalPath = null,
                                            startTime = now + 8 * oneDay + 9 * 60 * 60 * 1000L,
                                            endTime = now + 8 * oneDay + 14 * 60 * 60 * 1000L,
                                            location = "计算机学院实验楼B201",
                                            categoryId = "academic",
                                            categoryName = "学科竞赛",
                                            maxParticipants = 150,
                                            currentParticipants = 63,
                                            latitude = null,
                                            longitude = null,
                                            tags = listOf("编程", "算法", "竞赛"),
                                            description = "面向全校编程爱好者的ACM校赛即将开赛。三人组队，限时解题，考验算法思维与团队协作能力。获奖队伍将代表学校参加省赛。",
                                            organizerName = "ACM集训队",
                                            status = "ACTIVE",
                                            isInterested = false,
                                            serverUpdatedAt = now,
                                            localCachedAt = now
                                        ),
                                        ActivityEntity(
                                            id = java.util.UUID.randomUUID().toString(),
                                            title = "考研经验分享会",
                                            coverImageUrl = null,
                                            coverImageLocalPath = null,
                                            startTime = now + 10 * oneDay + 15 * 60 * 60 * 1000L,
                                            endTime = now + 10 * oneDay + 17 * 60 * 60 * 1000L,
                                            location = "图书馆学术报告厅",
                                            categoryId = "academic",
                                            categoryName = "学术讲座",
                                            maxParticipants = 300,
                                            currentParticipants = 184,
                                            latitude = null,
                                            longitude = null,
                                            tags = listOf("考研", "经验分享", "学习"),
                                            description = "邀请今年成功上岸清华、北大、浙大等名校的学长学姐，分享备考规划、复习策略与心态调整经验，助力你的考研之路。",
                                            organizerName = "校学生会学习部",
                                            status = "ACTIVE",
                                            isInterested = false,
                                            serverUpdatedAt = now,
                                            localCachedAt = now
                                        ),
                                        ActivityEntity(
                                            id = java.util.UUID.randomUUID().toString(),
                                            title = "创新创业讲座",
                                            coverImageUrl = null,
                                            coverImageLocalPath = null,
                                            startTime = now + 15 * oneDay + 14 * 60 * 60 * 1000L,
                                            endTime = now + 15 * oneDay + 16 * 60 * 60 * 1000L,
                                            location = "逸夫楼一楼报告厅",
                                            categoryId = "career",
                                            categoryName = "创新创业",
                                            maxParticipants = 250,
                                            currentParticipants = 112,
                                            latitude = null,
                                            longitude = null,
                                            tags = listOf("创业", "创新", "讲座"),
                                            description = "特邀优秀创业校友回校分享创业经历与行业洞察，涵盖互联网+、人工智能等热门赛道，激发你的创新思维与创业热情。",
                                            organizerName = "创新创业学院",
                                            status = "ACTIVE",
                                            isInterested = false,
                                            serverUpdatedAt = now,
                                            localCachedAt = now
                                        ),
                                        ActivityEntity(
                                            id = java.util.UUID.randomUUID().toString(),
                                            title = "心理健康讲座",
                                            coverImageUrl = null,
                                            coverImageLocalPath = null,
                                            startTime = now + 18 * oneDay + 16 * 60 * 60 * 1000L,
                                            endTime = now + 18 * oneDay + 18 * 60 * 60 * 1000L,
                                            location = "教学楼A座301教室",
                                            categoryId = "wellness",
                                            categoryName = "心理健康",
                                            maxParticipants = 200,
                                            currentParticipants = 95,
                                            latitude = null,
                                            longitude = null,
                                            tags = listOf("心理", "健康", "讲座"),
                                            description = "主题为\"压力管理与自我关怀\"，由学校心理健康中心专业心理咨询师主讲，帮助同学们更好地应对学业与生活中的压力。",
                                            organizerName = "心理健康教育中心",
                                            status = "ACTIVE",
                                            isInterested = false,
                                            serverUpdatedAt = now,
                                            localCachedAt = now
                                        ),
                                        ActivityEntity(
                                            id = java.util.UUID.randomUUID().toString(),
                                            title = "社团招新活动",
                                            coverImageUrl = null,
                                            coverImageLocalPath = null,
                                            startTime = now + 22 * oneDay + 10 * 60 * 60 * 1000L,
                                            endTime = now + 22 * oneDay + 17 * 60 * 60 * 1000L,
                                            location = "校园文化广场",
                                            categoryId = "social",
                                            categoryName = "社团活动",
                                            maxParticipants = 0,
                                            currentParticipants = 0,
                                            latitude = null,
                                            longitude = null,
                                            tags = listOf("社团", "招新", "校园"),
                                            description = "全校近百个社团集中展示招新，涵盖学术科技、文化艺术、体育竞技、志愿服务等类别。找到志同道合的伙伴，开启精彩的社团生活！",
                                            organizerName = "校社团联合会",
                                            status = "ACTIVE",
                                            isInterested = false,
                                            serverUpdatedAt = now,
                                            localCachedAt = now
                                        ),
                                        ActivityEntity(
                                            id = java.util.UUID.randomUUID().toString(),
                                            title = "校园马拉松",
                                            coverImageUrl = null,
                                            coverImageLocalPath = null,
                                            startTime = now + 25 * oneDay + 8 * 60 * 60 * 1000L,
                                            endTime = now + 25 * oneDay + 11 * 60 * 60 * 1000L,
                                            location = "校园环道（起点：田径场）",
                                            categoryId = "sports",
                                            categoryName = "体育竞技",
                                            maxParticipants = 500,
                                            currentParticipants = 341,
                                            latitude = null,
                                            longitude = null,
                                            tags = listOf("马拉松", "跑步", "健康"),
                                            description = "环绕校园主干道的微型马拉松赛事，全程5公里。设有男子组、女子组和趣味亲子组，倡导健康生活方式，完赛即可获得纪念奖牌。",
                                            organizerName = "校体育运动委员会",
                                            status = "ACTIVE",
                                            isInterested = false,
                                            serverUpdatedAt = now,
                                            localCachedAt = now
                                        )
                                    )
                                    database.activityDao().insertAll(seedActivities)

                                    _isInitialized.value = true
                                    println("数据库初始化数据已完成写入")
                                }
                            }
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            _isInitialized.value = true
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}