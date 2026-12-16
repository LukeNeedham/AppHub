package com.lukeneedham.apphub.domain

/** The CI of the head commit of a pull request: its check runs and commit statuses together. */
sealed interface CiStatus {
    /** Not read yet. */
    data object Checking : CiStatus

    /** [done] of [total] checks have finished, with none failed so far. */
    data class Running(val done: Int, val total: Int) : CiStatus

    /** Every check passed or was skipped, or there are no checks to wait for. */
    data object Passed : CiStatus

    /** [names] are the checks that failed, or were cancelled or timed out. */
    data class Failed(val names: List<String>) : CiStatus

    /** The status could not be read. */
    data class Unknown(val message: String?) : CiStatus
}

/** One check run or commit status. [state] is GitHub's: the status of a check run (`queued`, `in_progress`, `completed`) or the state of a status (`pending`, `success`...). */
data class CiCheck(val name: String, val finished: Boolean, val passed: Boolean)

/** A check run: finished when its status is `completed`; passed on `success`, `skipped` or `neutral`. */
fun checkRunOf(name: String, status: String?, conclusion: String?): CiCheck {
    val finished = status.equals("completed", ignoreCase = true)
    val passed = conclusion?.lowercase() in setOf("success", "skipped", "neutral")
    return CiCheck(name, finished, passed)
}

/** A commit status: `pending` is not finished; `success` passed; `failure` and `error` failed. */
fun commitStatusOf(context: String, state: String?): CiCheck =
    CiCheck(context, finished = !state.equals("pending", ignoreCase = true), passed = state.equals("success", ignoreCase = true))

/** A failure shows at once, even while other checks still run: there is nothing to wait for. */
fun ciStatusOf(checks: List<CiCheck>): CiStatus {
    val failed = checks.filter { it.finished && !it.passed }
    return when {
        failed.isNotEmpty() -> CiStatus.Failed(failed.map { it.name }.distinct())
        checks.any { !it.finished } -> CiStatus.Running(checks.count { it.finished }, checks.size)
        else -> CiStatus.Passed
    }
}

/** Where the CI status of a pull request is read. */
interface CiStatusSource {
    /** The status of the current head commit of pull request [number] of [repo] (`owner/name`). Throws `IOException` when it cannot be read. */
    suspend fun status(repo: String, number: Int): CiStatus
}
