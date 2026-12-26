package com.animetail.desktop

import android.app.Application
import app.cash.quickjs.QuickJs
import com.animetail.desktop.core.InjektBootstrap
import eu.kanade.tachiyomi.network.JavaScriptEngine
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File

class QuickJsAndJsEngineTest {

    @Test
    fun `evaluates arithmetic, strings, booleans, functions and arrays`() {
        QuickJs.create().use { qjs ->
            qjs.evaluate("1 + 2 * 3") shouldBe 7
            qjs.evaluate("3.5 + 1.25") shouldBe 4.75
            qjs.evaluate("'hello ' + 'world'") shouldBe "hello world"
            qjs.evaluate("10 > 5") shouldBe true
            qjs.evaluate("function double(x) { return x * 2; } double(21);", "math.js") shouldBe 42
            qjs.evaluate("let arr = [1, 'two', 3]; arr.length;") shouldBe 3
            val arr = qjs.evaluate("['a', 'b', 'c']") as Array<*>
            arr.toList() shouldBe listOf("a", "b", "c")
            qjs.evaluate("undefined") shouldBe null
        }
    }

    @Test
    fun `rejects evaluate after close`() {
        val qjs = QuickJs.create()
        qjs.close()
        assertThrows<IllegalStateException> {
            qjs.evaluate("1 + 1")
        }
    }

    @Test
    fun `evaluates dean edwards packed script via JavaScriptEngine`(@TempDir tempDir: File) = runTest {
        InjektBootstrap.initForTest(tempDir)
        val app = Application(tempDir)
        val engine = JavaScriptEngine(app)
        Injekt.get<JavaScriptEngine>()

        // Packed JS evaluating to "https://cdn.example.com/stream/master.m3u8"
        val packedScript = """
            eval(function(p,a,c,k,e,d){e=function(c){return c.toString(36)};if(!''.replace(/^/,String)){while(c--){d[e(c)]=k[c]||e(c)}k=[function(e){return d[e]}];e=function(){return'\\w+'};c=1};while(c--){if(k[c]){p=p.replace(new RegExp('\\b'+e(c)+'\\b','g'),k[c])}}return p}('0 1="2://3.4.5/6/7.8";1;',9,9,'var|url|https|cdn|example|com|stream|master|m3u8'.split('|'),0,{}))
        """.trimIndent()

        val result: String = engine.evaluate(packedScript)
        result shouldBe "https://cdn.example.com/stream/master.m3u8"

        val sum: Int = engine.evaluate("const fn = (a, b) => a + b; fn(19, 23);")
        sum shouldBe 42
    }
}
