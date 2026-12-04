package uz.ttpu.hiltlab.data.logging

import android.content.Context
import android.util.Log
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Q8 started as `class Logger @Inject constructor()`; Q11 turned it into an interface. */
interface Logger {
    fun log(message: String)
}

class LogcatLogger @Inject constructor() : Logger {
    override fun log(message: String) {
        Log.d("HiltLab", message)
    }
}

class FileLogger @Inject constructor(@ApplicationContext private val context: Context) : Logger {
    override fun log(message: String) {
        Log.d("HiltLab", "[file] $message")
        File(context.filesDir, "log.txt").appendText("${System.currentTimeMillis()} $message\n")
    }
}

/**
 * Q11: an interface can't be constructed, so tell Hilt which implementation to use.
 * Switching to FileLogger = change ONLY the parameter type below. Every consumer follows.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class LoggingModule {
    @Binds @Singleton
    abstract fun bindLogger(impl: LogcatLogger): Logger
}
