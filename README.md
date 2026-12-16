# Chess Trainer (working name)

Offline Android chess training app: play bots, review games, import games (PGN or a chess.com
username) and get a play style profile. No online player-vs-player.

Design doc: https://claude.ai/artifact/AdESdS3QcVQhvFok93EbBC

## Status

| Part | State |
| --- | --- |
| `chess-core`: rules, FEN, SAN, PGN, game end detection | Done, unit + perft tested |
| `ui-board`: Compose board, tap-to-move logic, cburnett pieces | Done |
| `app`: bottom menu (Home, Play, Learn, More), profile, analysis board (portrait + landscape) | Done |
| Stockfish engine + bots | Next |
| Game review, import, play style profile | Planned |

## Modules

```
app/         Android app: screens, ViewModels, theme
ui-board/    Reusable Compose chess board (Android library)
chess-core/  Pure Kotlin chess rules, no Android dependencies
```

## Build

Requirements: Android Studio (latest stable), JDK 17 or newer, Android SDK platform 37.2.

- Open the folder in Android Studio and press Run, or
- Command line: `./gradlew test assembleDebug` (Windows: `gradlew.bat test assembleDebug`).
  The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Versions: AGP 9.5.3, Gradle 9.6.0, Kotlin 2.5.0, Compose BOM 2026.12.00, minSdk 26, targetSdk 36.

## Screenshots

See `docs/screenshots/`.

## Licence

GPL v3 (see `LICENSE`), matching Stockfish, which the app will bundle.

Chess pieces: "cburnett" set by Colin M.L. Burnett, GPLv2 or later, as distributed by lichess.org.
This app is not affiliated with Chess.com or Lichess.
