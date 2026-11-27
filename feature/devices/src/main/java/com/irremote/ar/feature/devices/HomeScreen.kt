package com.irremote.ar.feature.devices

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.irremote.ar.core.data.db.DeviceEntity
import com.irremote.ar.core.data.model.DeviceType
import com.irremote.ar.core.ui.AppSurface
import com.irremote.ar.core.ui.AppSurfaceHigh
import com.irremote.ar.core.ui.AppText
import com.irremote.ar.core.ui.AppTextMuted

@Composable
fun HomeScreen(
    onOpenDevice: (Long) -> Unit,
    onAddDevice: (DeviceType) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    var showSettings by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DeviceEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<DeviceEntity?>(null) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp),
        ) {
            item {
                Header(
                    deviceCount = state.totalDevices,
                    onOpenSettings = { showSettings = true },
                    onOpenAbout = { showAbout = true },
                )
            }
            if (state.loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else if (state.totalDevices == 0) {
                item {
                    EmptyState(onAddDevice = onAddDevice)
                }
            } else {
                if (state.favorites.isNotEmpty()) {
                    item {
                        SectionHeader("المفضلة", state.favorites.size, null, onAddDevice = null)
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(state.favorites, key = { "fav-${it.id}" }) { device ->
                                DeviceCard(
                                    device = device,
                                    onOpen = {
                                        if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onOpenDevice(device.id)
                                    },
                                    onFavorite = { viewModel.toggleFavorite(device.id, !device.favorite) },
                                    onRename = { renameTarget = device },
                                    onDelete = { deleteTarget = device },
                                    onMoveUp = { viewModel.move(device.id, true) },
                                    onMoveDown = { viewModel.move(device.id, false) },
                                )
                            }
                        }
                    }
                }
                items(state.sections, key = { it.type.key }) { section ->
                    Column(Modifier.padding(top = 22.dp)) {
                        SectionHeader(
                            title = section.type.label,
                            count = section.devices.size,
                            type = section.type,
                            onAddDevice = { onAddDevice(section.type) },
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(section.devices, key = { it.id }) { device ->
                                DeviceCard(
                                    device = device,
                                    onOpen = {
                                        if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onOpenDevice(device.id)
                                    },
                                    onFavorite = { viewModel.toggleFavorite(device.id, !device.favorite) },
                                    onRename = { renameTarget = device },
                                    onDelete = { deleteTarget = device },
                                    onMoveUp = { viewModel.move(device.id, true) },
                                    onMoveDown = { viewModel.move(device.id, false) },
                                )
                            }
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
                .widthIn(min = 220.dp)
                .clickable {
                    if (state.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAddDevice(DeviceType.TV)
                },
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(8.dp))
                Text(
                    "إضافة جهاز",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("تم") } },
            title = { Text("الإعدادات") },
            text = {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("اهتزاز خفيف عند الضغط", color = AppText)
                        Switch(
                            checked = state.hapticsEnabled,
                            onCheckedChange = { viewModel.setHaptics(it) },
                        )
                    }
                }
            },
        )
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("حسناً") } },
            title = { Text("حول التطبيق") },
            text = {
                Column {
                    Text(
                        "ريموت IR يعمل عبر مُرسِل الأشعة تحت الحمراء المدمج في هاتفك فقط، بدون واي فاي أو أجهزة خارجية.",
                        color = AppText,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "قاعدة الأكواد مبنية على irdb وتُقرأ محلياً بدون إنترنت. الأجهزة التي تعمل بالبلوتوث أو RF فقط لا يمكن التحكم بها بالأشعة تحت الحمراء.",
                        color = AppTextMuted,
                    )
                }
            },
        )
    }

    renameTarget?.let { device ->
        RenameDialog(
            initialName = device.name,
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                viewModel.rename(device.id, newName)
                renameTarget = null
            },
        )
    }

    deleteTarget?.let { device ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(device.id)
                    deleteTarget = null
                }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("إلغاء") } },
            title = { Text("حذف الجهاز") },
            text = { Text("هل تريد حذف «${device.name}»؟ لا يمكن التراجع عن هذا الإجراء.") },
        )
    }
}

@Composable
private fun Header(deviceCount: Int, onOpenSettings: () -> Unit, onOpenAbout: () -> Unit) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    "ريموت IR",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppText,
                )
                Text(
                    if (deviceCount == 0) "أضف جهازك الأول وابدأ التحكم" else "لديك $deviceCount جهاز محفوظ",
                    color = AppTextMuted,
                    fontSize = 14.sp,
                )
            }
            Row {
                IconButton(onClick = onOpenAbout) {
                    Icon(Icons.Rounded.Info, contentDescription = "معلومات", tint = AppTextMuted)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "الإعدادات", tint = AppTextMuted)
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    count: Int,
    type: DeviceType?,
    onAddDevice: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (type != null) {
                Box(
                    Modifier
                        .size(10.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(type.gradientStart), Color(type.gradientEnd))
                            ),
                            CircleShape,
                        )
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(title, color = AppText, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Spacer(Modifier.width(6.dp))
            Text("$count", color = AppTextMuted, fontSize = 13.sp)
        }
        if (onAddDevice != null) {
            TextButton(onClick = onAddDevice) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text("إضافة", fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun DeviceCard(
    device: DeviceEntity,
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    val type = DeviceType.fromKey(device.type) ?: DeviceType.TV
    var menu by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .width(178.dp)
            .height(150.dp)
            .background(
                brush = Brush.linearGradient(
                    listOf(
                        Color(type.gradientStart).copy(alpha = 0.9f),
                        Color(type.gradientEnd).copy(alpha = 0.55f),
                        AppSurface,
                    )
                ),
                shape = RoundedCornerShape(24.dp),
            )
            .clickable(onClick = onOpen)
            .padding(14.dp),
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(Color.White.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = typeIcon(type),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Box {
                IconButton(
                    onClick = { menu = true },
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(
                        Icons.Rounded.MoreVert,
                        contentDescription = "خيارات",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("إعادة تسمية") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                        onClick = { menu = false; onRename() },
                    )
                    DropdownMenuItem(
                        text = { Text(if (device.favorite) "إزالة من المفضلة" else "إضافة للمفضلة") },
                        leadingIcon = {
                            Icon(if (device.favorite) Icons.Rounded.StarBorder else Icons.Rounded.Star, null)
                        },
                        onClick = { menu = false; onFavorite() },
                    )
                    DropdownMenuItem(
                        text = { Text("تحريك لأعلى") },
                        leadingIcon = { Icon(Icons.Rounded.ArrowUpward, null) },
                        onClick = { menu = false; onMoveUp() },
                    )
                    DropdownMenuItem(
                        text = { Text("تحريك لأسفل") },
                        leadingIcon = { Icon(Icons.Rounded.ArrowDownward, null) },
                        onClick = { menu = false; onMoveDown() },
                    )
                    DropdownMenuItem(
                        text = { Text("حذف", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error)
                        },
                        onClick = { menu = false; onDelete() },
                    )
                }
                }
            }
            Column {
                Text(
                    device.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    listOf(device.brand, type.label).filter { it.isNotBlank() }.joinToString(" • "),
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun RenameDialog(initialName: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
        title = { Text("إعادة تسمية الجهاز") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text("اسم الجهاز") },
            )
        },
    )
}

@Composable
private fun EmptyState(onAddDevice: (DeviceType) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(AppSurfaceHigh, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.SettingsRemote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(46.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text("لا توجد أجهزة بعد", color = AppText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "اختر نوع الجهاز وأضفه خلال ثوانٍ، حتى لو كانت ماركته غير معروفة.",
            color = AppTextMuted,
            fontSize = 14.sp,
        )
        Spacer(Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DeviceType.entries.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { type ->
                        TypeButton(type = type, onClick = { onAddDevice(type) })
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppSurface, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.WifiTethering,
                contentDescription = null,
                tint = AppTextMuted,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "تنبيه: الأجهزة التي تعمل بالبلوتوث أو RF فقط لا يمكن التحكم بها بالأشعة تحت الحمراء.",
                color = AppTextMuted,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun TypeButton(type: DeviceType, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .width(168.dp)
            .background(AppSurface, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(
                    Brush.linearGradient(listOf(Color(type.gradientStart), Color(type.gradientEnd))),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(typeIcon(type), contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(type.label, color = AppText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

fun typeIcon(type: DeviceType): ImageVector = when (type) {
    DeviceType.TV -> Icons.Rounded.Tv
    DeviceType.STB -> Icons.Rounded.WifiTethering
    DeviceType.AC -> Icons.Rounded.Air
    DeviceType.Audio -> Icons.Rounded.Speaker
    DeviceType.Fan -> Icons.Rounded.Air
    DeviceType.Projector -> Icons.Rounded.Movie
}
