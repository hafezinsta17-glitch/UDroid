package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.model.BootLogEntry
import com.example.data.model.DeviceReport
import com.example.data.model.EnvironmentProfile
import com.example.data.model.RootfsImage
import com.example.data.model.UbportsChannel
import com.example.data.system.DeviceProbe
import com.example.data.system.HostShellRunner
import com.example.data.system.RootfsImporter
import com.example.data.system.ShellOutput
import com.example.data.system.UbportsClient
import kotlinx.coroutines.flow.Flow

class UDroidRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db = AppDatabase.getInstance(appContext)
    private val envDao = db.environmentDao()
    private val imageDao = db.rootfsImageDao()
    private val logDao = db.bootLogDao()

    val prefs = PreferencesRepository(appContext)
    private val probe = DeviceProbe(appContext)
    private val ubportsClient = UbportsClient()
    private val importer = RootfsImporter(appContext)
    private val shellRunner = HostShellRunner(appContext)

    val environments: Flow<List<EnvironmentProfile>> = envDao.observeAll()
    val importedImages: Flow<List<RootfsImage>> = imageDao.observeAll()

    fun observeEnvironment(id: Long): Flow<EnvironmentProfile?> = envDao.observeById(id)
    fun observeLogs(envId: Long): Flow<List<BootLogEntry>> = logDao.observeForEnvironment(envId)

    fun inspectDevice(): DeviceReport = probe.inspect()

    suspend fun fetchUbportsChannels(): Result<List<UbportsChannel>> = ubportsClient.fetchChannels()

    suspend fun importLocalRootfs(uri: Uri): Result<RootfsImage> {
        val inspected = importer.inspectAndBuildRecord(uri)
        return inspected.map { img ->
            val id = imageDao.insert(img)
            img.copy(id = id)
        }
    }

    suspend fun deleteImportedImage(id: Long) = imageDao.deleteById(id)

    suspend fun createEnvironment(profile: EnvironmentProfile, report: DeviceReport): Long {
        val envId = envDao.insert(profile)
        logDao.insertAll(
            listOf(
                BootLogEntry(
                    environmentId = envId,
                    level = "INFO",
                    tag = "udroid-init",
                    message = "محیط «${profile.name}» با حالت ${profile.bridgeMode.technicalTag} ساخته شد."
                ),
                BootLogEntry(
                    environmentId = envId,
                    level = if (report.isArm64) "PASS" else "WARN",
                    tag = "hw-probe",
                    message = "ABI=${report.primaryAbi}, Kernel=${report.kernelVersion}, RAM=${report.totalRamMb}MB, Vulkan=${report.hasVulkan}"
                )
            )
        )
        return envId
    }

    suspend fun deleteEnvironment(id: Long) {
        logDao.deleteForEnvironment(id)
        envDao.deleteById(id)
    }

    suspend fun runPreflightCheck(profile: EnvironmentProfile, report: DeviceReport) {
        val entries = buildList {
            report.checks.forEach { item ->
                add(
                    BootLogEntry(
                        environmentId = profile.id,
                        level = item.status.name,
                        tag = item.id,
                        message = "${item.titleFa}: ${item.detail}"
                    )
                )
            }
            add(
                BootLogEntry(
                    environmentId = profile.id,
                    level = if (profile.rootfsImageId != null) "PASS" else "WARN",
                    tag = "rootfs",
                    message = if (profile.rootfsImageId != null) {
                        "تصویر محلی Rootfs متصل است (${profile.channelOrSource})."
                    } else {
                        "کانال ${profile.channelOrSource} انتخاب شده؛ برای بوت واقعی بسته محلی یا باینری proot/utbridge لازم است."
                    }
                )
            )
            add(
                BootLogEntry(
                    environmentId = profile.id,
                    level = "INFO",
                    tag = "bridge",
                    message = "آماده اجرای نشست ${profile.bridgeMode.technicalTag} با رندر ${profile.renderer.tag} و سقف رم ${profile.ramLimitMb}MB."
                )
            )
        }
        logDao.insertAll(entries)
        envDao.update(
            profile.copy(
                status = if (report.readinessScore >= 65 && profile.rootfsImageId != null) "VERIFIED" else "NEEDS_ROOTFS",
                lastCheckedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun executeCommand(cmd: String, report: DeviceReport): ShellOutput =
        shellRunner.run(cmd, report)

    fun buildPrepScript(profile: EnvironmentProfile): String = """
        # uDroid Ubuntu Touch preparation command
        # Profile: ${profile.name}
        # Bridge : ${profile.bridgeMode.technicalTag}
        # Render : ${profile.renderer.tag}
        mkdir -p "${appContext.filesDir.absolutePath}/udroid-${profile.id}/rootfs"
        # Extract imported Ubuntu Touch rootfs tarball:
        # tar -xpf <rootfs.tar.xz> -C "${appContext.filesDir.absolutePath}/udroid-${profile.id}/rootfs"
        # Launch command template (requires native proot/utbridge binary):
        # proot --link2symlink -0 -r rootfs -b /dev -b /proc -b /sys \
        #   env DISPLAY=:0 XDG_RUNTIME_DIR=/run/user/32011 \
        #   UDROID_MEM_LIMIT=${profile.ramLimitMb}M \
        #   UDROID_GEOMETRY=${profile.resolution} \
        #   UDROID_RENDERER=${profile.renderer.tag} \
        #   /bin/bash -l
    """.trimIndent()
}
