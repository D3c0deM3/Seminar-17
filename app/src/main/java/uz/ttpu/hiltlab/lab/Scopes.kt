package uz.ttpu.hiltlab.lab

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.scopes.ActivityRetainedScoped
import dagger.hilt.android.scopes.ViewModelScoped
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

// Q16: four classes that number their instances: #1, #2, …

private fun created(name: String, counter: AtomicInteger): Int =
    counter.incrementAndGet().also { println("Q16 created $name #$it") }

/** No scope: a NEW instance at every injection site. */
class UnscopedCounter @Inject constructor() {
    val number = created("Unscoped", count)
    companion object { val count = AtomicInteger() }
}

/** One per application (SingletonComponent). */
@Singleton
class SingletonCounter @Inject constructor() {
    val number = created("Singleton", count)
    companion object { val count = AtomicInteger() }
}

/** One per activity, SURVIVING rotation (ActivityRetainedComponent). */
@ActivityRetainedScoped
class RetainedCounter @Inject constructor() {
    val number = created("ActivityRetained", count)
    companion object { val count = AtomicInteger() }
}

/** One per ViewModel (ViewModelComponent). It can NOT be injected into an activity. */
@ViewModelScoped
class VmCounter @Inject constructor() {
    val number = created("ViewModelScoped", count)
    companion object { val count = AtomicInteger() }
}

@HiltViewModel
class ScopeViewModel @Inject constructor(
    val unscoped: UnscopedCounter,
    val singleton: SingletonCounter,
    val retained: RetainedCounter,
    val vmScoped1: VmCounter,
    val vmScoped2: VmCounter,       // same ViewModel -> same instance as vmScoped1
) : ViewModel() {
    fun describe() =
        "ViewModel: unscoped #${unscoped.number}, singleton #${singleton.number}, " +
            "retained #${retained.number}, vmScoped #${vmScoped1.number}/#${vmScoped2.number}"
}
