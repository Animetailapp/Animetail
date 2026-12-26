package dev.zacsweers.metrox.viewmodel

import kotlin.reflect.KClass

/**
 * Pure-Kotlin DI contract annotations/interfaces matching `dev.zacsweers.metrox.viewmodel`
 * so shared Android ViewModel/factory files compile cleanly on JVM.
 */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class ViewModelKey(val value: KClass<*>)

@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class ManualViewModelAssistedFactoryKey(val value: KClass<*>)

@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY_GETTER)
@Retention(AnnotationRetention.RUNTIME)
annotation class ViewModelAssistedFactoryKey(val value: KClass<*>)

interface ManualViewModelAssistedFactory

interface ViewModelAssistedFactory

interface ViewModelGraph
