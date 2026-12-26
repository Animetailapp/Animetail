package mihon.app.di

import java.util.concurrent.ConcurrentHashMap

/**
 * Simple JVM factory registry mirroring Android's `MihonViewModelFactory`.
 */
class MihonViewModelFactory {
    private val creators = ConcurrentHashMap<Class<*>, () -> Any>()

    fun <T : Any> register(type: Class<T>, creator: () -> T) {
        creators[type] = creator
    }

    inline fun <reified T : Any> register(noinline creator: () -> T) {
        register(T::class.java, creator)
    }

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> create(type: Class<T>): T {
        val creator = creators[type]
            ?: throw IllegalArgumentException("No ViewModel factory registered for ${type.name}")
        return creator() as T
    }

    inline fun <reified T : Any> create(): T = create(T::class.java)

    fun registeredCount(): Int = creators.size
}
