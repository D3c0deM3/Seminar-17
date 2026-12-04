package uz.ttpu.hiltlab.feature.notes

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import uz.ttpu.hiltlab.data.logging.Logger
import uz.ttpu.hiltlab.data.repository.FakeNoteRepository
import kotlin.test.assertFailsWith

/**
 * Q22 + Q27: every ViewModel is created with its constructor and hand-made fakes.
 * No Hilt runner, no Android device. @Inject constructor is just a constructor.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelTests {

    private val logged = mutableListOf<String>()
    private val logger = object : Logger { override fun log(message: String) { logged += message } }

    @Before fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    // ---------------- NotesViewModel ----------------
    @Test fun notes_loadsSampleData_andAdds() = runTest {
        val repo = FakeNoteRepository()
        val vm = NotesViewModel(repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.notes.collect {} }
        advanceUntilIdle()
        assertEquals(3, vm.notes.value?.size)

        assertTrue(vm.add("  New  "))
        advanceUntilIdle()
        assertEquals("New", vm.notes.value?.first()?.title)
    }

    @Test fun notes_blankTitleRejected() = runTest {
        val repo = FakeNoteRepository()
        val vm = NotesViewModel(repo)
        assertFalse(vm.add("   "))
        assertNotNull(vm.error.value)
        advanceUntilIdle()
        assertEquals(3, repo.observeNotes().first().size)
    }

    // ---------------- NoteDetailViewModel (Q22) ----------------
    @Test fun detail_readsNoteIdFromSavedStateHandle() = runTest {
        val repo = FakeNoteRepository()
        val id = repo.add("Seven", "the body")
        val vm = NoteDetailViewModel(SavedStateHandle(mapOf("noteId" to id)), repo)
        advanceUntilIdle()
        assertEquals(id, vm.noteId)
        assertEquals("Seven", vm.note.value?.title)
    }

    @Test fun detail_withId7_fromTheWorksheet() = runTest {
        val vm = NoteDetailViewModel(SavedStateHandle(mapOf("noteId" to 7L)), FakeNoteRepository())
        advanceUntilIdle()
        assertEquals(7L, vm.noteId)
        assertTrue(vm.loaded.value)
        assertEquals(null, vm.note.value)       // the fake has no note 7
    }

    @Test fun detail_withoutArgument_fails() {
        assertFailsWith<IllegalStateException> { NoteDetailViewModel(SavedStateHandle(), FakeNoteRepository()) }
    }

    // ---------------- DraftViewModel (Q25 logic) ----------------
    @Test fun draft_savesTitleAndBody() = runTest {
        val repo = FakeNoteRepository()
        val vm = DraftViewModel(repo, logger)
        vm.onTitleChange("Draft title")
        vm.onBodyChange("Draft body")
        assertTrue(vm.save())
        advanceUntilIdle()
        val saved = repo.observeNotes().first().first()
        assertEquals("Draft title" to "Draft body", saved.title to saved.body)
    }

    @Test fun draft_emptyTitleNotSaved() = runTest {
        val repo = FakeNoteRepository()
        assertFalse(DraftViewModel(repo, logger).save())
        advanceUntilIdle()
        assertEquals(3, repo.observeNotes().first().size)
    }
}
