package com.chesstrainer.app.ai

/** A loaded on-device language model. Implementations are not thread-safe: [AiCoach] calls them one at a time. */
interface TextModel : AutoCloseable {
    /** One answer to [question] under the [system] instructions. Blocking; call from a background dispatcher. */
    fun generate(system: String, question: String): String

    /** Stops a [generate] running on another thread; it then returns or throws soon after. */
    fun cancel()
}

/** Loads a [TextModel] from a model file. Blocking and slow (seconds); throws when the phone cannot run it. */
fun interface TextModelLoader {
    fun load(modelFile: java.io.File): TextModel
}
