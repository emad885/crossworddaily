# Design system

"Ink on paper": a warm, calm, premium look that suits a daily word game.
Everything lives in `:core:ui`, so screens stay consistent and the look can be tuned in one place.

## Colour (`core/ui/.../theme/Theme.kt`)

| Role | Light | Dark | Used for |
|---|---|---|---|
| Background | cream `#F6F0E4` | warm charcoal `#14120F` | every screen |
| Card | ivory `#FFFDF8` | `#1F1B17` | raised cards, keys, grid squares |
| Ink (primary) | `#1E1B16` | cream `#F3EBDD` | text, main buttons, selected tab |
| Hero | ink | `#2A241D` | streak card, Premium card, clue bar |
| Gold accent | `#E2A93B` | `#E7B65A` | cursor, streaks, progress, highlights |
| Easy / Medium / Hard | sage / ochre / terracotta | lighter versions | difficulty dots, artwork |

Rules:
- Gold is for **shapes and icons**, or text on ink. Small text on cream uses ink or
  `onSurfaceVariant` (gold text on cream is too faint to read comfortably).
- Each themed pack has its own muted colour (`component/CategoryStyle.kt`).
- Text defaults to the theme's ink colour; cards set the right colour for their background.

## Type (`theme/Type.kt`)

- **Fraunces** (serif, variable): display and headline styles: screen titles, card titles, big numbers.
- **Manrope** (sans, variable): titles, body, labels, buttons, and the letters in the grid.
- Both are bundled under the SIL Open Font License (`docs/licenses/`).
- `Eyebrow`: small, uppercase, letter-spaced captions above titles.

## Components (`component/Design.kt`, `PuzzleCard.kt`, `PackCards.kt`)

`AppCard`, `PrimaryButton` (ink pill), `SecondaryButton` (outlined pill), `CircleIconButton`,
`Pill`, `ScreenHeader`, `SectionHeader`, `Eyebrow`, `ProgressRing`, `ProgressBar`,
`AnimatedNumber`, `MiniGridArt` (decorative crossword patterns), `IconTile`,
`DailyPuzzleCard`, `PuzzleCard`, `StatusBadge`, `PackTile`, `PackCard`, `Confetti`.

## Motion

| What | How |
|---|---|
| Pressing anything | springs down a little (`Modifier.pressScale`) |
| Content appearing | fades and lifts in, lists cascade (`Modifier.entrance`); plays once |
| Screen changes | cross-fade with a slight zoom (in `CrosswordNavHost`) |
| Tabs | selected tab grows into an ink pill with its label |
| Grid | cell colours fade (140 ms); letters pop in with a spring |
| Clue bar | clue text slides up (next) or down (previous) |
| Numbers, rings, bars | count / fill up when shown |
| Solving | confetti, the trophy medal springs in, then the cards cascade |

Durations are short (150–500 ms). Android's "Remove animations" setting turns them off.

## Layout

| Width | Navigation | Today | Puzzle |
|---|---|---|---|
| Phone portrait | floating tab bar | one column | grid, clue bar, keyboard stacked |
| Phone landscape | compact side rail | centred column | grid left; clue bar + keyboard right |
| Tablet (≥ 840 dp) | side rail with logo | puzzles beside packs | grid left; clue bar, clue list, keyboard right |

Reading content is capped at 720 dp wide and centred; Archive shows two columns on tablets.
