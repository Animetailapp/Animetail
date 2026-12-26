package mihon.app.di

/**
 * Simple JVM factory registry mirroring Android's `MihonViewModelFactory`.
 */
class MihonViewModelFactory {
    private val creators = mutableMapOf<Class<*>, () -> Any>()

    fun <T : Any> register(type: Class<T>, creator: () -> T) {
        creators[type] = creator
    }

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> create(type: Class<T>): T {
        val creator = creators[type]
            ?: throw IllegalArgumentException("No ViewModel factory registered for ${type.name}")
        return creator() as T
    }
}
