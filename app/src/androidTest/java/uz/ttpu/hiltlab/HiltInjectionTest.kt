package uz.ttpu.hiltlab

import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import uz.ttpu.hiltlab.data.logging.Logger
import uz.ttpu.hiltlab.data.repository.NoteRepository
import uz.ttpu.hiltlab.data.repository.RoomNoteRepository
import uz.ttpu.hiltlab.data.repository.UserRepository
import uz.ttpu.hiltlab.lab.SingletonCounter
import uz.ttpu.hiltlab.lab.UnscopedCounter
import javax.inject.Inject

/**
 * Q28: the three pieces, each removable for the experiment:
 *   (1) the runner (build.gradle.kts: testInstrumentationRunner)
 *   (2) the rule below
 *   (3) hiltRule.inject() in setUp
 */
@HiltAndroidTest
class HiltInjectionTest {

    @get:Rule val hiltRule = HiltAndroidRule(this)

    @Inject lateinit var repository: NoteRepository
    @Inject lateinit var users: UserRepository
    @Inject lateinit var logger: Logger
    @Inject lateinit var singleton1: SingletonCounter
    @Inject lateinit var singleton2: SingletonCounter
    @Inject lateinit var unscoped1: UnscopedCounter
    @Inject lateinit var unscoped2: UnscopedCounter

    @Before fun setUp() = hiltRule.inject()

    @Test fun repositoryIsTheRoomOne_andStartsEmpty() = runTest {
        assertTrue(repository is RoomNoteRepository)
        assertEquals(0, repository.observeNotes().first().size)
        repository.add("From a Hilt test")
        assertEquals(listOf("From a Hilt test"), repository.observeNotes().first().map { it.title })
    }

    @Test fun scopes() {
        assertSame(singleton1, singleton2)       // @Singleton: one per component
        assertNotSame(unscoped1, unscoped2)      // no scope: new each time
    }

    @Test fun loggerIsBound() {
        logger.log("Q11: injected ${logger::class.simpleName} in a test")
    }

    @Test fun usersComeFromMockWebServer_andAreCached() = runTest {
        TestServer.server.enqueue(
            MockResponse().setBody("""[{"id":1,"login":"mojombo","avatar_url":null},{"id":2,"login":"defunkt","avatar_url":null}]""")
        )
        assertTrue(users.refresh().isSuccess)
        assertEquals(listOf("mojombo", "defunkt"), users.users.first().map { it.login })

        TestServer.server.enqueue(MockResponse().setResponseCode(404))
        val failed = users.refresh()
        assertEquals(404, (failed.exceptionOrNull() as HttpException).code())
        assertEquals(2, users.users.first().size)          // the cache is unchanged
    }
}
