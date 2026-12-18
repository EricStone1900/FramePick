package com.song.framepick.domain

import kotlinx.coroutines.flow.StateFlow

internal data class User(val id: String, val name: String)
internal data class Stats(
    val likes: Int, val views: Long?, val downloads: Long?,
    val recentViews: Long? = null, val recentLikes: Long? = null, val recentDownloads: Long? = null
)
internal data class Capture(
    val maker: String, val focalLength: String, val exposure: String, val iso: Int
)
internal data class Photo(
    val id: String, val author: String, val image: String, val width: Int?, val height: Int?,
    val stats: Stats, val exif: String?, val sponsored: Boolean, val topic: String, val camera: String? = null,
    val description: String? = null, val created: String? = null, val capture: Capture? = null,
    val publicUrl: String? = null
)

internal data class Collection(
    val id: String, val owner: String, val name: String, val description: String,
    val private: Boolean, val ids: List<String>
)
internal data class Profile(val user: User, val works: Int, val collections: Int, val liked: Int, val received: Int,
    val views: Long?, val downloads: Long?
)
internal data class Session(val user: User, val generation: Long)
internal data class Library(
    val session: Session, val photos: Map<String, Photo>, val albums: List<Collection>,
    val likes: Set<String>, val revision: Long
)

internal fun Library.profile(): Profile {
    val stats = photos.values.filter { it.author == session.user.id }.map { it.stats }
    fun total(metric: (Stats) -> Long?): Long? {
        val values = stats.mapNotNull(metric)
        return if (values.size == stats.size) values.sum() else null
    }
    return Profile(session.user, stats.size, albums.size, likes.size, stats.sumOf { it.likes },
        total(Stats::views), total(Stats::downloads))
}

internal sealed interface Query {
    data object Popular : Query
    data object Latest : Query
    data object Wallpaper : Query
    data object Liked : Query
    data class Topic(val slug: String) : Query
    data class Search(val term: String) : Query
    data class Author(val id: String) : Query
    data class Album(val id: String) : Query
}
internal sealed interface Catalog {
    data object Mine : Catalog
    data object Public : Catalog
    data class Search(val term: String) : Catalog
}
internal data class Page(val ids: List<String>, val next: Int?, val total: Int?)
internal enum class Failure { OFFLINE, EXPIRED, DENIED, LIMITED, MISSING, TIMEOUT, STORAGE, UNKNOWN_WRITE, UNAVAILABLE, INVALID }
internal class Problem(val kind: Failure, val retrySeconds: Long? = null) : Exception(kind.name)

internal interface SessionRepository {
    val library: StateFlow<Library?>
    suspend fun restore(): Session?
    suspend fun authorize(callback: String): Session
    suspend fun logout()
}
internal interface PhotoRepository {
    suspend fun page(session: Session, query: Query, offset: Int): Page
    suspend fun stats(session: Session, id: String): Stats
    suspend fun like(session: Session, id: String, target: Boolean)
}
internal interface CollectionRepository {
    suspend fun list(session: Session, catalog: Catalog, offset: Int = 0): Page
    suspend fun get(session: Session, id: String): Collection
    suspend fun createdBy(session: Session, key: String): String?
    suspend fun create(session: Session, key: String, name: String, description: String, private: Boolean): String
    suspend fun member(session: Session, album: String, photo: String, target: Boolean)
}
internal interface ProfileRepository {
    suspend fun profile(session: Session): Profile
}
