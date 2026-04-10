package com.xingheyuzhuan.shiguangschedule.data.db.main

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room 实体类，代表"活动"数据表。
 * 存储活动广场中每个活动的完整信息，包括基本属性、分类、时间、地点、
 * 报名状态、用户感兴趣标记及同步元数据。
 * 该实体为独立领域模块，不与课表等其他业务表建立外键关联。
 */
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
    @PrimaryKey
    val id: String, // 活动唯一标识符，由服务端下发（UUID 或服务端 ID）

    val title: String, // 活动标题，例如 "校园歌手大赛"

    val coverImageUrl: String? = null, // 活动封面图远程 URL，可为空
    val coverImageLocalPath: String? = null, // 封面图本地缓存路径，图片下载后由缓存层填充

    val startTime: Long, // 活动开始时间，Unix 时间戳（毫秒）
    val endTime: Long, // 活动结束时间，Unix 时间戳（毫秒）

    val location: String = "", // 活动地点，例如 "大学生活动中心"

    val categoryId: String, // 活动所属分类标识，逻辑关联 activity_categories 表
    val categoryName: String, // 分类可读名称（冗余字段，避免每次查询时 JOIN 分类表）

    val maxParticipants: Int = 0, // 报名人数上限，0 表示不限人数
    val currentParticipants: Int = 0, // 当前已报名人数

    val latitude: Double? = null, // 活动地点纬度坐标，可为空
    val longitude: Double? = null, // 活动地点经度坐标，可为空

    val tags: List<String> = emptyList(), // 活动标签列表，由 Converters 序列化为 JSON 数组字符串存储

    val description: String = "", // 活动详情/描述文本（富文本或纯文本）

    val organizerName: String? = null, // 主办方名称，可为空

    val status: String, // 服务端原始活动状态值（PENDING=待开始 / ACTIVE=进行中 / ENDED=已结束）

    @ColumnInfo(name = "isInterested", defaultValue = "0")
    val isInterested: Boolean = false, // 本地"感兴趣"标记（false=未标记, true=已标记），默认为未标记

    val serverUpdatedAt: Long, // 服务端最后更新时间戳（毫秒），用于增量同步时间锚点判断
    val localCachedAt: Long // 本地缓存写入时间戳（毫秒），用于计算缓存新鲜度与过期清理
)
