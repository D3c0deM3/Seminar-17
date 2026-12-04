package uz.ttpu.hiltlab

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Q7: the root of the graph. Hilt generates `Hilt_App` (build/generated/ksp/…), which creates the
 * SingletonComponent in onCreate() and injects this class. The Gradle plugin rewrites App to
 * extend Hilt_App, which is why we can write `: Application()` here.
 */
@HiltAndroidApp
class App : Application()
