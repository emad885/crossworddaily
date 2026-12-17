# Puzzle file format (schema version 1)

Each puzzle is one JSON file. Example (a 4×4 mini):

```json
{
  "schemaVersion": 1,
  "id": "sample-mini",
  "title": "Sample Mini",
  "date": "2026-12-17",
  "difficulty": "EASY",
  "category": null,
  "author": "Crossword Daily",
  "grid": ["TRY#", "HOOF", "YOGI", "#MAX"],
  "clues": [
    { "number": 1, "direction": "ACROSS", "answer": "TRY", "clue": "Make an attempt",
      "explanation": "To try something is to attempt it. It's also a score in rugby." }
  ]
}
```

| Field | Required | Meaning |
|---|---|---|
| `schemaVersion` | yes | Format version. The app rejects versions newer than it understands. |
| `id` | yes | Unique, stable id, e.g. `daily-2026-12-17-easy`. Saved progress is keyed by it. |
| `title` | yes | Shown on the puzzle card. |
| `date` | no | ISO date for daily puzzles; omitted for category-only puzzles. |
| `difficulty` | yes | `EASY`, `MEDIUM` or `HARD`. |
| `category` | no | Theme id such as `science`; omitted for general knowledge. |
| `author` | yes | Credit line. |
| `grid` | yes | One string per row. `A`–`Z` = answer letter, `#` = black square. Must be rectangular. |
| `clues` | yes | Exactly one entry per answer slot in the grid (see below). |

Each clue entry has `number`, `direction` (`ACROSS`/`DOWN`), `answer`, `clue` and
`explanation`. `answer` duplicates the grid letters on purpose: it makes files easy to
review by eye, and the parser rejects the file if the two disagree.

## Numbering

Clue numbers are **not** stored on squares; they are derived from the grid the standard
way. Scanning row by row, left to right, a white square gets the next number if it starts
an across answer (nothing white to its left, something white to its right) or a down
answer (nothing white above, something white below). For the example grid this gives
1 Across TRY, 4 HOOF, 6 YOGI, 7 MAX and 1 Down THY, 2 ROOM, 3 YOGA, 5 FIX.

## What the parser checks (structure)

Rectangular grid of `A`–`Z`/`#`, valid date, at least one answer, every white square
inside an answer, exactly one clue for every slot and no clue without a slot, answers
matching the grid, non-blank clue and explanation text. A file that fails these can't be
played, so the app refuses to load it.

## What the validator checks (quality)

`PuzzleValidator` decides whether a playable puzzle is good enough to publish. It reports
every problem at once:

| Rule | Meaning |
|---|---|
| `MIN_LENGTH` | Every answer has at least 3 letters. |
| `UNCHECKED_SQUARE` | Every white square is in both an across and a down answer. |
| `SYMMETRY` | Black squares mirror when the grid is turned 180°. |
| `CONNECTIVITY` | All white squares form one connected region. |
| `DUPLICATE_ANSWER` | No answer appears twice. |
| `BLOCKED_WORD` | No answer is on the blocked-word list. |

The generator (Day 3) runs it before publishing, adds a word-list check, and the test
suite will run it on every bundled puzzle.

## Compatibility rules

- Adding an **optional** field is safe: older apps ignore unknown fields.
- Removing a field, renaming one, or changing its meaning **requires a new `schemaVersion`**.
