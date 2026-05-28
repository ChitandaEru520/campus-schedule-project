package com.xingheyuzhuan.shiguangschedule.ui.activity

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.xingheyuzhuan.shiguangschedule.R
import com.xingheyuzhuan.shiguangschedule.data.db.main.ActivityEntity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 活动广场列表页。
 *
 * 严格参照 [com.xingheyuzhuan.shiguangschedule.ui.today.TodayScheduleScreen] 和
 * [com.xingheyuzhuan.shiguangschedule.ui.settings.contribution.ContributionScreen]
 * 的 Compose 页面风格。
 *
 * @param onBack 返回上一页回调
 * @param onActivityClick 点击活动项回调，传入活动 ID
 * @param viewModel 活动广场 ViewModel，默认通过 Hilt 注入
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivitySquareScreen(
    onBack: () -> Unit,
    onActivityClick: (String) -> Unit,
    viewModel: ActivitySquareViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.title_activity_square),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.a11y_back_to_previous)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors()
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (val state = uiState) {
                is ActivitySquareUiState.Loading -> {
                    LoadingStateView()
                }

                is ActivitySquareUiState.Empty -> {
                    EmptyStateView()
                }

                is ActivitySquareUiState.Error -> {
                    ErrorStateView(
                        message = state.message,
                        onRetry = { viewModel.refreshActivities() }
                    )
                }

                is ActivitySquareUiState.Content -> {
                    ActivityListContent(
                        activities = state.activities,
                        onActivityClick = onActivityClick,
                        onToggleInterest = { activityId ->
                            viewModel.toggleInterest(activityId)
                        }
                    )
                }
            }
        }
    }
}

/**
 * 活动列表内容（Content 状态）。
 */
@Composable
private fun ActivityListContent(
    activities: List<ActivityEntity>,
    onActivityClick: (String) -> Unit,
    onToggleInterest: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(activities, key = { it.id }) { activity ->
            ActivityItem(
                activity = activity,
                onActivityClick = { onActivityClick(activity.id) },
                onToggleInterest = { onToggleInterest(activity.id) }
            )
        }
    }
}

/**
 * 单个活动项卡片组件。
 *
 * 展示字段：
 * - [ActivityEntity.title] 活动标题
 * - [ActivityEntity.startTime] 开始时间（格式化为可读字符串）
 * - [ActivityEntity.location] 活动地点
 * - [ActivityEntity.isInterested] 是否已感兴趣（心形图标切换）
 */
@Composable
private fun ActivityItem(
    activity: ActivityEntity,
    onActivityClick: () -> Unit,
    onToggleInterest: () -> Unit
) {
    val formattedTime = remember(activity.startTime) {
        formatTimestamp(activity.startTime)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onActivityClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // 标题行
            Text(
                text = activity.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 时间行
            if (formattedTime.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Schedule,
                        contentDescription = stringResource(R.string.a11y_activity_time),
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 地点行
            if (activity.location.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = stringResource(R.string.a11y_activity_location),
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = activity.location,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 底行：分类 + 感兴趣按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 分类标签
                Text(
                    text = activity.categoryName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )

                // 感兴趣按钮
                IconButton(
                    onClick = onToggleInterest,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (activity.isInterested)
                            Icons.Filled.Favorite
                        else
                            Icons.Outlined.FavoriteBorder,
                        contentDescription = if (activity.isInterested)
                            stringResource(R.string.a11y_unmark_interest)
                        else
                            stringResource(R.string.a11y_mark_interest),
                        tint = if (activity.isInterested)
                            Color(0xFFE53935)
                        else
                            MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * 将 Unix 时间戳（毫秒）格式化为可读的日期时间字符串。
 * 格式示例："2026年6月2日 14:00"
 */
internal fun formatTimestamp(epochMillis: Long): String {
    return try {
        val instant = Instant.ofEpochMilli(epochMillis)
        val zoneId = ZoneId.systemDefault()
        val formatter = DateTimeFormatter
            .ofPattern("yyyy年M月d日 HH:mm", Locale.getDefault())
            .withZone(zoneId)
        formatter.format(instant)
    } catch (e: Exception) {
        ""
    }
}

/**
 * 加载中状态视图。
 * 参照 [ContributionScreen] 的 Loading 处理：居中 [CircularProgressIndicator]。
 */
@Composable
private fun LoadingStateView() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

/**
 * 空数据状态视图。
 * 参照 [com.xingheyuzhuan.shiguangschedule.ui.today.TodayScheduleScreen] 的 [EmptyStateView]。
 */
@Composable
private fun EmptyStateView() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(R.string.text_no_activities),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.outline
        )
    }
}

/**
 * 错误状态视图。
 * 参照 [com.xingheyuzhuan.shiguangschedule.ui.settings.contribution.ContributionScreen] 的 [ErrorMessage]。
 */
@Composable
private fun ErrorStateView(
    message: String,
    onRetry: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.text_loading_failed, message),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            androidx.compose.material3.Button(onClick = onRetry) {
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}
