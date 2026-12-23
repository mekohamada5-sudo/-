package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.DownloadEntity
import com.example.data.local.DownloadRepository
import com.example.data.local.SettingsRepository
import com.example.data.model.ActiveTransferTelemetry
import com.example.data.model.AnalyzedMedia
import com.example.data.model.ConnectionTestResult
import com.example.data.model.DownloadSettings
import com.example.data.model.DownloadStatus
import com.example.data.model.LibraryViewMode
import com.example.data.model.MediaFormatOption
import com.example.data.model.MediaKind
import com.example.data.model.SocialPlatform
import com.example.data.network.MediaAnalyzer
import com.example.data.network.MediaDownloadEngine
import com.example.data.network.PlatformDetector
import com.example.data.util.Formatters
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val route: String) {
    HOME("home"),
    QUEUE("queue"),
    LIBRARY("library"),
    SETTINGS("settings"),
}

data class HomeUiState(
    val urlInput: String = "",
    val isAnalyzing: Boolean = false,
    val errorMessage: String? = null,
    val clipboardUrl: String? = null,
    val analyzedMedia: AnalyzedMedia? = null,
    val currentTab: AppTab = AppTab.HOME,
    val librarySearch: String = "",
    val libraryKindFilter: MediaKind? = null,
    val libraryViewMode: LibraryViewMode = LibraryViewMode.GRID,
    val selectedLibraryItem: DownloadEntity? = null,
    val isTestingServer: Boolean = false,
    val serverTestResult: ConnectionTestResult? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val downloadRepository = DownloadRepository(db.downloadDao())
    private val settingsRepository = SettingsRepository(application)
    private val analyzer = MediaAnalyzer()
    private val downloadEngine = MediaDownloadEngine(
        context = application,
        repository = downloadRepository,
        settingsFlow = settingsRepository.settingsFlow,
    )

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val settings: StateFlow<DownloadSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DownloadSettings())

    val queueDownloads: StateFlow<List<DownloadEntity>> = downloadRepository.queueDownloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completedDownloads: StateFlow<List<DownloadEntity>> = downloadRepository.completedDownloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeCount: StateFlow<Int> = downloadRepository.activeCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val telemetry: StateFlow<Map<Long, ActiveTransferTelemetry>> = downloadEngine.telemetry

    private var lastDismissedClipboard: String? = null

    init {
        downloadEngine.scheduleQueue()
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun updateUrlInput(value: String) {
        _uiState.update { it.copy(urlInput = value, errorMessage = null) }
    }

    fun checkClipboard() {
        viewModelScope.launch {
            val currentSettings = settingsRepository.settingsFlow.first()
            if (!currentSettings.autoDetectClipboard) {
                _uiState.update { it.copy(clipboardUrl = null) }
                return@launch
            }
            val rawClip = readClipboardText() ?: return@launch
            val extracted = PlatformDetector.extractFirstUrl(rawClip) ?: return@launch
            if (extracted != lastDismissedClipboard) {
                _uiState.update { it.copy(clipboardUrl = extracted) }
            }
        }
    }

    fun pasteFromClipboard() {
        val raw = readClipboardText()
        val url = PlatformDetector.extractFirstUrl(raw) ?: raw?.trim()
        if (!url.isNullOrBlank()) {
            _uiState.update { it.copy(urlInput = url, errorMessage = null, clipboardUrl = null) }
        } else {
            _messages.tryEmit("الحافظة فارغة حالياً")
        }
    }

    fun dismissClipboardBanner() {
        lastDismissedClipboard = _uiState.value.clipboardUrl
        _uiState.update { it.copy(clipboardUrl = null) }
    }

    fun handleIncomingShareText(rawText: String?) {
        val url = PlatformDetector.extractFirstUrl(rawText) ?: return
        _uiState.update {
            it.copy(
                currentTab = AppTab.HOME,
                urlInput = url,
                errorMessage = null,
                clipboardUrl = null,
            )
        }
        analyzeUrl(url)
    }

    fun analyzeUrl(rawInput: String) {
        val url = PlatformDetector.extractFirstUrl(rawInput)
        if (url == null || !PlatformDetector.isValidHttpUrl(url)) {
            _uiState.update {
                it.copy(errorMessage = getApplication<Application>().getString(R.string.invalid_url_error))
            }
            return
        }
        _uiState.update {
            it.copy(
                urlInput = url,
                isAnalyzing = true,
                errorMessage = null,
                clipboardUrl = null,
            )
        }
        viewModelScope.launch {
            val currentSettings = settingsRepository.settingsFlow.first()
            val result = analyzer.analyze(url, currentSettings)
            result.onSuccess { media ->
                // Respect "alwaysAskQuality = false" when there is at least one option
                if (!currentSettings.alwaysAskQuality && media.options.isNotEmpty() && !media.requiresExtractorForVideo) {
                    enqueueDownloads(media, listOf(media.options.first()))
                    _uiState.update { it.copy(isAnalyzing = false, analyzedMedia = null) }
                } else {
                    _uiState.update { it.copy(isAnalyzing = false, analyzedMedia = media) }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        errorMessage = err.localizedMessage ?: "تعذر تحليل الرابط، تأكد من الاتصال بالإنترنت",
                    )
                }
            }
        }
    }

    fun dismissAnalysisSheet() {
        _uiState.update { it.copy(analyzedMedia = null) }
    }

    fun enqueueDownloads(media: AnalyzedMedia, options: List<MediaFormatOption>) {
        if (options.isEmpty()) return
        viewModelScope.launch {
            val currentSettings = settingsRepository.settingsFlow.first()
            var addedCount = 0
            var skippedDuplicates = 0

            for (option in options) {
                if (currentSettings.skipDuplicates) {
                    val existing = downloadRepository.findCompletedByDownloadUrl(option.downloadUrl)
                    if (existing != null) {
                        skippedDuplicates++
                        continue
                    }
                }
                val fileName = Formatters.buildOutputFileName(
                    title = media.title,
                    platform = media.platform,
                    qualityLabel = option.qualityBadge,
                    extension = option.extension,
                    template = currentSettings.filenameTemplate,
                )
                val entity = DownloadEntity(
                    title = media.title,
                    fileName = fileName,
                    sourceUrl = media.cleanUrl,
                    downloadUrl = option.downloadUrl,
                    platformId = media.platform.id,
                    mediaKind = option.kind.id,
                    qualityLabel = option.qualityBadge,
                    mimeType = option.mimeType,
                    extension = option.extension,
                    thumbnailUrl = media.thumbnailUrl,
                    totalBytes = option.estimatedBytes,
                    downloadedBytes = 0L,
                    status = DownloadStatus.QUEUED.id,
                    author = media.author,
                )
                downloadRepository.insert(entity)
                addedCount++
            }

            _uiState.update { it.copy(analyzedMedia = null) }
            if (addedCount > 0) {
                downloadEngine.scheduleQueue()
                val msg = if (skippedDuplicates > 0) {
                    "تمت إضافة $addedCount • تم تخطي $skippedDuplicates مكرر"
                } else if (addedCount > 1) {
                    "تمت إضافة $addedCount ملفات إلى قائمة التحميلات"
                } else {
                    getApplication<Application>().getString(R.string.download_queued_toast)
                }
                _messages.tryEmit(msg)
                if (currentSettings.wifiOnly && !downloadEngine.isOnWifi()) {
                    _messages.tryEmit(getApplication<Application>().getString(R.string.wifi_only_warning))
                }
                _uiState.update { it.copy(currentTab = AppTab.QUEUE) }
            } else if (skippedDuplicates > 0) {
                _messages.tryEmit(getApplication<Application>().getString(R.string.duplicate_warning))
            }
        }
    }

    fun redownload(entity: DownloadEntity) {
        viewModelScope.launch {
            val copy = entity.copy(
                id = 0L,
                status = DownloadStatus.QUEUED.id,
                downloadedBytes = 0L,
                errorMessage = null,
                localUri = null,
                createdAt = System.currentTimeMillis(),
                completedAt = null,
            )
            downloadRepository.insert(copy)
            downloadEngine.scheduleQueue()
            _messages.tryEmit("تمت إعادة إضافة الملف إلى قائمة التحميلات")
            _uiState.update { it.copy(currentTab = AppTab.QUEUE) }
        }
    }

    fun pauseDownload(id: Long) = downloadEngine.pauseDownload(id)
    fun resumeDownload(id: Long) = downloadEngine.resumeDownload(id)
    fun cancelDownload(id: Long) = downloadEngine.cancelAndDelete(id)
    fun pauseAll() = downloadEngine.pauseAll()
    fun resumeAll() = downloadEngine.resumeAll()

    fun clearFailed() {
        viewModelScope.launch {
            downloadRepository.clearFailed()
            _messages.tryEmit("تم مسح العناصر الفاشلة")
        }
    }

    fun clearCompletedHistory() {
        viewModelScope.launch {
            downloadRepository.clearCompleted()
            _messages.tryEmit("تم مسح سجل المكتبة المكتمل")
        }
    }

    fun deleteLibraryItem(entity: DownloadEntity, deleteFileFromDevice: Boolean) {
        viewModelScope.launch {
            if (deleteFileFromDevice && !entity.localUri.isNullOrBlank()) {
                runCatching {
                    getApplication<Application>().contentResolver.delete(
                        Uri.parse(entity.localUri),
                        null,
                        null,
                    )
                }
            }
            downloadRepository.deleteById(entity.id)
            _messages.tryEmit(
                if (deleteFileFromDevice) "تم حذف السجل والملف من جهازك" else "تم حذف السجل فقط"
            )
        }
    }

    fun updateLibrarySearch(q: String) {
        _uiState.update { it.copy(librarySearch = q) }
    }

    fun updateLibraryKindFilter(kind: MediaKind?) {
        _uiState.update { it.copy(libraryKindFilter = kind) }
    }

    fun toggleLibraryViewMode() {
        _uiState.update {
            it.copy(
                libraryViewMode = if (it.libraryViewMode == LibraryViewMode.GRID) {
                    LibraryViewMode.LIST
                } else {
                    LibraryViewMode.GRID
                }
            )
        }
    }

    fun selectLibraryItem(item: DownloadEntity?) {
        _uiState.update { it.copy(selectedLibraryItem = item) }
    }

    fun updateSettings(transform: (DownloadSettings) -> DownloadSettings) {
        viewModelScope.launch {
            settingsRepository.update(transform)
            downloadEngine.scheduleQueue()
        }
    }

    fun testServerConnection(endpoint: String, apiKey: String) {
        _uiState.update { it.copy(isTestingServer = true, serverTestResult = null) }
        viewModelScope.launch {
            val result = analyzer.testCobaltEndpoint(endpoint, apiKey)
            _uiState.update { it.copy(isTestingServer = false, serverTestResult = result) }
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            settingsRepository.resetDefaults()
            _uiState.update { it.copy(serverTestResult = null) }
            _messages.tryEmit(getApplication<Application>().getString(R.string.settings_reset_done))
        }
    }

    fun copyToClipboard(text: String) {
        val cm = getApplication<Application>().getSystemService(ClipboardManager::class.java)
        cm?.setPrimaryClip(ClipData.newPlainText("url", text))
        _messages.tryEmit(getApplication<Application>().getString(R.string.copied_to_clipboard))
    }

    fun openInBrowser(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            getApplication<Application>().startActivity(intent)
        }.onFailure {
            _messages.tryEmit("تعذر فتح الرابط في المتصفح")
        }
    }

    fun openDownloadedFile(entity: DownloadEntity) {
        val uriStr = entity.localUri
        if (uriStr.isNullOrBlank()) {
            openInBrowser(entity.sourceUrl)
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(uriStr), entity.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            getApplication<Application>().startActivity(intent)
        }.onFailure {
            _messages.tryEmit("لا يوجد تطبيق متاح لفتح هذا النوع من الملفات")
        }
    }

    fun shareDownloadedFile(entity: DownloadEntity) {
        val uriStr = entity.localUri
        runCatching {
            val intent = if (!uriStr.isNullOrBlank()) {
                Intent(Intent.ACTION_SEND).apply {
                    type = entity.mimeType
                    putExtra(Intent.EXTRA_STREAM, Uri.parse(uriStr))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, entity.sourceUrl)
                }
            }
            val chooser = Intent.createChooser(intent, entity.title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            getApplication<Application>().startActivity(chooser)
        }.onFailure {
            _messages.tryEmit("تعذر مشاركة الملف")
        }
    }

    private fun readClipboardText(): String? {
        return try {
            val cm = getApplication<Application>().getSystemService(ClipboardManager::class.java) ?: return null
            if (!cm.hasPrimaryClip()) return null
            cm.primaryClip?.getItemAt(0)?.text?.toString()
        } catch (_: Exception) {
            null
        }
    }
}
