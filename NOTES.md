# NOTES: Dependency Injection with Hilt (Lecture 22)

> **How to read this file.** The project was written without a build machine (no JDK), so it hasn't been
> compiled or run yet. Each hands-on answer points to the code and gives the **expected** result according
> to the Hilt/Dagger documentation. Lines marked **✎** need what *you* see (an exact error, a screenshot, a
> Logcat excerpt). Error texts marked "expected" are the standard Dagger/Hilt messages. Copy the real ones
> from your build. Theoretical answers follow the Hilt docs; check slide numbers against Lecture 22.

---

## Section 1 — DI fundamentals & manual DI

### Q1 (hands-on): `HardCar` vs `Car`
The code is in `di-basics/` (a plain Kotlin module), with tests in `di-basics/src/test/.../CarTest.kt`.
- **`HardCar`:** you can only test the happy path ("Driving"). The engine is created inside with `PetrolEngine()`,
  so there's no way to give it a broken engine, and the "Engine broken" branch can't be tested at all.
- **`Car(engine)`:** a `FakeEngine(works = false)` tests the failure branch. You can also check *how* the engine
  was used (`startCalls == 1`), because the dependency is supplied from outside.

### Q2 (theory): construct / grab / supplied
| Snippet | Kind | Why |
|---|---|---|
| (a) `Room.databaseBuilder(...).build()` inside a class | **construct** | the class builds its own dependency |
| (b) `ApiInstance.service` | **grab** | it reaches out to a global object (a service locator) |
| (c) `class Repo(private val api: Api)` | **supplied** | constructor injection: the caller decides which `Api` |
| (d) `LocalContext.current` | **grab** | the composable pulls it from the composition (an implicit, ambient lookup) |
| (e) `by viewModels()` with a custom factory | **grab** | the Activity pulls the ViewModel from its `ViewModelStore`. Its *dependencies* are supplied by the factory |
| (f) `@Inject lateinit var logger` | **supplied** | field injection: Hilt sets the field from outside |

### Q3 (hands-on): `AppContainer`
See `manual-di/AppContainer.kt` and `manual-di/NotesApplication.kt`, which are written for the Lecture 21 Notes app (`Seminar 16`).
Every object prints `created X` when it is created.
- With `by lazy` (as written), after going through three screens, `OkHttpClient`, `Retrofit`, `GitHubApi`,
  `AppDatabase`, `NoteRepository` and `GitHubUserRepository` are each created **once**.
- The classic manual-DI mistake is a getter (`val noteRepository get() = NoteRepository(...)`) or a factory that
  calls `NoteRepository(...)` itself. Then you get **"created NoteRepository" once per screen or ViewModel**, so 3 times.
- **Should be created only once:**
  - `OkHttpClient`: it has its own thread pool and connection pool.
  - `Retrofit`: it is expensive to build and caches the service methods.
  - `AppDatabase`: several instances mean several connections, and invalidation stops working between them.
  - The repositories are cheap, but should also be single instances so that they share state.

✎ Paste your Logcat counts.

### Q4 (hands-on): the `manual-di` branch
See `manual-di/CHANGES.md`: **7 files touched, about 81 lines added** (and about 10 removed). After the change, no
`AppDatabase.getInstance()` or `createGitHubApi()` calls remain outside `AppContainer`.

### Q5 (theory): the dependency graph
```mermaid
graph LR
  NotesScreen --> NoteViewModel --> NoteRepository --> NoteDao --> AppDatabase --> Context
  NotebooksScreen --> NotebooksViewModel --> NotebookDao --> AppDatabase
  UsersScreen --> UsersViewModel --> GitHubUserRepository --> GitHubApi --> Retrofit --> OkHttpClient
  GitHubUserRepository --> AppDatabase
```
Pains this graph shows (slide 7), and what Hilt does about each:

| Pain | Hilt |
|---|---|
| A **ViewModel factory** for every ViewModel (`viewModelFactory { initializer { … } }`) | **removed**: `@HiltViewModel` + `hiltViewModel()` |
| **Creation order** by hand (OkHttp before Retrofit before API before repository) | **removed**: Dagger computes the order |
| **Lifetimes/scopes** by hand (`by lazy` in an Application-level container; nothing for per-screen objects) | **moved**: you still choose a scope, but with an annotation (`@Singleton`, `@ViewModelScoped`…) and a matching component |
| Passing the `Context` and the container everywhere (`as NotesApplication`) | **removed**: `@ApplicationContext`, injection into Android classes |
| **Swapping implementations** for tests (fakes) | **moved**: to `@TestInstallIn`/`@BindValue`, still code you write |
| One growing container that knows every class | **moved**: split into modules next to the code they provide |

---

## Section 2 — Setting up Hilt

### Q6 (hands-on): plugin and dependencies
- Root `build.gradle.kts`: `alias(libs.plugins.hilt) apply false` and `alias(libs.plugins.ksp) apply false`.
- In each module: `alias(libs.plugins.ksp)`, `alias(libs.plugins.hilt)`, `implementation(libs.hilt.android)` and `ksp(libs.hilt.compiler)`.
- Version **2.57.1** in `libs.versions.toml`.

Mistakes (✎ copy yours):
1. **Plugin applied, compiler missing:** no `Hilt_*` classes are generated, but the plugin rewrites `App` to extend
   `Hilt_App`. Expected: the build fails in the Hilt transform/aggregation step, with an error that `Hilt_App`
   (or `Hilt_MainActivity`) can't be found.
2. **Compiler present, plugin missing:** expected
   `[Hilt] Expected @HiltAndroidApp to have a value. Did you forget to apply the Gradle Plugin? (com.google.dagger.hilt.android)`
   Without the plugin you'd have to write `@HiltAndroidApp(Application::class) class App : Hilt_App()` yourself.

### Q7 (hands-on): `@HiltAndroidApp`
`App.kt` and `android:name=".App"` in the manifest.
- **Manifest line removed** → it crashes at the first injection (in `MainActivity.onCreate`):
  `java.lang.IllegalStateException: Hilt Activity must be attached to an @HiltAndroidApp Application. Did you forget to specify your Application's class name in your manifest's <application />'s android:name attribute?`
- **Annotation removed** (manifest line kept) → `App` is a plain `Application`, so you get the same `IllegalStateException`
  at run time. ✎ Note whether your build fails first; that depends on the plugin version.
- **What Hilt generated:** look in `app/build/generated/ksp/debug/java/uz/ttpu/hiltlab/Hilt_App.java`.
  - It is an abstract `Application` that owns an `ApplicationComponentManager`.
  - The manager creates `DaggerApp_HiltComponents_SingletonC`, which is the **SingletonComponent**, the root of the graph.
  - In `onCreate()` it injects `App` before calling `super.onCreate()`.
  - The Gradle plugin rewrites `App`'s superclass to `Hilt_App`.

### Q8 (hands-on): field injection
`MainActivity` has `@Inject lateinit var logger: Logger`.
1. A `private` field → build error: `Dagger does not support injection into private fields`.
2. Without `@AndroidEntryPoint` → `kotlin.UninitializedPropertyAccessException: lateinit property logger has not been initialized`.
   Nobody injects the activity any more.

**Why field injection on Android classes:** the **system** creates Activities, Services and Receivers with their
no-argument constructors (from the manifest), so nobody can pass dependencies into a constructor. Hilt can only
fill fields after creation, in `super.onCreate()`.
**Everywhere else, prefer constructor injection:**
- the dependencies are explicit and can be `val` (immutable, never "not initialized");
- the class can't exist half-built;
- a test can simply call the constructor, without Hilt.

### Q9 (hands-on): the creation chain
`lab/Chain.kt` (`A(b)`, `B(c)`, `C()`), injected twice into `MainActivity` (`a1`, `a2`).
- Expected Logcat: `created C`, `created B`, `created A`, then **again** `C, B, A` for `a2`.
- `a1 === a2` is **false**, and the DI lab screen shows it. `A` has no scope, so every injection site gets a new
  object, and a new `B` and `C` with it.

### Q10 (theory): reading a Dagger error
```
[Dagger/MissingBinding] uz.ttpu.hiltlab.data.logging.Logger cannot be provided without an @Provides-annotated method.   ← (1) the type that is missing
    uz.ttpu.hiltlab.data.logging.Logger is injected at
        uz.ttpu.hiltlab.feature.notes.DraftViewModel(…, logger)                                                       ← (3) the chain, read upward
    uz.ttpu.hiltlab.feature.notes.DraftViewModel is injected at
        …DraftViewModel_HiltModules.BindsModule.binds(vm)
    …
    dagger.hilt.android.internal.lifecycle.HiltViewModelFactory.ViewModelFactoriesEntryPoint.getHiltViewModelMap() [App_HiltComponents.SingletonC → … → ViewModelC]   ← (2) where the request started (the entry point, last line)
```
- The **first line** names the type that can't be provided.
- The **last line** is where the request started: an entry point such as an activity's injector or the ViewModel map. It also shows the component.
- Each `X is injected at Y` line in between is one step of the dependency chain.

The two classes of error:
1. **Missing binding:** an interface, or a third-party class with no `@Inject constructor`.
   - Fix for an interface: a `@Binds` that maps the interface to an implementation.
   - Fix for a class you don't own (Retrofit, OkHttp, Room): a `@Provides` that builds it.
   - Also check that the module is `@InstallIn` a component that is visible from the injection site.
2. **Dependency cycle** (`[Dagger/DependencyCycle] Found a dependency cycle: A → B → A`).
   - Best fix: redesign by extracting the shared part into a third class that both depend on.
   - Otherwise, break the cycle with `Provider<T>` or `Lazy<T>`, which defer the creation.

---

## Section 3 — Modules, bindings & qualifiers

### Q11 (hands-on): `@Binds`
In `data/logging/Logging.kt`: the interface `Logger`, plus `LogcatLogger` and `FileLogger`, and
`LoggingModule.bindLogger(impl: LogcatLogger): Logger`.
To switch, change only `impl: LogcatLogger` to `impl: FileLogger`. All consumers follow without any other edit:
`MainActivity`, `DraftViewModel`, `PingReceiver` and the Hilt test. The DI lab shows "Logger = FileLogger", and
`files/log.txt` starts filling up (Device Explorer).

### Q12 (hands-on): `@Provides` for third-party classes
`data/network/Network.kt` → `NetworkModule` has `@Provides @Singleton` for the `@ApiClient` and `@DownloadClient`
`OkHttpClient`s, `Retrofit` and `GitHubService`. Each provider prints a line, and there is **no `ApiInstance`** in this project.
Expected, through Notes → GitHub users → DI lab → back: `creating Retrofit` **exactly once**, the first time something needs
`GitHubService` (the users screen). ✎ Paste the Logcat excerpt.

### Q13 (hands-on): `@ApplicationContext`
`data/db/Database.kt` → `DatabaseModule.database(@ApplicationContext context)`, plus `noteDao(db)` and `userDao(db)`.
Remove the qualifier → expected:
`[Dagger/MissingBinding] android.content.Context cannot be provided without an @Provides-annotated method.`
**What a plain `Context` is ambiguous about:**
- *Which* context: the **Application** (it lives as long as the process) or an **Activity** (it dies on rotation, has a theme and a window)?
- Hilt deliberately binds only the qualified ones, `@ApplicationContext` and `@ActivityContext`, so you must say which lifetime you mean.
- A `@Singleton` database must hold the application one, or it would leak an activity.

### Q14 (hands-on): two `OkHttpClient`s
The final code uses custom qualifiers `@ApiClient` (10 s) and `@DownloadClient` (60 s), defined in `di/Qualifiers.kt`.
- The **first version** used `@Named("api")` and `@Named("download")` both on the `@Provides` functions and on the injection sites.
- **Consumers:**
  - `NetworkModule.retrofit(@ApiClient client, …)` uses the 10 s client.
  - `FileDownloader(@DownloadClient client)` uses the 60 s one. The DI lab shows "download timeout 60 s".

Drop the qualifier on `FileDownloader` and you get the expected error
`[Dagger/MissingBinding] okhttp3.OkHttpClient cannot be provided without an @Inject constructor or an @Provides-annotated method.`
Both clients exist, but only under qualified keys.

**Why custom qualifiers beat string names:**
1. **The compiler checks them.** A typo in `@Named("dowload")` is just a different key, which gives a confusing
   missing binding. `@DownloadClient` either resolves or doesn't compile, and renaming it is a safe refactor.
2. **They are discoverable and self-documenting.** "Find usages" works, they can carry KDoc, and two modules can't
   accidentally collide on the same string.

### Q15 (hands-on): `@BaseUrl` and `@IoDispatcher`
`di/Qualifiers.kt`, `di/CoreModules.kt` (`DispatcherModule`, `ConfigModule`). They are used in `NetworkModule.retrofit(@BaseUrl …)`
and in `RoomNoteRepository(@IoDispatcher io)`, which runs every call through `withContext(io)` / `flowOn(io)`.
JVM test: `data/src/test/.../RoomNoteRepositoryTest.kt` passes `StandardTestDispatcher(testScheduler)` and a fake DAO.
No Android class is used, and it runs with `./gradlew :data:test`.

---

## Section 4 — Components & scopes

### Q16 (hands-on): the scope experiment
The classes are in `lab/Scopes.kt`: `UnscopedCounter`, `@Singleton SingletonCounter`, `@ActivityRetainedScoped RetainedCounter`
and `@ViewModelScoped VmCounter`. They are injected into `MainActivity`, `SecondActivity` and `ScopeViewModel`, and the
**DI lab** screen shows the numbers.

**Prediction** (✎ run it, then mark every wrong cell):
| Class | MainActivity | SecondActivity | ViewModel (in MainActivity) | MainActivity after rotation |
|---|---|---|---|---|
| no scope | new | new | new | **new** |
| `@Singleton` | #1 | #1 (same) | #1 (same) | #1 (same) |
| `@ActivityRetainedScoped` | #1 | **#2** (other activity) | #1 (same activity's retained component) | **#1** (survives rotation) |
| `@ViewModelScoped` | ✗ **build error**: not visible from ActivityComponent | ✗ | #1 (both fields in the VM are the same) | #1 (the ViewModel survives) |

So `@ViewModelScoped` can only go into the ViewModel. The activities inject the other three.

### Q17 (theory): the component hierarchy
```
SingletonComponent                 @Singleton            (Application)
├── ServiceComponent               @ServiceScoped
└── ActivityRetainedComponent      @ActivityRetainedScoped   survives configuration changes
    ├── ViewModelComponent         @ViewModelScoped          survives configuration changes
    └── ActivityComponent          @ActivityScoped           recreated on rotation
        ├── ViewComponent          @ViewScoped
        └── FragmentComponent      @FragmentScoped
            └── ViewWithFragmentComponent
```
A child sees everything its ancestors provide. It never sees its siblings or descendants.
- A `@Singleton` class needing an `@ActivityScoped` class is **illegal**. The parent can't see the child, and a
  singleton would keep a dead activity's object alive.
- An `@ActivityScoped` class needing a `@Singleton` is **legal**: the child uses its ancestor.
- A `@ViewModelScoped` class injected into an activity is **illegal**. `ViewModelComponent` is a *sibling branch*
  of `ActivityComponent`, not an ancestor.
- **What survives a configuration change:** the Singleton, ActivityRetained and ViewModel scopes survive. The
  Activity, Fragment and View scopes are recreated, and so is everything unscoped that is injected into them.

### Q18 (hands-on): illegal scopes are build errors
1. `@Singleton class Session @Inject constructor(x: ActivityThing)`, where `ActivityThing` is `@ActivityScoped`. Expected:
   `[Dagger/IncompatiblyScopedBindings] App_HiltComponents.SingletonC scoped with @Singleton may not reference bindings with different scopes: @ActivityScoped class ...ActivityThing`
2. `@Singleton class Session @Inject constructor(@ActivityContext ctx: Context)`. Expected:
   `[Dagger/MissingBinding] @dagger.hilt.android.qualifiers.ActivityContext android.content.Context cannot be provided without an @Provides-annotated method.`
   It is only bound in ActivityComponent.

**The bug both errors prevent:** a singleton lives for the whole process. If it held an activity-scoped object or an
activity `Context`, then after the first rotation it would keep the **destroyed Activity** in memory, with its whole
view tree (a memory leak). It would also keep working with a dead window: crashes, stale UI and the wrong theme.

### Q19 (hands-on): multi-module
The modules are `:app` (`@HiltAndroidApp`, activities, receiver), `:feature-notes` (screens, `@HiltViewModel`s,
navigation) and `:data` (Room, Retrofit, all `@Module`s). `:di-basics` is the plain-Kotlin Q1 module.

Remove `implementation(project(":data"))` from `app/build.gradle.kts`. Expected:
- **The `:app` sources stop compiling.** `MainActivity` imports `Logger` and `FileDownloader`, the receiver imports `Logger`,
  and the test modules replace `DatabaseModule`/`NetworkModule`, so you get `Unresolved reference 'data'`.
- If `:app` didn't reference `:data` types itself, it would still **build**. Since Hilt 2.40 the plugin's
  `enableAggregatingTask` (on by default) collects `@InstallIn` modules from the app's **runtime classpath**, which
  includes `:data` transitively through `:feature-notes`.
- The application must still see every module. Without the aggregating task, or if no path to `:data` existed, the
  error would be `[Dagger/MissingBinding] …NoteRepository cannot be provided…`, because `RepositoryModule` would be invisible to the root.

✎ Record what *your* build prints.

### Q20 (theory): choosing scopes
| Class | Scope | Why |
|---|---|---|
| `UserSession` (one per app launch) | `@Singleton` | It must be one shared instance for the whole process. It is mutable and shared across threads, so make it thread-safe (`StateFlow`, synchronized updates). |
| `NoteListState` (one per screen visit) | `@ViewModelScoped`, or just state inside the screen's ViewModel | It lives exactly as long as the screen's ViewModel. As a singleton it would leak the previous visit's state into the next. |
| `HttpClient` (expensive) | `@Singleton` | It is costly to build, owns connection and thread pools, and is thread-safe (OkHttp). Sharing one is the documented way. |
| `DateFormatter` (stateless, cheap) | **none** | A scope adds a lock and keeps it in memory for nothing. If it isn't thread-safe (`SimpleDateFormat`), sharing it would even be a bug. |
| `AuthToken` (changes at login) | **don't inject the value** | A singleton token goes stale after logout or login. Inject a `@Singleton` `TokenProvider`/`UserSession` and read the *current* token when you make a call. |

**When `@Singleton` is wrong:**
- the object holds an Activity, View or other short-lived thing;
- it holds per-user or per-screen state;
- it is mutable but not thread-safe;
- its value changes over time;
- it is big and only used briefly, so a singleton would keep it in memory forever.

"Just make it a singleton" isn't a design decision, because a scope *is* a decision about **lifetime, sharing
and thread-safety**. It changes behavior, not just performance.

---

## Section 5 — Hilt in Android

### Q21 (hands-on): the `hilt` branch
In this project:
- `@HiltAndroidApp App`
- `NetworkModule`, `DatabaseModule`, `RepositoryModule` (`@Binds UserRepository`)
- `@HiltViewModel` + `@Inject constructor` everywhere, and `hiltViewModel()` in the navigation code

**Gone:** `AppContainer`, `NotesApplication`, every `viewModelFactory`, `ApiInstance` and `AppDatabase.getInstance`.

Line counts (DI wiring only, ✎ re-count on your branches):
- **manual-di:** `AppContainer` 58 + `NotesApplication` 15 + 2 factories about 16 lines (about 89).
- **hilt:** `App` 12 + `CoreModules` 24 + `Qualifiers` 11 + the `@Module` parts of the Network, Database, Logging and Repository files (about 70) (about 117).

Hilt is not much shorter here, because this project also shows qualifiers, scopes and the fake switch. What disappears
is the code that has to *change every time a class gets a new dependency*: the container and the factories.

### Q22 (hands-on): `SavedStateHandle`
`NoteDetailViewModel @Inject constructor(savedStateHandle, repository)` reads `noteId`. The route is
`note/{noteId}` with `NavType.LongType`, in `NotesNavigation.kt`, and the screen shows "noteId from SavedStateHandle: …".
**To prove it survives recreation:**
1. Developer options → *Don't keep activities*.
2. Open a note, press Home, return. The Activity *and* the ViewModel are recreated, and `noteId` is restored from the saved state.

You can also use `adb shell am kill uz.ttpu.hiltlab` while the app is in the background.
JVM tests are in `feature-notes/src/test/.../ViewModelTests.kt`: `SavedStateHandle(mapOf("noteId" to 7L))`, plus a test that a missing id fails.

### Q23 (hands-on): real vs fake repository
`NoteRepository` is an interface, implemented by `RoomNoteRepository` and `FakeNoteRepository` (three sample notes).
`RepositoryModule.provideNoteRepository` picks one with `BuildConfig.USE_FAKE_NOTES`. It uses `Provider<>`, so the
other one is never created.
- Real: `./gradlew :app:installDebug`
- Fake: `./gradlew :app:installDebug -PfakeNotes=true`. It starts with "Sample: Hilt / Room / Retrofit".

✎ Two screenshots.

### Q24 (hands-on): `@AndroidEntryPoint` receiver
`lab/PingReceiver.kt` injects `Logger`. Trigger it with "Q24: send broadcast" on the DI lab screen, or with
`adb shell am broadcast -n uz.ttpu.hiltlab/.lab.PingReceiver -a uz.ttpu.hiltlab.PING`.
Logcat (`HiltLab`) shows `PingReceiver received uz.ttpu.hiltlab.PING`.
- **`super.onReceive` removed** → `kotlin.UninitializedPropertyAccessException: lateinit property logger has not been initialized`,
  and the app process crashes.
- **Why injection happens in `onReceive`:** a receiver has no `onCreate`. The system instantiates it for a broadcast
  and immediately calls `onReceive`. So the generated `Hilt_PingReceiver.onReceive()` is the **first and only hook**
  where Hilt can inject, which is why your override must call `super` first.
- (`BroadcastReceiver.onReceive` is abstract, so the small `HiltBroadcastReceiver` base class gives Kotlin a concrete `super` to call.)

### Q25 (hands-on): a shared ViewModel in a nested graph
The nested graph is `edit` (`edit/title` → `edit/body`). Both screens call
`hiltViewModel<DraftViewModel>(navController.getBackStackEntry("edit"))`.
- Type a title, press Next. Step 2 shows "Title from step 1: …" and the **same** `DraftViewModel #hash`.
- "Save and close" pops the whole graph, and Logcat shows `DraftViewModel onCleared <hash>`.

✎ Paste the log.

---

## Section 6 — Testing

### Q26 (theory)
- **`@TestInstallIn(components = [SingletonComponent::class], replaces = [NetworkModule::class])`:** in every Hilt test
  of that test source set, Dagger builds the component **without** `NetworkModule` and **with** this module instead.
  Production code is unchanged: same injection sites, different bindings.
- **`@HiltAndroidTest`:** generates a test-specific component for this test class, so each test gets its own graph.
- **`HiltAndroidRule`:** creates that component for each test and tears it down. It also handles `@BindValue` fields and
  `inject()`. It must run **before** other rules that use injection, hence `order = 0`.
- **A custom runner returning `HiltTestApplication`:** your real `@HiltAndroidApp App` owns a production component
  and can't be replaced per test. `HiltTestApplication` lets the rule install a test component instead.
- **A unit test of an `@Inject constructor` class needs none of this.** `@Inject constructor` is just a constructor.
  The test calls `NotesViewModel(FakeNoteRepository())` directly, with no graph, no Android and no runner.

### Q27 (hands-on): JVM tests without Hilt
`./gradlew test` runs:
- `di-basics/CarTest` (3 tests)
- `data/RoomNoteRepositoryTest` (3)
- `feature-notes/ViewModelTests` (7): NotesViewModel, NoteDetailViewModel and DraftViewModel

Expected time: well under 10 s after the first build (✎ write the time).

**Testable without Hilt:** `Car`, `RoomNoteRepository`, `NotesViewModel`, `NoteDetailViewModel` and `DraftViewModel`.
They all use **constructor** injection, so a test passes hand-made fakes.
**Not testable this way:** `MainActivity` and `PingReceiver`. The framework creates them and Hilt fills their *fields*,
so they need an instrumented Hilt test.

### Q28 (hands-on): instrumented Hilt setup
The setup is:
- `hilt-android-testing`
- `kspAndroidTest(hilt-compiler)`
- `HiltTestRunner` (`app/src/androidTest/.../HiltTestRunner.kt`), registered as `testInstrumentationRunner`

The first test is `HiltInjectionTest`, with `@get:Rule HiltAndroidRule(this)`, `@Inject lateinit var repository`, and
`hiltRule.inject()` in `@Before`.

Remove each piece in turn (expected messages, ✎ copy yours):
1. **Runner:** `IllegalStateException: Hilt test, uz.ttpu.hiltlab.HiltInjectionTest, cannot use a @HiltAndroidApp application but found uz.ttpu.hiltlab.App. To fix, configure the test to use HiltTestApplication or a custom Hilt test application generated with @CustomTestApplication.`
2. **Rule:** `IllegalStateException: The component was not created. Check that you have added the HiltAndroidRule.`
3. **`inject()`:** `kotlin.UninitializedPropertyAccessException: lateinit property repository has not been initialized`

### Q29 (hands-on): `TestDatabaseModule` + Compose test
`TestModules.kt` has `TestDatabaseModule` (`@TestInstallIn(replaces = [DatabaseModule::class])`, an in-memory Room database).
`NotesScreenTest` launches the real `MainActivity`, waits for "No notes yet", types into "New note title", taps Add,
and waits for the note.
Both tests start by expecting **"No notes yet"**. Whichever runs second proves that the first one's note is gone:
the component, and with it the in-memory database, is recreated for every test.

✎ A screenshot of two green runs.

### Q30: the capstone
See `README.md` for the diagrams. Here is what is delivered:
- **Hilt modules:** `NetworkModule`, `DatabaseModule`, `DispatcherModule`, `ConfigModule`, `LoggingModule` and `RepositoryModule`.
- **Qualifiers:** `@ApiClient`, `@DownloadClient`, `@BaseUrl` and `@IoDispatcher`.
- **`@HiltViewModel` with `SavedStateHandle`.**
- **`TestNetworkModule`** (MockWebServer) and **`TestDatabaseModule`**.
- **Tests:** 13 JVM + 6 instrumented = **19 tests**.
