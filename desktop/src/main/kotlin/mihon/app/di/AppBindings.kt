package mihon.app.di

import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

object AppBindings {
    inline fun <reified T : Any> get(): T = Injekt.get()
}
