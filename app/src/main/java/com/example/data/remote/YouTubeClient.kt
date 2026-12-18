package com.example.data.remote

import com.example.data.local.PreferencesManager
import com.example.model.YouTubeVideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class YouTubeApiError(override val message: String) : Exception(message) {
    class MissingApiKey : YouTubeApiError(
        "YouTube Data API v3 key is not configured. Add YOUTUBE_API_KEY in AI Studio Secrets or enter your key in Settings."
    )
    class QuotaOrAuthError(code: Int, detail: String) : YouTubeApiError(
        "YouTube API error ($code): $detail"
    )
}

data class YouTubeSearchResult(
    val items: List<YouTubeVideoItem>,
    val nextPageToken: String? = null,
)

class YouTubeClient(
    private val preferencesManager: PreferencesManager,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun searchEducationalContent(
        query: String,
        kindFilter: String = "video", // "video", "channel", "playlist"
        pageToken: String? = null,
        maxResults: Int = 12,
    ): Result<YouTubeSearchResult> = withContext(Dispatchers.IO) {
        try {
            val apiKey = preferencesManager.resolveYouTubeApiKey()
            if (apiKey.isBlank()) {
                return@withContext Result.failure(YouTubeApiError.MissingApiKey())
            }

            val urlBuilder = "https://www.googleapis.com/youtube/v3/search".toHttpUrl().newBuilder()
                .addQueryParameter("part", "snippet")
                .addQueryParameter("q", query)
                .addQueryParameter("type", kindFilter)
                .addQueryParameter("maxResults", maxResults.toString())
                .addQueryParameter("safeSearch", "strict")
                .addQueryParameter("relevanceLanguage", "en")
                .addQueryParameter("key", apiKey)

            if (!pageToken.isNullOrBlank()) {
                urlBuilder.addQueryParameter("pageToken", pageToken)
            }

            val request = Request.Builder()
                .url(urlBuilder.build())
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = parseYtError(body)
                    return@withContext Result.failure(YouTubeApiError.QuotaOrAuthError(response.code, detail))
                }
                val root = JSONObject(body)
                val nextToken = root.optString("nextPageToken").takeIf { it.isNotBlank() }
                val itemsArray = root.optJSONArray("items")
                val list = mutableListOf<YouTubeVideoItem>()
                if (itemsArray != null) {
                    for (i in 0 until itemsArray.length()) {
                        val item = itemsArray.getJSONObject(i)
                        val idObj = item.optJSONObject("id") ?: continue
                        val snippet = item.optJSONObject("snippet") ?: continue
                        val kind = when {
                            idObj.has("videoId") -> "video"
                            idObj.has("playlistId") -> "playlist"
                            idObj.has("channelId") -> "channel"
                            else -> kindFilter
                        }
                        val externalId = when (kind) {
                            "video" -> idObj.optString("videoId")
                            "playlist" -> idObj.optString("playlistId")
                            "channel" -> idObj.optString("channelId")
                            else -> ""
                        }
                        if (externalId.isBlank()) continue
                        val thumbs = snippet.optJSONObject("thumbnails")
                        val thumbUrl = thumbs?.optJSONObject("high")?.optString("url")
                            ?: thumbs?.optJSONObject("medium")?.optString("url")
                            ?: thumbs?.optJSONObject("default")?.optString("url")
                            ?: ""
                        val watchUrl = when (kind) {
                            "video" -> "https://www.youtube.com/watch?v=$externalId"
                            "playlist" -> "https://www.youtube.com/playlist?list=$externalId"
                            "channel" -> "https://www.youtube.com/channel/$externalId"
                            else -> "https://www.youtube.com"
                        }
                        list.add(
                            YouTubeVideoItem(
                                id = externalId,
                                kind = kind,
                                title = decodeHtmlEntities(snippet.optString("title")),
                                channelTitle = decodeHtmlEntities(snippet.optString("channelTitle")),
                                description = decodeHtmlEntities(snippet.optString("description")),
                                thumbnailUrl = thumbUrl,
                                publishedAt = snippet.optString("publishedAt").take(10),
                                url = watchUrl,
                            )
                        )
                    }
                }
                Result.success(YouTubeSearchResult(items = list, nextPageToken = nextToken))
            }
        } catch (e: YouTubeApiError) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(
                YouTubeApiError.QuotaOrAuthError(0, e.localizedMessage ?: "YouTube network error")
            )
        }
    }

    private fun parseYtError(raw: String): String = try {
        val obj = JSONObject(raw)
        obj.optJSONObject("error")?.optString("message") ?: raw.take(200)
    } catch (_: Exception) {
        raw.take(200).ifBlank { "Unable to reach YouTube Data API v3" }
    }

    private fun decodeHtmlEntities(text: String): String =
        text.replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
}
