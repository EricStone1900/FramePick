package com.song.framepick.app

import com.song.framepick.core.network.Clients
import com.song.framepick.core.platform.SnapshotStore
import com.song.framepick.data.mock.MockStore
import com.song.framepick.domain.*
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.dsl.onClose
import androidx.lifecycle.ViewModel
import coil3.PlatformContext
import coil3.ImageLoader

internal sealed interface Mode {
    data class Demo(val disk: SnapshotStore) : Mode
    data object Live : Mode
}

internal fun services(mode: Mode) = koinApplication {
    modules(module {
        single { Clients() } onClose { it?.close() }
        single<ImageLoader> { (context: PlatformContext) ->
            get<Clients>().loader(context)
        } onClose { it?.shutdown() }
        if (mode is Mode.Demo) {
            single { MockStore(mode.disk) }
            single<SessionRepository> { get<MockStore>() }
            single<PhotoRepository> { get<MockStore>() }
            single<CollectionRepository> { get<MockStore>() }
            single<ProfileRepository> { get<MockStore>() }
        }
    })
}

internal class AppServices(mode: Mode) : ViewModel() {
    val graph = services(mode)
    override fun onCleared() = graph.close()
}
