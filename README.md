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
| `:core:data` | Room database (puzzles, progress), DataStore settings, bundled-puzzle import, repositories |
| `:core:ui` | Shared theme (including grid colours) and icons |
| `:feature:puzzle` | Puzzle screen: grid, clue bar, in-app keyboard, ViewModel, navigation route |
| `:tools:generator` | Offline puzzle generator CLI – never shipped in the app ([docs/puzzle-pipeline.md](docs/puzzle-pipeline.md)) |

Planned modules, added when the feature needs them: `:core:billing`, `:core:ads` and
more `:feature:*` screens (home, archive, stats, settings).

Puzzle content lives in `content/`: drafts, the clue bank, finished puzzles and review sheets.

All dependency versions live in `gradle/libs.versions.toml`.

## Key decisions

- **Kotlin + Jetpack Compose + Material 3.** One Activity; every screen is a Compose destination.
- **minSdk 26 (Android 8.0)**, targetSdk 37, compiled against API 37.2.
- **Puzzle logic is pure Kotlin** so it is unit-tested on the JVM and reusable by the generator.
- **Puzzle files are versioned JSON** – see [docs/puzzle-format.md](docs/puzzle-format.md).
- **Hilt** wires dependencies; screens depend on repository *interfaces*, so tests use fakes.
- **Bundled puzzles:** the build copies `content/puzzles/*.json` into the app with a
  content-hash manifest; on launch they are imported into Room once per content version.
  Progress lives in its own table and survives re-imports.
- **Room schemas** are exported to `core/data/schemas/` and committed; any schema change
  needs a version bump and a migration.
