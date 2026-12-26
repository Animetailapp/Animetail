package mihon.app.di.injekt

import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton

object MetroInjektRegistrar {
    inline fun <reified T : Any> registerSingleton(instance: T) {
        Injekt.addSingleton(instance)
    }
}
