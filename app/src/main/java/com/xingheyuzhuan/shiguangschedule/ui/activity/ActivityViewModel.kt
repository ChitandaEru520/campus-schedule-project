package com.xingheyuzhuan.shiguangschedule.ui.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.xingheyuzhuan.shiguangschedule.data.db.main.ActivityEntity
import com.xingheyuzhuan.shiguangschedule.data.repository.ActivityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 活动广场列表页 UI 状态。
 * 严格参照项目现有 [ContributionUiState] 和 [TodayUiState] 的 sealed interface 模式。
 *
 * 状态分支：
 * - [Loading]：初次加载或刷新中
 * - [Content]：成功加载，携带活动列表
 * - [Empty]：数据源返回空列表（非错误场景）
 * - [Error]：加载或操作失败，携带错误描述
 */
sealed interface ActivitySquareUiState {
    /** 数据加载中（骨架屏或进度指示器） */
    data object Loading : ActivitySquareUiState

    /** 成功加载，activities 不为空 */
    data class Content(val activities: List<ActivityEntity>) : ActivitySquareUiState

    /** 数据库中无活动记录（空态插画） */
    data object Empty : ActivitySquareUiState

    /** 加载或操作异常 */
    data class Error(val message: String) : ActivitySquareUiState
}

/**
 * 活动详情页 UI 状态。
 * 参照 [TodayUiState] 的 sealed class 模式，增加 [NotFound] 分支。
 *
 * 状态分支：
 * - [Loading]：初次加载详情
 * - [Content]：成功加载，携带单个活动实体
 * - [Error]：加载或操作失败
 * - [NotFound]：指定 ID 的活动不存在（已删除或 ID 错误）
 */
sealed interface ActivityDetailUiState {
    /** 活动详情加载中 */
    data object Loading : ActivityDetailUiState

    /** 成功加载 */
    data class Content(val activity: ActivityEntity) : ActivityDetailUiState

    /** 加载或操作异常 */
    data class Error(val message: String) : ActivityDetailUiState

    /** 指定 ID 的活动不存在 */
    data object NotFound : ActivityDetailUiState
}

/**
 * 活动广场列表页 ViewModel。
 *
 * 负责加载活动列表、切换"感兴趣"状态、增删改活动。
 * 数据源 [ActivityRepository.getAllActivities] 返回 Room Flow，
 * 任何数据变更（插入/更新/删除）都会自动推送到 UI，无需手动刷新。
 *
 * 架构参照：
 * - [ContributionViewModel]：sealed interface + MutableStateFlow + init 加载
 * - [WeeklyScheduleViewModel]：Flow collect 持续订阅 Room 数据
 */
@HiltViewModel
class ActivitySquareViewModel @Inject constructor(
    private val activityRepository: ActivityRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ActivitySquareUiState>(ActivitySquareUiState.Loading)
    val uiState: StateFlow<ActivitySquareUiState> = _uiState.asStateFlow()

    init {
        loadActivities()
    }

    /**
     * 从 [ActivityRepository] 持续收集活动列表 Flow。
     * Room 数据变化时自动通知 UI 更新（例如调用 insert/update/delete 后）。
     *
     * 异常处理策略：参照 [ContributionViewModel] 的显式 try-catch 模式，
     * 捕获异常后将其转化为 [ActivitySquareUiState.Error] 状态。
     */
    private fun loadActivities() {
        viewModelScope.launch {
            _uiState.value = ActivitySquareUiState.Loading
            try {
                activityRepository.getAllActivities().collect { activities ->
                    _uiState.value = if (activities.isEmpty()) {
                        ActivitySquareUiState.Empty
                    } else {
                        ActivitySquareUiState.Content(activities = activities)
                    }
                }
            } catch (e: Exception) {
                _uiState.value = ActivitySquareUiState.Error(
                    message = "加载活动列表失败: ${e.localizedMessage ?: "未知错误"}"
                )
            }
        }
    }

    /**
     * 切换指定活动的"感兴趣"收藏状态。
     * Room Flow 自动通知列表 UI 更新，无需手动刷新。
     *
     * 异常处理：参照 [SettingsViewModel.onShowNonCurrentWeekChanged] 的
     * viewModelScope.launch + try-catch 模式。
     */
    fun toggleInterest(activityId: String) {
        viewModelScope.launch {
            try {
                val currentState = _uiState.value
                if (currentState is ActivitySquareUiState.Content) {
                    val activity = currentState.activities.find { it.id == activityId }
                        ?: return@launch
                    activityRepository.updateActivityFavoriteStatus(
                        activityId = activityId,
                        isInterested = !activity.isInterested
                    )
                }
            } catch (e: Exception) {
                _uiState.value = ActivitySquareUiState.Error(
                    message = "操作失败: ${e.localizedMessage ?: "未知错误"}"
                )
            }
        }
    }

    /**
     * 添加新活动到数据库。
     * 插入成功后 Room Flow 自动推送更新后的列表到 UI。
     */
    fun addActivity(activity: ActivityEntity) {
        viewModelScope.launch {
            try {
                activityRepository.insertActivity(activity)
            } catch (e: Exception) {
                _uiState.value = ActivitySquareUiState.Error(
                    message = "添加活动失败: ${e.localizedMessage ?: "未知错误"}"
                )
            }
        }
    }

    /**
     * 删除指定活动。
     * 删除成功后 Room Flow 自动推送更新后的列表到 UI。
     */
    fun deleteActivity(activity: ActivityEntity) {
        viewModelScope.launch {
            try {
                activityRepository.deleteActivity(activity)
            } catch (e: Exception) {
                _uiState.value = ActivitySquareUiState.Error(
                    message = "删除活动失败: ${e.localizedMessage ?: "未知错误"}"
                )
            }
        }
    }

    /**
     * 更新活动信息。
     * 更新成功后 Room Flow 自动推送修改后的列表到 UI。
     */
    fun updateActivity(activity: ActivityEntity) {
        viewModelScope.launch {
            try {
                activityRepository.updateActivity(activity)
            } catch (e: Exception) {
                _uiState.value = ActivitySquareUiState.Error(
                    message = "更新活动失败: ${e.localizedMessage ?: "未知错误"}"
                )
            }
        }
    }

    /**
     * 手动重新加载活动列表（下拉刷新等场景）。
     * 重新启动 Flow 收集协程，状态重置为 Loading。
     */
    fun refreshActivities() {
        loadActivities()
    }
}

/**
 * 活动详情页 ViewModel。
 *
 * 负责加载单个活动详情、切换"感兴趣"状态、更新及删除活动。
 * 使用一次性 suspend 读取 [ActivityRepository.getActivityById]（而非 Flow），
 * 每次操作后手动调用 [loadActivity] 重载以确保数据一致。
 *
 * 架构参照：
 * - [ContributionViewModel]：sealed interface + MutableStateFlow
 * - [NotificationSettingsViewModel]：viewModelScope.launch + try-catch + finally
 */
@HiltViewModel
class ActivityDetailViewModel @Inject constructor(
    private val activityRepository: ActivityRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ActivityDetailUiState>(ActivityDetailUiState.Loading)
    val uiState: StateFlow<ActivityDetailUiState> = _uiState.asStateFlow()

    /**
     * 加载指定 ID 的活动详情。
     *
     * @param activityId 活动唯一标识
     */
    fun loadActivity(activityId: String) {
        viewModelScope.launch {
            _uiState.value = ActivityDetailUiState.Loading
            try {
                val activity = activityRepository.getActivityById(activityId)
                _uiState.value = if (activity != null) {
                    ActivityDetailUiState.Content(activity = activity)
                } else {
                    ActivityDetailUiState.NotFound
                }
            } catch (e: Exception) {
                _uiState.value = ActivityDetailUiState.Error(
                    message = "加载活动详情失败: ${e.localizedMessage ?: "未知错误"}"
                )
            }
        }
    }

    /**
     * 切换指定活动的"感兴趣"收藏状态。
     * 操作成功后自动调用 [loadActivity] 重载详情以反映最新数据。
     */
    fun toggleInterest(activityId: String) {
        viewModelScope.launch {
            try {
                val currentState = _uiState.value
                if (currentState is ActivityDetailUiState.Content) {
                    val activity = currentState.activity
                    activityRepository.updateActivityFavoriteStatus(
                        activityId = activityId,
                        isInterested = !activity.isInterested
                    )
                    // 重载以获取更新后的实体
                    loadActivity(activityId)
                }
            } catch (e: Exception) {
                _uiState.value = ActivityDetailUiState.Error(
                    message = "操作失败: ${e.localizedMessage ?: "未知错误"}"
                )
            }
        }
    }

    /**
     * 更新活动信息。
     * 操作成功后自动调用 [loadActivity] 重载详情以反映最新数据。
     */
    fun updateActivity(activity: ActivityEntity) {
        viewModelScope.launch {
            try {
                activityRepository.updateActivity(activity)
                loadActivity(activity.id)
            } catch (e: Exception) {
                _uiState.value = ActivityDetailUiState.Error(
                    message = "更新活动失败: ${e.localizedMessage ?: "未知错误"}"
                )
            }
        }
    }

    /**
     * 根据 ID 删除活动。
     * 删除后不自动 navigate 返回，由 UI 层根据结果决定跳转。
     */
    fun deleteActivity(activityId: String) {
        viewModelScope.launch {
            try {
                activityRepository.deleteActivityById(activityId)
            } catch (e: Exception) {
                _uiState.value = ActivityDetailUiState.Error(
                    message = "删除活动失败: ${e.localizedMessage ?: "未知错误"}"
                )
            }
        }
    }
}
