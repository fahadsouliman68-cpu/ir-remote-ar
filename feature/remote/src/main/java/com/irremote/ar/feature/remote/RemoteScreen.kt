package com.irremote.ar.feature.remote

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SubdirectoryArrowLeft
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.irremote.ar.core.data.CustomCodeParser
import com.irremote.ar.core.data.model.Buttons
import com.irremote.ar.core.data.model.DeviceType
import com.irremote.ar.core.ir.AcFan
import com.irremote.ar.core.ir.AcMode
import com.irremote.ar.core.ui.AppAccent
import com.irremote.ar.core.ui.AppPrimary
import com.irremote.ar.core.ui.AppSecondary
import com.irremote.ar.core.ui.AppSurface
import com.irremote.ar.core.ui.AppSurfaceHigh
import com.irremote.ar.core.ui.AppText
import com.irremote.ar.core.ui.AppTextMuted

@Composable
fun RemoteScreen(
    deviceId: Long,
    onBack: () -> Unit,
    viewModel: RemoteViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showCustomCode by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    val press: (String) -> Unit = { id ->
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.press(id)
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = AppText)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        state.device?.name ?: "ريموت",
                        color = AppText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        listOfNotNull(
                            state.device?.brand,
                            state.deviceType.label,
                        ).joinToString(" • "),
                        color = AppTextMuted,
                        fontSize = 11.sp,
                    )
                }
                IconButton(onClick = viewModel::toggleFavorite) {
                    Icon(
                        if (state.device?.favorite == true) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "مفضلة",
                        tint = if (state.device?.favorite == true) AppAccent else AppTextMuted,
                    )
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "خيارات", tint = AppTextMuted)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("كود مخصّص / استيراد كود") },
                            leadingIcon = { Icon(Icons.Rounded.Code, null) },
                            onClick = { menuOpen = false; showCustomCode = true },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppPrimary)
                }
                state.device == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("لم يتم العثور على هذا الجهاز", color = AppTextMuted)
                }
                state.deviceType == DeviceType.AC -> AcRemote(state = state, viewModel = viewModel)
                else -> ButtonRemote(state = state, onPress = press)
            }
        }
    }

    if (showCustomCode) {
        CustomCodeDialog(
            onDismiss = { showCustomCode = false },
            onTest = viewModel::testCode,
            onSave = { button, format, text ->
                viewModel.saveCustomCode(button, format, text)
                showCustomCode = false
            },
        )
    }
}

// -------------------------------------------------------------- الأزرار

@Composable
private fun CircleKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 62.dp,
    background: Color = AppSurfaceHigh,
    tint: Color = AppText,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    text: String? = null,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(
                if (enabled) background else background.copy(alpha = 0.35f),
                CircleShape,
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            icon != null -> Icon(
                icon,
                contentDescription = text,
                tint = if (enabled) tint else tint.copy(alpha = 0.4f),
                modifier = Modifier.size(size * 0.42f),
            )
            text != null -> Text(
                text,
                color = if (enabled) tint else tint.copy(alpha = 0.4f),
                fontSize = if (text.length > 2) 13.sp else 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ButtonRemote(state: RemoteUiState, onPress: (String) -> Unit) {
    val type = state.deviceType
    val accent = Color(type.gradientEnd)
    val isAvailable: (String) -> Boolean = { id ->
        id in state.availableButtons || id in state.customButtons
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleKey(
                onClick = { onPress("power") },
                size = 66.dp,
                background = Color(0xFFB3261E),
                tint = Color.White,
                enabled = isAvailable("power"),
                icon = Icons.Rounded.PowerSettingsNew,
                text = "تشغيل",
            )
            CircleKey(
                onClick = { onPress("input") },
                enabled = isAvailable("input"),
                icon = Icons.Rounded.Input,
                text = "المصدر",
            )
            CircleKey(
                onClick = { onPress("mute") },
                enabled = isAvailable("mute"),
                icon = Icons.Rounded.VolumeOff,
                text = "كتم",
            )
        }

        Spacer(Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .size(252.dp)
                .background(
                    Brush.radialGradient(listOf(accent.copy(alpha = 0.18f), AppSurface)),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircleKey(
                    onClick = { onPress("up") },
                    enabled = isAvailable("up"),
                    icon = Icons.Rounded.ArrowUpward,
                    text = "أعلى",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircleKey(
                        onClick = { onPress("left") },
                        enabled = isAvailable("left"),
                        icon = Icons.Rounded.ChevronLeft,
                        text = "يسار",
                    )
                    CircleKey(
                        onClick = { onPress("ok") },
                        size = 78.dp,
                        background = accent.copy(alpha = 0.85f),
                        tint = Color.White,
                        enabled = isAvailable("ok"),
                        text = "OK",
                    )
                    CircleKey(
                        onClick = { onPress("right") },
                        enabled = isAvailable("right"),
                        icon = Icons.Rounded.ChevronRight,
                        text = "يمين",
                    )
                }
                CircleKey(
                    onClick = { onPress("down") },
                    enabled = isAvailable("down"),
                    icon = Icons.Rounded.ArrowDownward,
                    text = "أسفل",
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("الصوت", color = AppTextMuted, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                CircleKey(
                    onClick = { onPress("vol_up") },
                    enabled = isAvailable("vol_up"),
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    text = "صوت +",
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                CircleKey(
                    onClick = { onPress("vol_down") },
                    enabled = isAvailable("vol_down"),
                    icon = Icons.AutoMirrored.Rounded.VolumeDown,
                    text = "صوت −",
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("القنوات", color = AppTextMuted, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                CircleKey(
                    onClick = { onPress("ch_up") },
                    enabled = isAvailable("ch_up"),
                    icon = Icons.Rounded.Add,
                    text = "قناة +",
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                CircleKey(
                    onClick = { onPress("ch_down") },
                    enabled = isAvailable("ch_down"),
                    icon = Icons.Rounded.Remove,
                    text = "قناة −",
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("تنقل", color = AppTextMuted, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                CircleKey(
                    onClick = { onPress("back") },
                    enabled = isAvailable("back"),
                    icon = Icons.Rounded.SubdirectoryArrowLeft,
                    text = "رجوع",
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                CircleKey(
                    onClick = { onPress("menu") },
                    enabled = isAvailable("menu"),
                    icon = Icons.Rounded.Menu,
                    text = "القائمة",
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            CircleKey(
                onClick = { onPress("home") },
                size = 52.dp,
                enabled = isAvailable("home"),
                icon = Icons.Rounded.Home,
                text = "الرئيسية",
            )
            CircleKey(
                onClick = { onPress("exit") },
                size = 52.dp,
                enabled = isAvailable("exit"),
                icon = Icons.Rounded.ExitToApp,
                text = "خروج",
            )
            CircleKey(
                onClick = { onPress("info") },
                size = 52.dp,
                enabled = isAvailable("info"),
                icon = Icons.Rounded.Info,
                text = "معلومات",
            )
            CircleKey(
                onClick = { onPress("guide") },
                size = 52.dp,
                enabled = isAvailable("guide"),
                icon = Icons.Rounded.FormatListNumbered,
                text = "الدليل",
            )
            CircleKey(
                onClick = { onPress("settings") },
                size = 52.dp,
                enabled = isAvailable("settings"),
                icon = Icons.Rounded.Settings,
                text = "الإعدادات",
            )
        }

        Spacer(Modifier.height(20.dp))

        NumberPad(onPress = onPress, isAvailable = isAvailable)

        Spacer(Modifier.height(18.dp))

        Text("الوسائط", color = AppTextMuted, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            CircleKey(
                onClick = { onPress("prev") },
                size = 50.dp,
                enabled = isAvailable("prev"),
                icon = Icons.Rounded.SkipPrevious,
                text = "السابق",
            )
            CircleKey(
                onClick = { onPress("rewind") },
                size = 50.dp,
                enabled = isAvailable("rewind"),
                icon = Icons.Rounded.FastRewind,
                text = "إرجاع",
            )
            CircleKey(
                onClick = { onPress("play") },
                size = 56.dp,
                background = accent.copy(alpha = 0.8f),
                tint = Color.White,
                enabled = isAvailable("play"),
                icon = Icons.Rounded.PlayArrow,
                text = "تشغيل",
            )
            CircleKey(
                onClick = { onPress("pause") },
                size = 50.dp,
                enabled = isAvailable("pause"),
                icon = Icons.Rounded.Pause,
                text = "إيقاف مؤقت",
            )
            CircleKey(
                onClick = { onPress("ff") },
                size = 50.dp,
                enabled = isAvailable("ff"),
                icon = Icons.Rounded.FastForward,
                text = "تقديم",
            )
            CircleKey(
                onClick = { onPress("next") },
                size = 50.dp,
                enabled = isAvailable("next"),
                icon = Icons.Rounded.SkipNext,
                text = "التالي",
            )
            CircleKey(
                onClick = { onPress("stop") },
                size = 50.dp,
                enabled = isAvailable("stop"),
                icon = Icons.Rounded.Stop,
                text = "إيقاف",
            )
        }

        if (state.availableButtons.isEmpty() && state.customButtons.isEmpty()) {
            Spacer(Modifier.height(18.dp))
            Text(
                "لم نجد أكواداً لهذا الجهاز. استخدم «كود مخصّص» من القائمة أعلاه لإضافة أكواد NEC أو Pronto أو IRP.",
                color = AppTextMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun NumberPad(onPress: (String) -> Unit, isAvailable: (String) -> Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        (1..9).chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { digit ->
                    CircleKey(
                        onClick = { onPress("num_$digit") },
                        size = 54.dp,
                        background = AppSurface,
                        enabled = isAvailable("num_$digit"),
                        text = digit.toString(),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CircleKey(
                onClick = { onPress("text") },
                size = 50.dp,
                background = AppSurface,
                enabled = isAvailable("text"),
                text = "TXT",
            )
            CircleKey(
                onClick = { onPress("num_0") },
                size = 54.dp,
                background = AppSurface,
                enabled = isAvailable("num_0"),
                text = "0",
            )
            CircleKey(
                onClick = { onPress("last_ch") },
                size = 50.dp,
                background = AppSurface,
                enabled = isAvailable("last_ch"),
                icon = Icons.Rounded.Backspace,
                text = "السابق",
            )
        }
    }
}

// ------------------------------------------------------------- المكيّف

@Composable
private fun AcRemote(state: RemoteUiState, viewModel: RemoteViewModel) {
    val ac = state.acState
    val accent = AppSecondary
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (ac.power) "قيد التشغيل" else "متوقف",
                    color = if (ac.power) AppSecondary else AppTextMuted,
                    fontSize = 12.sp,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        ac.temperature.toString(),
                        color = AppText,
                        fontSize = 72.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text("°C", color = AppTextMuted, fontSize = 22.sp)
                }
                Text(
                    "${ac.mode.label} • مروحة ${ac.fan.label}${if (ac.swing) " • تأرجح" else ""}",
                    color = AppTextMuted,
                    fontSize = 14.sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (state.acProtocol != null) "بروتوكول ${state.acProtocol.displayName}" else "ريموت أزرار",
                    color = AppTextMuted.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleKey(
                onClick = { viewModel.acTemperature(+1) },
                size = 64.dp,
                background = Color(0xFFFF7043).copy(alpha = 0.85f),
                tint = Color.White,
                icon = Icons.Rounded.Add,
                text = "حرارة +",
            )
            CircleKey(
                onClick = viewModel::toggleAcPower,
                size = 76.dp,
                background = Color(0xFFB3261E),
                tint = Color.White,
                icon = Icons.Rounded.PowerSettingsNew,
                text = "تشغيل",
            )
            CircleKey(
                onClick = { viewModel.acTemperature(-1) },
                size = 64.dp,
                background = Color(0xFF3D8BFF).copy(alpha = 0.85f),
                tint = Color.White,
                icon = Icons.Rounded.Remove,
                text = "حرارة −",
            )
        }

        Spacer(Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AcChip(
                label = "الوضع",
                value = ac.mode.label,
                icon = Icons.Rounded.Thermostat,
                modifier = Modifier.weight(1f),
                onClick = viewModel::acNextMode,
            )
            AcChip(
                label = "المروحة",
                value = ac.fan.label,
                icon = Icons.Rounded.Waves,
                modifier = Modifier.weight(1f),
                onClick = viewModel::acNextFan,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            AcChip(
                label = "التأرجح",
                value = if (ac.swing) "مفعّل" else "متوقف",
                icon = Icons.Rounded.CompareArrows,
                modifier = Modifier.weight(1f),
                onClick = viewModel::acToggleSwing,
            )
        }

        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppSurface, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (state.acProtocol != null) {
                    "كل ضغطة ترسل الحالة كاملة (تشغيل، وضع، حرارة، مروحة، تأرجح) في إشارة واحدة."
                } else {
                    "هذا المكيّف يعمل بأزرار منفصلة (حرارة، وضع، مروحة، تأرجح)."
                },
                color = AppTextMuted,
                fontSize = 11.sp,
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AcMode.entries.forEach { mode ->
                FilterChip(
                    selected = ac.mode == mode,
                    onClick = { viewModel.acSetMode(mode) },
                    label = { Text(mode.label, fontSize = 11.sp) },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AcFan.entries.forEach { fan ->
                FilterChip(
                    selected = ac.fan == fan,
                    onClick = { viewModel.acSetFan(fan) },
                    label = { Text(fan.label, fontSize = 11.sp) },
                )
            }
        }
    }
}

@Composable
private fun AcChip(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .background(AppSurface, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = AppPrimary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, color = AppTextMuted, fontSize = 11.sp)
            Text(value, color = AppText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}

// ------------------------------------------------------- الكود المخصّص

@Composable
private fun CustomCodeDialog(
    onDismiss: () -> Unit,
    onTest: (String, String) -> Unit,
    onSave: (String, String, String) -> Unit,
) {
    var selectedButton by remember { mutableStateOf("power") }
    var format by remember { mutableStateOf(CustomCodeParser.FORMAT_NEC) }
    var text by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = { onSave(selectedButton, format, text) }, enabled = text.isNotBlank()) {
                Text("اختبار وحفظ")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onTest(format, text) }, enabled = text.isNotBlank()) {
                    Text("اختبار")
                }
                TextButton(onClick = onDismiss) { Text("إلغاء") }
            }
        },
        title = { Text("كود مخصّص") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text("الزر", color = AppTextMuted, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Buttons.all.forEach { button ->
                        FilterChip(
                            selected = selectedButton == button.id,
                            onClick = { selectedButton = button.id },
                            label = { Text(button.label, fontSize = 11.sp) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("الصيغة", color = AppTextMuted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        CustomCodeParser.FORMAT_NEC to "NEC hex",
                        CustomCodeParser.FORMAT_PRONTO to "Pronto",
                        CustomCodeParser.FORMAT_IRP to "IRP",
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = format == key,
                            onClick = { format = key },
                            label = { Text(label, fontSize = 11.sp) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    placeholder = {
                        Text(
                            when (format) {
                                CustomCodeParser.FORMAT_PRONTO -> "0000 006D 0022 0002 ..."
                                CustomCodeParser.FORMAT_IRP -> "{38.0k,564,lsb}<1,-1|1,-3>(...)"
                                else -> "0x20DF10EF أو 4:8"
                            },
                            fontSize = 12.sp,
                        )
                    },
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "NEC: 8 خانات (عنوان + أمر). Pronto: كود متعلم. IRP: تعريف البروتوكول النصي.",
                    color = AppTextMuted,
                    fontSize = 11.sp,
                )
            }
        },
    )
}
