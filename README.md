# Crossword Daily

An Android crossword game: daily Easy/Medium/Hard puzzles, themed categories, hints
with explanations, streaks and stats. Ad-supported, with a one-time purchase to remove ads.

## Build and test

Requires JDK 17+ and the Android SDK (Android Studio sets this up).

```bash
./gradlew test                  # all unit tests (JVM + Robolectric)
./gradlew :app:assembleDebug    # debug APK in app/build/outputs/apk/debug/
./gradlew :app:lintDebug        # Android lint
./gradlew :app:bundleRelease    # signed release bundle (needs keystore.properties)
```

## Configuration

Set these in `~/.gradle/gradle.properties` (or the project's `gradle.properties`).
Empty values fall back to safe defaults, so the app builds out of the box.

| Property | Default when empty |
|---|---|
| `crossword.admob.appId` | Google's sample AdMob app ID |
| `crossword.admob.banner` / `.interstitial` / `.rewarded` | Google test ad units |
| `crossword.feedUrl` | Remote puzzle feed off; only bundled puzzles |
| `crossword.privacyPolicyUrl` | "Privacy policy" link hidden in Settings |

Release signing reads `keystore.properties` (copy `keystore.properties.example`; never commit it).
See [docs/release/release-checklist.md](docs/release/release-checklist.md).

## Project layout

| Module | What it is |
|---|---|
| `:app` | Entry point: activity, navigation shell, DI wiring, splash, icon |
| `:core:puzzle` | Pure Kotlin puzzle model, file format, parser, validator and play rules – no Android code |
| `:core:data` | Room, DataStore, repositories (puzzles, progress, settings, hints, premium), stats, remote feed sync |
| `:core:ui` | Shared theme, icons and components (puzzle cards, formatting) |
| `:core:sync` | WorkManager jobs: daily feed sync and evening reminder notification |
| `:core:ads` | AdMob + UMP consent: banner, interstitial policy, rewarded hints |
| `:core:billing` | Play Billing: the one-time "remove ads" purchase |
| `:feature:puzzle` | Puzzle screen: grid, clues, keyboard, hints, explanations, solved screen |
| `:feature:home` | Today screen and onboarding |
| `:feature:archive` | Past dailies and themed packs |
| `:feature:stats` | Streaks, totals, calendar |
| `:feature:settings` | Preferences, Premium, privacy choices |
| `:tools:generator` | Offline puzzle generator CLI – never shipped in the app ([docs/puzzle-pipeline.md](docs/puzzle-pipeline.md)) |

The look and feel (colours, fonts, components, motion) is described in
[docs/design-system.md](docs/design-system.md).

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
- **Endless practice:** the grid engine (`core/puzzle/.../fill`) is shared by the generator
  and the app. The build bundles the clue bank's general clues (`practice/clues.jsonl`, blocked
  words removed), and the app builds new 5×5 puzzles on demand from words that already have a
  clue (Medium uses Medium-level clues). Practice puzzles are stored with
  `source = "practice"` and kept out of daily lists, streaks and stats; starting a new one
  replaces an unfinished one. Bigger practice grids need more clued 6–9 letter words first.
