package com.lukeneedham.apphub.data

import android.content.Context
import com.lukeneedham.apphub.domain.TestProgress
import com.lukeneedham.apphub.domain.testStepKey

/** Keeps the ticked steps of each PR on this device: for `repo#number`, the set of the keys of the ticked steps. */
class PrefsTestProgress(context: Context) : TestProgress {

    private val prefs = context.getSharedPreferences("test_progress", Context.MODE_PRIVATE)

    override fun doneSteps(repo: String, number: Int): Set<String> =
        // The set that SharedPreferences returns must not be changed
        prefs.getStringSet(key(repo, number), null)?.toSet().orEmpty()

    override fun setDone(repo: String, number: Int, step: String, done: Boolean) {
        val keys = doneSteps(repo, number).toMutableSet()
        if (done) keys += testStepKey(step) else keys -= testStepKey(step)
        prefs.edit().putStringSet(key(repo, number), keys).apply()
    }

    private fun key(repo: String, number: Int) = "done:$repo#$number"
}
