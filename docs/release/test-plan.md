# Manual test plan (before each release)

Run on at least one real phone and, if possible, a tablet. Use an internal-testing build
from Play for billing tests (side-loaded builds can't buy).

## First launch
- [ ] Splash, then onboarding (3 pages; Skip works; "Get started").
- [ ] In the EEA/UK (or with a VPN/test device geography): the consent form appears once,
      after onboarding. "Ad privacy choices" appears in Settings and reopens it.
- [ ] Today shows today's three puzzles, streak chip says "Start a streak".

## Playing
- [ ] Tap squares, tap again to switch direction, type, delete, next/previous clue.
- [ ] Hardware keyboard (tablet/Chromebook): letters, Backspace, Space, Tab.
- [ ] Leave mid-puzzle and come back (also after force-stopping): letters, cursor and timer kept.
- [ ] Hints: check square/word/puzzle (free), reveal square (1) / word (2) with balance shown;
      out of hints message; rewarded ad gives +2 (free version).
- [ ] Wrong full grid shows "Not quite"; correct grid shows completion with explanations and Share.
- [ ] Leaving after solving: occasionally an interstitial (every 2nd solve, not more than every 3 min).
- [ ] Landscape/tablet: grid left, clues and keyboard right.

## Progress
- [ ] Streak increases after solving today's puzzle; Stats shows calendar day, times, hints.
- [ ] Archive lists past days (not future ones) and themed packs with progress.

## Premium
- [ ] Settings shows the price; purchase completes; ads disappear everywhere, hints unlimited.
- [ ] Reinstall → "Restore" (or just relaunch) brings Premium back.
- [ ] Refund in Play Console → Premium removed on next launch.

## Settings and system
- [ ] Theme System/Light/Dark, skip filled squares, timer toggle all take effect.
- [ ] Daily reminder: permission asked once after first solve; notification arrives around
      7 pm if today's puzzles are untouched; turning it off stops it.
- [ ] Airplane mode: app works with bundled/downloaded puzzles; no crashes; ads simply absent.
- [ ] Font size at largest and display size at largest: text readable, nothing cut off.
- [ ] TalkBack: squares announce position, letter and state; buttons have labels.
