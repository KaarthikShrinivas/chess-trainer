package com.chesstrainer.app.ai

import android.util.Log
import com.chesstrainer.app.feature.tutor.CoachVoice
import com.chesstrainer.app.util.runCatchingCancellable
import com.chesstrainer.tutor.CoachBrief
import com.chesstrainer.tutor.CoachPrompt
import com.chesstrainer.tutor.CoachReplyCheck
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Whether the tutor can use the AI coach right now. */
fun interface AiCoachAvailability {
    /** The model to use, or null when the coach is off or no model is downloaded. */
    fun activeModel(): CoachModelSpec?
}

/**
 * The on-device AI coach: puts the engine-checked facts of a moment into a coach's words.
 * Returns null whenever it cannot help (off, no model, the model failed, or what it wrote did not pass
 * [CoachReplyCheck]); the tutor then shows its own template explanation.
 * One model is kept loaded between moments and released when the app leaves the screen.
 */
class AiCoach(
    private val availability: AiCoachAvailability,
    private val modelFile: (CoachModelSpec) -> java.io.File,
    private val loader: TextModelLoader,
    private val cache: CoachNoteCache? = null,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val log: (String, Throwable?) -> Unit = { message, error -> Log.w(TAG, message, error) },
) : CoachVoice {

    private val mutex = Mutex()
    private var loaded: Pair<CoachModelSpec, TextModel>? = null

    /** Set when a release was asked for while an explanation was being written; done right after it. */
    @Volatile
    private var releaseWhenDone = false

    override val isAvailable: Boolean get() = availability.activeModel() != null

    override suspend fun explain(brief: CoachBrief): String? {
        val spec = availability.activeModel() ?: return null
        return mutex.withLock {
            try {
                cached(spec, brief) ?: generate(spec, brief)?.also { store(spec, brief, it) }
            } finally {
                if (releaseWhenDone) unload()
            }
        }
    }

    private suspend fun cached(spec: CoachModelSpec, brief: CoachBrief): String? =
        cache?.let { withContext(io) { it.get(spec.id, brief.facts) } }

    private suspend fun store(spec: CoachModelSpec, brief: CoachBrief, text: String) {
        val cache = cache ?: return
        withContext(io) {
            runCatching { cache.put(spec.id, brief.facts, text) }.onFailure {
                log(
                    "Could not cache note",
                    it,
                )
            }
        }
    }

    /** Frees the model's memory; it loads again on the next explanation. */
    suspend fun release() = mutex.withLock { unload() }

    /** Frees the model now, or as soon as the explanation being written is done. */
    override fun releaseSoon() {
        if (mutex.tryLock()) {
            try {
                unload()
            } finally {
                mutex.unlock()
            }
        } else {
            releaseWhenDone = true
        }
    }

    private suspend fun generate(spec: CoachModelSpec, brief: CoachBrief): String? = runCatchingCancellable {
        val model = withContext(io) { modelFor(spec) }
        val raw = withLimit(model) { model.generate(CoachPrompt.SYSTEM, CoachPrompt.question(brief)) }
        raw?.let { CoachReplyCheck.accept(it, brief) }.also {
            if (it ==
                null
            ) {
                log("AI explanation dropped: $raw", null)
            }
        }
    }.onFailure { log("AI coach failed", it) }.getOrNull()

    /**
     * Runs the blocking [block] on [io] for at most [TIMEOUT_MS]. Native generation ignores coroutine
     * cancellation, so on time-out or when the caller is cancelled the model is told to stop, and its
     * thread is waited for before the model can be used again.
     */
    private suspend fun withLimit(model: TextModel, block: () -> String): String? = coroutineScope {
        val work = async(io) { block() }
        try {
            withTimeoutOrNull(TIMEOUT_MS) { work.await() }
        } finally {
            if (!work.isCompleted) {
                model.cancel()
                withContext(NonCancellable) { runCatching { work.await() } }
            }
        }
    }

    private fun modelFor(spec: CoachModelSpec): TextModel {
        loaded?.takeIf { it.first == spec }?.let { return it.second }
        unload()
        return loader.load(modelFile(spec)).also { loaded = spec to it }
    }

    private fun unload() {
        releaseWhenDone = false
        loaded?.second?.let { model -> runCatching { model.close() }.onFailure { log("Could not close model", it) } }
        loaded = null
    }

    private companion object {
        const val TAG = "AiCoach"

        /** Loading takes up to ~10 s, writing ~250 tokens at 7+ tokens a second on a CPU. */
        const val TIMEOUT_MS = 90_000L
    }
}
