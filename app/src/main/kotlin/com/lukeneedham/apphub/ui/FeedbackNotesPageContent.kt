package com.lukeneedham.apphub.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.R
import com.lukeneedham.apphub.domain.FeedbackNote
import com.lukeneedham.apphub.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FeedbackNotesPageContent(
    repo: String,
    state: FeedbackNotesUiState,
    loadImage: suspend (FeedbackNote, String) -> ByteArray?,
    onSelectedChange: (key: String, selected: Boolean) -> Unit,
    onEdit: (key: String, text: String) -> Unit,
    onDelete: (key: String) -> Unit,
    onBack: () -> Unit,
    sendSlot: @Composable (selected: List<FeedbackNote>) -> Unit = {},
) {
    val background = AppTheme.current.colors.background
    Scaffold(
        containerColor = background,
        topBar = {
            TopAppBar(
                title = { Text("${repo.substringAfter('/')} feedback", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                },
                actions = { PageDebugButton("FeedbackNotesPage") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = background, scrolledContainerColor = background),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
        ) {
            if (state.items.isEmpty()) {
                Text(
                    "No feedback notes yet. Notes are taken in a debug build of the app.",
                    style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
                    color = AppTheme.current.colors.text.secondary,
                )
            }
            FeedbackNotesSection(
                state = state,
                loadImage = loadImage,
                onSelectedChange = onSelectedChange,
                onEdit = onEdit,
                onDelete = onDelete,
                showPullRequest = true,
                sendSlot = sendSlot,
            )
        }
    }
}

@Preview
@Composable
private fun Preview() {
    AppTheme {
        FeedbackNotesPageContent(
            repo = "LukeNeedham/FlagTutor",
            state = FeedbackNotesUiState(FeedbackNotesMockData.items()),
            loadImage = { _, _ -> null },
            onSelectedChange = { _, _ -> },
            onEdit = { _, _ -> },
            onDelete = {},
            onBack = {},
        )
    }
}
