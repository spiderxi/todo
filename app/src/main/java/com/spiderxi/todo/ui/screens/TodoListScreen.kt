package com.spiderxi.todo.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spiderxi.todo.data.AppSettings
import com.spiderxi.todo.data.PermissionState
import com.spiderxi.todo.data.SortMode
import com.spiderxi.todo.data.Task
import com.spiderxi.todo.ui.components.EmptyTodoGroup
import com.spiderxi.todo.ui.components.GroupChip
import com.spiderxi.todo.ui.components.TaskCard
import com.spiderxi.todo.ui.theme.Ink
import com.spiderxi.todo.ui.theme.Muted
import com.spiderxi.todo.ui.theme.Primary
import com.spiderxi.todo.ui.theme.SoftBlue
import com.spiderxi.todo.util.sortedForTodo

@Composable
fun TodoListScreen(
    tasks: List<Task>,
    groups: List<String>,
    selectedGroup: String,
    settings: AppSettings,
    permissions: PermissionState,
    onGroupSelected: (String) -> Unit,
    onTaskToggle: (Task) -> Unit,
    onTaskClick: (Task) -> Unit,
    onAddGroup: (String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onHideDetailsChange: (Boolean) -> Unit,
    onShowCompletedChange: (Boolean) -> Unit,
    onSortModeChange: (SortMode) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showGroupManager by remember { mutableStateOf(false) }
    var showAddGroupDialog by remember { mutableStateOf(false) }

    val visibleTasks = remember(tasks, selectedGroup, settings.showCompleted, settings.sortMode) {
        tasks
            .filter { task ->
                task.group == selectedGroup && (settings.showCompleted || !task.completed)
            }
            .sortedForTodo(settings.sortMode)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "待办事项",
                style = MaterialTheme.typography.headlineMedium,
                color = Ink,
            )
            Spacer(Modifier.weight(1f))
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "更多操作",
                        tint = Ink,
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    containerColor = Color.White,
                    shape = RoundedCornerShape(18.dp),
                ) {
                    DropdownMenuItem(
                        text = { Text(if (settings.hideDetails) "显示详细" else "隐藏详细") },
                        leadingIcon = {
                            Icon(
                                imageVector = if (settings.hideDetails) {
                                    Icons.Rounded.Visibility
                                } else {
                                    Icons.Rounded.VisibilityOff
                                },
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            showMenu = false
                            onHideDetailsChange(!settings.hideDetails)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(if (settings.showCompleted) "隐藏已完成" else "显示已完成") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            showMenu = false
                            onShowCompletedChange(!settings.showCompleted)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("排序方式 · ${settings.sortMode.label}") },
                        leadingIcon = {
                            Icon(imageVector = Icons.AutoMirrored.Rounded.Sort, contentDescription = null)
                        },
                        onClick = {
                            showMenu = false
                            showSortDialog = true
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("管理分组") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.Folder, contentDescription = null)
                        },
                        onClick = {
                            showMenu = false
                            showGroupManager = true
                        },
                    )
                    HorizontalDivider(color = Color(0xFFF0EFF7))
                    DropdownMenuItem(
                        text = { Text("显示设置") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.Settings, contentDescription = null)
                        },
                        onClick = {
                            showMenu = false
                            onOpenSettings()
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            groups.forEach { group ->
                GroupChip(
                    name = group,
                    selected = group == selectedGroup,
                    onClick = { onGroupSelected(group) },
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { showAddGroupDialog = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "添加分组",
                    tint = Muted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (!permissions.notifications) {
            Spacer(Modifier.height(12.dp))
            NotificationPermissionBanner(onOpenNotificationSettings)
        }

        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            if (visibleTasks.isEmpty()) {
                EmptyTodoGroup(
                    title = "“$selectedGroup”里还没有待办",
                    subtitle = "点击右下角的 + 记录第一件事",
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 72.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(items = visibleTasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            hideDetails = settings.hideDetails,
                            onToggle = { onTaskToggle(task) },
                            onClick = { onTaskClick(task) },
                        )
                    }
                }
            }
        }
    }

    if (showAddGroupDialog) {
        AddGroupDialog(
            onDismiss = { showAddGroupDialog = false },
            onAdd = { name ->
                showAddGroupDialog = false
                onAddGroup(name)
            },
        )
    }

    if (showSortDialog) {
        SortDialog(
            current = settings.sortMode,
            onDismiss = { showSortDialog = false },
            onSelect = { mode ->
                showSortDialog = false
                onSortModeChange(mode)
            },
        )
    }

    if (showGroupManager) {
        GroupManagerDialog(
            groups = groups,
            onDismiss = { showGroupManager = false },
            onDelete = onDeleteGroup,
            onAdd = onAddGroup,
        )
    }
}

@Composable
private fun NotificationPermissionBanner(onOpenSettings: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SoftBlue,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsOff,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "通知权限未开启",
                    style = MaterialTheme.typography.labelLarge,
                    color = Ink,
                )
                Text(
                    text = "没有通知权限，闹钟到时也不会响",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
            }
            TextButton(onClick = onOpenSettings) {
                Text("去开启", color = Primary, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun AddGroupDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        title = {
            Text("添加分组", style = MaterialTheme.typography.titleLarge, color = Ink)
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("例如：工作") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(name) },
                enabled = name.isNotBlank(),
            ) {
                Text("添加", color = if (name.isNotBlank()) Primary else Muted)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = Muted) }
        },
    )
}

@Composable
private fun SortDialog(
    current: SortMode,
    onDismiss: () -> Unit,
    onSelect: (SortMode) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        title = { Text("排序方式", style = MaterialTheme.typography.titleLarge, color = Ink) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                SortMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(mode) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = current == mode,
                            onClick = { onSelect(mode) },
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = Ink,
                            )
                            Text(
                                text = mode.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭", color = Primary) }
        },
    )
}

@Composable
private fun GroupManagerDialog(
    groups: List<String>,
    onDismiss: () -> Unit,
    onDelete: (String) -> Unit,
    onAdd: (String) -> Unit,
) {
    var newGroupName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        title = { Text("管理分组", style = MaterialTheme.typography.titleLarge, color = Ink) },
        text = {
            Column {
                Text(
                    text = "所有分组都可以删除，但至少要保留一个分组。删除后，其中的待办会移到另一个分组。",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = newGroupName,
                        onValueChange = { newGroupName = it },
                        placeholder = { Text("新分组名称") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val name = newGroupName.trim()
                            if (name.isNotEmpty()) {
                                newGroupName = ""
                                onAdd(name)
                            }
                        },
                        enabled = newGroupName.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("添加")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    groups.forEach { group ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = group,
                                style = MaterialTheme.typography.titleMedium,
                                color = Ink,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onDelete(group) },
                                enabled = groups.size > 1,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "删除分组 $group",
                                    tint = if (groups.size > 1) Muted else Muted.copy(alpha = 0.3f),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭", color = Primary) }
        },
    )
}
