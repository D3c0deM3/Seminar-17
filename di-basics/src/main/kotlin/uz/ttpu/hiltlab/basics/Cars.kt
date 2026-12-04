package uz.ttpu.hiltlab.basics

interface Engine {
    /** Returns true if the engine started. */
    fun start(): Boolean
}

class PetrolEngine : Engine {
    override fun start(): Boolean = true          // a real engine; can't be told to fail
}

/** "Construct": the car builds its own engine. Nobody outside can change it. */
class HardCar {
    private val engine = PetrolEngine()
    fun drive(): String = if (engine.start()) "Driving" else "Engine broken: call a mechanic"
}

/** "Supplied": the engine is passed in (constructor injection). */
class Car(private val engine: Engine) {
    fun drive(): String = if (engine.start()) "Driving" else "Engine broken: call a mechanic"
}
