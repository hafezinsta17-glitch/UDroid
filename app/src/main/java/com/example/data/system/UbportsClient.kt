package com.example.data.system

import com.example.data.model.UbportsChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class UbportsClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun fetchChannels(): Result<List<UbportsChannel>> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(CHANNELS_URL)
                .header("Accept", "application/json")
                .header("User-Agent", "uDroid/1.0 (Android; UbuntuTouch-Probe)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}: ${response.message}")
                }
                val body = response.body?.string() ?: error("Empty response from UBports server")
                parseChannelsJson(body)
            }
        }
    }

    private fun parseChannelsJson(raw: String): List<UbportsChannel> {
        val root = JSONObject(raw)
        val result = mutableListOf<UbportsChannel>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val id = keys.next()
            val obj = root.optJSONObject(id) ?: continue
            val hidden = obj.optBoolean("hidden", false)
            val alias = obj.optString("alias", "")
            val devicesObj = obj.optJSONObject("devices")
            val deviceCount = devicesObj?.length() ?: 0
            val parts = id.split("/")
            val branch = parts.firstOrNull().orEmpty()
            val arch = when {
                id.contains("arm64") -> "arm64"
                id.contains("armhf") -> "armhf"
                id.contains("amd64") -> "amd64"
                else -> "multi"
            }
            if (!hidden || deviceCount > 0) {
                result.add(
                    UbportsChannel(
                        id = id,
                        alias = alias,
                        branch = branch,
                        arch = arch,
                        deviceCount = deviceCount,
                        hidden = hidden
                    )
                )
            }
        }
        return result.sortedWith(
            compareByDescending<UbportsChannel> { it.id.startsWith("24.04") }
                .thenByDescending { it.id.startsWith("20.04") }
                .thenByDescending { it.arch == "arm64" }
                .thenByDescending { it.deviceCount }
                .thenBy { it.id }
        )
    }

    companion object {
        const val CHANNELS_URL = "https://system-image.ubports.com/channels.json"
    }
}
