package com.mercan.togu.robot

import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal class WikidataDishes {
    private val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build()

    fun find(names: List<String>): List<DishDescription> {
        val titles = URLEncoder.encode(names.joinToString("|"), StandardCharsets.UTF_8)
        val uri = URI("https://www.wikidata.org/w/api.php?action=wbgetentities&sites=trwiki&titles=$titles" +
            "&props=labels%7Cdescriptions%7Csitelinks&languages=tr%7Cen&sitefilter=trwiki&maxlag=5&format=json")
        val request = HttpRequest.newBuilder(uri)
            .header("User-Agent", "TOGUYemekhaneBot/1.0 (https://github.com/cusufcan/togu-yemekhane-android)")
            .timeout(Duration.ofSeconds(12))
            .build()
        var attempt = 1
        while (true) {
            try {
                val response = client.send(request, HttpResponse.BodyHandlers.ofString())
                val status = response.statusCode()
                if (status != 200) {
                    val retryAfter = response.headers().firstValue("Retry-After").orElse("").toLongOrNull()
                    throw WikidataException("HTTP $status", status == 429 || status in 500..599, retryAfter)
                }
                return readWikidataDishes(response.body(), names)
            } catch (e: IOException) {
                if (attempt == 3 || (e is WikidataException && !e.retryable)) throw e
                val delay = (e as? WikidataException)?.retryAfter ?: (attempt * 5L)
                if (delay > 60) throw e
                attempt++
                println("Wikidata: ${e.message}. Yeni deneme: $attempt/3.")
                Thread.sleep(delay.coerceAtLeast(1) * 1000)
            }
        }
    }
}

@Serializable
private data class Response(val entities: Map<String, Entity>? = null, val error: ApiError? = null)

@Serializable
private data class ApiError(val code: String, val info: String? = null)

private class WikidataException(message: String, val retryable: Boolean, val retryAfter: Long? = null) :
    IOException(message)

@Serializable
private data class Entity(
    val labels: Map<String, Value> = emptyMap(),
    val descriptions: Map<String, Value> = emptyMap(),
    val sitelinks: Map<String, SiteLink> = emptyMap(),
)

@Serializable private data class Value(val value: String)
@Serializable private data class SiteLink(val title: String)

private val wikidataJson = Json { ignoreUnknownKeys = true }
private val food = Regex(
    """\b(yemek|yemegi|corba|corbasi|pilav|pilavi|tatli|tatlisi|gida|hamur|icecek|et|sut|""" +
        """dish|food|soup|stew|pastry|dumpling|dessert|rice|beverage|bread|salad|kebab|cheese|fruit)\b""",
)

internal fun readWikidataDishes(body: String, requested: List<String>): List<DishDescription> {
    val response = wikidataJson.decodeFromString<Response>(body)
    response.error?.let {
        val message = listOfNotNull(it.code, it.info?.take(160)).joinToString(" · ")
        throw WikidataException(message, it.code in setOf("maxlag", "ratelimited", "readonly"))
    }
    val entities = response.entities ?: throw WikidataException("Yanıtta yemek eşleşmeleri yok", false)
    val named = requested.associateBy(::dishKey)
    return entities.mapNotNull { (id, entity) ->
        if (!id.startsWith("Q")) return@mapNotNull null
        val title = entity.sitelinks["trwiki"]?.title ?: return@mapNotNull null
        val name = named[dishKey(title)] ?: return@mapNotNull null
        val tr = entity.descriptions["tr"]?.value?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        val en = entity.descriptions["en"]?.value?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        val enName = entity.labels["en"]?.value?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        if (!food.containsMatchIn(dishKey("$tr $en"))) return@mapNotNull null
        DishDescription(
            names = listOf(name),
            enName = enName,
            tr = tr.replaceFirstChar { it.titlecase(Locale.forLanguageTag("tr")) },
            en = en.replaceFirstChar { it.titlecase(Locale.ENGLISH) },
            source = URI("https", "tr.wikipedia.org", "/wiki/${title.replace(' ', '_')}", null).toASCIIString(),
        )
    }
}
