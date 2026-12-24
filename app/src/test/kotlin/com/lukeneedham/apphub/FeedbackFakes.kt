package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.FeedbackBounds
import com.lukeneedham.apphub.domain.FeedbackCommitSource
import com.lukeneedham.apphub.domain.FeedbackComponent
import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.domain.FeedbackRoundSource
import com.lukeneedham.apphub.domain.FeedbackStatus
import com.lukeneedham.apphub.domain.NotesRepository
import com.lukeneedham.apphub.domain.RoundFile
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
    componentImage = if (withImages) "$note-c$index.png" else null,
    screenImage = if (withImages) "$note-c$index-screen.png" else null,
)

internal fun feedbackNote(
    id: String,
    number: Int? = 2,
    branch: String? = "claude/fix",
    status: FeedbackStatus = FeedbackStatus.Open,
    roundId: String? = null,
    components: List<FeedbackComponent> = emptyList(),
    text: String = "The button is hidden",
    createdAt: Long = 1L,
) = FeedbackNote(
    id = id, appId = "flagtutor", repo = "LukeNeedham/FlagTutor", prNumber = number, branch = if (number == null) null else branch,
    build = "1.2.3", route = "HomePage", text = text, components = components, createdAt = createdAt, status = status, roundId = roundId,
)

internal class FakeNotes(
    var notes: List<FeedbackNote> = emptyList(),
    var images: Map<String, ByteArray> = emptyMap(),
    var markSentFailure: Exception? = null,
) : NotesRepository {
    val markedSent = mutableListOf<Pair<List<String>, String>>()
    val markedDone = mutableListOf<String>()
    override fun notes(repo: String, prNumber: Int?): Flow<List<FeedbackNote>> = flowOf(notes.filter { it.repo == repo && it.prNumber == prNumber })
    override fun notesOfApp(repo: String): Flow<List<FeedbackNote>> = flowOf(notes)
    override suspend fun updateText(repo: String, prNumber: Int?, noteId: String, text: String) = Unit
    override suspend fun delete(repo: String, prNumber: Int?, noteId: String) = Unit
    override suspend fun markSent(repo: String, prNumber: Int?, noteIds: List<String>, roundId: String) {
        markSentFailure?.let { throw it }
        markedSent += noteIds to roundId
    }
    override suspend fun markDone(repo: String, prNumber: Int?, roundId: String) { markedDone += roundId }
    override suspend fun readImage(repo: String, prNumber: Int?, noteId: String, fileName: String): ByteArray? = images[fileName]
}

internal class FakeRoundSource(var exists: Boolean? = true, var failure: Exception? = null) : FeedbackRoundSource {
    val asked = mutableListOf<String>()
    override suspend fun exists(repo: String, branch: String, roundId: String): Boolean? {
        asked += "$branch/$roundId"
        failure?.let { throw it }
        return exists
    }
}

internal class FakeCommits(var failure: Exception? = null) : FeedbackCommitSource {
    val commits = mutableListOf<Triple<String, List<RoundFile>, String>>()
    override suspend fun commit(repo: String, branch: String, files: List<RoundFile>, message: String) {
        failure?.let { throw it }
        commits += Triple(branch, files, message)
    }
}
