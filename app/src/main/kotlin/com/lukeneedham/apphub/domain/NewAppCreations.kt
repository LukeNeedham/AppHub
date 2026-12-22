package com.lukeneedham.apphub.domain

import com.lukeneedham.common.logger.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The projects being created, and the ones whose creation failed. They live in memory for as long as the app does: a creation carries on
 * when its page is closed, and one that failed stays, with its error, until it is tried again or the app is restarted.
 */
class NewAppCreations(
    private val source: NewAppSource,
    private val scope: CoroutineScope,
) {
    private val _all = MutableStateFlow<List<NewAppCreation>>(emptyList())

    /** In the order they were started. */
    val all: StateFlow<List<NewAppCreation>> = _all.asStateFlow()

    private val jobs = mutableMapOf<String, Job>()

    fun find(name: String): NewAppCreation? = _all.value.firstOrNull { it.name.equals(name, ignoreCase = true) }

    /** Starts creating [name]. One of that name that is running is left alone; one that failed or was done starts again. */
    fun start(name: String, stack: NewAppStack, isPrivate: Boolean) {
        val known = find(name)
        if (known != null && known.inProgress) return
        _all.update { list -> list.filterNot { it.name.equals(name, ignoreCase = true) } + NewAppCreation(name, stack, isPrivate) }
        run(name, repoExists = false)
    }

    /** Tries a failed creation again: if its repo was made, only the setup is started again. */
    fun retry(name: String) {
        val creation = find(name) ?: return
        if (!creation.isFailed) return
        val repoExists = creation.repoExists
        update(creation.name) { it.copy(progress = if (repoExists) NewAppProgress.Starting else NewAppProgress.CreatingRepo, error = null) }
        run(creation.name, repoExists)
    }

    private fun run(name: String, repoExists: Boolean) {
        val creation = find(name) ?: return
        jobs.remove(name)?.cancel()
        jobs[name] = scope.launch {
            try {
                source.create(creation.name, creation.stack, creation.isPrivate, repoExists).collect { progress ->
                    update(name) { it.copy(progress = progress) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NewAppException) {
                fail(name, e.message ?: "Could not create the project")
            } catch (e: InvalidTokenException) {
                fail(name, "GitHub rejected your token. Replace or remove it in Settings.")
            } catch (e: MissingPermissionException) {
                fail(
                    name,
                    "Your token may not start the workflow. It needs the Actions permission (read and write) " +
                        "for the ci-workflows repo: \"All repositories\" covers it.",
                )
            } catch (e: Exception) {
                Logger.e("Could not create the project", e)
                fail(name, e.message ?: "Could not create the project")
            }
        }
    }

    private fun fail(name: String, message: String) = update(name) { it.copy(error = message) }

    private fun update(name: String, change: (NewAppCreation) -> NewAppCreation) {
        _all.update { list -> list.map { if (it.name.equals(name, ignoreCase = true)) change(it) else it } }
    }
}
