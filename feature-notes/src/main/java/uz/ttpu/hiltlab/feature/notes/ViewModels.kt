package uz.ttpu.hiltlab.feature.notes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.ttpu.hiltlab.data.logging.Logger
import uz.ttpu.hiltlab.data.repository.GitHubUser
import uz.ttpu.hiltlab.data.repository.Note
import uz.ttpu.hiltlab.data.repository.NoteRepository
import uz.ttpu.hiltlab.data.repository.UserRepository
import javax.inject.Inject

/** Q21: no factory. @HiltViewModel + @Inject constructor, and hiltViewModel() in the composable. */
@HiltViewModel
class NotesViewModel @Inject constructor(
    private val repository: NoteRepository,
) : ViewModel() {

    /** null = still loading. */
    val notes: StateFlow<List<Note>?> =
        repository.observeNotes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun add(title: String): Boolean {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) {
            _error.value = "Title can't be empty"
            return false
        }
        _error.value = null
        viewModelScope.launch { repository.add(trimmed) }
        return true
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }
}

/**
 * Q22: Hilt supplies SavedStateHandle for free. Navigation puts the route argument "noteId"
 * into it, and it is saved/restored with the process, so it survives "Don't keep activities".
 */
@HiltViewModel
class NoteDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: NoteRepository,
) : ViewModel() {

    val noteId: Long = checkNotNull(savedStateHandle.get<Long>(NOTE_ID_ARG)) { "noteId is missing" }

    private val _note = MutableStateFlow<Note?>(null)
    val note: StateFlow<Note?> = _note.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    init {
        viewModelScope.launch {
            _note.value = repository.getNote(noteId)
            _loaded.value = true
        }
    }

    companion object {
        const val NOTE_ID_ARG = "noteId"
    }
}

/**
 * Q25: ONE instance shared by EditTitle and EditBody, because both screens ask for it from
 * the back-stack entry of the nested graph "edit". It is cleared when "edit" is popped.
 */
@HiltViewModel
class DraftViewModel @Inject constructor(
    private val repository: NoteRepository,
    private val logger: Logger,
) : ViewModel() {

    private val _title = MutableStateFlow("")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _body = MutableStateFlow("")
    val body: StateFlow<String> = _body.asStateFlow()

    init { logger.log("DraftViewModel created ${hashCode()}") }

    fun onTitleChange(value: String) { _title.value = value }
    fun onBodyChange(value: String) { _body.value = value }

    /** Saves a non-blank draft. Returns false if there's nothing to save. */
    fun save(): Boolean {
        val title = _title.value.trim()
        if (title.isEmpty()) return false
        val body = _body.value.trim()
        viewModelScope.launch { repository.add(title, body) }
        return true
    }

    override fun onCleared() {
        logger.log("DraftViewModel onCleared ${hashCode()}")
    }
}

@HiltViewModel
class UsersViewModel @Inject constructor(
    private val repository: UserRepository,
) : ViewModel() {

    val users: StateFlow<List<GitHubUser>> =
        repository.users.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun refresh() {
        _message.value = "Loading…"
        viewModelScope.launch {
            _message.value = repository.refresh().fold(
                onSuccess = { "Loaded $it users" },
                onFailure = { "Offline: showing the cache (${it::class.java.simpleName})" },
            )
        }
    }
}
