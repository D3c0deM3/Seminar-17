package uz.ttpu.hiltlab.feature.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun NotesScreen(
    vm: NotesViewModel,
    onOpenNote: (Long) -> Unit,
    onNewDraft: () -> Unit,
    onOpenUsers: () -> Unit,
    onOpenLab: () -> Unit,
) {
    val notes by vm.notes.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var title by rememberSaveable { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onNewDraft) { Text("Draft") }
            OutlinedButton(onClick = onOpenUsers) { Text("GitHub users") }
            OutlinedButton(onClick = onOpenLab) { Text("DI lab") }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("New note title") },
                isError = error != null,
                supportingText = if (error != null) { { Text(error.orEmpty()) } } else null,
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { if (vm.add(title)) title = "" }) { Text("Add") }
        }
        val list = notes
        when {
            list == null -> CircularProgressIndicator()
            list.isEmpty() -> Text("No notes yet")
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it.id }) { note ->
                    ListItem(
                        headlineContent = { Text(note.title) },
                        supportingContent = if (note.body.isNotBlank()) { { Text(note.body) } } else null,
                        trailingContent = { TextButton(onClick = { vm.delete(note.id) }) { Text("Delete") } },
                        modifier = Modifier.clickable { onOpenNote(note.id) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
fun NoteDetailScreen(vm: NoteDetailViewModel) {
    val note by vm.note.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("noteId from SavedStateHandle: ${vm.noteId}", style = MaterialTheme.typography.labelMedium)
        val n = note
        when {
            !loaded -> CircularProgressIndicator()
            n == null -> Text("Note not found")
            else -> {
                Text(n.title, style = MaterialTheme.typography.headlineSmall)
                Text(n.body.ifBlank { "(no text)" })
            }
        }
    }
}

@Composable
fun EditTitleScreen(vm: DraftViewModel, onNext: () -> Unit) {
    val title by vm.title.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Step 1 of 2 · DraftViewModel #${vm.hashCode()}", style = MaterialTheme.typography.labelMedium)
        OutlinedTextField(title, vm::onTitleChange, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = onNext) { Text("Next") }
    }
}

@Composable
fun EditBodyScreen(vm: DraftViewModel, onDone: () -> Unit) {
    val title by vm.title.collectAsStateWithLifecycle()
    val body by vm.body.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Step 2 of 2 · DraftViewModel #${vm.hashCode()}", style = MaterialTheme.typography.labelMedium)
        Text("Title from step 1: \"$title\"", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(body, vm::onBodyChange, label = { Text("Body") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.save(); onDone() }) { Text("Save and close") }
    }
}

@Composable
fun UsersScreen(vm: UsersViewModel) {
    val users by vm.users.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = vm::refresh) { Text("Refresh from GitHub") }
        message?.let { Text(it) }
        LazyColumn {
            items(users, key = { it.id }) { user ->
                ListItem(headlineContent = { Text(user.login) }, supportingContent = { Text("id ${user.id}") })
            }
        }
    }
}
