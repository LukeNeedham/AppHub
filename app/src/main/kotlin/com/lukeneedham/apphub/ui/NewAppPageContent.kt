package com.lukeneedham.apphub.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukeneedham.apphub.domain.NewAppStack
import com.lukeneedham.apphub.domain.newAppPackage
import com.lukeneedham.apphub.ui.theme.AppTheme

/** The body of the page that creates a project, shown on Home. */
@Composable
internal fun NewAppPageContent(
    state: NewAppUiState,
    onNameChange: (String) -> Unit,
    onStackChange: (NewAppStack) -> Unit,
    onPrivateChange: (Boolean) -> Unit,
    onCreate: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!state.signedIn) NeedsToken(onOpenSettings)
        if (!state.hasCreationToken) NeedsCreationToken(onOpenSettings)
        FormCard(state, onNameChange, onStackChange, onPrivateChange, onCreate)
    }
}

@Composable
private fun NeedsToken(onOpenSettings: () -> Unit) {
    NewAppCard {
        Text("A GitHub token is needed", style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp))
        Text(
            "Creating a project starts a workflow of the ci-workflows repo, which needs a token with the Actions permission " +
                "(read and write). Add one in Settings.",
            style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
            color = AppTheme.current.colors.text.secondary,
        )
        OutlinedButton(onClick = onOpenSettings, shape = CircleShape) { Text("Open Settings") }
    }
}

@Composable
private fun NeedsCreationToken(onOpenSettings: () -> Unit) {
    NewAppCard {
        Text(
            "You need to set up the create new app token first.",
            style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp),
        )
        OutlinedButton(onClick = onOpenSettings, shape = CircleShape) { Text("Open Settings") }
    }
}

@Composable
private fun FormCard(
    state: NewAppUiState,
    onNameChange: (String) -> Unit,
    onStackChange: (NewAppStack) -> Unit,
    onPrivateChange: (Boolean) -> Unit,
    onCreate: () -> Unit,
) {
    NewAppCard {
        StackPicker(state.stack, onStackChange = onStackChange)
        OutlinedTextField(
            value = state.name,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Project name") },
            singleLine = true,
            isError = state.nameError != null,
            supportingText = {
                // A website has no Android package, so there is only something to say for a wrong name or an app
                val hint = state.nameError ?: state.stack?.takeIf { it.hasAndroidPackage }?.let { "Package: ${newAppPackage(state.name)}" }
                if (state.name.isNotEmpty() && hint != null) Text(hint)
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
            shape = RoundedCornerShape(16.dp),
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Private repository", style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp))
                Text(
                    "AppHub lists public repos, so a private project does not show here.",
                    style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
                    color = AppTheme.current.colors.text.secondary,
                )
            }
            Switch(checked = state.isPrivate, onCheckedChange = onPrivateChange, enabled = true)
        }
        Button(onClick = onCreate, enabled = state.canCreate, shape = CircleShape) { Text("Create project") }
    }
}

/** What the project is built with. Nothing is chosen at first: the user picks, so the workflow never guesses (there is no default stack). */
@Composable
private fun StackPicker(selected: NewAppStack?, onStackChange: (NewAppStack) -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Built with", style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp), color = AppTheme.current.colors.text.secondary)
        NewAppStack.entries.forEach { stack ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = stack == selected,
                        role = Role.RadioButton,
                        onClick = { onStackChange(stack) },
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = stack == selected, onClick = null)
                Column(Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp)) {
                    Text(stack.title, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.25.sp))
                    Text(stack.description, style = TextStyle(fontFamily = AppTheme.current.typefaces.body, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp), color = AppTheme.current.colors.text.secondary)
                }
            }
        }
    }
}

@Composable
private fun NewAppCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = AppTheme.current.colors.card,
        border = BorderStroke(1.dp, AppTheme.current.colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

/** For Android Studio while building the page: signed in, nothing typed. */
@Preview
@Composable
private fun Preview() {
    AppTheme {
        NewAppPageContent(
            state = NewAppUiState(signedIn = true, hasCreationToken = true),
            onNameChange = {},
            onStackChange = {},
            onPrivateChange = {},
            onCreate = {},
            onOpenSettings = {},
        )
    }
}

/** For Android Studio: signed out, so the token card shows. */
@Preview
@Composable
private fun PreviewSignedOut() {
    AppTheme {
        NewAppPageContent(
            state = NewAppUiState(signedIn = false, hasCreationToken = false, name = "Lyric Tutor"),
            onNameChange = {},
            onStackChange = {},
            onPrivateChange = {},
            onCreate = {},
            onOpenSettings = {},
        )
    }
}

/** For Android Studio: a website is chosen. */
@Preview
@Composable
private fun PreviewWebsite() {
    AppTheme {
        NewAppPageContent(
            state = NewAppUiState(signedIn = true, hasCreationToken = true, name = "MySite", stack = NewAppStack.NextJs),
            onNameChange = {},
            onStackChange = {},
            onPrivateChange = {},
            onCreate = {},
            onOpenSettings = {},
        )
    }
}
