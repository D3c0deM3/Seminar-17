package uz.ttpu.hiltlab

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockWebServer
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import uz.ttpu.hiltlab.data.db.AppDatabase
import uz.ttpu.hiltlab.data.db.DatabaseModule
import uz.ttpu.hiltlab.data.db.NoteDao
import uz.ttpu.hiltlab.data.db.UserDao
import uz.ttpu.hiltlab.data.di.ApiClient
import uz.ttpu.hiltlab.data.di.DownloadClient
import uz.ttpu.hiltlab.data.network.GitHubService
import uz.ttpu.hiltlab.data.network.NetworkModule
import javax.inject.Singleton

/**
 * Q29: in every @HiltAndroidTest, DatabaseModule is gone and this one is used instead.
 * The SingletonComponent is rebuilt for each test -> a brand-new empty in-memory database each time.
 */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestDatabaseModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase =
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()

    @Provides fun noteDao(db: AppDatabase): NoteDao = db.noteDao()
    @Provides fun userDao(db: AppDatabase): UserDao = db.userDao()
}

/** One MockWebServer for the test process. Started lazily from a test thread. */
object TestServer {
    val server: MockWebServer by lazy { MockWebServer().apply { start() } }
}

/** Q30: the network module replaced by one that talks to MockWebServer. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [NetworkModule::class])
object TestNetworkModule {
    @Provides @Singleton @ApiClient fun apiClient(): OkHttpClient = OkHttpClient()
    @Provides @Singleton @DownloadClient fun downloadClient(): OkHttpClient = OkHttpClient()

    @Provides @Singleton
    fun gitHubService(@ApiClient client: OkHttpClient): GitHubService =
        Retrofit.Builder()
            .baseUrl(TestServer.server.url("/"))
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GitHubService::class.java)
}
