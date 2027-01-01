package com.chesstrainer.app.feature.bots

import com.chesstrainer.bots.BotCatalog
import com.chesstrainer.bots.BotProfile
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType

/** Each bot is a chess piece; stronger bots are bigger pieces. */
private val EMBLEMS: Map<String, Piece> = mapOf(
    "sprout" to Piece(Color.WHITE, PieceType.PAWN),
    "benny" to Piece(Color.BLACK, PieceType.PAWN),
    "mira" to Piece(Color.WHITE, PieceType.BISHOP),
    "dax" to Piece(Color.BLACK, PieceType.KNIGHT),
    "lena" to Piece(Color.WHITE, PieceType.ROOK),
    "victor" to Piece(Color.BLACK, PieceType.BISHOP),
    "raven" to Piece(Color.WHITE, PieceType.QUEEN),
    "sage" to Piece(Color.BLACK, PieceType.QUEEN),
    "titan" to Piece(Color.WHITE, PieceType.KING),
)

/** The piece that stands for this bot; a pawn for a bot added without one. */
val BotProfile.emblem: Piece
    get() = EMBLEMS[id] ?: Piece(Color.WHITE, PieceType.PAWN)

/** The bot called [name], or null when the opponent was a person. */
fun botNamed(name: String): BotProfile? = BotCatalog.all.firstOrNull { it.name == name }
