package com.chesstrainer.app.di

import android.content.Context
import com.chesstrainer.app.BuildConfig
import com.chesstrainer.app.engine.EngineFactory
import com.chesstrainer.app.engine.StockfishInstaller
import com.chesstrainer.app.sound.SoundPlayer
import com.chesstrainer.app.sound.SoundPoolPlayer
import com.chesstrainer.app.sound.SoundSettings
import com.chesstrainer.bots.BotPlayer
import com.chesstrainer.engine.ChessEngine

/**
 * Manual dependency container: one instance per app process.
 * The engine is shared because starting Stockfish and loading its network is expensive.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val engine: ChessEngine by lazy {
        EngineFactory.create(StockfishInstaller(appContext, BuildConfig.STOCKFISH_NET))
    }

    val botPlayer: BotPlayer by lazy { BotPlayer(engine) }

    val soundSettings: SoundSettings by lazy { SoundSettings(appContext) }

    val soundPlayer: SoundPlayer by lazy { SoundPoolPlayer(appContext, soundSettings) }
}
