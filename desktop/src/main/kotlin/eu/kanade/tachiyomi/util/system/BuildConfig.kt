package eu.kanade.tachiyomi.util.system

val updaterEnabled: Boolean
    get() = true

val isDebugBuildType: Boolean
    get() = System.getProperty("animetail.debug", "false").toBoolean()

val isNightlyBuildType: Boolean
    get() = false

val isReleaseBuildType: Boolean
    get() = !isDebugBuildType

val isFossBuildType: Boolean
    get() = false
