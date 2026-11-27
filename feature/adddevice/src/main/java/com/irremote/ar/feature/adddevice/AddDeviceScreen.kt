package com.irremote.ar.feature.adddevice

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.irremote.ar.core.data.IrdbRepository
import com.irremote.ar.core.data.model.DeviceType
import com.irremote.ar.core.ir.AcProtocol
import com.irremote.ar.core.ui.AppPrimary
import com.irremote.ar.core.ui.AppSurface
import com.irremote.ar.core.ui.AppSurfaceHigh
import com.irremote.ar.core.ui.AppText
import com.irremote.ar.core.ui.AppTextMuted

@Composable
fun AddDeviceScreen(
    initialType: DeviceType?,
    onBack: () -> Unit,
    onDeviceSaved: (Long) -> Unit,
    viewModel: AddDeviceViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(initialType) {
        viewModel.setType(initialType ?: DeviceType.TV)
    }
    LaunchedEffect(state.savedDeviceId) {
        state.savedDeviceId?.let { id ->
            viewModel.consumeSaved()
            onDeviceSaved(id)
        }
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? -> uri?.let(viewModel::importCsvFile) }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = {
                    if (state.selectedBrand != null || state.isUnknownBrand) viewModel.backToBrands() else onBack()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = AppText)
                }
                Column {
                    Text("إضافة جهاز", color = AppText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(
                        when {
                            state.scanning -> "البحث التلقائي جارٍ..."
                            state.selectedBrand != null -> state.selectedBrand!!
                            state.isUnknownBrand -> "ماركة غير معروفة"
                            else -> "اختر نوع الجهاز وماركته"
                        },
                        color = AppTextMuted,
                        fontSize = 12.sp,
                    )
                }
            }
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (state.loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppPrimary)
                }
            } else if (state.selectedBrand == null && !state.isUnknownBrand) {
                BrandPicker(
                    state = state,
                    brands = viewModel.filteredBrands(),
                    onTypeSelected = viewModel::setType,
                    onQueryChange = viewModel::setQuery,
                    onBrandSelected = viewModel::selectBrand,
                    onUnknownBrand = viewModel::startUnknownBrandScan,
                    onImportFile = { importLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")) },
                )
            } else {
                CodePicker(
                    state = state,
                    onScan = viewModel::startScan,
                    onTest = viewModel::testCode,
                    onSave = viewModel::saveCodeSet,
                    onSaveAc = viewModel::saveAcProtocol,
                )
            }
        }
    }

    if (state.scanning || (state.scanItem != null && state.isUnknownBrand && state.scanTotal > 0 && !state.scanning)) {
        ScanDialog(
            state = state,
            onSave = {
                state.scanItem?.let(viewModel::saveCodeSet)
            },
            onNext = viewModel::nextCandidate,
            onStop = viewModel::stopScan,
        )
    }
}

@Composable
private fun BrandPicker(
    state: AddDeviceUiState,
    brands: List<IrdbRepository.Brand>,
    onTypeSelected: (DeviceType) -> Unit,
    onQueryChange: (String) -> Unit,
    onBrandSelected: (String) -> Unit,
    onUnknownBrand: () -> Unit,
    onImportFile: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DeviceType.entries.forEach { type ->
                TypeChip(
                    type = type,
                    selected = state.type == type,
                    onClick = { onTypeSelected(type) },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text("ابحث عن ماركة بالعربية أو الإنجليزية") },
            shape = RoundedCornerShape(16.dp),
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp, end = 16.dp, bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                UnknownBrandCard(onClick = onUnknownBrand)
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppSurface, RoundedCornerShape(14.dp))
                        .clickable(onClick = onImportFile)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = AppPrimary)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("استيراد أكواد من ملف CSV", color = AppText, fontSize = 14.sp)
                        Text(
                            "الملف يجب أن يحتوي: النوع، الماركة، الموديل، الزر، البروتوكول، العنوان، الفرعي، الأمر",
                            color = AppTextMuted,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
            items(brands, key = { it.name }) { brand ->
                BrandRow(brand = brand, onClick = { onBrandSelected(brand.name) })
            }
            if (brands.isEmpty()) {
                item {
                    Text(
                        "لا توجد ماركة بهذا الاسم. جرّب «ماركة غير معروفة» للبحث التلقائي.",
                        color = AppTextMuted,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TypeChip(type: DeviceType, selected: Boolean, onClick: () -> Unit) {
    val background = if (selected) {
        Brush.linearGradient(listOf(Color(type.gradientStart), Color(type.gradientEnd)))
    } else {
        Brush.linearGradient(listOf(AppSurface, AppSurface))
    }
    Box(
        modifier = Modifier
            .background(background, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(
            type.label,
            color = if (selected) Color.White else AppTextMuted,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun UnknownBrandCard(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2440)),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(38.dp)
                    .background(AppPrimary.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AppPrimary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("ماركة غير معروفة", color = AppText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    "ابحث تلقائياً عبر أكواد كل الماركات حتى يعمل جهازك",
                    color = AppTextMuted,
                    fontSize = 12.sp,
                )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = AppTextMuted)
        }
    }
}

@Composable
private fun BrandRow(brand: IrdbRepository.Brand, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppSurface, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(brand.displayName, color = AppText, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (brand.displayName != brand.name) {
                Text(brand.name, color = AppTextMuted, fontSize = 11.sp)
            }
        }
        Text("${brand.codeSetCount} كود", color = AppTextMuted, fontSize = 11.sp)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = AppTextMuted)
    }
}

@Composable
private fun CodePicker(
    state: AddDeviceUiState,
    onScan: () -> Unit,
    onTest: (IrdbRepository.CodeSet) -> Unit,
    onSave: (IrdbRepository.CodeSet) -> Unit,
    onSaveAc: (AcProtocol) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Button(
                onClick = onScan,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppPrimary),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(8.dp))
                Text(
                    "بحث تلقائي عن كود يعمل",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        item {
            Text(
                "جرّب الأكواد واحداً واحداً حتى تستجيب شاشتك، ثم اضغط «هذا يعمل — احفظه».",
                color = AppTextMuted,
                fontSize = 12.sp,
            )
        }
        if (state.type == DeviceType.AC) {
            item {
                Text(
                    "مكيّفات بالحالة الكاملة",
                    color = AppText,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(AcProtocol.entries) { protocol ->
                AcProtocolRow(protocol = protocol, onSave = { onSaveAc(protocol) })
            }
            item {
                Text(
                    "أو اختر كود ريموت من قاعدة الأكواد بالأسفل:",
                    color = AppTextMuted,
                    fontSize = 12.sp,
                )
            }
        }
        state.universal?.let { universal ->
            item {
                CodeSetRow(
                    codeSet = universal,
                    title = "أكواد شاملة — ${universal.brand}",
                    subtitle = "${universal.buttonCount} زر متاح",
                    isUniversal = true,
                    onTest = { onTest(universal) },
                    onSave = { onSave(universal) },
                )
            }
        }
        items(state.models, key = { it.key }) { model ->
            CodeSetRow(
                codeSet = model,
                title = model.model,
                subtitle = "${model.buttonCount} زر",
                isUniversal = false,
                onTest = { onTest(model) },
                onSave = { onSave(model) },
            )
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppSurface, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.WifiTethering, contentDescription = null, tint = AppTextMuted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "الأجهزة التي تعمل بالبلوتوث أو RF فقط لا يمكن التحكم بها بالأشعة تحت الحمراء.",
                    color = AppTextMuted,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

@Composable
private fun AcProtocolRow(protocol: AcProtocol, onSave: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppSurfaceHigh, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(protocol.displayName, color = AppText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(protocol.note, color = AppTextMuted, fontSize = 11.sp)
        }
        TextButton(onClick = onSave) { Text("إضافة") }
    }
}

@Composable
private fun CodeSetRow(
    codeSet: IrdbRepository.CodeSet,
    title: String,
    subtitle: String,
    isUniversal: Boolean,
    onTest: () -> Unit,
    onSave: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(
                if (isUniversal) Color(0xFF1B2440) else AppSurface,
                RoundedCornerShape(16.dp),
            )
            .padding(14.dp),
    ) {
        Text(title, color = AppText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Text(subtitle, color = AppTextMuted, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onTest) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("اختبار")
            }
            TextButton(onClick = onSave) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("استخدام")
            }
        }
    }
}

@Composable
private fun ScanDialog(
    state: AddDeviceUiState,
    onSave: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
) {
    val item = state.scanItem
    AlertDialog(
        onDismissRequest = { },
        confirmButton = {
            Button(onClick = onSave) { Text("هذا يعمل — احفظه") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onNext) { Text("التالي") }
                TextButton(onClick = onStop) { Text("إيقاف", color = AppTextMuted) }
            }
        },
        title = { Text(if (state.scanning) "البحث التلقائي" else "هل يعمل الكود؟") },
        text = {
            Column {
                Text(
                    text = item?.brand ?: "ماركة غير معروفة",
                    color = AppText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
                Text(item?.model.orEmpty(), color = AppTextMuted, fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = {
                        if (state.scanTotal == 0) 0f
                        else state.scanPosition.toFloat() / state.scanTotal
                    },
                    modifier = Modifier.fillMaxWidth(),
                    color = AppPrimary,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "الكود ${state.scanPosition} من ${state.scanTotal}",
                    color = AppTextMuted,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "وجّه الهاتف نحو الجهاز. إذا أضاء الجهاز أو انطفأ عند إرسال الكود فاضغط «هذا يعمل».",
                    color = AppTextMuted,
                    fontSize = 12.sp,
                )
            }
        },
    )
}
