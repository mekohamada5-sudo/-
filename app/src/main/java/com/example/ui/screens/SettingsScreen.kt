package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AudioBitrateOption
import com.example.data.model.AudioFormatOption
import com.example.data.model.ConnectionTestResult
import com.example.data.model.DownloadModeOption
import com.example.data.model.DownloadSettings
import com.example.data.model.FilenameTemplate
import com.example.data.model.ImageFormatOption
import com.example.data.model.SpeedLimitOption
import com.example.data.model.UserAgentPreset
import com.example.data.model.VideoCodecOption
import com.example.data.model.VideoQualityOption
import com.example.data.util.Formatters
import com.example.ui.components.StudioCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VibrantCoral
import kotlin.math.roundToInt

private sealed interface ActivePickerDialog {
    data object VideoQuality : ActivePickerDialog
    data object VideoCodec : ActivePickerDialog
    data object AudioFormat : ActivePickerDialog
    data object AudioBitrate : ActivePickerDialog
    data object DownloadMode : ActivePickerDialog
    data object ImageFormat : ActivePickerDialog
    data object SpeedLimit : ActivePickerDialog
    data object UserAgent : ActivePickerDialog
    data object FilenameTemplate : ActivePickerDialog
    data object ThemeMode : ActivePickerDialog
    data object FolderName : ActivePickerDialog
    data object ResetConfirm : ActivePickerDialog
    data object ClearHistoryConfirm : ActivePickerDialog
}

@Composable
fun SettingsScreen(
    settings: DownloadSettings,
    completedCount: Int,
    totalDownloadedBytes: Long,
    isTestingServer: Boolean,
    serverTestResult: ConnectionTestResult?,
    onUpdateSettings: ((DownloadSettings) -> DownloadSettings) -> Unit,
    onTestServer: (String, String) -> Unit,
    onClearCompletedHistory: () -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeDialog by remember { mutableStateOf<ActivePickerDialog?>(null) }
    var endpointDraft by remember(settings.customApiEndpoint) { mutableStateOf(settings.customApiEndpoint) }
    var apiKeyDraft by remember(settings.customApiKey) { mutableStateOf(settings.customApiKey) }

    LaunchedEffect(settings.customApiEndpoint) {
        if (endpointDraft != settings.customApiEndpoint) endpointDraft = settings.customApiEndpoint
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onUpdateSettings { it.copy(notificationsEnabled = granted) }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "تحكم كامل في الجودات، السرعة، التخزين، ومحرك الاستخراج",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 1. Quality & Media
            item {
                SettingsGroupCard(title = stringResource(R.string.section_quality)) {
                    SettingsOptionRow(
                        icon = Icons.Rounded.HighQuality,
                        title = "جودة الفيديو الافتراضية",
                        value = settings.defaultVideoQuality.labelAr,
                        onClick = { activeDialog = ActivePickerDialog.VideoQuality },
                    )
                    DividerRow()
                    SettingsOptionRow(
                        icon = Icons.Rounded.VideoSettings,
                        title = "ترميز الفيديو (Codec)",
                        value = settings.defaultVideoCodec.labelAr,
                        onClick = { activeDialog = ActivePickerDialog.VideoCodec },
                    )
                    DividerRow()
                    SettingsOptionRow(
                        icon = Icons.Rounded.AutoMode,
                        title = "وضع التحميل المفضل",
                        value = settings.defaultDownloadMode.labelAr,
                        onClick = { activeDialog = ActivePickerDialog.DownloadMode },
                    )
                    DividerRow()
                    SettingsOptionRow(
                        icon = Icons.Rounded.Audiotrack,
                        title = "صيغة الصوت",
                        value = settings.defaultAudioFormat.labelAr,
                        onClick = { activeDialog = ActivePickerDialog.AudioFormat },
                    )
                    DividerRow()
                    SettingsOptionRow(
                        icon = Icons.Rounded.Audiotrack,
                        title = "معدل بت الصوت (Bitrate)",
                        value = settings.defaultAudioBitrate.labelAr,
                        onClick = { activeDialog = ActivePickerDialog.AudioBitrate },
                    )
                    DividerRow()
                    SettingsOptionRow(
                        icon = Icons.Rounded.Image,
                        title = "صيغة الصور المفضلة",
                        value = settings.imageFormat.labelAr,
                        onClick = { activeDialog = ActivePickerDialog.ImageFormat },
                    )
                    DividerRow()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Layers,
                        title = "السؤال عن الجودة قبل كل تحميل",
                        subtitle = "عرض نافذة اختيار الجودة والصيغة دائماً",
                        checked = settings.alwaysAskQuality,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(alwaysAskQuality = v) } },
                    )
                }
            }

            // 2. Network & Performance
            item {
                SettingsGroupCard(title = stringResource(R.string.section_network)) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Wifi,
                        title = "التحميل عبر Wi-Fi فقط",
                        subtitle = "توفير بيانات الهاتف وإيقاف التحميل على الشبكة الخلوية",
                        checked = settings.wifiOnly,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(wifiOnly = v) } },
                    )
                    DividerRow()
                    SettingsSliderRow(
                        icon = Icons.Rounded.Layers,
                        title = "عدد التحميلات المتزامنة",
                        valueLabel = "${settings.maxConcurrentDownloads}",
                        value = settings.maxConcurrentDownloads.toFloat(),
                        range = 1f..5f,
                        steps = 3,
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(maxConcurrentDownloads = v.roundToInt()) }
                        },
                    )
                    DividerRow()
                    SettingsOptionRow(
                        icon = Icons.Rounded.Speed,
                        title = "الحد الأقصى للسرعة",
                        value = settings.speedLimit.labelAr,
                        onClick = { activeDialog = ActivePickerDialog.SpeedLimit },
                    )
                    DividerRow()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Replay,
                        title = "إعادة المحاولة تلقائياً عند الفشل",
                        subtitle = "المحاولة حتى ${settings.retryCount} مرات عند انقطاع الشبكة",
                        checked = settings.autoRetry,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoRetry = v) } },
                    )
                    if (settings.autoRetry) {
                        SettingsSliderRow(
                            icon = Icons.Rounded.Replay,
                            title = "عدد محاولات الإعادة",
                            valueLabel = "${settings.retryCount}×",
                            value = settings.retryCount.toFloat(),
                            range = 1f..5f,
                            steps = 3,
                            onValueChange = { v ->
                                onUpdateSettings { it.copy(retryCount = v.roundToInt()) }
                            },
                        )
                    }
                    DividerRow()
                    SettingsSliderRow(
                        icon = Icons.Rounded.Timer,
                        title = "مهلة الاتصال بالخادم",
                        valueLabel = "${settings.timeoutSeconds} ث",
                        value = settings.timeoutSeconds.toFloat(),
                        range = 15f..90f,
                        steps = 4,
                        onValueChange = { v ->
                            val snapped = ((v / 15f).roundToInt() * 15).coerceIn(15, 90)
                            onUpdateSettings { it.copy(timeoutSeconds = snapped) }
                        },
                    )
                    DividerRow()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.LinkOff,
                        title = "تنظيف معاملات التتبع تلقائياً",
                        subtitle = "إزالة utm_* و igsh و si من الروابط قبل الفحص",
                        checked = settings.stripTrackingParams,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(stripTrackingParams = v) } },
                    )
                    DividerRow()
                    SettingsOptionRow(
                        icon = Icons.Rounded.Public,
                        title = "هوية المتصفح (User-Agent)",
                        value = settings.userAgentPreset.labelAr,
                        onClick = { activeDialog = ActivePickerDialog.UserAgent },
                    )
                }
            }

            // 3. Storage & File Organization
            item {
                SettingsGroupCard(title = stringResource(R.string.section_storage)) {
                    SettingsOptionRow(
                        icon = Icons.Rounded.Folder,
                        title = "اسم المجلد الفرعي للحفظ",
                        value = settings.folderName,
                        onClick = { activeDialog = ActivePickerDialog.FolderName },
                    )
                    DividerRow()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Folder,
                        title = "تنظيم الملفات حسب المنصة",
                        subtitle = "مثال: Movies/${settings.folderName}/YouTube/",
                        checked = settings.organizeByPlatform,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(organizeByPlatform = v) } },
                    )
                    DividerRow()
                    SettingsOptionRow(
                        icon = Icons.Rounded.DriveFileRenameOutline,
                        title = "قالب تسمية الملفات",
                        value = settings.filenameTemplate.labelAr,
                        onClick = { activeDialog = ActivePickerDialog.FilenameTemplate },
                    )
                    DividerRow()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Info,
                        title = "تضمين البيانات الوصفية والغلاف",
                        subtitle = "تُمرَّر لخادم الاستخراج عند توفرها",
                        checked = settings.embedMetadata,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(embedMetadata = v) } },
                    )
                    DividerRow()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.CleaningServices,
                        title = "تخطي التحميلات المكررة",
                        subtitle = "منع إعادة تحميل نفس الرابط المكتمل مسبقاً",
                        checked = settings.skipDuplicates,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(skipDuplicates = v) } },
                    )
                    DividerRow()
                    SettingsOptionRow(
                        icon = Icons.Rounded.DeleteSweep,
                        title = "مسح سجل المكتبة المكتمل",
                        value = "$completedCount • ${Formatters.formatBytes(totalDownloadedBytes)}",
                        accent = VibrantCoral,
                        onClick = { activeDialog = ActivePickerDialog.ClearHistoryConfirm },
                    )
                }
            }

            // 4. Advanced Extraction Engine (Cobalt API + FxTwitter)
            item {
                SettingsGroupCard(title = stringResource(R.string.section_engine)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Hub,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "خادم Cobalt المخصص (اختياري)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = "اربط رابط خادم Cobalt خاص بك لاستخراج فيديوهات يوتيوب وإنستغرام وفيسبوك وتيك توك بجودات حتى 4K و MP3 مباشرة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = endpointDraft,
                            onValueChange = { endpointDraft = it },
                            label = { Text("رابط الخادم (HTTPS)") },
                            placeholder = { Text("https://cobalt.example.com") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_cobalt_endpoint_input"),
                        )
                        OutlinedTextField(
                            value = apiKeyDraft,
                            onValueChange = { apiKeyDraft = it },
                            label = { Text("مفتاح API (اختياري)") },
                            leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_cobalt_key_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onTestServer(endpointDraft, apiKeyDraft) },
                                enabled = !isTestingServer && endpointDraft.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_test_server_button"),
                            ) {
                                if (isTestingServer) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Text(stringResource(R.string.test_connection))
                                }
                            }
                            Button(
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(
                                            customApiEndpoint = endpointDraft.trim(),
                                            customApiKey = apiKeyDraft.trim(),
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_save_server_button"),
                            ) {
                                Text(stringResource(R.string.save_endpoint))
                            }
                        }

                        if (serverTestResult != null) {
                            Surface(
                                color = if (serverTestResult.success) {
                                    MintEmerald.copy(alpha = 0.14f)
                                } else {
                                    VibrantCoral.copy(alpha = 0.14f)
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (serverTestResult.success) MintEmerald.copy(alpha = 0.4f) else VibrantCoral.copy(alpha = 0.4f),
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = if (serverTestResult.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (serverTestResult.success) MintEmerald else VibrantCoral,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = serverTestResult.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                    DividerRow()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.AlternateEmail,
                        title = "تفعيل مستخرج إكس / تويتر (FxTwitter)",
                        subtitle = "استخراج الفيديوهات والصور العامة من منشورات X تلقائياً",
                        checked = settings.useFxTwitterHelper,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(useFxTwitterHelper = v) } },
                    )
                    DividerRow()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.WaterDrop,
                        title = "تفضيل التحميل بدون علامة مائية",
                        subtitle = "يُطبّق عند توفر خيار بدون علامة مائية من الخادم",
                        checked = settings.disableWatermark,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(disableWatermark = v) } },
                    )
                }
            }

            // 5. Appearance & UX
            item {
                SettingsGroupCard(title = stringResource(R.string.section_appearance)) {
                    SettingsOptionRow(
                        icon = Icons.Rounded.DarkMode,
                        title = "المظهر (Theme)",
                        value = when (settings.themeMode) {
                            ThemeMode.SYSTEM -> "تلقائي (حسب النظام)"
                            ThemeMode.DARK -> "داكن (Obsidian)"
                            ThemeMode.LIGHT -> "فاتح"
                        },
                        onClick = { activeDialog = ActivePickerDialog.ThemeMode },
                    )
                    DividerRow()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.ContentPaste,
                        title = "اكتشاف الروابط من الحافظة تلقائياً",
                        subtitle = "إظهار شريط تحليل سريع عند فتح التطبيق",
                        checked = settings.autoDetectClipboard,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoDetectClipboard = v) } },
                    )
                    DividerRow()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Notifications,
                        title = "إشعارات اكتمال التحميل",
                        subtitle = "تنبيه فوري عند انتهاء أو فشل أي ملف",
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onUpdateSettings { it.copy(notificationsEnabled = enabled) }
                            }
                        },
                    )
                    DividerRow()
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Vibration,
                        title = "الاهتزاز الخفيف (Haptic Feedback)",
                        subtitle = "استجابة لمسية عند بدء التحميل أو النسخ",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hapticFeedback = v) } },
                    )
                }
            }

            // 6. About & Reset
            item {
                SettingsGroupCard(title = stringResource(R.string.section_about)) {
                    SettingsOptionRow(
                        icon = Icons.Rounded.Info,
                        title = stringResource(R.string.app_name),
                        value = "الإصدار 1.0.0",
                        onClick = {},
                    )
                    DividerRow()
                    SettingsOptionRow(
                        icon = Icons.Rounded.RestartAlt,
                        title = stringResource(R.string.settings_reset),
                        value = "إعادة تعيين",
                        accent = VibrantCoral,
                        onClick = { activeDialog = ActivePickerDialog.ResetConfirm },
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Picker Dialogs
    when (activeDialog) {
        ActivePickerDialog.VideoQuality -> SingleChoiceDialog(
            title = "جودة الفيديو الافتراضية",
            options = VideoQualityOption.entries.map { it to it.labelAr },
            selected = settings.defaultVideoQuality,
            onSelect = { opt ->
                onUpdateSettings { it.copy(defaultVideoQuality = opt) }
                activeDialog = null
            },
            onDismiss = { activeDialog = null },
        )
        ActivePickerDialog.VideoCodec -> SingleChoiceDialog(
            title = "ترميز الفيديو (Codec)",
            options = VideoCodecOption.entries.map { it to it.labelAr },
            selected = settings.defaultVideoCodec,
            onSelect = { opt ->
                onUpdateSettings { it.copy(defaultVideoCodec = opt) }
                activeDialog = null
            },
            onDismiss = { activeDialog = null },
        )
        ActivePickerDialog.AudioFormat -> SingleChoiceDialog(
            title = "صيغة الصوت",
            options = AudioFormatOption.entries.map { it to it.labelAr },
            selected = settings.defaultAudioFormat,
            onSelect = { opt ->
                onUpdateSettings { it.copy(defaultAudioFormat = opt) }
                activeDialog = null
            },
            onDismiss = { activeDialog = null },
        )
        ActivePickerDialog.AudioBitrate -> SingleChoiceDialog(
            title = "معدل بت الصوت (Bitrate)",
            options = AudioBitrateOption.entries.map { it to it.labelAr },
            selected = settings.defaultAudioBitrate,
            onSelect = { opt ->
                onUpdateSettings { it.copy(defaultAudioBitrate = opt) }
                activeDialog = null
            },
            onDismiss = { activeDialog = null },
        )
        ActivePickerDialog.DownloadMode -> SingleChoiceDialog(
            title = "وضع التحميل المفضل",
            options = DownloadModeOption.entries.map { it to it.labelAr },
            selected = settings.defaultDownloadMode,
            onSelect = { opt ->
                onUpdateSettings { it.copy(defaultDownloadMode = opt) }
                activeDialog = null
            },
            onDismiss = { activeDialog = null },
        )
        ActivePickerDialog.ImageFormat -> SingleChoiceDialog(
            title = "صيغة الصور المفضلة",
            options = ImageFormatOption.entries.map { it to it.labelAr },
            selected = settings.imageFormat,
            onSelect = { opt ->
                onUpdateSettings { it.copy(imageFormat = opt) }
                activeDialog = null
            },
            onDismiss = { activeDialog = null },
        )
        ActivePickerDialog.SpeedLimit -> SingleChoiceDialog(
            title = "الحد الأقصى لسرعة التحميل",
            options = SpeedLimitOption.entries.map { it to it.labelAr },
            selected = settings.speedLimit,
            onSelect = { opt ->
                onUpdateSettings { it.copy(speedLimit = opt) }
                activeDialog = null
            },
            onDismiss = { activeDialog = null },
        )
        ActivePickerDialog.UserAgent -> SingleChoiceDialog(
            title = "هوية المتصفح (User-Agent)",
            options = UserAgentPreset.entries.map { it to it.labelAr },
            selected = settings.userAgentPreset,
            onSelect = { opt ->
                onUpdateSettings { it.copy(userAgentPreset = opt) }
                activeDialog = null
            },
            onDismiss = { activeDialog = null },
        )
        ActivePickerDialog.FilenameTemplate -> SingleChoiceDialog(
            title = "قالب تسمية الملفات",
            options = FilenameTemplate.entries.map { it to "${it.labelAr}\n(${it.preview})" },
            selected = settings.filenameTemplate,
            onSelect = { opt ->
                onUpdateSettings { it.copy(filenameTemplate = opt) }
                activeDialog = null
            },
            onDismiss = { activeDialog = null },
        )
        ActivePickerDialog.ThemeMode -> SingleChoiceDialog(
            title = "اختر المظهر",
            options = listOf(
                ThemeMode.DARK to "داكن (Obsidian)",
                ThemeMode.LIGHT to "فاتح",
                ThemeMode.SYSTEM to "تلقائي (حسب النظام)",
            ),
            selected = settings.themeMode,
            onSelect = { opt ->
                onUpdateSettings { it.copy(themeMode = opt) }
                activeDialog = null
            },
            onDismiss = { activeDialog = null },
        )
        ActivePickerDialog.FolderName -> {
            var draft by remember(settings.folderName) { mutableStateOf(settings.folderName) }
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("اسم المجلد الفرعي") },
                text = {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        singleLine = true,
                        label = { Text("مثال: MediaPro") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val clean = draft.replace(Regex("[^a-zA-Z0-9_-]"), "").ifBlank { "MediaPro" }
                            onUpdateSettings { it.copy(folderName = clean) }
                            activeDialog = null
                        }
                    ) { Text("حفظ") }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("إلغاء") }
                },
            )
        }
        ActivePickerDialog.ClearHistoryConfirm -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("مسح سجل المكتبة") },
                text = { Text("سيتم حذف سجلات التحميل المكتملة من التطبيق فقط مع بقاء الملفات محفوظة في المعرض.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onClearCompletedHistory()
                            activeDialog = null
                        }
                    ) { Text("مسح السجل", color = VibrantCoral) }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("إلغاء") }
                },
            )
        }
        ActivePickerDialog.ResetConfirm -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("استعادة الإعدادات الافتراضية") },
                text = { Text("هل تريد إعادة جميع الخيارات والإعدادات إلى قيمها الافتراضية؟") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onResetDefaults()
                            activeDialog = null
                        }
                    ) { Text("استعادة", color = VibrantCoral) }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) { Text("إلغاء") }
                },
            )
        }
        null -> {}
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        StudioCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun DividerRow() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(horizontal = 14.dp),
    )
}

@Composable
private fun SettingsOptionRow(
    icon: ImageVector,
    title: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronLeft,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsSliderRow(
    icon: ImageVector,
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
        )
    }
}

@Composable
private fun <T> SingleChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(value) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = value == selected, onClick = { onSelect(value) })
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        },
    )
}
