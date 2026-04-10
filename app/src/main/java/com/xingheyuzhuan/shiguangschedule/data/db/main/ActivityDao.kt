package com.xingheyuzhuan.shiguangschedule.data.db.main

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Room 数据访问对象 (DAO)，用于操作活动 (ActivityEntity) 数据表。
 * 提供基本的 CRUD 操作：插入、更新、删除、查询全部、按 ID 查询。
 */
@Dao
interface ActivityDao {
    /**
     * 获取全部活动，按开始时间升序排列（即将开始的活动排前面）。
     */
    @Query("SELECT * FROM activities ORDER BY startTime ASC")
    fun getAllActivities(): Flow<List<ActivityEntity>>

    /**
     * 根据 ID 获取单个活动。
     */
    @Query("SELECT * FROM activities WHERE id = :activityId LIMIT 1")
    suspend fun getActivityById(activityId: String): ActivityEntity?

    /**
     * 插入单个活动。如果发生主键冲突，则替换旧数据。
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(activity: ActivityEntity)

    /**
     * 批量插入活动。如果发生主键冲突，则替换旧数据。
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(activities: List<ActivityEntity>)

    /**
     * 更新现有活动。
     */
    @Update
    suspend fun update(activity: ActivityEntity)

    /**
     * 删除一个或多个活动。
     */
    @Delete
    suspend fun delete(activity: ActivityEntity)

    /**
     * 根据 ID 删除单个活动。
     */
    @Query("DELETE FROM activities WHERE id = :activityId")
    suspend fun deleteById(activityId: String)

    /**
     * 根据活动 ID 精准更新感兴趣/收藏状态。
     * 使用 @Query 精确更新单个字段，避免 REPLACE 覆盖其他服务端字段。
     */
    @Query("UPDATE activities SET isInterested = :isInterested WHERE id = :activityId")
    suspend fun updateActivityFavoriteStatus(activityId: String, isInterested: Boolean)
}
