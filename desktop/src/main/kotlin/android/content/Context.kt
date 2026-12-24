package android.content

import java.io.File
import java.util.concurrent.ConcurrentHashMap

open class Context(
    private val baseDir: File = File(System.getProperty("user.home"), ".animetail"),
) {
    private val prefsCache = ConcurrentHashMap<String, SharedPreferences>()

    open fun getApplicationContext(): Context = this

    open fun getFilesDir(): File = File(baseDir, "files").also { it.mkdirs() }

    open fun getCacheDir(): File = File(baseDir, "cache").also { it.mkdirs() }

    open fun getExternalFilesDir(type: String?): File = File(getFilesDir(), type ?: "external").also { it.mkdirs() }

    open fun getPackageName(): String = "com.dark.animetailv2"

    open fun getSharedPreferences(name: String, mode: Int = MODE_PRIVATE): SharedPreferences {
        return prefsCache.getOrPut(name) {
            val safe = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            JsonSharedPreferences(File(baseDir, "prefs/$safe.json"))
        }
    }

    open fun getSystemService(name: String): Any? = null

    open fun getString(resId: Int): String = ""

    companion object {
        const val MODE_PRIVATE: Int = 0
    }
}
