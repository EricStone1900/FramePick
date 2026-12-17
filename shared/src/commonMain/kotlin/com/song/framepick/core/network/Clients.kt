package com.song.framepick.core.network

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.network.ktor3.KtorNetworkFetcherFactory
import com.song.framepick.domain.*
import io.ktor.client.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.statement.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

internal class Clients(engine: io.ktor.client.engine.HttpClientEngine? = null) {
    private val configure: HttpClientConfig<*>.() -> Unit = {
        followRedirects = false
        install(HttpTimeout) { requestTimeoutMillis = 15_000 }
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        HttpResponseValidator {
            validateResponse { response ->
                val code = response.status.value
                if (code !in 200..299) throw Problem(when (code) {
                    401 -> Failure.EXPIRED
                    403 -> Failure.DENIED
                    404 -> Failure.MISSING
                    429 -> Failure.LIMITED
                    408, 504 -> Failure.TIMEOUT
                    else -> Failure.UNAVAILABLE
                }, response.headers["Retry-After"]?.toLongOrNull())
            }
            handleResponseExceptionWithRequest { cause, _ ->
                when (cause) {
                    is HttpRequestTimeoutException -> throw Problem(Failure.TIMEOUT)
                    is kotlinx.io.IOException -> throw Problem(Failure.OFFLINE)
                }
            }
        }
    }
    val api = if (engine == null) HttpClient(configure) else HttpClient(engine, configure)
    // Never inherit the API client's headers, cookies or credentials.
    val images = HttpClient { install(HttpTimeout) { requestTimeoutMillis = 20_000 } }
    fun loader(context: PlatformContext) = ImageLoader.Builder(context)
        .components { add(KtorNetworkFetcherFactory(httpClient = { images })) }.build()

    fun close() {
        images.close()
        api.close()
    }
}
