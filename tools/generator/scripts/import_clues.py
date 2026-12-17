#!/usr/bin/env python3
"""Append drafted clues to content/clues/bank.jsonl.

Input lines (from a file or stdin), one clue per line:

    DIFFICULTY|ANSWER|Clue text|Explanation shown after solving
    DIFFICULTY|ANSWER|Clue text|Explanation|category      (themed clue, e.g. animals)

A themed clue is used only in that category's pack puzzles; daily puzzles keep the
general clue for the same word.

Blank lines and lines starting with # are skipped. Every clue is added with
"reviewed": false, so it is only used with `assemble --allow-unreviewed` until a person
has checked it (set "reviewed": true in bank.jsonl, or use the review sheets).

Checks: known difficulty, A-Z answer, non-empty clue and explanation, the clue must not
contain the answer itself, and no exact duplicate of an existing bank entry.
Usage: python3 tools/generator/scripts/import_clues.py drafted.txt
"""
import json
import re
import sys
from pathlib import Path

BANK = Path("content/clues/bank.jsonl")
LEVELS = {"EASY", "MEDIUM", "HARD"}


def main() -> int:
    source = open(sys.argv[1]) if len(sys.argv) > 1 else sys.stdin
    existing = set()
    if BANK.exists():
        for line in BANK.read_text().splitlines():
            if line.strip():
                e = json.loads(line)
                existing.add((e["answer"], e["difficulty"], e["clue"], e.get("category")))

    added, problems = [], []
    for number, raw in enumerate(source, 1):
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        parts = [p.strip() for p in line.split("|")]
        if len(parts) not in (4, 5):
            problems.append(f"line {number}: expected 4 or 5 fields, got {len(parts)}: {line}")
            continue
        level, answer, clue, explanation = parts[:4]
        category = parts[4].lower() if len(parts) == 5 and parts[4] else None
        level, answer = level.upper(), answer.upper()
        if level not in LEVELS:
            problems.append(f"line {number}: unknown difficulty {level}")
        elif not re.fullmatch(r"[A-Z]{2,15}", answer):
            problems.append(f"line {number}: bad answer {answer}")
        elif not clue or not explanation:
            problems.append(f"line {number}: empty clue or explanation for {answer}")
        elif re.search(rf"\b{answer}\b", clue.upper()):
            problems.append(f"line {number}: clue for {answer} contains the answer")
        elif category is not None and not re.fullmatch(r"[a-z][a-z0-9_-]*", category):
            problems.append(f"line {number}: bad category {category}")
        elif (answer, level, clue, category) in existing:
            continue
        else:
            existing.add((answer, level, clue, category))
            entry = {"answer": answer, "difficulty": level, "clue": clue,
                     "explanation": explanation, "reviewed": False}
            if category:
                entry["category"] = category
            added.append(entry)

    with BANK.open("a") as out:
        for entry in added:
            out.write(json.dumps(entry, ensure_ascii=False) + "\n")
    print(f"added {len(added)} clue(s) to {BANK}")
    for p in problems:
        print("  problem:", p)
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
