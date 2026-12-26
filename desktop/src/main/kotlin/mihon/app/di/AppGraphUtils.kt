package mihon.app.di

import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

inline fun <reified T : Any> appGraphGet(): T = Injekt.get()

fun appGraphInitialized(): Boolean = AppGraph.isInitialized
