package com.spiderxi.todo.ui.screens

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spiderxi.todo.data.AppSettings
import com.spiderxi.todo.data.PermissionState
import com.spiderxi.todo.ui.openExactAlarmSettings
import com.spiderxi.todo.ui.openFullScreenIntentSettings
import com.spiderxi.todo.ui.openNotificationSettings
import com.spiderxi.todo.ui.theme.Danger
import com.spiderxi.todo.ui.theme.Hairline
import com.spiderxi.todo.ui.theme.Ink
import com.spiderxi.todo.ui.theme.Mint
import com.spiderxi.todo.ui.theme.Muted
import com.spiderxi.todo.ui.theme.Primary
import com.spiderxi.todo.ui.theme.SoftBlue
import com.spiderxi.todo.util.DateUtils

@Composable
fun SettingsScreen(
    settings: AppSettings,
    permissions: PermissionState,
    onDailyEnabledChange: (Boolean) -> Unit,
    onDailyTimeChange: (Int) -> Unit,
    onCalendarEnabledChange: (Boolean) -> Unit,
    onTestAlarm: () -> Unit,
) {
    val context = LocalContext.current
    var showTimePicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .clipToBounds(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item {
            Text(
                text = "设置",
                style = MaterialTheme.typography.headlineMedium,
                color = Ink,
            )
        }

        item { SectionLabel("提醒") }
        item {
            SettingsCard {
                SettingSwitchRow(
                    title = "当天待办提醒",
                    subtitle = "每天到点提醒今天到期的待办",
                    checked = settings.dailyReminderEnabled,
                    onCheckedChange = onDailyEnabledChange,
                )
                if (settings.dailyReminderEnabled) {
                    HorizontalDivider(color = Hairline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTimePicker = true }
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = Primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "提醒时间",
                                style = MaterialTheme.typography.titleMedium,
                                color = Ink,
                            )
                            Text(
                                text = "每天固定时间汇总今日待办",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted,
                            )
                        }
                        Text(
                            text = DateUtils.formatTime(settings.dailyReminderMinutes),
                            style = MaterialTheme.typography.titleMedium,
                            color = Primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                HorizontalDivider(color = Hairline)
                SettingSwitchRow(
                    title = "日历任务提醒",
                    subtitle = "为设置了日期和时间的任务安排系统闹钟",
                    checked = settings.calendarRemindersEnabled,
                    onCheckedChange = onCalendarEnabledChange,
                )
            }
        }
        item {
            Text(
                text = "每个任务可以单独设置提醒时间；到点后会弹出通知或全屏闹钟，并支持稍后 10 分钟再提醒。",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 10.dp),
            )
        }

        item { SectionLabel("权限与系统设置") }
        item {
            SettingsCard {
                PermissionRow(
                    icon = Icons.Rounded.Notifications,
                    title = "通知权限",
                    description = if (permissions.notifications) {
                        "已开启，闹钟可以正常弹出"
                    } else {
                        "未开启，闹钟到时不会显示或响铃"
                    },
                    granted = permissions.notifications,
                    actionLabel = if (permissions.notifications) "系统设置" else "去开启",
                    onClick = { openNotificationSettings(context) },
                )
                HorizontalDivider(color = Hairline)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PermissionRow(
                        icon = Icons.Rounded.Alarm,
                        title = "精确闹钟",
                        description = if (permissions.exactAlarms) {
                            "已允许，提醒会准时触发"
                        } else {
                            "未允许，系统可能会延后提醒"
                        },
                        granted = permissions.exactAlarms,
                        actionLabel = if (permissions.exactAlarms) "系统设置" else "去允许",
                        onClick = { openExactAlarmSettings(context) },
                    )
                    HorizontalDivider(color = Hairline)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    PermissionRow(
                        icon = Icons.Rounded.Notifications,
                        title = "全屏闹钟",
                        description = if (permissions.fullScreenIntents) {
                            "已允许，锁屏时也能直接显示闹钟"
                        } else {
                            "未允许时会降级为普通通知"
                        },
                        granted = permissions.fullScreenIntents,
                        actionLabel = if (permissions.fullScreenIntents) "系统设置" else "去允许",
                        onClick = { openFullScreenIntentSettings(context) },
                    )
                    HorizontalDivider(color = Hairline)
                }
                Text(
                    text = "部分手机还会限制后台自启动或省电策略。如果提醒偶尔延迟，可以在系统设置中允许本应用自启动，并关闭针对本应用的省电限制。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        }

        item { SectionLabel("测试") }
        item {
            SettingsCard {
                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                    Text(
                        text = "10 秒后测试提醒",
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (permissions.notifications) {
                            "安排一条 10 秒后的测试通知，用来确认声音、振动和通知都正常。"
                        } else {
                            "请先在上方开启通知权限，再测试提醒。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onTestAlarm,
                        enabled = permissions.notifications,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Primary,
                            contentColor = Color.White,
                            disabledContainerColor = SoftBlue,
                            disabledContentColor = Muted,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("安排测试提醒")
                    }
                }
            }
        }

        item { SectionLabel("关于") }
        item {
            SettingsCard {
                Row(
                    modifier = Modifier.padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "待办提醒 1.0.0",
                            style = MaterialTheme.typography.titleMedium,
                            color = Ink,
                        )
                        Text(
                            text = "数据只保存在本机，不需要联网，也不会上传。",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                        )
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        DailyTimePickerDialog(
            initialMinutes = settings.dailyReminderMinutes,
            onDismiss = { showTimePicker = false },
            onConfirm = { minutes ->
                showTimePicker = false
                onDailyTimeChange(minutes)
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = Muted,
        modifier = Modifier.padding(start = 6.dp, top = 22.dp, bottom = 8.dp),
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            content = content,
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Ink,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) Mint else Danger,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Ink,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = if (granted) Muted else Danger,
            )
        }
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelLarge,
            color = Primary,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyTimePickerDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initialMinutes / 60,
        initialMinute = initialMinutes % 60,
        is24Hour = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        title = {
            Text("当天提醒时间", style = MaterialTheme.typography.titleLarge, color = Ink)
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                TimePicker(state = state)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(state.hour * 60 + state.minute) },
            ) {
                Text("确定", color = Primary, fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = Muted) }
        },
    )
}
