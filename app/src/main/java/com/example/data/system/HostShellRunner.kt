package com.example.data.system

import android.content.Context
import com.example.data.model.DeviceReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

data class ShellOutput(
    val text: String,
    val isError: Boolean = false,
    val clearScreen: Boolean = false
)

class HostShellRunner(private val context: Context) {

    private val allowedBinaries = setOf(
        "uname", "id", "pwd", "env", "ls", "df", "getprop",
        "echo", "whoami", "date", "uptime", "free", "nproc", "ps", "cat"
    )

    private val allowedCatPaths = setOf(
        "/proc/version", "/proc/meminfo", "/proc/cpuinfo", "/proc/uptime", "/proc/loadavg"
    )

    suspend fun run(rawInput: String, report: DeviceReport): ShellOutput = withContext(Dispatchers.IO) {
        val input = rawInput.trim()
        if (input.isEmpty()) return@withContext ShellOutput("")

        when (input.lowercase()) {
            "clear" -> return@withContext ShellOutput("", clearScreen = true)
            "help" -> return@withContext ShellOutput(buildHelpText())
            "udroid check" -> return@withContext ShellOutput(buildCheckText(report))
            "udroid arch" -> return@withContext ShellOutput(buildArchText(report))
            "udroid status" -> return@withContext ShellOutput(buildStatusText(report))
            "udroid plan" -> return@withContext ShellOutput(buildPlanText(report))
            "udroid env" -> return@withContext ShellOutput(buildEnvText())
        }

        val tokens = input.split(Regex("""\s+""")).filter { it.isNotEmpty() }
        val bin = tokens.firstOrNull() ?: return@withContext ShellOutput("")
        if (bin !in allowedBinaries) {
            return@withContext ShellOutput(
                text = "command restricted in safe sandbox: '$bin'\nType 'help' for built-in udroid & safe Linux commands.",
                isError = true
            )
        }

        if (bin == "cat") {
            val target = tokens.getOrNull(1)
            if (target == null || target !in allowedCatPaths) {
                return@withContext ShellOutput(
                    text = "cat sandbox allows: ${allowedCatPaths.joinToString(", ")}",
                    isError = true
                )
            }
        }

        // Reject shell chaining metacharacters for safe execution
        if (input.any { it in listOf(';', '|', '&', '>', '<', '`', '$') }) {
            return@withContext ShellOutput(
                text = "shell chaining/redirection operators are disabled in safe mode.",
                isError = true
            )
        }

        runCatching {
            val pb = ProcessBuilder(tokens)
                .directory(File(context.filesDir.absolutePath))
                .redirectErrorStream(true)
            val process = pb.start()
            val finished = process.waitFor(5, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return@withContext ShellOutput("timeout after 5s", isError = true)
            }
            val output = process.inputStream.bufferedReader().use { it.readText() }
                .trimEnd()
                .take(4500)
            ShellOutput(
                text = output.ifEmpty { "(exit ${process.exitValue()})" },
                isError = process.exitValue() != 0
            )
        }.getOrElse { err ->
            ShellOutput("exec failed: ${err.message}", isError = true)
        }
    }

    private fun buildHelpText(): String = """
        uDroid Safe User-Space Console
        ------------------------------
        Built-in diagnostics:
          udroid check    Run hardware & kernel readiness matrix
          udroid arch     Compare iDroid, PocketNT & uDroid layers
          udroid status   Show live memory, storage & network
          udroid plan     Print Ubuntu Touch rootfs bring-up plan
          udroid env      Inspect app sandbox directories

        Allowed Android/POSIX commands:
          uname -a | id | pwd | whoami | date | nproc | df -h | free
          getprop ro.product.model | ls | env | ps
          cat /proc/version | cat /proc/meminfo | cat /proc/cpuinfo
          clear | help
    """.trimIndent()

    private fun buildCheckText(r: DeviceReport): String = buildString {
        appendLine("uDroid Readiness Report (${r.readinessScore}/100)")
        appendLine("Device : ${r.manufacturer} ${r.model} (${r.hardware})")
        appendLine("ABI    : ${r.supportedAbis.joinToString(", ")}")
        appendLine("Kernel : ${r.kernelVersion}")
        appendLine("Android: ${r.androidVersion} (API ${r.sdkInt})")
        appendLine("RAM    : ${r.availableRamMb} / ${r.totalRamMb} MB")
        appendLine("Disk   : ${DeviceProbe.formatGb(r.freeStorageMb)} free")
        appendLine("GPU    : ${if (r.hasVulkan) "Vulkan L${r.vulkanLevel}" else "GLES ${r.glesVersion} only"}")
        appendLine("Net    : ${r.networkStatus}")
        appendLine()
        r.checks.forEach { c ->
            val badge = when (c.status.name) {
                "PASS" -> "[PASS]"
                "WARN" -> "[WARN]"
                else -> "[FAIL]"
            }
            appendLine("$badge ${c.id.padEnd(11)} ${c.detail}")
        }
    }.trimEnd()

    private fun buildArchText(r: DeviceReport): String = """
        Architecture Matrix (No Root User-Space)
        ----------------------------------------
        iDroid    : seccomp(svc #0x80) -> ikernel (XNU/Mach/BSD) -> iOS user space
        PocketNT  : NT syscall shim -> Win32/Prism ARM64 DLLs -> Windows 11 apps
        uDroid    : ${if (r.isArm64) "native ARM64" else "emulated"} + proot/utbridge -> Ubuntu Touch (Lomiri/DBus/Wayland)
    """.trimIndent()

    private fun buildStatusText(r: DeviceReport): String = """
        cores=${r.cpuCores}  abi=${r.primaryAbi}  api=${r.sdkInt}
        mem_avail=${r.availableRamMb}MB  mem_total=${r.totalRamMb}MB
        disk_free=${r.freeStorageMb}MB  vulkan=${r.hasVulkan}  net=${r.isConnected}
    """.trimIndent()

    private fun buildPlanText(r: DeviceReport): String = """
        Ubuntu Touch User-Space Bring-up Checklist
        1. Disable phantom process limit (API ${r.sdkInt}).
        2. Select UBports channel (24.04/arm64) or import local rootfs tarball.
        3. Unpack rootfs into private app storage (${context.filesDir.absolutePath}/rootfs).
        4. Attach native proot / seccomp utbridge binary for ARM64 syscall mapping.
        5. Start Wayland/Mir socket bridged to Android Surface + ${if (r.hasVulkan) "Vulkan/ANGLE" else "Pixman SW"}.
    """.trimIndent()

    private fun buildEnvText(): String = """
        FILES_DIR=${context.filesDir.absolutePath}
        CACHE_DIR=${context.cacheDir.absolutePath}
        ROOTFS_TARGET=${context.filesDir.absolutePath}/udroid-rootfs
        MODE=user-space (no root)
    """.trimIndent()
}
