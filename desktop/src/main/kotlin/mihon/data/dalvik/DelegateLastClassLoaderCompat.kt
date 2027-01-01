package mihon.data.dalvik

import java.io.File
import java.net.URL
import java.net.URLClassLoader

/**
 * JVM equivalent of Android `DelegateLastClassLoaderCompat`: creates a child-first [URLClassLoader]
 * over jar/class paths for isolated `.apk` extension loading.
 */
@Suppress("FunctionName")
fun DelegateLastClassLoaderCompat(
    dexPath: String,
    @Suppress("UNUSED_PARAMETER") librarySearchPath: String?,
    parent: ClassLoader,
): ClassLoader {
    val urls = dexPath.split(File.pathSeparator)
        .filter { it.isNotBlank() }
        .map { File(it).toURI().toURL() }
        .toTypedArray()
    return ChildFirstUrlClassLoader(urls, parent)
}

private class ChildFirstUrlClassLoader(
    urls: Array<URL>,
    parent: ClassLoader,
) : URLClassLoader(urls, parent) {
    override fun loadClass(name: String?, resolve: Boolean): Class<*> {
        synchronized(getClassLoadingLock(name)) {
            findLoadedClass(name)?.let { return it }
            if (name != null && !name.startsWith("java.") && !name.startsWith("javax.") &&
                !name.startsWith("kotlin.")
            ) {
                try {
                    val c = findClass(name)
                    if (resolve) resolveClass(c)
                    return c
                } catch (_: ClassNotFoundException) {
                    // Fall through to parent
                }
            }
            return super.loadClass(name, resolve)
        }
    }
}
