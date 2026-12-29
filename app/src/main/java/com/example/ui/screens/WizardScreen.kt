package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BridgeMode
import com.example.data.model.ChannelsUiState
import com.example.data.model.DeviceReport
import com.example.data.model.GraphicsRenderer
import com.example.data.model.RootfsImage
import com.example.data.system.DeviceProbe
import com.example.ui.components.HardwareCheckRow
import com.example.ui.components.LtrMonoText
import com.example.ui.components.ReadinessGaugeCard
import com.example.ui.components.formatBytes

@Composable
fun WizardScreen(
    report: DeviceReport,
    channelsState: ChannelsUiState,
    importedImages: List<RootfsImage>,
    isImporting: Boolean,
    phantomAck: Boolean,
    onSetPhantomAck: (Boolean) -> Unit,
    onFetchChannels: () -> Unit,
    onImportLocal: (android.net.Uri, (RootfsImage) -> Unit) -> Unit,
    onFinish: (
        name: String,
        channelOrSource: String,
        rootfsImageId: Long?,
        bridgeMode: BridgeMode,
        renderer: GraphicsRenderer,
        ramLimitMb: Int,
        resolution: String
    ) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var envName by remember { mutableStateOf("Ubuntu Touch 24.04") }
    var selectedChannel by remember { mutableStateOf("24.04-1.x/arm64/android9plus/devel") }
    var selectedImageId by remember { mutableStateOf<Long?>(importedImages.firstOrNull()?.id) }
    var selectedBridge by remember { mutableStateOf(BridgeMode.SECCOMP_USERLAND) }
    var selectedRenderer by remember {
        mutableStateOf(
            if (report.hasVulkan) GraphicsRenderer.VULKAN_ANGLE else GraphicsRenderer.PIXMAN_SW
        )
    }
    var ramLimit by remember {
        val defaultRam = (report.totalRamMb / 2L).coerceIn(1536L, 6144L).toFloat()
        mutableStateOf(defaultRam)
    }
    var resolution by remember { mutableStateOf("1080x2400@420") }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportLocal(uri) { imported ->
                selectedImageId = imported.id
                selectedChannel = imported.displayName
            }
        }
    }

    BackHandler {
        if (step > 0) step-- else onBack()
    }

    val stepTitles = listOf(
        stringResource(R.string.wizard_step_1),
        stringResource(R.string.wizard_step_2),
        stringResource(R.string.wizard_step_3),
        stringResource(R.string.wizard_step_4)
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (step > 0) step-- else onBack() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.detail_back)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.wizard_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = stepTitles[step],
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            LinearProgressIndicator(
                progress = { (step + 1) / 4f },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (step) {
                    0 -> {
                        item {
                            ReadinessGaugeCard(
                                score = report.readinessScore,
                                subtitle = "مشابه بررسی اولیه iDroid و PocketNT پیش از دانلود یا بوت."
                            )
                        }
                        items(report.checks, key = { it.id }) { check ->
                            HardwareCheckRow(check)
                        }
                    }

                    1 -> {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = MaterialTheme.shapes.large,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.DeveloperMode, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                        Text("چرا این مرحله لازم است؟", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text(
                                        text = "سیستم‌عامل Ubuntu Touch شامل ده‌ها سرویس پس‌زمینه مانند systemd، dbus و Lomiri است. اندروید ۱۲ و بالاتر به‌طور پیش‌فرض پردازش‌های فرزند را محدود می‌کند و مانند iDroid باید این محدودیت را بردارید.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = report.phantomProcessNote,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        LtrMonoText(
                                            text = DeviceProbe.PHANTOM_ADB_COMMAND,
                                            modifier = Modifier.padding(12.dp),
                                            maxLines = 4
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilledTonalButton(onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                                            }
                                        }) {
                                            Text(stringResource(R.string.btn_open_dev_options))
                                        }
                                        OutlinedButton(onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("uDroid ADB", DeviceProbe.PHANTOM_ADB_COMMAND))
                                            Toast.makeText(context, context.getString(R.string.toast_adb_copied), Toast.LENGTH_SHORT).show()
                                        }) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("کپی ADB")
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSetPhantomAck(!phantomAck) },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = phantomAck,
                                            onCheckedChange = onSetPhantomAck
                                        )
                                        Text(
                                            text = "تنظیم محدودیت پردازش را بررسی یا اعمال کردم.",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { filePicker.launch(arrayOf("*/*")) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("wizard_import_local_button")
                                ) {
                                    if (isImporting) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("وارد کردن Rootfs")
                                }
                                OutlinedButton(
                                    onClick = onFetchChannels,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("wizard_fetch_channels_button")
                                ) {
                                    Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("کانال‌های UBports")
                                }
                            }
                        }

                        if (importedImages.isNotEmpty()) {
                            item {
                                Text("تصاویر محلی شما", style = MaterialTheme.typography.titleMedium)
                            }
                            items(importedImages, key = { it.id }) { img ->
                                val selected = selectedImageId == img.id
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedImageId = img.id
                                            selectedChannel = img.displayName
                                        },
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.surfaceContainer,
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = {
                                                selectedImageId = img.id
                                                selectedChannel = img.displayName
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            LtrMonoText(text = img.displayName, color = MaterialTheme.colorScheme.onSurface)
                                            LtrMonoText(text = "${formatBytes(img.sizeBytes)} • ${img.sha256}")
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text("کانال‌های رسمی (یا پیش‌فرض)", style = MaterialTheme.typography.titleMedium)
                        }

                        val defaultChoices = when (channelsState) {
                            is ChannelsUiState.Success -> channelsState.channels.take(12).map { it.id }
                            else -> listOf(
                                "24.04-1.x/arm64/android9plus/devel",
                                "20.04/arm64/android9plus/stable",
                                "20.04/arm64/android9plus/rc"
                            )
                        }

                        items(defaultChoices) { channelId ->
                            val selected = selectedImageId == null && selectedChannel == channelId
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedImageId = null
                                        selectedChannel = channelId
                                    },
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = {
                                            selectedImageId = null
                                            selectedChannel = channelId
                                        }
                                    )
                                    LtrMonoText(
                                        text = channelId,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (channelsState is ChannelsUiState.Loading) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                }
                            }
                        } else if (channelsState is ChannelsUiState.Error) {
                            item {
                                Text(
                                    text = "${channelsState.messageFa} (${channelsState.technicalDetail})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    3 -> {
                        item {
                            OutlinedTextField(
                                value = envName,
                                onValueChange = { envName = it },
                                label = { Text(stringResource(R.string.field_profile_name)) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_env_name_input")
                            )
                        }
                        item {
                            Text(stringResource(R.string.field_bridge_mode), style = MaterialTheme.typography.titleMedium)
                        }
                        items(BridgeMode.entries) { mode ->
                            val selected = selectedBridge == mode
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedBridge = mode },
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surfaceContainer,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = selected, onClick = { selectedBridge = mode })
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mode.labelFa, style = MaterialTheme.typography.titleMedium)
                                        LtrMonoText(mode.technicalTag, color = MaterialTheme.colorScheme.secondary)
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            mode.descriptionFa,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Text(stringResource(R.string.field_renderer), style = MaterialTheme.typography.titleMedium)
                        }
                        items(GraphicsRenderer.entries) { r ->
                            val selected = selectedRenderer == r
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedRenderer = r },
                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = selected, onClick = { selectedRenderer = r })
                                    Column {
                                        Text(r.labelFa, style = MaterialTheme.typography.bodyLarge)
                                        LtrMonoText(r.tag)
                                    }
                                }
                            }
                        }
                        item {
                            Column {
                                Text(
                                    text = "${stringResource(R.string.field_ram_limit)}: ${ramLimit.toInt()} MB",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Slider(
                                    value = ramLimit,
                                    onValueChange = { ramLimit = it },
                                    valueRange = 1024f..6144f,
                                    steps = 9
                                )
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = resolution,
                                onValueChange = { resolution = it },
                                label = { Text(stringResource(R.string.field_resolution)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { step-- },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.btn_prev))
                        }
                    }
                    Button(
                        onClick = {
                            if (step < 3) {
                                step++
                            } else {
                                onFinish(
                                    envName,
                                    selectedChannel,
                                    selectedImageId,
                                    selectedBridge,
                                    selectedRenderer,
                                    ramLimit.toInt(),
                                    resolution
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag(if (step < 3) "wizard_next_button" else "wizard_finish_button")
                    ) {
                        if (step == 3) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_finish_create))
                        } else {
                            Text(stringResource(R.string.btn_next))
                        }
                    }
                }
            }
        }
    }
}
