# AnChess

A chess app for Android, built with Kotlin and Jetpack Compose. It works fully offline: no account, no network permission, nothing leaves the device.

## Features
- Play the computer at 8 levels, as White, Black or random; time controls from 1+0 to 30+0 with increments, or untimed
- Pass and play on one device
- Take back, hints, resign, draw offers, browse earlier moves, auto-saved game you can resume
- Game review: every move graded (book / best / excellent / good / inaccuracy / mistake / blunder), accuracy for both sides, evaluation graph, "show best move"
- 185 mate puzzles (mate in 1, 2, 3), checked by the engine; puzzle rating, streak, puzzle of the day
- Opening library with names detected during play, and a practice mode
- Rating against the computer, game history, PGN import (from the clipboard) and export
- 4 board colour themes, original piece artwork drawn in code, Russian and English

## Build
`./gradlew assembleDebug`. Unit tests: `./gradlew testDebugUnitTest` (move generator is checked against standard perft counts).

## Layout
- `chess/` rules engine, SAN/PGN, search, mate solver, review, openings (pure Kotlin, no Android)
- `data/` settings, stats and history storage
- `ui/` Compose screens
- `res/raw/puzzles.txt` the puzzle set (`mate-in;FEN`)

All rights reserved.
