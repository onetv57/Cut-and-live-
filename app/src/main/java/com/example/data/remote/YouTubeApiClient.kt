package com.example.data.remote

import com.example.model.YouTubeChannelProfile
import com.example.model.YouTubeLiveBroadcastItem
import com.example.model.YouTubeLiveStreamKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Lightweight YouTube Data API v3 client using the user's OAuth 2.0 access token.
 * No API keys are hardcoded; all requests are authenticated per-user via Bearer token.
 */
class YouTubeApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val baseUrl = "https://www.googleapis.com/youtube/v3"
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchMyChannel(accessToken: String): Result<YouTubeChannelProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url("$baseUrl/channels?part=snippet,statistics&mine=true")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        error(parseApiError(response.code, body, "تعذر جلب بيانات قناة يوتيوب"))
                    }
                    val root = JSONObject(body)
                    val items = root.optJSONArray("items")
                    if (items == null || items.length() == 0) {
                        error("لا توجد قناة يوتيوب مرتبطة بهذا الحساب")
                    }
                    val item = items.getJSONObject(0)
                    val snippet = item.optJSONObject("snippet") ?: JSONObject()
                    val stats = item.optJSONObject("statistics") ?: JSONObject()
                    val thumbs = snippet.optJSONObject("thumbnails")
                    val thumbUrl = thumbs?.optJSONObject("medium")?.optString("url")
                        ?: thumbs?.optJSONObject("default")?.optString("url")
                        ?: ""

                    YouTubeChannelProfile(
                        channelId = item.optString("id"),
                        title = snippet.optString("title", "قناة YouTube"),
                        handle = snippet.optString("customUrl", ""),
                        thumbnailUrl = thumbUrl,
                        subscriberCount = stats.optString("subscriberCount", "0").toLongOrNull() ?: 0L,
                        videoCount = stats.optString("videoCount", "0").toLongOrNull() ?: 0L,
                        viewCount = stats.optString("viewCount", "0").toLongOrNull() ?: 0L,
                        lastSyncedAtMs = System.currentTimeMillis()
                    )
                }
            }
        }

    suspend fun fetchLiveBroadcasts(accessToken: String): Result<List<YouTubeLiveBroadcastItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url("$baseUrl/liveBroadcasts?part=snippet,status,contentDetails&mine=true&maxResults=10")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        error(parseApiError(response.code, body, "تعذر جلب البثوث المباشرة"))
                    }
                    val items = JSONObject(body).optJSONArray("items") ?: return@use emptyList()
                    buildList {
                        for (i in 0 until items.length()) {
                            val obj = items.getJSONObject(i)
                            val snippet = obj.optJSONObject("snippet") ?: JSONObject()
                            val status = obj.optJSONObject("status") ?: JSONObject()
                            val details = obj.optJSONObject("contentDetails") ?: JSONObject()
                            add(
                                YouTubeLiveBroadcastItem(
                                    id = obj.optString("id"),
                                    title = snippet.optString("title", "بث مباشر"),
                                    lifeCycleStatus = status.optString("lifeCycleStatus", "ready"),
                                    privacyStatus = status.optString("privacyStatus", "unlisted"),
                                    scheduledStartTime = snippet.optString("scheduledStartTime", ""),
                                    boundStreamId = details.optString("boundStreamId", "")
                                )
                            )
                        }
                    }
                }
            }
        }

    suspend fun fetchLiveStreams(accessToken: String): Result<List<YouTubeLiveStreamKey>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url("$baseUrl/liveStreams?part=snippet,cdn,status&mine=true&maxResults=10")
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        error(parseApiError(response.code, body, "تعذر جلب مفاتيح بث RTMP"))
                    }
                    val items = JSONObject(body).optJSONArray("items") ?: return@use emptyList()
                    buildList {
                        for (i in 0 until items.length()) {
                            val obj = items.getJSONObject(i)
                            val snippet = obj.optJSONObject("snippet") ?: JSONObject()
                            val cdn = obj.optJSONObject("cdn") ?: JSONObject()
                            val ingestion = cdn.optJSONObject("ingestionInfo") ?: JSONObject()
                            val status = obj.optJSONObject("status") ?: JSONObject()
                            val addr = ingestion.optString("ingestionAddress", "")
                            val key = ingestion.optString("streamName", "")
                            if (addr.isNotBlank() && key.isNotBlank()) {
                                add(
                                    YouTubeLiveStreamKey(
                                        id = obj.optString("id"),
                                        title = snippet.optString("title", "مفتاح بث يوتيوب"),
                                        ingestionAddress = addr,
                                        streamKey = key,
                                        streamStatus = status.optString("streamStatus", "ready")
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

    suspend fun createLiveBroadcast(
        accessToken: String,
        title: String,
        description: String,
        privacyStatus: String = "unlisted"
    ): Result<YouTubeLiveBroadcastItem> = withContext(Dispatchers.IO) {
        runCatching {
            val safeTitle = title.trim().ifBlank { "بث مباشر - Cut And Live" }.take(100)
            val safePrivacy = privacyStatus.takeIf { it in setOf("public", "unlisted", "private") } ?: "unlisted"
            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val startIso = isoFormat.format(Date(System.currentTimeMillis() + 60_000L))

            val payload = JSONObject().apply {
                put("snippet", JSONObject().apply {
                    put("title", safeTitle)
                    put("description", description.trim())
                    put("scheduledStartTime", startIso)
                })
                put("status", JSONObject().apply {
                    put("privacyStatus", safePrivacy)
                    put("selfDeclaredMadeForKids", false)
                })
                put("contentDetails", JSONObject().apply {
                    put("enableAutoStart", true)
                    put("enableAutoStop", true)
                    put("latencyPreference", "low")
                })
            }

            val request = Request.Builder()
                .url("$baseUrl/liveBroadcasts?part=snippet,status,contentDetails")
                .header("Authorization", "Bearer $accessToken")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error(parseApiError(response.code, body, "تعذر إنشاء بث مباشر على يوتيوب"))
                }
                val obj = JSONObject(body)
                val snippet = obj.optJSONObject("snippet") ?: JSONObject()
                val status = obj.optJSONObject("status") ?: JSONObject()
                val details = obj.optJSONObject("contentDetails") ?: JSONObject()
                YouTubeLiveBroadcastItem(
                    id = obj.optString("id"),
                    title = snippet.optString("title", safeTitle),
                    lifeCycleStatus = status.optString("lifeCycleStatus", "created"),
                    privacyStatus = status.optString("privacyStatus", safePrivacy),
                    scheduledStartTime = snippet.optString("scheduledStartTime", startIso),
                    boundStreamId = details.optString("boundStreamId", "")
                )
            }
        }
    }

    private fun parseApiError(code: Int, rawBody: String, fallback: String): String {
        val message = runCatching {
            JSONObject(rawBody).optJSONObject("error")?.optString("message")
        }.getOrNull().orEmpty()

        return when {
            code == 401 -> "انتهت صلاحية جلسة YouTube — اضغط إعادة الربط للمتابعة"
            code == 403 && message.contains("liveStreamingNotEnabled", ignoreCase = true) ->
                "ميزة البث المباشر غير مفعّلة في هذه القناة على YouTube"
            code == 403 -> "صلاحيات YouTube غير كافية أو YouTube Data API v3 غير مفعّل في المشروع"
            message.isNotBlank() -> "$fallback ($code): $message"
            else -> "$fallback (رمز $code)"
        }
    }
}
