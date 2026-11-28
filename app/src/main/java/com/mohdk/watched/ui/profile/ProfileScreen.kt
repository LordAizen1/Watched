package com.mohdk.watched.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.annotation.DrawableRes
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohdk.watched.BuildConfig
import com.mohdk.watched.R
import com.mohdk.watched.ui.components.ProfileAvatar
import com.mohdk.watched.ui.components.StatCard
import com.mohdk.watched.ui.theme.InstrumentSerif

private const val GITHUB_URL = "https://github.com/LordAizen1"
private const val LINKEDIN_URL = "https://www.linkedin.com/in/mohammadkaif007/"
private const val INSTAGRAM_URL = "https://www.instagram.com/larpstolive"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    var editingName by remember { mutableStateOf(false) }

    val pickPhoto = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let(viewModel::onAvatarPicked) }

    fun launchPicker() = pickPhoto.launch(
        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                windowInsets = WindowInsets(0),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            ProfileAvatar(
                avatarPath = ui.profile.avatarPath,
                name = ui.profile.displayName,
                initialsStyle = MaterialTheme.typography.displaySmall,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(112.dp),
                onClick = { launchPicker() },
            )
            TextButton(onClick = { launchPicker() }) {
                Text("Change photo")
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = ui.profile.displayName,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = InstrumentSerif,
                        fontStyle = FontStyle.Italic,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                IconButton(onClick = { editingName = true }) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "Edit name",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatCard("All time", ui.watchedCount, Modifier.weight(1f))
                StatCard("Watchlist", ui.watchlistCount, Modifier.weight(1f))
                StatCard("This year", ui.thisYearCount, Modifier.weight(1f))
            }

            BackupSection(
                busy = ui.backupBusy,
                message = ui.backupMessage,
                onExport = viewModel::exportBackup,
                onImport = viewModel::importBackup,
            )

            AboutSection()
        }
    }

    if (editingName) {
        EditNameDialog(
            initial = ui.profile.displayName,
            onDismiss = { editingName = false },
            onSave = {
                viewModel.onNameChange(it)
                editingName = false
            },
        )
    }
}

@Composable
private fun AboutSection() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "About",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = buildAnnotatedString {
                append("Built by ")
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("Md Kaif") }
                append(", a software developer who loves making cool, small niche apps.")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LinkButton("GitHub", R.drawable.ic_github, GITHUB_URL)
            LinkButton("LinkedIn", R.drawable.ic_linkedin, LINKEDIN_URL)
            LinkButton("Instagram", R.drawable.ic_instagram, INSTAGRAM_URL)
        }
        Text(
            text = "Watched, version ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "This product uses the TMDB API but is not endorsed or certified by TMDB.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LinkButton(label: String, @DrawableRes icon: Int, url: String) {
    val uriHandler = LocalUriHandler.current
    FilledTonalIconButton(
        // openUri throws when nothing on the device can open a web link; ignore the tap then.
        onClick = { runCatching { uriHandler.openUri(url) } },
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun EditNameDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Your name") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
            )
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
