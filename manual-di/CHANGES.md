# Q4: the `manual-di` branch of the Lecture 21 Notes app (Seminar 16)

Copy `AppContainer.kt` to `app/src/main/java/uz/ttpu/notes/di/`, copy `NotesApplication.kt` to
`app/src/main/java/uz/ttpu/notes/`, then make these edits:

| # | File | Change |
|---|---|---|
| 1 | `di/AppContainer.kt` | **new** (58 lines) |
| 2 | `NotesApplication.kt` | **new** (15 lines) |
| 3 | `AndroidManifest.xml` | `android:name=".NotesApplication"` (+1) |
| 4 | `data/AppDatabase.kt` | `getInstance()` + `@Volatile instance` → one public `fun build(context)` (−6, +1) |
| 5 | `ui/notes/NoteViewModel.kt` | factory: `NoteViewModel(app.container.noteRepository)` instead of `AppDatabase.getInstance(app)` (+2, −1) |
| 6 | `ui/notebooks/NotebooksScreen.kt` | factory: `NotebooksViewModel(app.container.database.notebookDao())` (+2, −1) |
| 7 | `ui/debug/DebugScreen.kt` | `val c = (context.applicationContext as NotesApplication).container`; use `c.database`, `c.gitHubUserRepository` (+2, −2) |

The factories become:
```kotlin
initializer {
    val app = checkNotNull(this[APPLICATION_KEY]) as NotesApplication
    NoteViewModel(app.container.noteRepository)
}
```

**Result: 7 files touched, about 81 lines added (73 in the two new files, 8 in edits) and about 10 removed.**
After this, `grep -rn "getInstance\|createGitHubApi()" app/src/main` finds nothing outside `AppContainer`.
