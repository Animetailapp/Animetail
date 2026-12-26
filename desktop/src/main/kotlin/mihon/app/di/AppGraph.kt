package mihon.app.di

import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/**
 * Desktop DI facade backed directly by Injekt.
 */
object AppGraph {
    inline fun <reified T : Any> resolve(): T = Injekt.get()
}
