package com.song.framepick.data.mock

import com.song.framepick.domain.*
import com.song.framepick.domain.Collection
import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
internal data class Record(
    val id: String, val name: String, val description: String = "", val private: Boolean = false,
    val ids: List<String> = emptyList(), val request: String? = null
)
@Serializable
internal data class Account(val likes: Set<String>, val albums: List<Record>)
@Serializable
internal data class Snapshot(val version: Int, val active: String?, val accounts: Map<String, Account>)

internal class Seed(seed: Int = 1900) {
    private val topics = listOf("nature", "people", "street-photography", "arts-culture",
        "architecture", "travel", "technology", "animals", "food-drink", "sustainability")
    val photos = List(41) { i ->
        val size = when (i) {
            0 -> 1170 to 2535
            1 -> 3840 to 2160
            2 -> 3840 to 6144
            3 -> null to null
            else -> 1200 to 1200
        }
        Photo(if (i == 0) "P" else "P$i", if (i in 7..10) "A" else "artist",
            if (i == 5) "missing" else "sample${i % 4}", size.first, size.second,
            Stats(7 + i, if (i == 3) null else 100L, 0), if (i == 3) null else "f/2",
            i == 4, topics[i % topics.size], if (i == 3) null else "Demo X1")
    }
    private val keywords = mapOf(
        "sample0" to "tablet 平板", "sample1" to "headphones 耳机",
        "sample2" to "paper 纸张", "sample3" to "desk 桌面"
    )
    fun search(term: String) = photos.filter {
        "photo 照片 ${it.topic} ${it.author} ${it.id} ${keywords[it.image].orEmpty()}".contains(term.trim(), true)
    }.map { it.id }

    val popular = photos.map { it.id }
    val latest = popular.shuffled(Random(seed)).let { if (it.first() == "P") it.reversed() else it }
    val public = List(21) { i ->
        val group = when (i) {
            in 0..9 -> "celebration"
            in 10..12 -> "colors"
            else -> "public"
        }
        Collection("public$i", "artist", "$group $i", group, false, popular.drop(1).take(21 - i))
    }
    fun initial() = Snapshot(1, null, mapOf(
        "A" to Account(setOf("P1"), listOf(Record("C1", "Studio", ids = listOf("P", "P2", "P3")),
            Record("C2", "Private", private = true))),
        "B" to Account(emptySet(), emptyList())
    ))
}
