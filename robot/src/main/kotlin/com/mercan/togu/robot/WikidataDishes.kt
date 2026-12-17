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
import kotlinx.serialization.json.JsonObject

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
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() != 200) throw IOException("Wikidata HTTP ${response.statusCode()}")
        return readWikidataDishes(response.body(), names)
    }
}

@Serializable
private data class Response(val entities: Map<String, Entity>? = null, val error: JsonObject? = null)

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
    val entities = response.entities?.takeIf { response.error == null }
        ?: throw IOException("Wikidata eşleşme sorgusu tamamlanamadı")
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
