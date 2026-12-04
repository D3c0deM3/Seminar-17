package uz.ttpu.hiltlab.basics

import org.junit.Assert.assertEquals
import org.junit.Test

class FakeEngine(private val works: Boolean) : Engine {
    var startCalls = 0
    override fun start(): Boolean { startCalls++; return works }
}

class CarTest {
    @Test fun hardCar_onlyHappyPathIsTestable() {
        // We CAN test that it drives with a working engine...
        assertEquals("Driving", HardCar().drive())
        // ...but there is no way to give HardCar a broken engine, so the
        // "Engine broken" branch can never run in a test.
    }

    @Test fun car_withBrokenFakeEngine_reportsIt() {
        val engine = FakeEngine(works = false)
        assertEquals("Engine broken: call a mechanic", Car(engine).drive())
        assertEquals(1, engine.startCalls)        // we can even check how the engine was used
    }

    @Test fun car_withWorkingFakeEngine_drives() =
        assertEquals("Driving", Car(FakeEngine(works = true)).drive())
}
