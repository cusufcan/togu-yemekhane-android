package com.mercan.app.domain

import java.net.URI
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val wordSeparator = Regex("[^a-z0-9]+")

internal fun dishKey(name: String) = name.folded().replace(wordSeparator, " ").trim()

@Serializable
internal data class DishDescription(
    val names: List<String>,
    val enName: String,
    val tr: String,
    val en: String,
    val source: String,
) {
    fun text(turkish: Boolean) = if (turkish) tr else en

    private val website: URI?
        get() = runCatching { URI(source) }.getOrNull()?.takeIf {
            it.scheme == "https" && it.host != null && it.userInfo == null
        }

    val sourceUrl: String? get() = website?.toASCIIString()
    val sourceHost: String? get() = website?.host?.removePrefix("www.")
}

@Serializable
private data class DishCatalogue(val schemaVersion: Int, val dishes: List<DishDescription>)

private val dishJson = Json { ignoreUnknownKeys = true }

internal fun parseDishDescriptions(text: String): Map<String, DishDescription> {
    val catalogue = dishJson.decodeFromString<DishCatalogue>(text)
    if (catalogue.schemaVersion != 1) return emptyMap()
    return catalogue.dishes.filter {
        it.tr.isNotBlank() && it.en.isNotBlank() && it.enName.isNotBlank() && it.sourceUrl != null
    }.flatMap { item ->
        item.names.mapNotNull { name -> dishKey(name).takeIf(String::isNotEmpty)?.let { it to item } }
    }.toMap()
}
