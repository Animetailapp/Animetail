package mihon.app.di.injekt

import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton
import uy.kohesive.injekt.api.addSingletonFactory
import uy.kohesive.injekt.api.fullType
import java.util.concurrent.ConcurrentHashMap

/**
 * Injekt-backed registrar mirroring Metro graph contributions for desktop.
 */
object MetroInjektRegistrar {
    private val registeredTypes = ConcurrentHashMap.newKeySet<String>()
    private val categories = ConcurrentHashMap<String, MutableSet<String>>()
    val instances = ConcurrentHashMap<String, Any>()

    inline fun <reified T : Any> registerSingleton(instance: T, category: String = "core") {
        instances[T::class.java.name] = instance
        Injekt.addSingleton(fullType<T>(), instance)
        track(T::class.java.name, category)
    }

    inline fun <reified T : Any> registerSingletonFactory(category: String = "core", noinline factory: () -> T) {
        Injekt.addSingletonFactory(fullType<T>(), factory)
        track(T::class.java.name, category)
    }

    inline fun <reified I : Any, reified Impl : I> registerBinding(instance: Impl, category: String = "repo") {
        instances[Impl::class.java.name] = instance
        instances[I::class.java.name] = instance
        Injekt.addSingleton(fullType<Impl>(), instance)
        Injekt.addSingleton(fullType<I>(), instance)
        track(Impl::class.java.name, category)
        track(I::class.java.name, category)
    }

    @Suppress("UNCHECKED_CAST")
    inline fun <reified T : Any> resolveOrNull(): T? = instances[T::class.java.name] as? T

    fun track(typeName: String, category: String) {
        registeredTypes.add(typeName)
        categories.computeIfAbsent(category) { ConcurrentHashMap.newKeySet() }.add(typeName)
    }

    fun count(category: String): Int = categories[category]?.size ?: 0

    fun totalRegistered(): Int = registeredTypes.size

    fun resetTracking() {
        registeredTypes.clear()
        categories.clear()
        instances.clear()
    }
}
