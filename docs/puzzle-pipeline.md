# Puzzle pipeline

How puzzles get from nothing to the app. Everything here runs offline on a developer
machine with the `:tools:generator` command-line tool; none of it ships in the app.

```
fill ──► content/drafts/        grids with answers, no clues
needed ─► content/clues/needed.txt   answers that still need a clue
(write) ─► content/clues/bank.jsonl  clues drafted by an LLM, then reviewed by a person
assemble ─► content/puzzles/    finished puzzles (+ content/review/*.md sheets)
validate                       checks every finished puzzle
```

Run any step from the repository root:

```bash
./gradlew :tools:generator:run --args="fill --difficulty EASY --start 2026-12-18 --days 7"
./gradlew :tools:generator:run --args="needed"
./gradlew :tools:generator:run --args="assemble"
./gradlew :tools:generator:run --args="validate"
```

## 1. Fill

For each date, the generator makes a random symmetric black-square pattern, then fills
it with words by backtracking search (see `GridFiller.kt`). It retries with a new
pattern until a fill succeeds.

| Difficulty | Grid | Black squares | Longest answer | Min word score |
|---|---|---|---|---|
| Easy | 5×5 | ~4 | 5 | 65 (everyday words) |
| Medium | 9×9 | ~16 | 9 | 50 |
| Hard | 13×13 | ~32 | 11 | 35 |

Rules enforced while filling: every answer is in the word list, no blocked words, no
repeated answers, and no two forms of one word (RISK/RISKS, ERASE/ERASER).

The random seed comes from the date and difficulty, so the same command always makes the
same grid. Existing drafts are never overwritten unless you pass `--force`.

Typical times: Easy < 1 s, Medium a few seconds, Hard from a few seconds to ~2 minutes.

## 2. Clues

Clues live in `content/clues/bank.jsonl`, one JSON object per line:

```json
{"answer":"HOOF","difficulty":"EASY","clue":"Horse's foot","explanation":"…","reviewed":false}
```

- Each word is clued once and reused in later puzzles, so the bank grows into an asset.
- A word can have clues for several difficulties. A puzzle uses the clue for its own
  difficulty, or failing that the nearest **easier** one, never a harder one.
- New clues are drafted by an LLM with `"reviewed": false`. A person checks each one,
  edits if needed, and sets `"reviewed": true`.

**Clue style:** Easy = plain definitions. Medium = mostly direct, light misdirection.
Hard = misdirection and wordplay, but always fair. Explanations are one plain sentence
saying why the answer fits.

## 3. Assemble and review

`assemble` only uses **reviewed** clues. `--allow-unreviewed` lets you preview puzzles
before review; never publish puzzles built that way. Each finished puzzle also gets a
Markdown review sheet in `content/review/` showing the grid and every clue.

## Word lists

`tools/generator/data/words.txt` is built from SCOWL by `scripts/build_wordlist.py`; each
word's score reflects how common it is. Words to exclude go in `blocked-extra.txt`
(offensive, off-tone, or not really words). Sources and licences: `data/LICENSES.md`.

## Publishing new puzzles without an app update

The app ships with the puzzles in `content/puzzles/` (bundled at build time). It can also
download new ones from a **remote feed**: a plain folder of static files on any web host
(GitHub Pages, Firebase Hosting, Cloudflare R2, an S3 bucket...). No server code is needed.

1. Generate, clue and assemble puzzles as above, then check them:
   `./gradlew :tools:generator:run --args="validate"`
2. Build the feed:
   `./gradlew :tools:generator:run --args="publish --out build/feed"`
   This writes `build/feed/manifest.json` and `build/feed/puzzles/<id>.json`.
   Only valid puzzles are included.
3. Upload the **contents** of `build/feed/` to your host, e.g. so that
   `https://example.com/crossword-feed/manifest.json` is reachable.
4. Set the base URL before building the release:
   `crossword.feedUrl=https://example.com/crossword-feed` in `gradle.properties`
   (or in `~/.gradle/gradle.properties` to keep it out of git).

How the app uses it (`core/data/.../content/RemoteFeed.kt`, `core/sync`):

- At launch (when online), and about every 12 hours, `FeedSyncWorker` reads the manifest.
- Puzzles it doesn't have, or whose SHA-256 has changed, are downloaded, checked
  (checksum, parser, id) and saved. Bad files are skipped; saved progress is never touched.
- Future-dated puzzles are stored but stay hidden until their day, so it is fine to
  publish a week or more ahead.
- With `crossword.feedUrl` empty, the app simply uses its bundled puzzles.

## Themed packs

Theme word lists live in `content/themes/<id>.txt` (one word per line). Generate a pack:

    ./gradlew :tools:generator:run --args="category --name science --difficulty EASY --count 2"
    ./gradlew :tools:generator:run --args="category --name science --difficulty MEDIUM --count 1 --min-theme 4"

Theme words get a large score bonus; each new puzzle in a pack prefers theme words the pack
hasn't used yet. Ids are `<id>-<difficulty>-<n>` with `"category": "<id>"`, which the app
uses for the Archive's packs (titles and emoji are in `core/data/.../model/Category.kt`).
Higher `--min-theme` values give more themed grids but can take much longer to fill.

Every pack has the same shape: **2 Easy, 2 Medium and 2 Hard** (five packs: animals, food,
science, sports, music). A themed 13×13 Hard grid can take 15-60 minutes to fill; if the
default `--min-theme 6` gives up, rerun with `--min-theme 5` or `4` and a new `--seed`, and
make up for it with themed clues. Long theme words (6-11 letters) help the big grids most.

To drop a pack, delete its theme list, drafts and puzzles, remove it from `Category.kt`, and
add its id to `BundledPuzzleImporter.RETIRED_CATEGORIES` so phones that already have it
remove it on their next update (Geography was dropped this way).

## Drafting clues quickly

Write lines `DIFFICULTY|ANSWER|Clue|Explanation` (for example in
`content/clues/drafted/*.txt`), then:

    python3 tools/generator/scripts/import_clues.py content/clues/drafted/my-batch.txt

The script checks each line and appends it to the bank as `"reviewed": false`.

### Themed clues for packs

A pack puzzle is only partly made of theme words; the rest is ordinary fill. To keep the
whole puzzle on theme, give fill words a themed clue with a fifth field, the pack id:

    EASY|SCAR|Lion King villain|Scar is Simba's uncle in The Lion King...|animals

`assemble` prefers a themed clue in that pack's puzzles and falls back to the general clue
otherwise; daily puzzles never use themed clues. **Don't forget the fifth field**: without it
the line becomes a general clue and can show up in the daily puzzles. `assemble` never
rewrites a daily that has already been released, even if the clue bank changes. Keep the theme natural: a plain clue is
better than a forced one. Existing themed clues: `content/clues/drafted/themed-1.txt`.
`fill` and `category` give a small bonus to words that already have clues, so the bank
grows more slowly over time.

## Keeping words family-friendly

Three layers in `tools/generator/data/`, all applied to filling and to `validate`:

1. `blocked.txt`: a public profanity list (whole words).
2. `blocked-extra.txt`: our additions: offensive, unpleasant or medical words, and
   obscure forms that make bad clues. **Add to this whenever a review finds a bad word.**
3. `blocked-substrings.txt`: roots; any word *containing* one is dropped, which catches
   plurals and spelling variants the whole-word lists miss.

Even so, always read the review sheets before publishing.

## Big batches (a year at a time)

Grids are cheap; clues are the work. The 2027 dailies were made like this:

1. Fill the whole year once, preferring words that already have a clue or appear in
   another draft (`--clued-bonus 30`). Hard grids take 1–3 minutes each, so run several
   date ranges in parallel:

       generator fill --difficulty EASY --start 2027-01-01 --days 365 --clued-bonus 30

2. Clue one month at a time, the month players need next. List what a month still needs
   with `generator needed` (or count per month from the drafts).
3. **Read every new word while drafting.** Unsuitable ones go in `blocked-extra.txt`;
   then refill just the grids that used them with `fill --start <date> --days 1 --force`
   (a refill brings a few new words of its own). A fill job that was already running
   uses the old blocklist, so rescan its drafts afterwards.
4. `assemble --allow-unreviewed`, `validate`, then commit drafts, bank and puzzles.

Clue files for the batch are `content/clues/drafted/y2027-<month>-<difficulty>-N.txt`.
Each month needs roughly 1,400 new clues at first (Hard is about 60% of them); the number
falls as the bank grows because later grids reuse earlier words.
