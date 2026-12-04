package uz.ttpu.hiltlab.data.network

import com.google.gson.annotations.SerializedName
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import uz.ttpu.hiltlab.data.di.ApiClient
import uz.ttpu.hiltlab.data.di.BaseUrl
import uz.ttpu.hiltlab.data.di.DownloadClient
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

interface GitHubService {
    @GET("users")
    suspend fun users(@Query("per_page") perPage: Int = 5): List<GitHubUserDto>
}

data class GitHubUserDto(
    val id: Long,
    val login: String,
    @SerializedName("avatar_url") val avatarUrl: String?,
)

/**
 * Q12: Retrofit and OkHttp are third-party classes (no @Inject constructor possible),
 * so @Provides builds them. @Singleton: built ONCE per app process. The println calls prove it.
 * (This replaces Lecture 20's ApiInstance object.)
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides @Singleton @ApiClient
    fun apiClient(): OkHttpClient {
        println("NetworkModule: creating @ApiClient OkHttpClient (10 s)")
        return OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    @Provides @Singleton @DownloadClient
    fun downloadClient(): OkHttpClient {
        println("NetworkModule: creating @DownloadClient OkHttpClient (60 s)")
        return OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    @Provides @Singleton
    fun retrofit(@ApiClient client: OkHttpClient, @BaseUrl baseUrl: String): Retrofit {
        println("NetworkModule: creating Retrofit for $baseUrl")
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides @Singleton
    fun gitHubService(retrofit: Retrofit): GitHubService {
        println("NetworkModule: creating GitHubService")
        return retrofit.create(GitHubService::class.java)
    }
}

/** Q14: the second consumer, which needs the OTHER client. */
class FileDownloader @Inject constructor(@DownloadClient private val client: OkHttpClient) {
    val timeoutSeconds: Int get() = client.readTimeoutMillis / 1000
}
