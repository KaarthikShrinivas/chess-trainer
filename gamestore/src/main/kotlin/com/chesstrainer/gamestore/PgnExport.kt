package com.chesstrainer.gamestore

/** One PGN text holding every game in the list, in the same order, with a blank line between games. */
fun List<StoredGame>.toPgnText(): String = joinToString("\n") { it.pgn.trim() + "\n" }
