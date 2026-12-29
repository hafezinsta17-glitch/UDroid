package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.LtrMonoText
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BridgeViolet
import com.example.ui.theme.BridgeVioletContainer
import com.example.ui.theme.StatusPass
import com.example.ui.theme.StatusPassContainer
import com.example.ui.theme.TelemetryCyan
import com.example.ui.theme.TelemetryCyanContainer
import com.example.ui.theme.UbuntuOrange
import com.example.ui.theme.UbuntuOrangeSoft

@Composable
fun ArchitectureScreen() {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_arch_layers_1798586495194)
    } else {
        null
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.arch_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = stringResource(R.string.arch_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    AsyncImage(
                        model = R.drawable.img_arch_layers_1798586495194,
                        contentDescription = stringResource(R.string.arch_title),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    )
                }
            }

            item {
                ComparisonCard(
                    title = "iDroid (اجرای iOS روی اندروید)",
                    badge = "XNU / Mach Bridge",
                    badgeBg = TelemetryCyanContainer,
                    badgeFg = TelemetryCyan,
                    mechanism = "seccomp (svc #0x80) -> ikernel -> iOS user space",
                    points = listOf(
                        "بدون روت و بدون شبیه‌ساز سنگین CPU (اجرای بومی ARM64).",
                        "رهگیری فراخوانی‌های سیستمی XNU با seccomp و مدیریت در ikernel.",
                        "ترجمه گرافیک Vulkan/Metal برای فریم‌ریت بالا روی Adreno.",
                        "جادوگر بررسی سخت‌افزار و رفع محدودیت phantom process اندروید."
                    )
                )
            }

            item {
                ComparisonCard(
                    title = "PocketNT (اجرای برنامه‌های Windows 11 روی اندروید)",
                    badge = "NT Syscall Layer",
                    badgeBg = BridgeVioletContainer,
                    badgeFg = BridgeViolet,
                    mechanism = "User-mode NT Shim -> Win32/ARM64 DLLs (+ Prism x64)",
                    points = listOf(
                        "بدون ماشین مجازی QEMU و بدون نیاز به روت.",
                        "بارگذاری مستقیم DLLهای ARM64 ویندوز در پردازش اندروید.",
                        "پشتیبانی از ترجمه x64 با کمک Prism برای برنامه‌های دسکتاپ.",
                        "عملکرد سریع‌تر از شبیه‌سازی کامل، اما با چالش‌های سازگاری GPU."
                    )
                )
            }

            item {
                ComparisonCard(
                    title = "uDroid (معماری پیشنهادی برای Ubuntu Touch)",
                    badge = "هدف این برنامه",
                    badgeBg = UbuntuOrangeSoft,
                    badgeFg = UbuntuOrange,
                    mechanism = "proot / utbridge -> Ubuntu Touch Rootfs -> Mir/Wayland (Lomiri)",
                    points = listOf(
                        "مزیت بزرگ: هسته اندروید خودش لینوکس است، پس نگاشت syscall بسیار سبک‌تر از XNU و NT است.",
                        "بررسی واقعی سخت‌افزار (ARM64، کرنل، رم، فضا، Vulkan) و محدودیت phantom process.",
                        "دریافت زنده فهرست کانال‌های رسمی UBports یا وارد کردن Rootfs محلی با بررسی SHA-256.",
                        "تولید الگوی آماده راه‌اندازی برای proot/utbridge و Wayland/Vulkan."
                    )
                )
            }

            item {
                SectionHeader(title = "نقشه راه لایه بومی (خارج از APK استاندارد)")
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RoadmapStep(
                            num = "1",
                            title = "بسته باینری utbridge / proot (ARM64)",
                            detail = "کامپایل‌شده با Android NDK برای ایزوله‌سازی مسیر ریشه، bind-mount پوشه‌های /dev /proc /sys و مدیریت uid/gid مجازی."
                        )
                        RoadmapStep(
                            num = "2",
                            title = "شیم DBus و systemd بدون کرنل روت",
                            detail = "راه‌اندازی dbus-daemon و سرویس‌های سبک جایگزین systemd برای بالا آمدن نشست Lomiri بدون مجوز cgroup واقعی."
                        )
                        RoadmapStep(
                            num = "3",
                            title = "پل نمایشگر Wayland/Mir به SurfaceFlinger",
                            detail = "اتصال سوکت Wayland اوبونتو تاچ به یک Surface اندروید با شتاب‌دهی Vulkan/Zink یا ANGLE و بازگشت به Pixman روی GPUهای ناسازگار."
                        )
                        RoadmapStep(
                            num = "4",
                            title = "صدا، لمس و شبکه",
                            detail = "هدایت PulseAudio/PipeWire به AAudio، رویدادهای چندلمسی به uinput/Wayland و استفاده از شبکه میزبان اندروید."
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ComparisonCard(
    title: String,
    badge: String,
    badgeBg: Color,
    badgeFg: Color,
    mechanism: String,
    points: List<String>
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(label = badge, containerColor = badgeBg, contentColor = badgeFg)
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(10.dp)
            ) {
                LtrMonoText(
                    text = mechanism,
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    maxLines = 2
                )
            }
            points.forEach { p ->
                Text(
                    text = "• $p",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RoadmapStep(num: String, title: String, detail: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        StatusPill(
            label = num,
            containerColor = StatusPassContainer,
            contentColor = StatusPass
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
