package com.mercan.app.data

import android.content.Context
import android.util.AtomicFile
import com.mercan.app.R
import com.mercan.app.data.remote.HttpMenuApi
import com.mercan.app.di.IoDispatcher
import com.mercan.app.domain.DishDescription
import com.mercan.app.domain.parseDishDescriptions
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException

@Singleton
internal class DishDescriptionsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
    private val api: HttpMenuApi,
) {
    private val cache = AtomicFile(context.filesDir.resolve("dish_details.json"))
    private val lock = Mutex()
    private val descriptions = MutableStateFlow<Map<String, DishDescription>>(emptyMap())
    val entries = descriptions.asStateFlow()
    private var loaded = false

    suspend fun refresh() = withContext(io) {
        lock.withLock {
            val bundled = context.resources.openRawResource(R.raw.dish_details)
                .bufferedReader().use { parseDishDescriptions(it.readText()) }
            if (!loaded) {
                val saved = readOrEmpty { cache.readFully().decodeToString() }
                descriptions.value = bundled + saved
                loaded = true
            }
            try {
                val text = api.dishDetails()
                val live = parseDishDescriptions(text)
                if (live.isNotEmpty()) {
                    val output = cache.startWrite()
                    try {
                        output.write(text.encodeToByteArray())
                        cache.finishWrite(output)
                    } catch (e: IOException) {
                        cache.failWrite(output)
                        throw e
                    }
                    descriptions.value = bundled + live
                }
            } catch (_: IOException) {
                // Menü bağımsız yenilenir. Son sözlük çevrimdışı kullanılabilir.
            } catch (_: SerializationException) {
                // Bozuk yanıt son geçerli kopyanın üzerine yazılmaz.
            }
        }
    }

    private inline fun readOrEmpty(read: () -> String): Map<String, DishDescription> = try {
        parseDishDescriptions(read())
    } catch (_: IOException) {
        emptyMap()
    } catch (_: SerializationException) {
        emptyMap()
    }
}
