package com.example.data.remote

import android.util.Xml
import com.example.model.NewsHeadlineItem
import com.example.model.NewsSourcePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.util.UUID
import java.util.concurrent.TimeUnit

data class NewsFetchBatchResult(
    val headlines: List<NewsHeadlineItem>,
    val succeededSources: Int,
    val failedSources: List<String>
)

/**
 * Fetches live breaking news headlines from real RSS 2.0, RDF, and Atom news feeds
 * using OkHttp and Android's built-in XmlPullParser.
 */
class LiveNewsRssFetcher(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
) {

    suspend fun fetchFromSources(
        sources: List<NewsSourcePreset>,
        maxItemsPerSource: Int = 8
    ): NewsFetchBatchResult = withContext(Dispatchers.IO) {
        if (sources.isEmpty()) {
            return@withContext NewsFetchBatchResult(emptyList(), 0, emptyList())
        }

        val perSourceResults = coroutineScope {
            sources.map { source ->
                async {
                    source to fetchSingleFeed(source, maxItemsPerSource)
                }
            }.awaitAll()
        }

        val failedNames = mutableListOf<String>()
        val lists = mutableListOf<List<NewsHeadlineItem>>()

        perSourceResults.forEach { (source, result) ->
            result.onSuccess { items ->
                if (items.isNotEmpty()) {
                    lists.add(items)
                } else {
                    failedNames.add(source.nameAr)
                }
            }.onFailure {
                failedNames.add(source.nameAr)
            }
        }

        // Interleave headlines across sources so the ticker cycles through all active outlets smoothly
        val interleaved = mutableListOf<NewsHeadlineItem>()
        val maxLen = lists.maxOfOrNull { it.size } ?: 0
        for (idx in 0 until maxLen) {
            for (list in lists) {
                if (idx < list.size) interleaved.add(list[idx])
            }
        }

        NewsFetchBatchResult(
            headlines = interleaved,
            succeededSources = lists.size,
            failedSources = failedNames
        )
    }

    private fun fetchSingleFeed(
        source: NewsSourcePreset,
        maxItems: Int
    ): Result<List<NewsHeadlineItem>> = runCatching {
        val url = source.rssUrl.trim()
        require(url.startsWith("https://") || url.startsWith("http://")) {
            "رابط غير صالح"
        }

        val request = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 CutAndLive/1.0"
            )
            .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code}")
            }
            val xml = response.body?.string().orEmpty()
            if (xml.isBlank()) error("استجابة فارغة")
            parseFeedXml(xml, source, maxItems)
        }
    }

    private fun parseFeedXml(
        rawXml: String,
        source: NewsSourcePreset,
        maxItems: Int
    ): List<NewsHeadlineItem> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(rawXml))

        val results = mutableListOf<NewsHeadlineItem>()
        var insideItem = false
        var currentTag = ""
        var title = ""
        var link = ""
        var pubDate = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT && results.size < maxItems) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name?.lowercase().orEmpty()
                    if (tag == "item" || tag == "entry") {
                        insideItem = true
                        title = ""
                        link = ""
                        pubDate = ""
                    } else if (insideItem) {
                        currentTag = tag
                        if (tag == "link") {
                            val href = parser.getAttributeValue(null, "href")
                            if (!href.isNullOrBlank() && link.isBlank()) {
                                link = href.trim()
                            }
                        }
                    }
                }

                XmlPullParser.TEXT -> {
                    if (insideItem) {
                        val text = parser.text.orEmpty()
                        when (currentTag) {
                            "title" -> title += text
                            "link" -> if (text.isNotBlank()) link += text
                            "pubdate", "dc:date", "updated", "published" -> pubDate += text
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    val tag = parser.name?.lowercase().orEmpty()
                    if ((tag == "item" || tag == "entry") && insideItem) {
                        val cleanTitle = cleanHeadlineText(title)
                        if (cleanTitle.isNotBlank()) {
                            results.add(
                                NewsHeadlineItem(
                                    id = UUID.randomUUID().toString(),
                                    title = cleanTitle,
                                    sourceName = source.nameAr,
                                    sourceBadge = source.badgeLabel,
                                    publishedAt = pubDate.trim().take(25),
                                    linkUrl = link.trim()
                                )
                            )
                        }
                        insideItem = false
                        currentTag = ""
                    } else if (tag == currentTag) {
                        currentTag = ""
                    }
                }
            }
            eventType = parser.next()
        }

        return results
    }

    private fun cleanHeadlineText(raw: String): String {
        return raw
            .replace(Regex("<[^>]*>"), " ")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
