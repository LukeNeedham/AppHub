package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.FeedbackBounds
import com.lukeneedham.apphub.domain.FeedbackCommitSource
import com.lukeneedham.apphub.domain.FeedbackComponent
import com.lukeneedham.apphub.domain.FeedbackDevice
import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.FeedbackItemSource
import com.lukeneedham.apphub.domain.FeedbackStatus
import com.lukeneedham.apphub.domain.NotesRepository
import com.lukeneedham.apphub.domain.CommitFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

internal fun feedbackComponent(note: String, index: Int, withImages: Boolean = true) = FeedbackComponent(
    index = index,
    path = listOf("HomePage", "Column", "Button 'Save'"),
    role = "Button",
    text = "Save",
    contentDescription = null,
    siblingIndex = 2,
    bounds = FeedbackBounds(0, 0, 10, 10),
    componentImage = if (withImages) "c$index.png" else null,
    screenImage = if (withImages) "c$index-screen.png" else null,
)

internal fun feedbackDevice() = FeedbackDevice(
    densityDpi = 420, densityScale = 2.625f, fontScale = 1.3f,
    screenWidthPx = 1080, screenHeightPx = 2400, screenWidthDp = 411, screenHeightDp = 914,
    orientation = "portrait", theme = "dark", locale = "en-GB", layoutDirection = "ltr",
    manufacturer = "Google", model = "Pixel 7", apiLevel = 34,
)

internal fun feedbackNote(
    id: String,
    number: Int? = 2,
    branch: String? = "claude/fix",
    status: FeedbackStatus = FeedbackStatus.Open,
    components: List<FeedbackComponent> = emptyList(),
    text: String = "The button is hidden",
    createdAt: Long = 1L,
    device: FeedbackDevice? = null,
) = FeedbackNote(
    id = id, appId = "flagtutor", repo = "LukeNeedham/FlagTutor", prNumber = number, branch = if (number == null) null else branch,
    build = "1.2.3", route = "HomePage", text = text, components = components, createdAt = createdAt, status = status, device = device,
)

internal class FakeNotes(
    var notes: List<FeedbackNote> = emptyList(),
    var images: Map<String, ByteArray> = emptyMap(),
    var markSentFailure: Exception? = null,
) : NotesRepository {
    val markedSent = mutableListOf<List<String>>()
    val markedDone = mutableListOf<String>()
    override fun notes(repo: String, prNumber: Int?): Flow<List<FeedbackNote>> = flowOf(notes.filter { it.repo == repo && it.prNumber == prNumber })
    override fun notesOfApp(repo: String): Flow<List<FeedbackNote>> = flowOf(notes)
    override suspend fun updateText(repo: String, prNumber: Int?, noteId: String, text: String) = Unit
    override suspend fun delete(repo: String, prNumber: Int?, noteId: String) = Unit
    override suspend fun markSent(repo: String, prNumber: Int?, noteIds: List<String>) {
        markSentFailure?.let { throw it }
        markedSent += noteIds
    }
    val branches = mutableMapOf<String, String>()
    override suspend fun setBranch(repo: String, prNumber: Int?, noteIds: List<String>, branch: String) { noteIds.forEach { branches[it] = branch } }
    override suspend fun markDone(repo: String, prNumber: Int?, noteIds: List<String>) { markedDone += noteIds }
    override suspend fun readImage(repo: String, prNumber: Int?, noteId: String, fileName: String): ByteArray? = images[fileName]
}

internal class FakeRoundSource(var exists: Boolean? = true, var failure: Exception? = null) : FeedbackItemSource {
    val asked = mutableListOf<String>()
    override suspend fun exists(repo: String, branch: String, noteId: String): Boolean? {
        asked += "$branch/$noteId"
        failure?.let { throw it }
        return exists
    }
}

internal class FakeCommits(var failure: Exception? = null) : FeedbackCommitSource {
    val commits = mutableListOf<Triple<String, List<CommitFile>, String>>()
    val createdFrom = mutableListOf<String?>()
    override suspend fun commit(repo: String, branch: String, files: List<CommitFile>, message: String, createFrom: String?) {
        failure?.let { throw it }
        createdFrom += createFrom
        commits += Triple(branch, files, message)
    }
}
