package com.xingheyuzhuan.shiguangschedule.ui.activity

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.xingheyuzhuan.shiguangschedule.R
import com.xingheyuzhuan.shiguangschedule.data.db.main.ActivityEntity

/**
 * 活动详情页。
 *
 * 严格参照 [ActivitySquareScreen] 和 [ContributionScreen] 的 Compose 页面风格，
 * 使用 [ActivityDetailViewModel] 管理 UI 状态。
 *
 * @param onBack 返回上一页回调
 * @param activityId 活动唯一标识符
 * @param viewModel 活动详情 ViewModel，默认通过 Hilt 注入
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityDetailScreen(
    onBack: () -> Unit,
    activityId: String,
    viewModel: ActivityDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // 首次加载或 activityId 变更时重新加载
    LaunchedEffect(activityId) {
        viewModel.loadActivity(activityId)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.title_activity_detail),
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
                is ActivityDetailUiState.Loading -> {
                    DetailLoadingView()
                }

                is ActivityDetailUiState.NotFound -> {
                    DetailNotFoundView()
                }

                is ActivityDetailUiState.Error -> {
                    DetailErrorView(
                        message = state.message,
                        onRetry = { viewModel.loadActivity(activityId) }
                    )
                }

                is ActivityDetailUiState.Content -> {
                    DetailContentView(
                        activity = state.activity,
                        onToggleInterest = {
                            viewModel.toggleInterest(activityId)
                        }
                    )
                }
            }
        }
    }
}

/**
 * 活动详情内容视图（Content 状态）。
 *
 * 展示字段：
 * - 标题、开始/结束时间、地点、主办方
 * - 分类标签、活动状态、报名人数
 * - 活动描述正文
 * - 感兴趣/收藏按钮
 */
@Composable
private fun DetailContentView(
    activity: ActivityEntity,
    onToggleInterest: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── 标题与收藏按钮 ──
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = activity.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onToggleInterest,
                        modifier = Modifier.size(40.dp)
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
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }

        // ── 基本信息卡片 ──
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 开始时间
                DetailInfoRow(
                    icon = Icons.Filled.Schedule,
                    contentDescription = stringResource(R.string.a11y_activity_time),
                    label = stringResource(R.string.label_activity_start_time),
                    value = formatTimestamp(activity.startTime)
                )

                // 结束时间
                DetailInfoRow(
                    icon = Icons.Filled.Schedule,
                    contentDescription = stringResource(R.string.a11y_activity_time),
                    label = stringResource(R.string.label_activity_end_time),
                    value = formatTimestamp(activity.endTime)
                )

                // 地点
                if (activity.location.isNotBlank()) {
                    DetailInfoRow(
                        icon = Icons.Filled.LocationOn,
                        contentDescription = stringResource(R.string.a11y_activity_location),
                        label = stringResource(R.string.a11y_activity_location),
                        value = activity.location
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // 活动状态
                DetailInfoRow(
                    label = stringResource(R.string.label_activity_status),
                    value = statusText(activity.status)
                )

                // 分类
                if (activity.categoryName.isNotBlank()) {
                    DetailInfoRow(
                        label = stringResource(R.string.label_activity_category),
                        value = activity.categoryName
                    )
                }

                // 主办方
                if (!activity.organizerName.isNullOrBlank()) {
                    DetailInfoRow(
                        label = stringResource(R.string.label_activity_organizer),
                        value = activity.organizerName
                    )
                }

                // 报名人数
                DetailInfoRow(
                    label = stringResource(R.string.label_activity_participants),
                    value = participantsText(activity)
                )
            }
        }

        // ── 活动描述卡片 ──
        if (activity.description.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.label_activity_description),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = activity.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 底部留白
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * 详情信息行：图标（可选）+ 标签 + 值。
 */
@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    contentDescription: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.outline
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.width(72.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * 加载中状态视图。
 */
@Composable
private fun DetailLoadingView() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

/**
 * 活动不存在状态视图。
 */
@Composable
private fun DetailNotFoundView() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(R.string.text_activity_not_found),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.outline
        )
    }
}

/**
 * 错误状态视图。
 */
@Composable
private fun DetailErrorView(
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

/**
 * 将活动状态值转为可读文本。
 */
@Composable
private fun statusText(status: String): String {
    return when (status) {
        "PENDING" -> stringResource(R.string.status_activity_pending)
        "ACTIVE" -> stringResource(R.string.status_activity_active)
        "ENDED" -> stringResource(R.string.status_activity_ended)
        else -> status
    }
}

/**
 * 构建报名人数字符串。
 */
@Composable
private fun participantsText(activity: ActivityEntity): String {
    return if (activity.maxParticipants <= 0) {
        stringResource(R.string.text_participants_unlimited, activity.currentParticipants)
    } else {
        stringResource(
            R.string.text_participants_limited,
            activity.currentParticipants,
            activity.maxParticipants
        )
    }
}

