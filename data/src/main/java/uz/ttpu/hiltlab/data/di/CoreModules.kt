package uz.ttpu.hiltlab.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** Q15: Dispatchers.IO is injected, so a test can pass a StandardTestDispatcher instead. */
@Module
@InstallIn(SingletonComponent::class)
object DispatcherModule {
    @Provides @IoDispatcher
    fun ioDispatcher(): CoroutineDispatcher = Dispatchers.IO
}

/** Q15: the base URL is configuration, not code. */
@Module
@InstallIn(SingletonComponent::class)
object ConfigModule {
    @Provides @BaseUrl
    fun baseUrl(): String = "https://api.github.com/"
}
