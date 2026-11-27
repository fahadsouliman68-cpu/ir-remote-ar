package com.irremote.ar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.irremote.ar.core.data.IrdbRepository
import com.irremote.ar.core.ir.IrController
import com.irremote.ar.feature.adddevice.AddDeviceScreen
import com.irremote.ar.feature.devices.HomeScreen
import com.irremote.ar.feature.remote.RemoteScreen
import com.irremote.ar.core.ui.AppSecondary
import com.irremote.ar.core.ui.AppText
import com.irremote.ar.core.ui.AppTextMuted
import com.irremote.ar.core.data.model.DeviceType
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    private val irController: IrController,
    private val irdbRepository: IrdbRepository,
) : ViewModel() {

    private val _irAvailable = MutableStateFlow(irController.isIrAvailable())
    val irAvailable: StateFlow<Boolean> = _irAvailable.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { irdbRepository.ensureLoaded() }
        }
    }
}

@Composable
fun AppRoot(viewModel: AppViewModel = hiltViewModel()) {
    val irAvailable by viewModel.irAvailable.collectAsStateWithLifecycle()
    if (irAvailable) {
        AppNavHost()
    } else {
        IrUnavailableScreen()
    }
}

@Composable
private fun AppNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                onOpenDevice = { id -> navController.navigate("remote/$id") },
                onAddDevice = { type -> navController.navigate("add/${type.key}") },
            )
        }
        composable(
            route = "add/{type}",
            arguments = listOf(navArgument("type") { type = NavType.StringType }),
        ) { entry ->
            val typeKey = entry.arguments?.getString("type")
            AddDeviceScreen(
                initialType = DeviceType.fromKey(typeKey),
                onBack = { navController.popBackStack() },
                onDeviceSaved = { deviceId ->
                    navController.popBackStack("home", inclusive = false)
                    navController.navigate("remote/$deviceId")
                },
            )
        }
        composable(
            route = "remote/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val deviceId = entry.arguments?.getLong("id") ?: 0L
            RemoteScreen(
                deviceId = deviceId,
                onBack = { navController.popBackStack() },
            )
        }
    }
}

/** شاشة الجهاز غير المدعوم: شرح أنيق بدون أي أزرار وهمية. */
@Composable
fun IrUnavailableScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .background(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFF25304A), Color(0xFF121722))
                        ),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.BluetoothDisabled,
                    contentDescription = null,
                    tint = AppSecondary,
                    modifier = Modifier.size(52.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = "جهازك لا يدعم الأشعة تحت الحمراء",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = AppText,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "هذا التطبيق يتحكم بالأجهزة عبر مُرسِل الأشعة تحت الحمراء (IR Blaster) الموجود في الهاتف. لم نجد هذا المُرسِل في جهازك، لذلك لا يمكن إرسال أوامر التحكم.",
                color = AppTextMuted,
                textAlign = TextAlign.Center,
                lineHeight = 24.sp,
            )
            Spacer(Modifier.height(24.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF141A28)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "ملاحظات مهمة",
                        color = AppText,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "• الأجهزة التي تعمل بالبلوتوث أو RF فقط لا يمكن التحكم بها بالأشعة تحت الحمراء.\n" +
                            "• بعض الهواتف لا تحتوي على مُرسِل IR أصلاً، وهذا قيد في العتاد وليس في التطبيق.\n" +
                            "• يمكنك استخدام التطبيق على هاتف آخر يحتوي على مُرسِل IR.",
                        color = AppTextMuted,
                        lineHeight = 22.sp,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = Color(0xFF3A455C),
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

