package uz.ttpu.hiltlab.lab

import javax.inject.Inject

// Q9: Hilt must build C before B before A, because each one needs the next.
class C @Inject constructor() {
    init { println("Q9 created C") }
}

class B @Inject constructor(val c: C) {
    init { println("Q9 created B") }
}

class A @Inject constructor(val b: B) {
    init { println("Q9 created A") }
}
