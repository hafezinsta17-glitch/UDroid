package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CheckStatus {
    PASS,
    WARN,
    FAIL
}

enum class BridgeMode(val id: String, val labelFa: String, val technicalTag: String, val descriptionFa: String) {
    SECCOMP_USERLAND(
        id = "seccomp_userland",
        labelFa = "پل syscall (الهام از iDroid)",
        technicalTag = "utbridge + seccomp-bpf",
        descriptionFa = "رهگیری فراخوانی‌های سیستمی لینوکس/DBus در فضای کاربری و نگاشت روی هسته اندروید بدون روت."
    ),
    PROOT_CONTAINER(
        id = "proot_container",
        labelFa = "کانتینر PRoot (سبک)",
        technicalTag = "proot + ptrace",
        descriptionFa = "ایزوله‌سازی مسیر ریشه Rootfs اوبونتو تاچ و شبیه‌سازی مجوزهای POSIX بدون تغییر کرنل."
    ),
    HYBRID_WAYLAND(
        id = "hybrid_wayland",
        labelFa = "نشست ترکیبی Wayland/Lomiri",
        technicalTag = "mir/wayland -> surfaceflinger",
        descriptionFa = "اجرای رابط Lomiri روی سوکت Wayland با نگاشت مستقیم به Surface و Vulkan/EGL."
    )
}

enum class GraphicsRenderer(val id: String, val labelFa: String, val tag: String) {
    VULKAN_ANGLE("vulkan_angle", "شتاب سخت‌افزاری Vulkan / ANGLE", "vulkan-zink"),
    GLES_HYBRIS("gles_hybris", "پل OpenGL ES 3.x", "egl-bridge"),
    PIXMAN_SW("pixman_sw", "رندر نرم‌افزاری (سازگار با همه GPUها)", "pixman-sw")
}

@Entity(tableName = "environments")
data class EnvironmentProfile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val channelOrSource: String,
    val rootfsImageId: Long? = null,
    val bridgeModeId: String = BridgeMode.SECCOMP_USERLAND.id,
    val rendererId: String = GraphicsRenderer.VULKAN_ANGLE.id,
    val ramLimitMb: Int = 3072,
    val resolution: String = "1080x2400@420",
    val status: String = "READY", // READY, NEEDS_ROOTFS, VERIFIED
    val createdAt: Long = System.currentTimeMillis(),
    val lastCheckedAt: Long? = null
) {
    val bridgeMode: BridgeMode
        get() = BridgeMode.entries.firstOrNull { it.id == bridgeModeId } ?: BridgeMode.SECCOMP_USERLAND

    val renderer: GraphicsRenderer
        get() = GraphicsRenderer.entries.firstOrNull { it.id == rendererId } ?: GraphicsRenderer.VULKAN_ANGLE
}

@Entity(tableName = "rootfs_images")
data class RootfsImage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val uriString: String,
    val sizeBytes: Long,
    val sha256: String,
    val sourceType: String, // LOCAL_IMPORT, UBPORTS_CHANNEL
    val importedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "boot_logs")
data class BootLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val environmentId: Long,
    val level: String, // INFO, PASS, WARN, ERROR
    val tag: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class HardwareCheckItem(
    val id: String,
    val titleFa: String,
    val detail: String,
    val status: CheckStatus,
    val recommendationFa: String
)

data class DeviceReport(
    val manufacturer: String,
    val model: String,
    val hardware: String,
    val board: String,
    val primaryAbi: String,
    val supportedAbis: List<String>,
    val cpuCores: Int,
    val kernelVersion: String,
    val kernelBanner: String,
    val androidVersion: String,
    val sdkInt: Int,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val freeStorageMb: Long,
    val totalStorageMb: Long,
    val glesVersion: String,
    val hasVulkan: Boolean,
    val vulkanLevel: Int,
    val networkStatus: String,
    val isConnected: Boolean,
    val phantomProcessNote: String,
    val checks: List<HardwareCheckItem>,
    val readinessScore: Int,
    val scannedAt: Long
) {
    val isArm64: Boolean get() = supportedAbis.any { it.contains("arm64") }
}

data class UbportsChannel(
    val id: String,
    val alias: String,
    val branch: String,
    val arch: String,
    val deviceCount: Int,
    val hidden: Boolean
)

data class ConsoleEntry(
    val id: Long,
    val isCommand: Boolean,
    val text: String,
    val isError: Boolean = false
)

sealed interface ChannelsUiState {
    data object Idle : ChannelsUiState
    data object Loading : ChannelsUiState
    data class Success(val channels: List<UbportsChannel>, val fetchedAt: Long) : ChannelsUiState
    data class Error(val messageFa: String, val technicalDetail: String) : ChannelsUiState
}
