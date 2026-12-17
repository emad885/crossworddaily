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
