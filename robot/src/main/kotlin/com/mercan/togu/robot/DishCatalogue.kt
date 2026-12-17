package com.mercan.togu.robot

import java.io.IOException
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import kotlin.io.path.exists
import kotlin.io.path.moveTo
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class DishDescription(
    val names: List<String>,
    val enName: String,
    val tr: String,
    val en: String,
    val source: String,
)

@Serializable
internal data class DishDetails(
    val schemaVersion: Int,
    val dishes: List<DishDescription>,
    val uncheckedUntil: Map<String, String> = emptyMap(),
)

internal class DishCatalogue(
    root: Path,
    private val find: (List<String>) -> List<DishDescription>,
    private val today: LocalDate = LocalDate.now(ZoneOffset.UTC),
) {
    private val archive = root.resolve("v1/archive.json")
    private val file = root.resolve("v1/dish_details.json")
    private val json = Json { prettyPrint = true }

    fun enrich() {
        val seed = DishCatalogue::class.java.getResource("/dish_details.json")!!.readText().let(::decode)
        val previous = if (file.exists()) decode(file.readText()) else null
        val seedKeys = seed.dishes.flatMap { it.names.map(::dishKey) }.toSet()
        val saved = previous?.dishes.orEmpty().filterNot { item -> item.names.any { dishKey(it) in seedKeys } } + seed.dishes
        val known = saved.flatMap { it.names.map(::dishKey) }.toSet()
        val retryDates = previous?.uncheckedUntil.orEmpty().toMutableMap()
        val candidates = json.decodeFromString<Archive>(archive.readText()).weeks.asSequence()
            .flatMap { it.days.asSequence() }
            .flatMap { it.dishes.asSequence() }
            .map { it.name.trim() }
            .filter { it.length in 2..120 && '|' !in it && it.none(Char::isISOControl) }
            .distinctBy(::dishKey)
            .filter { dishKey(it) !in known }
            .filter { (retryDates[dishKey(it)] ?: "") <= today.toString() }
            .take(BATCH_SIZE)
            .toList()

        val found = try {
            if (candidates.isEmpty()) emptyList() else find(candidates)
        } catch (e: IOException) {
            // İlk yayında dahi bot doğrulanmış başlangıç kayıtlarını sunabilir.
            if (previous == null) publish(seed)
            throw e
        }
        val matchedKeys = found.flatMap { it.names.map(::dishKey) }.toSet()
        for (name in candidates) {
            val key = dishKey(name)
            if (key !in matchedKeys) retryDates[key] = today.plusDays(30).toString()
        }
        retryDates.keys.removeAll(known + matchedKeys)
        val catalogue = DishDetails(
            schemaVersion = 1,
            dishes = (saved + found).sortedBy { dishKey(it.names.first()) },
            uncheckedUntil = retryDates.toSortedMap(),
        )
        publish(catalogue)
        println("Yemek açıklamaları: ${found.size} yeni, ${candidates.size - found.size} eşleşme bulunamadı")
    }

    private fun publish(catalogue: DishDetails) {
        val text = json.encodeToString(catalogue) + "\n"
        if (!file.exists() || file.readText() != text) {
            val temporary = file.resolveSibling(".dish_details.json.tmp")
            try {
                temporary.writeText(text)
                temporary.moveTo(file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } finally {
                java.nio.file.Files.deleteIfExists(temporary)
            }
        }
    }

    private fun decode(text: String): DishDetails = json.decodeFromString<DishDetails>(text).also {
        if (it.schemaVersion != 1) throw IOException("desteklenmeyen yemek açıklaması sürümü")
    }

    private companion object {
        const val BATCH_SIZE = 25
    }
}

private val turkish = Locale.forLanguageTag("tr")
private val separator = Regex("[^a-z0-9]+")

internal fun dishKey(name: String) = name.lowercase(turkish)
    .map { char -> "çğıöşüâîû".indexOf(char).let { if (it >= 0) "cgiosuaiu"[it] else char } }
    .joinToString("")
    .replace(separator, " ")
    .trim()
