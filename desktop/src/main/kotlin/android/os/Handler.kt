package android.os

class Looper private constructor() {
    companion object {
        private val mainLooper = Looper()

        @JvmStatic
        fun getMainLooper(): Looper = mainLooper

        @JvmStatic
        fun myLooper(): Looper = mainLooper

        @JvmStatic
        fun prepare() = Unit

        @JvmStatic
        fun loop() = Unit
    }
}

open class Handler @JvmOverloads constructor(val looper: Looper = Looper.getMainLooper()) {
    fun post(r: Runnable): Boolean {
        Thread(r).apply { isDaemon = true }.start()
        return true
    }

    fun postDelayed(r: Runnable, delayMillis: Long): Boolean {
        Thread {
            if (delayMillis > 0) Thread.sleep(delayMillis)
            r.run()
        }.apply { isDaemon = true }.start()
        return true
    }

    fun removeCallbacks(r: Runnable) = Unit
}
