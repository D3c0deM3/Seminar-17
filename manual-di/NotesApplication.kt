package uz.ttpu.notes

import android.app.Application
import uz.ttpu.notes.di.AppContainer

/** Q3: the container lives as long as the app process. Register in the manifest: android:name=".NotesApplication" */
class NotesApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
