package android.app

import android.content.Context
import java.io.File

open class Application(
    baseDir: File = File(System.getProperty("user.home"), ".animetail"),
) : Context(baseDir) {
    open fun onCreate() = Unit
}
