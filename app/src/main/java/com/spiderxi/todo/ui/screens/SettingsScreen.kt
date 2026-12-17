package com.spiderxi.todo.ui.screens

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.spiderxi.todo.data.AppSettings
import com.spiderxi.todo.data.PermissionState
import com.spiderxi.todo.ui.openApplicationDetailsSettings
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

@Composable
fun SettingsScreen(
    settings: AppSettings,
    permissions: PermissionState,
    onNotificationEnabledChange: (Boolean) -> Unit,
    onTestAlarm: () -> Unit,
) {
    val context = LocalContext.current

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

        item { SectionLabel("通知提醒") }
        item {
            SettingsCard {
                SettingSwitchRow(
                    title = "任务通知提醒",
                    subtitle = "为设置了提醒时间的任务发送 App 通知",
                    checked = settings.notificationRemindersEnabled,
                    onCheckedChange = onNotificationEnabledChange,
                )
            }
        }
        item {
            Text(
                text = "每个任务可以单独设置“通知提醒”和“日历事件提醒”。日历事件会写入系统日历，由系统日历在事件时间提醒。",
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
                        "已开启，通知可以正常弹出"
                    } else {
                        "未开启，通知不会显示或响铃"
                    },
                    granted = permissions.notifications,
                    actionLabel = if (permissions.notifications) "系统设置" else "去开启",
                    onClick = { openNotificationSettings(context) },
                )
                HorizontalDivider(color = Hairline)
                PermissionRow(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "日历权限",
                    description = if (permissions.calendar) {
                        "已允许，可以创建系统日历事件"
                    } else {
                        "未允许，日历事件提醒不可用"
                    },
                    granted = permissions.calendar,
                    actionLabel = if (permissions.calendar) "系统设置" else "去设置",
                    onClick = { openApplicationDetailsSettings(context) },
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
                        title = "通知全屏提醒",
                        description = if (permissions.fullScreenIntents) {
                            "已允许，锁屏时通知提醒可直接全屏显示"
                        } else {
                            "未允许时，锁屏通知只以普通通知显示"
                        },
                        granted = permissions.fullScreenIntents,
                        actionLabel = if (permissions.fullScreenIntents) "系统设置" else "去允许",
                        onClick = { openFullScreenIntentSettings(context) },
                    )
                    HorizontalDivider(color = Hairline)
                }
                Text(
                    text = "小米/红米等系统可能会在后台清理应用：请开启“自启动”，把省电策略设为“无限制”，并在最近任务中锁定本应用。划掉后台通常不影响本地提醒；但系统若禁止后台唤醒仍可能收不到。“强行停止”会清除已安排的提醒，重新打开一次 App 后才能恢复。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
                TextButton(
                    onClick = { openApplicationDetailsSettings(context) },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text("打开应用信息")
                }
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
                            "安排一条 10 秒后的测试通知；安排后可划掉后台再等待，10 秒后仍应收到提醒（“强行停止”除外）。"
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
                            text = "待办提醒 1.3.1",
                            style = MaterialTheme.typography.titleMedium,
                            color = Ink,
                        )
                        Text(
                            text = "数据只保存在本机，不需要联网，也不会上传。",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                        )
                        Text(
                            text = "已完成的待办最多保留 30 天，超过后自动删除。",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                        )
                    }
                }
            }
        }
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
