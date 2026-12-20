package com.chesstrainer.app.feature.game

/** Where a finished, saved game can lead. Both callbacks take the saved game's id. */
class PostGameLinks(val onOpenReview: (gameId: String) -> Unit = {}, val onOpenTutor: (gameId: String) -> Unit = {})
