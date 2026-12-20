package com.chesstrainer.app.ai

import com.chesstrainer.app.util.runCatchingCancellable
import com.chesstrainer.app.util.userMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Where one model stands on this phone. */
sealed interface ModelState {
    /** Not downloaded; [downloadedBytes] of an earlier attempt are kept and continued. */
    data class Missing(val downloadedBytes: Long = 0) : ModelState

    data class Downloading(val done: Long, val total: Long) : ModelState {
        val fraction: Float get() = if (total > 0) (done.toDouble() / total).toFloat() else 0f
    }

    data object Installed : ModelState

    data class Failed(val message: String, val downloadedBytes: Long) : ModelState
}

/**
 * Downloads and deletes coach models. Downloads run in the process scope, so leaving the settings screen
 * does not stop them; if Android closes the app the ".part" file is continued on the next tap.
 *
 * @param onInstalled called with the model once its download completes, to make it the coach's model.
 * @param onDeleted called with the model after it is deleted, so a loaded copy is closed.
 */
class CoachModelManager(
    private val files: CoachModelFiles,
    private val downloader: ModelDownloader,
    private val scope: CoroutineScope,
    private val onInstalled: (CoachModelSpec) -> Unit,
    private val onDeleted: (CoachModelSpec) -> Unit,
) {

    private val _states = MutableStateFlow(CoachModels.ALL.associate { it.id to stateOnDisk(it) })
    val states: StateFlow<Map<String, ModelState>> = _states.asStateFlow()

    private val jobs = mutableMapOf<String, Job>()

    fun isInstalled(spec: CoachModelSpec): Boolean = files.isInstalled(spec)

    fun modelFile(spec: CoachModelSpec) = files.installed(spec)

    /** Starts or continues the download of [spec]; does nothing while it is already running. */
    @Synchronized
    fun download(spec: CoachModelSpec) {
        if (jobs[spec.id]?.isActive == true || files.isInstalled(spec)) return
        if (!files.hasRoomFor(spec)) {
            set(spec, ModelState.Failed("Not enough free space for this model.", files.downloadedBytes(spec)))
            return
        }
        set(spec, ModelState.Downloading(files.downloadedBytes(spec), spec.bytes))
        jobs[spec.id] = scope.launch {
            runCatchingCancellable {
                files.ensureDirectory()
                downloader.download(spec.url, files.partial(spec), files.installed(spec)) { done, total ->
                    set(spec, ModelState.Downloading(done, total))
                }
            }.onSuccess {
                set(spec, ModelState.Installed)
                onInstalled(spec)
            }.onFailure { set(spec, ModelState.Failed(it.userMessage, files.downloadedBytes(spec))) }
        }.also { job -> job.invokeOnCompletion { if (it != null) set(spec, stateOnDisk(spec)) } }
    }

    /** Stops a running download; what arrived so far is kept for later. */
    @Synchronized
    fun cancel(spec: CoachModelSpec) {
        jobs.remove(spec.id)?.cancel()
    }

    /** Stops any download and removes the model from the phone. */
    @Synchronized
    fun delete(spec: CoachModelSpec) {
        jobs.remove(spec.id)?.cancel()
        onDeleted(spec)
        files.delete(spec)
        set(spec, ModelState.Missing())
    }

    private fun stateOnDisk(spec: CoachModelSpec): ModelState =
        if (files.isInstalled(spec)) ModelState.Installed else ModelState.Missing(files.downloadedBytes(spec))

    private fun set(spec: CoachModelSpec, state: ModelState) = _states.update { it + (spec.id to state) }
}
