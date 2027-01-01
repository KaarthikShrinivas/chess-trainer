package com.chesstrainer.app.feature.bots

import com.chesstrainer.core.model.Color
import kotlin.random.Random

/** Side the user wants to play. */
enum class ColorChoice(val label: String) {
    WHITE("White"),
    RANDOM("Random"),
    BLACK("Black"),
    ;

    fun resolve(random: Random = Random.Default): Color = when (this) {
        WHITE -> Color.WHITE
        BLACK -> Color.BLACK
        RANDOM -> if (random.nextBoolean()) Color.WHITE else Color.BLACK
    }

    companion object {
        fun of(color: Color): ColorChoice = if (color == Color.WHITE) WHITE else BLACK
    }
}
