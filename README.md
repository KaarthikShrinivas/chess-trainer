# Chess Trainer (working name)

Offline Android chess training app: play bots, review games, import games (PGN or a chess.com
username) and get a play style profile. No online player-vs-player.

Design doc: https://claude.ai/artifact/AdESdS3QcVQhvFok93EbBC

## Status

| Part | State |
| --- | --- |
| `chess-core`: rules, FEN, SAN, PGN, game end detection | Done, unit + perft tested |
| `ui-board`: Compose board, tap-to-move logic, cburnett pieces | Done |
| `app`: bottom menu (Home, Play, Learn, You), settings, analysis board (portrait + landscape) | Done |
| `engine`: Stockfish 19 over UCI (separate process) | Done, unit + real-engine tested |
| `bots`: 9 bots (250 to 3000), 3 styles, play vs bot screen | Done (ratings approximate) |
| Board feel: last-move highlight, pieces glide on moves, undo and history jumps | Done |
| Move history: arrows (hold to jump to start/end), tap a move to view it | Done |
| Captured pieces and material lead (+N) in player bars | Done |
| Sounds: move, capture, castle, check, promote, game end; on/off in Settings | Done |
| Time controls: Bullet, Blitz, Rapid (with increment) or no timer; clocks, loss on time | Done |
| Game review: accuracy, move classes (Brilliant to Blunder), eval bar and graph, best-move arrow, opening name | Done |
| Saved games: newest 100 kept on the phone (with their reviews); older ones deleted automatically | Done |
| Import: chess.com username (public API, latest 25/50/100) or PGN file; duplicates skipped; newest 100 by play date kept | Done |
| Export: newest 50 saved games as one PGN file, from Your games | Done |
| Review layout adapts to any screen: small phones, large fonts, tablets, landscape | Done |
| Play style profile: personality, 5 traits, openings, accuracy by phase, strengths, weaknesses, tips (min 10 games) | Done |
| Lessons | Planned |

## Modules

```
app/         Android app: screens, ViewModels, theme
ui-board/    Reusable Compose chess board (Android library)
chess-core/  Pure Kotlin chess rules, no Android dependencies
engine/      UCI client for Stockfish (pure Kotlin/JVM)
bots/        Bot profiles and move selection on top of the engine (pure Kotlin/JVM)
gamestore/   Saved games as PGN files, capped at the newest 100 (pure Kotlin/JVM)
importer/    PGN file and chess.com public API import (pure Kotlin/JVM)
playstyle/   Play style profile from saved games and reviews (pure Kotlin/JVM)
review/      Game analysis: win chance, accuracy, move classes, opening book (pure Kotlin/JVM)
scripts/     build-stockfish.sh: rebuilds the bundled Stockfish binaries from source
```

## Stockfish

- Binaries: `app/src/main/jniLibs/<abi>/libstockfish.so` (arm64-v8a, x86_64), Stockfish 19,
  built with `scripts/build-stockfish.sh` (NDK 28.2, NNUE not embedded).
- Network: `nn-1a298aa575a0.nnue` (~98 MB) is downloaded from tests.stockfishchess.org at build
  time (sha256 checked) and copied to app storage on first engine use. First build needs internet.

## Build

Requirements: Android Studio (latest stable), JDK 17 or newer, Android SDK platform 37.2.

- Open the folder in Android Studio and press Run, or
- Command line: `./gradlew test assembleDebug` (Windows: `gradlew.bat test assembleDebug`).
  The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Versions: AGP 9.5.3, Gradle 9.6.0, Kotlin 2.5.0, Compose BOM 2026.12.00, minSdk 29 (app; Stockfish build needs 29), targetSdk 36.

## Screenshots

See `docs/screenshots/`.

## Licence

GPL v3 (see `LICENSE`), matching Stockfish 19, which the app bundles (source: https://github.com/official-stockfish/Stockfish, tag sf_19).

Chess pieces: "cburnett" set by Colin M.L. Burnett, recoloured, GPLv2 or later, as distributed by lichess.org.
Opening names: lichess-org/chess-openings (CC0), bundled in `review/src/main/resources/openings.tsv`.
Play style traits and personalities are the app's own scoring, not taken from any site.
Move classes and accuracy use the app's own thresholds (win-chance based), not Chess.com's formulas.
Sounds: original, synthesised by `scripts/generate-sounds.py` (GPL v3).
Fonts: Schibsted Grotesk and Newsreader, SIL Open Font License 1.1 (see `licenses/`).
This app is not affiliated with Chess.com or Lichess.
