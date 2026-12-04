package uz.ttpu.notes.di

import android.content.Context
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import uz.ttpu.notes.data.AppDatabase
import uz.ttpu.notes.data.NoteDao
import uz.ttpu.notes.data.NoteRepository
import uz.ttpu.notes.data.github.GitHubApi
import uz.ttpu.notes.data.github.GitHubUserRepository

/**
 * Q3/Q4: manual DI for the Lecture 21 Notes app (Seminar 16). Every object is created HERE and
 * only here. Each creation prints a line so you can count them in Logcat (tag System.out).
 *
 * `by lazy` = created once, on first use. Change one to a getter (`val x get() = X()`) and it
 * is created again at every access: that's the bug Q3 asks you to observe.
 */
class AppContainer(private val context: Context) {

    val okHttpClient: OkHttpClient by lazy {
        println("created OkHttpClient")
        OkHttpClient()
    }

    val retrofit: Retrofit by lazy {
        println("created Retrofit")
        Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val gitHubApi: GitHubApi by lazy {
        println("created GitHubApi")
        retrofit.create(GitHubApi::class.java)
    }

    val database: AppDatabase by lazy {
        println("created AppDatabase")
        AppDatabase.build(context)          // was AppDatabase.getInstance(context) (a hidden global)
    }

    /** DAOs are cheap (Room caches them), so a getter is fine. */
    val noteDao: NoteDao get() = database.noteDao()

    val noteRepository: NoteRepository by lazy {
        println("created NoteRepository")
        NoteRepository(noteDao)
    }

    val gitHubUserRepository: GitHubUserRepository by lazy {
        println("created GitHubUserRepository")
        GitHubUserRepository(gitHubApi, database)
    }
}
