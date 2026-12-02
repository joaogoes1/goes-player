# Goes Player

Goes Player is a music player for Android. It plays the local audio files that are on the device. You can create playlists, and playback keeps going in the background with a notification.

It was my first Android app. I started it right after my first Android course, before I had studied computer science, so the first version was full of the things you would expect from that: logic inside fragments, no real architecture, no tests. Since then I have been rewriting it step by step. Today it is a single-activity Jetpack Compose app split into feature modules, and it works as a playground where I try modern Android practices and write down why I chose each one.

| Start | Player | Library | Album | Playlist | Song Actions |
|---|---|---|---|---|---|
| <img width="540" height="1200" alt="start" src="https://github.com/user-attachments/assets/1a50fd81-d590-4d7f-a608-cf32a54b7c16" /> | <img width="540" height="1200" alt="player" src="https://github.com/user-attachments/assets/1b8197a7-5aed-42f0-88d6-3154091bceab" /> | <img width="540" height="1200" alt="library-albums" src="https://github.com/user-attachments/assets/fdf32ebd-93a5-4abd-bc7d-856fa2667718" /> | <img width="540" height="1200" alt="collection" src="https://github.com/user-attachments/assets/07b3edaa-c045-4ce1-9a50-21c88a3c8eab" /> | <img width="540" height="1200" alt="playlist-detail" src="https://github.com/user-attachments/assets/9084083b-5aa4-4f36-a199-ddb706872ea2" /> | <img width="540" height="1200" alt="song-actions" src="https://github.com/user-attachments/assets/0e6adf97-9f75-4fb5-9aca-d1f0243782cd" /> |

## Architecture

- **Unidirectional data flow.** A screen receives an immutable `UiState` and sends events up.
- **One source of truth.** Library and playlist data come from Room. Player state comes from the Media3 session.
- **Reactive reads.** Everything is read through `Flow`/`StateFlow`, so a write to the database updates every screen that observes that data.
- **Organization by feature.** Each feature owns its UI, data and logic, and exposes only a small contract to the others.

### Modules

Modules are split by feature, not by layer. Each feature has two modules:

| Module | Contents | Type |
|---|---|---|
| `:<feature>:api` | What other features may use: models, interfaces and navigation routes | Pure Kotlin, no framework code |
| `:<feature>:impl` | UI, ViewModels, data, and the Hilt modules that wire it all | Android library |

### Dependency rules

| Module | Depend on | Never depends on |
|---|---|---|
| `:app` | any module | nothing is off limits |
| `:x:impl` | `:x:api` and `:core:*` | any other `:impl` |
| `:x:api` | may not depend on others modules | any `:impl`, `:core:*`, the Android SDK |
| `:core:*` | other `:core:*` | any feature |

What this buys:

- Since `:impl` modules only see each other through `:api`, there are no dependency cycles between features. `:player:api` and `:library:api` can be used by anyone, but `:player:impl` is reachable only from `:app`.
- Changing an `:impl` does not recompile the other features, improving the build time.

### Features organization

Packages follow the layers of the feature. For `:library:impl` it looks like this:

```
com.goesplayer.library.impl
├── data/        DAOs, the feature's database interface, repositories, MediaStore reading, sync
├── domain/      Use cases and model that is not shared with others modules.
├── ui/<screen>/ XRoute, XScreen, XViewModel, XUiState
├── navigation/  registration of the routes in the NavGraph
└── di/          Hilt modules
```

### UI layer

- **One ViewModel per screen.** It exposes a single `StateFlow` of the screen's `UiState`, created with `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ...)` and collected with `collectAsStateWithLifecycle()`.
- **`UiState` is a `sealed interface`** (`Loading`, `Loaded`, and so on). Data that only exists after loading (the list, a dialog, a message) lives inside the loaded case. For example, `SongsUiState` has `Loading`, `Empty` and `Loaded`.
- **`XRoute` and `XScreen`.** The `XRoute` gets the ViewModel with `hiltViewModel()` and collects the state. The `XScreen` is stateless: it takes `uiState` and lambdas.
- **Type-safe navigation.** Routes are `@Serializable` types (`StartRoute`, `LibraryRoute`...) and live in the `:api` of the feature that owns the screen, so other features can navigate to it. Each `:impl` registers its screens in a `NavGraphBuilder` extension that `:app` calls. Screens never receive a `NavController`, only lambdas such as `onBack` or `onOpenPlayer`. ViewModels read arguments with `savedStateHandle.toRoute<...>()`.
- **User messages are state.** A success or error message is a field of the `UiState` of type `UserMessage<T>` (a message plus a unique id). It is handed to a single `UserMessageHostState` in the app scaffold, which shows the `Snackbar` and clears the message. The id makes the same message twice in a row show twice.
- **No business logic in composables.** Grouping, filtering and sorting happen in the database or in the ViewModel.

### Data layer

**Room is the single source of truth for the library.** MediaStore is treated like a remote API: `LibrarySync` (in `:library:impl`) reads it and, in one transaction, updates the songs table and removes songs that disappeared from the device.

**Songs have their own `SongId`.** It is the primary key of the songs table, not the MediaStore `_ID`. The table also stores the MediaStore id and the file path. The sync matches by MediaStore id first and, if the MediaStore index was rebuilt, by path. That way playlists survive a rebuild of the index.

**Read queries return `Flow`**, so creating a playlist or finishing a sync refreshes every screen that observes that data. Writes and one-off reads are `suspend` functions. Expected errors come back as typed results (for example `CreatePlaylistResult.DuplicateName`) and the ViewModel turns them into `UiState`.

### Playback

Playback is built on Media3: a `PlaybackService` (a `MediaSessionService`) owns an ExoPlayer and the media session. The UI never touches Media3. ViewModels only know the `PlaybackController` interface from `:player:api`.

### Testing

- **ViewModels:** plain unit tests with fakes from the `testFixtures` of the `:api` modules (`FakeLibraryRepository`, `FakeLibrarySynchronizer`, `FakePlaybackController`, `FakePlaylistRepository`), `MainDispatcherRule` and `kotlinx-coroutines-test`. No mocking library. A module uses them with `testImplementation(testFixtures(project(":player:api")))`.
- **Data:** Room and MediaStore are tested with Robolectric. Each `:impl` that has DAOs defines a small test `@Database` with only the entities it uses. The sync diff logic (`LibrarySyncPlan`) is tested as plain unit tests, and the behavior that crosses features lives in `CrossFeatureDatabaseTest` in `:app`.
- **UI:** Compose UI tests of the stateless `XScreen` composables, run on the JVM with Robolectric (`createAndroidComposeRule`).
- **Playback:** mapping from songs to `MediaItem`s and id resolution in the service are tested with the Media3 test utilities (`media3-test-utils` and `media3-test-utils-robolectric`). There is also an instrumented test for the permission screen in `:app`.

## Tech stack

| Area | Library | Version |
|---|---|---|
| Language | Kotlin | 2.4.21 |
| UI | Jetpack Compose (BOM) and Material 3 | 2026.11.01 |
| Navigation | Navigation Compose (type-safe routes) | 2.10.2 |
| Lifecycle | `lifecycle-runtime-compose` | 2.11.1 |
| Dependency injection | Hilt (with `hilt-lifecycle-viewmodel-compose` 1.4.0) | 2.60.1 |
| Database | Room (with KSP 2.3.14) | 2.8.5 |
| Media | Media3 (ExoPlayer, session) | 1.11.1 |
| Images | Coil 3 | 3.6.3 |
| Async | kotlinx.coroutines / Flow | 1.11.0 |
| Serialization | kotlinx.serialization (navigation routes) | 1.13.0 |
| Build | Android Gradle Plugin / Gradle | 9.5.3 / 9.6.0 |
| Testing | JUnit 4, Robolectric, Compose UI test, coroutines-test, Navigation testing, Media3 test utils | 4.13.2, 4.18.1, via BOM, 1.11.0, 2.10.2, 1.11.1 |

## Building and running

### Commands

```sh
./gradlew assembleDebug        # build the debug APK
./gradlew installDebug         # install it on a connected device or emulator
./gradlew test                 # all unit tests of all modules
./gradlew testDebugUnitTest    # same, debug variants only
./gradlew :player:impl:testDebugUnitTest   # tests of one module
./gradlew lint                 # Android lint
```

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE) for the full text.
