package mihon.app.di

import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.SettingsStore
import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.download.DownloadManager
import com.animetail.desktop.extensions.ExtensionManager
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import mihon.app.di.injekt.MetroInjektRegistrar
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/**
 * Desktop DI facade backed directly by Injekt and initialized once at startup via [AppBindings].
 */
object AppGraph {
    @Volatile
    var isInitialized: Boolean = false
        private set

    @Volatile
    private var initializedStore: AndroidSqlDelightStore? = null

    val registeredPreferencesCount: Int get() = MetroInjektRegistrar.count("pref")
    val registeredStorageCount: Int get() = MetroInjektRegistrar.count("storage")
    val registeredRepositoriesCount: Int get() = MetroInjektRegistrar.count("repo")
    val registeredInteractorsCount: Int get() = MetroInjektRegistrar.count("interactor")
    val totalRegisteredCount: Int get() = MetroInjektRegistrar.totalRegistered()

    fun initialize(
        paths: AppPaths,
        sqlDelight: AndroidSqlDelightStore,
        extrasStore: DesktopExtrasStore,
        settingsStore: SettingsStore,
        extensionManager: ExtensionManager,
        networkHelper: NetworkHelper,
        json: Json = Injekt.get(),
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        downloadManager: DownloadManager? = null,
    ) {
        if (isInitialized && initializedStore === sqlDelight) return
        synchronized(this) {
            if (isInitialized && initializedStore === sqlDelight) return
            AppBindings.registerAll(
                paths = paths,
                sqlDelight = sqlDelight,
                extrasStore = extrasStore,
                settingsStore = settingsStore,
                extensionManager = extensionManager,
                networkHelper = networkHelper,
                json = json,
                scope = scope,
                downloadManager = downloadManager,
            )
            initializedStore = sqlDelight
            isInitialized = true
        }
    }

    fun reinitializeForTest(
        paths: AppPaths,
        sqlDelight: AndroidSqlDelightStore,
        extrasStore: DesktopExtrasStore,
        settingsStore: SettingsStore,
        extensionManager: ExtensionManager,
        networkHelper: NetworkHelper,
        json: Json = Injekt.get(),
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        downloadManager: DownloadManager? = null,
    ) {
        synchronized(this) {
            AppBindings.registerAll(
                paths = paths,
                sqlDelight = sqlDelight,
                extrasStore = extrasStore,
                settingsStore = settingsStore,
                extensionManager = extensionManager,
                networkHelper = networkHelper,
                json = json,
                scope = scope,
                downloadManager = downloadManager,
            )
            initializedStore = sqlDelight
            isInitialized = true
        }
    }

    inline fun <reified T : Any> resolve(): T = MetroInjektRegistrar.resolveOrNull<T>() ?: Injekt.get()

    inline fun <reified T : Any> getOrNull(): T? = runCatching { resolve<T>() }.getOrNull()
}
