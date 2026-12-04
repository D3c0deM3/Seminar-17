# HiltLab — Dependency Injection with Hilt (Lecture 22, Q1–Q30)

The capstone that connects Lectures 20–22: **GitHub users with a Room cache** and a **notes feature**, wired with Hilt.
It uses Kotlin, Jetpack Compose, Navigation, Room and Retrofit. Hilt is 2.57.1 (with KSP). minSdk is 24.
Answers to all 30 questions are in **[NOTES.md](NOTES.md)**.

## Modules

| Module | Contents |
|---|---|
| `:app` | `@HiltAndroidApp App`, `MainActivity` (NavHost), the DI lab (`lab/`: A–B–C chain, scope counters, `SecondActivity`, `PingReceiver`), the instrumented tests |
| `:feature-notes` | the notes, detail, draft (nested graph) and users screens, and the `@HiltViewModel`s |
| `:data` | Room, Retrofit, repositories, and **all Hilt modules** with their qualifiers |
| `:di-basics` | plain Kotlin: `HardCar` vs `Car(engine)` (Q1) |
| `manual-di/` | not a module: the hand-wired `AppContainer` for the Lecture 21 app (Q3–Q4) |

## Component diagram (what is installed where)

```mermaid
graph TD
  subgraph SingletonComponent ["SingletonComponent  (@Singleton)"]
    NM["NetworkModule<br/>@ApiClient OkHttpClient · @DownloadClient OkHttpClient<br/>Retrofit · GitHubService"]
    DM["DatabaseModule<br/>AppDatabase · NoteDao · UserDao"]
    CM["DispatcherModule · ConfigModule<br/>@IoDispatcher · @BaseUrl"]
    LM["LoggingModule<br/>@Binds Logger ← LogcatLogger"]
    RM["RepositoryModule<br/>@Binds UserRepository ← OfflineFirstUserRepository<br/>@Provides NoteRepository ← Room | Fake"]
    S1["SingletonCounter"]
  end
  subgraph ActivityRetainedComponent ["ActivityRetainedComponent  (@ActivityRetainedScoped)"]
    R1["RetainedCounter"]
    subgraph ViewModelComponent ["ViewModelComponent  (@ViewModelScoped)"]
      VM["NotesViewModel · NoteDetailViewModel(SavedStateHandle)<br/>DraftViewModel · UsersViewModel · ScopeViewModel · VmCounter"]
    end
    subgraph ActivityComponent ["ActivityComponent"]
      MA["MainActivity · SecondActivity (field injection)"]
    end
  end
  PR["PingReceiver (field injection, in onReceive)"]
  SingletonComponent --> ActivityRetainedComponent
  SingletonComponent -.-> PR
```

**In tests**, `TestNetworkModule` (MockWebServer) replaces `NetworkModule`, and `TestDatabaseModule` (in-memory Room)
replaces `DatabaseModule`. Both use `@TestInstallIn`.

## Dependency diagram (arrow = "needs")

```mermaid
graph LR
  NotesScreen --> NotesViewModel --> NoteRepository
  NoteDetailScreen --> NoteDetailViewModel --> NoteRepository
  NoteDetailViewModel --> SavedStateHandle
  EditTitle & EditBody --> DraftViewModel --> NoteRepository
  DraftViewModel --> Logger
  UsersScreen --> UsersViewModel --> UserRepository
  NoteRepository -. "@Provides (switch)" .-> RoomNoteRepository & FakeNoteRepository
  RoomNoteRepository --> NoteDao --> AppDatabase --> AppCtx["@ApplicationContext Context"]
  RoomNoteRepository --> IO["@IoDispatcher"] & Clock
  UserRepository -. "@Binds" .-> OfflineFirstUserRepository
  OfflineFirstUserRepository --> GitHubService --> Retrofit --> ApiClient["@ApiClient OkHttpClient"]
  Retrofit --> BaseUrl["@BaseUrl String"]
  OfflineFirstUserRepository --> AppDatabase & IO
  FileDownloader --> DownloadClient["@DownloadClient OkHttpClient"]
  Logger -. "@Binds" .-> LogcatLogger
```

## Running

- `./gradlew test`: 13 JVM tests (`:di-basics`, `:data`, `:feature-notes`). No device and no Hilt.
- `./gradlew :app:connectedAndroidTest`: 6 Hilt instrumented tests (injection, scopes, MockWebServer, two Compose UI tests).
- Fake data mode: `./gradlew :app:installDebug -PfakeNotes=true`.
- Logcat: tag `HiltLab` (Logger) and `System.out` (creation prints for Q3, Q9, Q12 and Q16).

## Not done yet (for you)

- **Build in Android Studio.** This project was written without a compiler. If Gradle sync complains, update `ksp`
  in `gradle/libs.versions.toml` to the newest release. Hilt 2.57.1 is the version the worksheet requires. If it
  doesn't support AGP 9 yet, use the newest Hilt.
- The ✎ items in `NOTES.md`: exact error messages, screenshots and Logcat excerpts.
- Git: the `manual-di` and `hilt` branches (Q4/Q21), and one commit per question (`q16: scope experiment`).
