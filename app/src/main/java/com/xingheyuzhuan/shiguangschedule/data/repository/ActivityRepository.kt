package com.xingheyuzhuan.shiguangschedule.data.repository

import com.xingheyuzhuan.shiguangschedule.data.db.main.ActivityDao
import com.xingheyuzhuan.shiguangschedule.data.db.main.ActivityEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 活动数据仓库，负责处理与活动相关的所有业务逻辑和数据操作。
 * 作为活动广场模块的唯一数据源仲裁者，当前版本仅委托本地 Room DAO。
 */
@Singleton
class ActivityRepository @Inject constructor(
    private val activityDao: ActivityDao
) {
    /**
     * 获取全部活动，按开始时间升序排列（即将开始的活动排前面）。
     * 返回 Flow，支持 UI 层实时观察数据变化。
     */
    fun getAllActivities(): Flow<List<ActivityEntity>> {
        return activityDao.getAllActivities()
    }

    /**
     * 根据 ID 获取单个活动详情。
     */
    suspend fun getActivityById(activityId: String): ActivityEntity? {
        return activityDao.getActivityById(activityId)
    }

    /**
     * 插入单个活动。若主键冲突则替换。
     */
    suspend fun insertActivity(activity: ActivityEntity) {
        activityDao.insert(activity)
    }

    /**
     * 批量插入活动。若主键冲突则替换。
     */
    suspend fun insertActivities(activities: List<ActivityEntity>) {
        activityDao.insertAll(activities)
    }

    /**
     * 删除一个或多个活动（直接传入实体对象）。
     */
    suspend fun deleteActivity(activity: ActivityEntity) {
        activityDao.delete(activity)
    }

    /**
     * 根据 ID 删除单个活动。
     */
    suspend fun deleteActivityById(activityId: String) {
        activityDao.deleteById(activityId)
    }

    /**
     * 更新现有活动。
     */
    suspend fun updateActivity(activity: ActivityEntity) {
        activityDao.update(activity)
    }

    /**
     * 切换活动的感兴趣/收藏状态。
     * 精确更新 isInterested 字段，不覆盖其他已有数据。
     */
    suspend fun updateActivityFavoriteStatus(activityId: String, isInterested: Boolean) {
        activityDao.updateActivityFavoriteStatus(activityId, isInterested)
    }
}
