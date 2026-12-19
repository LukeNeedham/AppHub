package com.lukeneedham.apphub.domain

import java.security.MessageDigest

/**
 * Which steps of a pull request's testing instructions (`testing` of its `pr.json`, ci-workflows `docs/pr-description.md`) the tester has ticked.
 * A step is remembered by the hash of its exact text ([testStepKey]), so a step that CI rewrites is a new step, unticked, and a step that
 * stays word for word keeps its tick when the PR is updated or the steps are reordered.
 */
interface TestProgress {
    /** The [testStepKey]s of the steps of `repo#number` that are ticked. */
    fun doneSteps(repo: String, number: Int): Set<String>

    fun setDone(repo: String, number: Int, step: String, done: Boolean)
}

/** The key a tick is remembered by: the SHA-256 of the exact text of [step], as hex. */
fun testStepKey(step: String): String =
    MessageDigest.getInstance("SHA-256").digest(step.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

/** A step of the testing instructions, and whether the tester ticked it. */
data class TestStepItem(val text: String, val done: Boolean)

/** [steps] with their ticks: [doneKeys] are the [testStepKey]s that are ticked. */
fun testStepItems(steps: List<String>, doneKeys: Set<String>): List<TestStepItem> =
    steps.map { TestStepItem(it, testStepKey(it) in doneKeys) }
