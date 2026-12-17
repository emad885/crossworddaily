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

Rectangular grid of `A`–`Z`/`#`, valid date, exactly one clue for every slot and no clue
without a slot, answers matching the grid, non-blank clue and explanation text.

## What the validator will check (quality, Day 2)

Minimum answer length 3, rotational symmetry, all white squares connected, no repeated
answers, every answer in the word list, no blocked words. These run in the generator
before publishing and in the test suite for every bundled puzzle.

## Compatibility rules

- Adding an **optional** field is safe: older apps ignore unknown fields.
- Removing a field, renaming one, or changing its meaning **requires a new `schemaVersion`**.
