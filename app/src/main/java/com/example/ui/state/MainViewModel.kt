package com.example.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BootLogEntry
import com.example.data.model.BridgeMode
import com.example.data.model.ChannelsUiState
import com.example.data.model.ConsoleEntry
import com.example.data.model.DeviceReport
import com.example.data.model.EnvironmentProfile
import com.example.data.model.GraphicsRenderer
import com.example.data.model.RootfsImage
import com.example.data.repository.UDroidRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = UDroidRepository(application)

    val darkMode: StateFlow<Boolean> = repository.prefs.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val phantomAcknowledged: StateFlow<Boolean> = repository.prefs.phantomAckFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val environments: StateFlow<List<EnvironmentProfile>> = repository.environments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val importedImages: StateFlow<List<RootfsImage>> = repository.importedImages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _deviceReport = MutableStateFlow(repository.inspectDevice())
    val deviceReport: StateFlow<DeviceReport> = _deviceReport.asStateFlow()

    private val _channelsState = MutableStateFlow<ChannelsUiState>(ChannelsUiState.Idle)
    val channelsState: StateFlow<ChannelsUiState> = _channelsState.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var consoleIdSeq = 1L
    private val _consoleEntries = MutableStateFlow(
        listOf(
            ConsoleEntry(
                id = consoleIdSeq++,
                isCommand = false,
                text = "uDroid User-Space Console v1.0\n" +
                    "Host: ${_deviceReport.value.manufacturer} ${_deviceReport.value.model} (${_deviceReport.value.primaryAbi})\n" +
                    "Kernel: ${_deviceReport.value.kernelVersion}\n" +
                    "Type 'help' or 'udroid check' to start."
            )
        )
    )
    val consoleEntries: StateFlow<List<ConsoleEntry>> = _consoleEntries.asStateFlow()

    private val _isRunningCommand = MutableStateFlow(false)
    val isRunningCommand: StateFlow<Boolean> = _isRunningCommand.asStateFlow()

    fun toggleTheme() {
        viewModelScope.launch {
            repository.prefs.setDarkMode(!darkMode.value)
        }
    }

    fun setPhantomAcknowledged(ack: Boolean) {
        viewModelScope.launch {
            repository.prefs.setPhantomAcknowledged(ack)
        }
    }

    fun rescanDevice() {
        _deviceReport.value = repository.inspectDevice()
        _statusMessage.value = "اسکن سخت‌افزار به‌روزرسانی شد (امتیاز آمادگی: ${_deviceReport.value.readinessScore} از ۱۰۰)"
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun fetchUbportsChannels() {
        if (_channelsState.value is ChannelsUiState.Loading) return
        viewModelScope.launch {
            _channelsState.value = ChannelsUiState.Loading
            repository.fetchUbportsChannels()
                .onSuccess { list ->
                    _channelsState.value = ChannelsUiState.Success(
                        channels = list,
                        fetchedAt = System.currentTimeMillis()
                    )
                }
                .onFailure { err ->
                    _channelsState.value = ChannelsUiState.Error(
                        messageFa = "دریافت فهرست کانال‌ها از سرور UBports انجام نشد.",
                        technicalDetail = err.message ?: err::class.java.simpleName
                    )
                }
        }
    }

    fun importLocalRootfs(uri: Uri, onImported: ((RootfsImage) -> Unit)? = null) {
        viewModelScope.launch {
            _isImporting.value = true
            repository.importLocalRootfs(uri)
                .onSuccess { img ->
                    _statusMessage.value = "فایل ${img.displayName} با موفقیت ثبت و بررسی SHA-256 شد."
                    onImported?.invoke(img)
                }
                .onFailure { err ->
                    _statusMessage.value = "خطا در خواندن فایل: ${err.message}"
                }
            _isImporting.value = false
        }
    }

    fun deleteImportedImage(id: Long) {
        viewModelScope.launch {
            repository.deleteImportedImage(id)
        }
    }

    fun createEnvironment(
        name: String,
        channelOrSource: String,
        rootfsImageId: Long?,
        bridgeMode: BridgeMode,
        renderer: GraphicsRenderer,
        ramLimitMb: Int,
        resolution: String,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val profile = EnvironmentProfile(
                name = name.trim().ifEmpty { "Ubuntu Touch 24.04" },
                channelOrSource = channelOrSource.ifBlank { "24.04-1.x/arm64/android9plus/devel" },
                rootfsImageId = rootfsImageId,
                bridgeModeId = bridgeMode.id,
                rendererId = renderer.id,
                ramLimitMb = ramLimitMb,
                resolution = resolution,
                status = if (rootfsImageId != null) "READY" else "NEEDS_ROOTFS"
            )
            val id = repository.createEnvironment(profile, _deviceReport.value)
            _statusMessage.value = "محیط «${profile.name}» ذخیره شد."
            onCreated(id)
        }
    }

    fun deleteEnvironment(id: Long) {
        viewModelScope.launch {
            repository.deleteEnvironment(id)
            _statusMessage.value = "محیط حذف شد."
        }
    }

    fun observeEnvironment(id: Long): Flow<EnvironmentProfile?> = repository.observeEnvironment(id)

    fun observeLogs(envId: Long): Flow<List<BootLogEntry>> = repository.observeLogs(envId)

    fun runPreflightCheck(profile: EnvironmentProfile) {
        viewModelScope.launch {
            val freshReport = repository.inspectDevice()
            _deviceReport.value = freshReport
            repository.runPreflightCheck(profile, freshReport)
            _statusMessage.value = "بررسی پیش از بوت ثبت شد."
        }
    }

    fun buildPrepScript(profile: EnvironmentProfile): String = repository.buildPrepScript(profile)

    fun runConsoleCommand(command: String) {
        val trimmed = command.trim()
        if (trimmed.isEmpty() || _isRunningCommand.value) return
        viewModelScope.launch {
            _isRunningCommand.value = true
            _consoleEntries.update {
                it + ConsoleEntry(id = consoleIdSeq++, isCommand = true, text = trimmed)
            }
            val result = repository.executeCommand(trimmed, _deviceReport.value)
            if (result.clearScreen) {
                _consoleEntries.value = listOf(
                    ConsoleEntry(id = consoleIdSeq++, isCommand = false, text = "Screen cleared.")
                )
            } else if (result.text.isNotEmpty()) {
                _consoleEntries.update {
                    it + ConsoleEntry(
                        id = consoleIdSeq++,
                        isCommand = false,
                        text = result.text,
                        isError = result.isError
                    )
                }
            }
            _isRunningCommand.value = false
        }
    }

    fun clearConsole() {
        _consoleEntries.value = listOf(
            ConsoleEntry(id = consoleIdSeq++, isCommand = false, text = "uDroid Console ready. Type 'help'.")
        )
    }
}
