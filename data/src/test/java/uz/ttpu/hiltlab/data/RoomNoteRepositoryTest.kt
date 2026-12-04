package uz.ttpu.hiltlab.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uz.ttpu.hiltlab.data.db.NoteDao
import uz.ttpu.hiltlab.data.db.NoteEntity
import uz.ttpu.hiltlab.data.repository.Clock
import uz.ttpu.hiltlab.data.repository.Note
import uz.ttpu.hiltlab.data.repository.RoomNoteRepository

/** Q15 + Q27: the repository built by hand. No Hilt, no Android, no Room database. */
class RoomNoteRepositoryTest {

    private class FakeNoteDao : NoteDao {
        val rows = MutableStateFlow<List<NoteEntity>>(emptyList())
        private var nextId = 1L
        override fun observeAll(): Flow<List<NoteEntity>> = rows.map { it.sortedByDescending(NoteEntity::createdAt) }
        override suspend fun getById(id: Long) = rows.value.find { it.id == id }
        override suspend fun insert(note: NoteEntity): Long {
            val id = nextId++; rows.update { it + note.copy(id = id) }; return id
        }
        override suspend fun update(note: NoteEntity): Int {
            if (rows.value.none { it.id == note.id }) return 0
            rows.update { list -> list.map { if (it.id == note.id) note else it } }; return 1
        }
        override suspend fun deleteById(id: Long): Int {
            val before = rows.value.size; rows.update { list -> list.filterNot { it.id == id } }; return before - rows.value.size
        }
    }

    private val dao = FakeNoteDao()
    private val clock = Clock()

    @Test fun addThenObserve_usesTheInjectedDispatcher() = runTest {
        val repo = RoomNoteRepository(dao, StandardTestDispatcher(testScheduler), clock)
        val id = repo.add("Hello", "world")
        assertEquals(listOf(Note(id, "Hello", "world")), repo.observeNotes().first())
    }

    @Test fun updateAndDelete() = runTest {
        val repo = RoomNoteRepository(dao, StandardTestDispatcher(testScheduler), clock)
        val id = repo.add("draft")
        repo.update(Note(id, "final", "text"))
        assertEquals("final", repo.getNote(id)?.title)
        repo.delete(id)
        assertNull(repo.getNote(id))
    }

    @Test fun updateOfMissingNote_doesNothing() = runTest {
        val repo = RoomNoteRepository(dao, StandardTestDispatcher(testScheduler), clock)
        repo.update(Note(99, "ghost", ""))
        assertEquals(emptyList<Note>(), repo.observeNotes().first())
    }
}
