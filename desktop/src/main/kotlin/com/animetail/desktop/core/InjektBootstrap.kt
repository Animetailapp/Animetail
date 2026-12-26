package com.animetail.desktop.core

import android.app.Application
import eu.kanade.tachiyomi.network.JavaScriptEngine
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.serialization.json.Json
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton
import uy.kohesive.injekt.api.addSingletonFactory
import java.io.File

object InjektBootstrap {
    @Volatile
    private var initialized = false

    fun init(paths: AppPaths) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            paths.ensureDirectories()
            val app = Application(paths.rootDir)
            val json = Json {
                ignoreUnknownKeys = true
                explicitNulls = false
            }
            val network = NetworkHelper(app, paths.networkCacheDir)

            Injekt.addSingleton<Application>(app)
            Injekt.addSingleton<android.content.Context>(app)
            Injekt.addSingleton<Json>(json)
            Injekt.addSingletonFactory<NetworkHelper> { network }
            Injekt.addSingletonFactory<JavaScriptEngine> { JavaScriptEngine(app) }
            initialized = true
        }
    }

    fun initForTest(rootDir: File) {
        synchronized(this) {
            val paths = AppPaths(rootDir)
            paths.ensureDirectories()
            val app = Application(paths.rootDir)
            val json = Json {
                ignoreUnknownKeys = true
                explicitNulls = false
            }
            val network = NetworkHelper(app, paths.networkCacheDir)

            Injekt.addSingleton<Application>(app)
            Injekt.addSingleton<android.content.Context>(app)
            Injekt.addSingleton<Json>(json)
            Injekt.addSingleton<NetworkHelper>(network)
            Injekt.addSingletonFactory<JavaScriptEngine> { JavaScriptEngine(app) }
            initialized = true
        }
    }
}
