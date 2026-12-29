package com.example.data.system

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.StatFs
import com.example.data.model.CheckStatus
import com.example.data.model.DeviceReport
import com.example.data.model.HardwareCheckItem
import java.io.File

class DeviceProbe(private val context: Context) {

    fun inspect(): DeviceReport {
        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        val primaryAbi = abis.firstOrNull() ?: "unknown"
        val isArm64 = abis.any { it.contains("arm64") }
        val cores = Runtime.getRuntime().availableProcessors()

        val kernelVersion = System.getProperty("os.version") ?: "unknown"
        val kernelBanner = readProcVersion() ?: "Linux $kernelVersion ($primaryAbi)"

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(0L)
        val availableRamMb = (memInfo.availMem / (1024L * 1024L)).coerceAtLeast(0L)

        val statFs = runCatching { StatFs(context.filesDir.absolutePath) }.getOrNull()
        val freeStorageMb = statFs?.let { (it.availableBytes / (1024L * 1024L)) } ?: 0L
        val totalStorageMb = statFs?.let { (it.totalBytes / (1024L * 1024L)) } ?: 0L

        val glesVersion = activityManager?.deviceConfigurationInfo?.glEsVersion ?: "2.0"
        val pm = context.packageManager
        val hasVulkan = pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION)
        val vulkanLevel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
            pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)
        ) {
            pm.systemAvailableFeatures
                .firstOrNull { it.name == PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL }
                ?.version ?: 0
        } else {
            0
        }

        val (isConnected, networkLabel) = checkNetwork()
        val phantomNote = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                "اندروید ۱۳+: در گزینه‌های توسعه‌دهنده گزینه «Disable child process restrictions» را فعال کنید."
            Build.VERSION.SDK_INT == Build.VERSION_CODES.S || Build.VERSION.SDK_INT == Build.VERSION_CODES.S_V2 ->
                "اندروید ۱۲: محدودیت phantom process را با دستور ADB روی حداکثر مقدار تنظیم کنید."
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
                "اندروید ۱۱: محدودیت phantom process پیش‌فرض فعال نیست."
            else ->
                "نسخه اندروید قدیمی‌تر از ۱۱ است؛ اجرای کامل لایه سازگاری توصیه نمی‌شود."
        }

        val majorKernel = parseKernelMajorMinor(kernelVersion)

        val checks = buildList {
            add(
                HardwareCheckItem(
                    id = "abi",
                    titleFa = "معماری ARM64 بومی",
                    detail = abis.joinToString(", "),
                    status = if (isArm64) CheckStatus.PASS else CheckStatus.FAIL,
                    recommendationFa = if (isArm64) {
                        "اجرای بومی باینری‌های arm64 اوبونتو تاچ بدون نیاز به شبیه‌سازی CPU امکان‌پذیر است."
                    } else {
                        "معماری دستگاه ARM64 نیست؛ برای اجرا به شبیه‌ساز QEMU نیاز خواهید داشت."
                    }
                )
            )
            add(
                HardwareCheckItem(
                    id = "android_api",
                    titleFa = "نسخه اندروید و API",
                    detail = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                    status = when {
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> CheckStatus.PASS
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> CheckStatus.WARN
                        else -> CheckStatus.FAIL
                    },
                    recommendationFa = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        "پشتیبانی کامل از seccomp-bpf مدرن و رابط‌های گرافیکی."
                    } else {
                        "برای عملکرد بهتر پل syscall اندروید ۱۱ یا بالاتر توصیه می‌شود."
                    }
                )
            )
            add(
                HardwareCheckItem(
                    id = "kernel",
                    titleFa = "نسخه هسته لینوکس میزبان",
                    detail = kernelVersion,
                    status = when {
                        majorKernel >= 5.10 -> CheckStatus.PASS
                        majorKernel >= 4.14 -> CheckStatus.WARN
                        else -> CheckStatus.FAIL
                    },
                    recommendationFa = when {
                        majorKernel >= 5.10 -> "سازگار با نیازهای مدرن کانتینر، namespaces و uinput/wayland."
                        majorKernel >= 4.14 -> "قابل استفاده با حالت PRoot؛ برخی قابلیت‌های پیشرفته ممکن است محدود باشند."
                        else -> "هسته قدیمی است و با لایه‌های جدید سازگار نیست."
                    }
                )
            )
            add(
                HardwareCheckItem(
                    id = "ram",
                    titleFa = "حافظه رم (RAM)",
                    detail = "${availableRamMb} MB آزاد از ${totalRamMb} MB",
                    status = when {
                        totalRamMb >= 5500 -> CheckStatus.PASS
                        totalRamMb >= 3500 -> CheckStatus.WARN
                        else -> CheckStatus.FAIL
                    },
                    recommendationFa = when {
                        totalRamMb >= 5500 -> "فضای رم عالی برای اجرای همزمان اندروید و نشست گرافیکی Lomiri."
                        totalRamMb >= 3500 -> "کافی برای حالت ترمینال و برنامه‌های سبک؛ سقف رم را روی ۲۰۴۸ مگابایت بگذارید."
                        else -> "رم دستگاه محدود است و احتمال بسته شدن پردازش‌ها وجود دارد."
                    }
                )
            )
            add(
                HardwareCheckItem(
                    id = "storage",
                    titleFa = "فضای ذخیره‌سازی آزاد",
                    detail = formatGb(freeStorageMb) + " آزاد",
                    status = when {
                        freeStorageMb >= 10_240 -> CheckStatus.PASS
                        freeStorageMb >= 4_096 -> CheckStatus.WARN
                        else -> CheckStatus.FAIL
                    },
                    recommendationFa = when {
                        freeStorageMb >= 10_240 -> "فضای کافی برای تصویر Rootfs اوبونتو تاچ و داده‌های کاربر."
                        freeStorageMb >= 4_096 -> "برای ایمیج اصلی کافی است؛ برای نصب برنامه‌های اضافه فضا کم خواهد بود."
                        else -> "حداقل ۱۰ گیگابایت فضای خالی برای ایمیج و کش سیستم توصیه می‌شود."
                    }
                )
            )
            add(
                HardwareCheckItem(
                    id = "gpu",
                    titleFa = "شتاب‌دهنده گرافیکی (Vulkan / GLES)",
                    detail = if (hasVulkan) "Vulkan (L$vulkanLevel) • GLES $glesVersion" else "GLES $glesVersion (بدون Vulkan)",
                    status = when {
                        hasVulkan -> CheckStatus.PASS
                        glesVersion.toDoubleOrNull()?.let { it >= 3.0 } == true -> CheckStatus.WARN
                        else -> CheckStatus.FAIL
                    },
                    recommendationFa = if (hasVulkan) {
                        "امکان رندر سخت‌افزاری Wayland/Lomiri از طریق پل Vulkan وجود دارد."
                    } else {
                        "از حالت رندر نرم‌افزاری Pixman یا پل OpenGL ES استفاده کنید."
                    }
                )
            )
        }

        val score = checks.sumOf {
            when (it.status) {
                CheckStatus.PASS -> 100
                CheckStatus.WARN -> 60
                CheckStatus.FAIL -> 15
            }
        } / checks.size

        return DeviceReport(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            hardware = Build.HARDWARE.orEmpty(),
            board = Build.BOARD.orEmpty(),
            primaryAbi = primaryAbi,
            supportedAbis = abis,
            cpuCores = cores,
            kernelVersion = kernelVersion,
            kernelBanner = kernelBanner,
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            totalRamMb = totalRamMb,
            availableRamMb = availableRamMb,
            freeStorageMb = freeStorageMb,
            totalStorageMb = totalStorageMb,
            glesVersion = glesVersion,
            hasVulkan = hasVulkan,
            vulkanLevel = vulkanLevel,
            networkStatus = networkLabel,
            isConnected = isConnected,
            phantomProcessNote = phantomNote,
            checks = checks,
            readinessScore = score,
            scannedAt = System.currentTimeMillis()
        )
    }

    private fun readProcVersion(): String? = runCatching {
        val file = File("/proc/version")
        if (file.canRead()) file.readText().trim().take(240) else null
    }.getOrNull()

    private fun checkNetwork(): Pair<Boolean, String> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false to "آفلاین"
        val network = cm.activeNetwork ?: return false to "آفلاین"
        val caps = cm.getNetworkCapabilities(network) ?: return false to "آفلاین"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true to "متصل (Wi-Fi)"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true to "متصل (Cellular)"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true to "متصل (Ethernet)"
            else -> true to "متصل"
        }
    }

    private fun parseKernelMajorMinor(version: String): Double {
        val match = Regex("""^(\d+)\.(\d+)""").find(version) ?: return 0.0
        val major = match.groupValues[1].toIntOrNull() ?: return 0.0
        val minor = match.groupValues[2].toIntOrNull() ?: return 0.0
        return major + (minor / 100.0)
    }

    companion object {
        const val PHANTOM_ADB_COMMAND =
            "adb shell \"/system/bin/device_config set_sync_disabled_for_tests persistent && " +
                "/system/bin/device_config put activity_manager max_phantom_processes 2147483647\""

        fun formatGb(mb: Long): String {
            val gb = mb / 1024.0
            return String.format(java.util.Locale.US, "%.1f GB", gb)
        }
    }
}
