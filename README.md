# Crossword Daily

An Android crossword game: daily Easy/Medium/Hard puzzles, themed categories, hints
with explanations, streaks and stats. Ad-supported, with a one-time purchase to remove ads.

## Build and test

Requires JDK 17+ and the Android SDK (Android Studio sets this up).

```bash
./gradlew :core:puzzle:test     # fast pure-Kotlin puzzle engine tests
./gradlew :app:assembleDebug    # debug APK in app/build/outputs/apk/debug/
./gradlew :app:lintDebug        # Android lint
```

## Project layout

| Module | What it is |
|---|---|
| `:app` | Android entry point: activity, theme, (later) navigation and DI wiring |
| `:core:puzzle` | Pure Kotlin puzzle model, file format, parser, validator and play rules – no Android code |
| `:tools:generator` | Offline puzzle generator CLI – never shipped in the app ([docs/puzzle-pipeline.md](docs/puzzle-pipeline.md)) |

Planned modules, added when the feature needs them: `:core:data` (Room, DataStore,
puzzle downloads), `:core:billing`, `:core:ads` and `:feature:*` screens.

Puzzle content lives in `content/`: drafts, the clue bank, finished puzzles and review sheets.

All dependency versions live in `gradle/libs.versions.toml`.

## Key decisions

- **Kotlin + Jetpack Compose + Material 3.** One Activity; every screen is a Compose destination.
- **minSdk 26 (Android 8.0)**, targetSdk 37, compiled against API 37.2.
- **Puzzle logic is pure Kotlin** so it is unit-tested on the JVM and reusable by the generator.
- **Puzzle files are versioned JSON** – see [docs/puzzle-format.md](docs/puzzle-format.md).
