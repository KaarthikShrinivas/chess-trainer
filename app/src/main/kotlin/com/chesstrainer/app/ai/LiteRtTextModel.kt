package com.chesstrainer.app.ai

import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.ThinkingConfig
import java.io.File

/**
 * [TextModel] on Google's LiteRT-LM runtime. Tries the GPU first and falls back to the CPU,
 * since not every phone exposes OpenCL to apps.
 */
class LiteRtTextModel private constructor(private val engine: Engine) : TextModel {

    @Volatile
    private var running: Conversation? = null

    override fun generate(system: String, question: String): String {
        val config = ConversationConfig(
            systemInstruction = Contents.of(system),
            samplerConfig = SamplerConfig(topK = TOP_K, topP = TOP_P, temperature = TEMPERATURE, seed = SEED),
            // Qwen3 would otherwise "think" for hundreds of tokens first: slower and more battery for no gain here.
            thinkingConfig = ThinkingConfig(enableThinking = false),
            maxOutputToken = MAX_OUTPUT_TOKENS,
        )
        return engine.createConversation(config).use { conversation ->
            running = conversation
            try {
                conversation.sendMessage(question).contents.contents
                    .filterIsInstance<Content.Text>()
                    .joinToString("") { it.text }
            } finally {
                running = null
            }
        }
    }

    override fun cancel() {
        running?.cancelProcess()
    }

    override fun close() = engine.close()

    /** Loads models with LiteRT-LM; [cacheDir] keeps the compiled GPU program so later loads are faster. */
    class Loader(private val cacheDir: File) : TextModelLoader {
        override fun load(modelFile: File): TextModel {
            val gpu = runCatching { start(modelFile, Backend.GPU()) }
                .onFailure { Log.i(TAG, "GPU not available for the AI coach, using the CPU", it) }
            return LiteRtTextModel(gpu.getOrNull() ?: start(modelFile, Backend.CPU()))
        }

        private fun start(modelFile: File, backend: Backend): Engine {
            val config = EngineConfig(
                modelPath = modelFile.absolutePath,
                backend = backend,
                maxNumTokens = MAX_TOKENS,
                cacheDir = cacheDir.apply { mkdirs() }.absolutePath,
            )
            val engine = Engine(config)
            try {
                engine.initialize()
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                // Native start-up failures surface as several exception types; free the engine whatever they are.
                engine.close()
                throw e
            }
            return engine
        }
    }

    private companion object {
        const val TAG = "LiteRtTextModel"

        /** Prompt plus answer: a moment's facts are about 500 tokens, the answer at most [MAX_OUTPUT_TOKENS]. */
        const val MAX_TOKENS = 1024

        /** About 220 words: room for the 130 asked for, and a hard stop on rambling. */
        const val MAX_OUTPUT_TOKENS = 300
        const val TOP_K = 20
        const val TOP_P = 0.8
        const val TEMPERATURE = 0.6
        const val SEED = 7
    }
}
