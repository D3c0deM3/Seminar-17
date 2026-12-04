package uz.ttpu.hiltlab.data.repository

import androidx.room.withTransaction
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import uz.ttpu.hiltlab.data.BuildConfig
import uz.ttpu.hiltlab.data.db.AppDatabase
import uz.ttpu.hiltlab.data.db.NoteDao
import uz.ttpu.hiltlab.data.db.NoteEntity
import uz.ttpu.hiltlab.data.db.UserEntity
import uz.ttpu.hiltlab.data.di.IoDispatcher
import uz.ttpu.hiltlab.data.network.GitHubService
import java.io.IOException
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

// ---------------------------------------------------------------- models the UI sees
data class Note(val id: Long, val title: String, val body: String)
data class GitHubUser(val id: Long, val login: String, val avatarUrl: String?)

// ---------------------------------------------------------------- notes (Q23)
interface NoteRepository {
    fun observeNotes(): Flow<List<Note>>
    suspend fun getNote(id: Long): Note?
    suspend fun add(title: String, body: String = ""): Long
    suspend fun update(note: Note)
    suspend fun delete(id: Long)
}

/** Q15: every database call goes through the INJECTED dispatcher. */
class RoomNoteRepository @Inject constructor(
    private val dao: NoteDao,
    @IoDispatcher private val io: CoroutineDispatcher,
    private val clock: Clock,
) : NoteRepository {
    override fun observeNotes(): Flow<List<Note>> =
        dao.observeAll().map { rows -> rows.map { Note(it.id, it.title, it.body) } }.flowOn(io)

    override suspend fun getNote(id: Long): Note? =
        withContext(io) { dao.getById(id)?.let { Note(it.id, it.title, it.body) } }

    override suspend fun add(title: String, body: String): Long =
        withContext(io) { dao.insert(NoteEntity(title = title, body = body, createdAt = clock.now())) }

    override suspend fun update(note: Note) {
        withContext(io) {
            val old = dao.getById(note.id) ?: return@withContext
            dao.update(old.copy(title = note.title, body = note.body))
        }
    }

    override suspend fun delete(id: Long) {
        withContext(io) { dao.deleteById(id) }
    }
}

/** Time is a dependency too: tests use a fixed clock. */
class Clock @Inject constructor() {
    fun now(): Long = System.currentTimeMillis()
}

/** Q23: the fake. Used by the app in "fake mode" and by the JVM tests. */
class FakeNoteRepository @Inject constructor() : NoteRepository {
    private val notes = MutableStateFlow(
        listOf(
            Note(3, "Sample: Hilt", "@Inject, @Module, @InstallIn"),
            Note(2, "Sample: Room", "Entities, DAOs, migrations"),
            Note(1, "Sample: Retrofit", "GET /users?per_page=5"),
        )
    )
    private var nextId = 4L

    override fun observeNotes(): Flow<List<Note>> = notes.asStateFlow()
    override suspend fun getNote(id: Long): Note? = notes.value.find { it.id == id }
    override suspend fun add(title: String, body: String): Long {
        val id = nextId++
        notes.update { listOf(Note(id, title, body)) + it }
        return id
    }
    override suspend fun update(note: Note) = notes.update { list -> list.map { if (it.id == note.id) note else it } }
    override suspend fun delete(id: Long) = notes.update { list -> list.filterNot { it.id == id } }
}

// ---------------------------------------------------------------- GitHub users (offline-first)
interface UserRepository {
    val users: Flow<List<GitHubUser>>
    suspend fun refresh(): Result<Int>
}

class OfflineFirstUserRepository @Inject constructor(
    private val api: GitHubService,
    private val db: AppDatabase,
    @IoDispatcher private val io: CoroutineDispatcher,
) : UserRepository {
    override val users: Flow<List<GitHubUser>> =
        db.userDao().observeAll().map { rows -> rows.map { GitHubUser(it.id, it.login, it.avatarUrl) } }

    override suspend fun refresh(): Result<Int> = withContext(io) {
        try {
            val remote = api.users(perPage = 5)
            db.withTransaction {
                db.userDao().deleteAll()
                db.userDao().insertAll(remote.map { UserEntity(it.id, it.login, it.avatarUrl) })
            }
            Result.success(remote.size)
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: HttpException) {
            Result.failure(e)
        }
    }
}

// ---------------------------------------------------------------- bindings
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    /** Q21: the plain @Binds case, interface -> implementation. */
    @Binds @Singleton
    abstract fun bindUserRepository(impl: OfflineFirstUserRepository): UserRepository

    companion object {
        /**
         * Q23: real or fake. With no switch this would simply be
         *     @Binds abstract fun bindNoteRepository(impl: RoomNoteRepository): NoteRepository
         * Provider<> means the one NOT chosen is never even created (no database in fake mode).
         */
        @Provides @Singleton
        fun provideNoteRepository(
            real: Provider<RoomNoteRepository>,
            fake: Provider<FakeNoteRepository>,
        ): NoteRepository = if (BuildConfig.USE_FAKE_NOTES) fake.get() else real.get()
    }
}
