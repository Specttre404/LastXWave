package com.specttre404.lastxwave.ui.common

import android.media.MediaScannerConnection
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.specttre404.lastxwave.data.metadata.ScopedStorageTagWriter
import com.specttre404.lastxwave.playback.PlayableTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class TagEditValidation(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val parsedYear: Int? = null,
)

/**
 * Pure validator for TagLib 2.3.2 studio edits. Rejects blank titles and
 * malformed years while allowing blank year for unknown release dates.
 */
fun validateTagEdit(title: String, artist: String, year: String): TagEditValidation {
    if (title.isBlank()) {
        return TagEditValidation(false, "Drop a real track title before locking tags")
    }
    if (artist.isBlank()) {
        return TagEditValidation(false, "Artist slot can't stay ghosted")
    }
    val trimmedYear = year.trim()
    if (trimmedYear.isNotEmpty()) {
        if (trimmedYear.length != 4 || !trimmedYear.all { it.isDigit() }) {
            return TagEditValidation(false, "Year gotta be 4 crisp digits (e.g. 2026)")
        }
        val yr = trimmedYear.toIntOrNull()
        if (yr == null || yr !in 1900..2100) {
            return TagEditValidation(false, "Pick a sane year between 1900 and 2100")
        }
        return TagEditValidation(true, parsedYear = yr)
    }
    return TagEditValidation(true, parsedYear = null)
}

private const val MAX_COVER_ART_BYTES = 2 * 1024 * 1024

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagEditorSheet(
    track: PlayableTrack,
    initialYear: String = "",
    initialGenre: String = "",
    initialLyrics: String = "",
    onTagsCommitted: (title: String, artist: String, album: String) -> Unit = { _, _, _ -> },
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember(track.title) { mutableStateOf(track.title) }
    var artist by remember(track.artist) { mutableStateOf(track.artist) }
    var album by remember(track.album) { mutableStateOf(track.album.orEmpty()) }
    var year by remember(initialYear) { mutableStateOf(initialYear) }
    var genre by remember(initialGenre) { mutableStateOf(initialGenre) }
    var lyrics by remember(initialLyrics) { mutableStateOf(initialLyrics) }
    var pickedCoverSizeKb by remember { mutableStateOf<Int?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val bytes = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val out = stream.readNBytes(MAX_COVER_ART_BYTES + 1)
                        if (out.size <= MAX_COVER_ART_BYTES) out else null
                    }
                }.getOrNull()
                withContext(Dispatchers.Main) {
                    if (bytes != null && bytes.isNotEmpty()) {
                        pickedCoverSizeKb = (bytes.size / 1024).coerceAtLeast(1)
                        Toast.makeText(context, "Staged cover art (${pickedCoverSizeKb} KB)", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Cover too chunky — keep it under 2 MB", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Expanded,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "TagLib 2.3.2 File Tag Studio",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Writes clean tags & synced lyrics straight into local audio files",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null },
                label = { Text("Track Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = artist,
                onValueChange = { artist = it; validationError = null },
                label = { Text("Artist") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = album,
                onValueChange = { album = it },
                label = { Text("Album") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = year,
                    onValueChange = { year = it.take(4); validationError = null },
                    label = { Text("Year") },
                    singleLine = true,
                    modifier = Modifier.weight(0.4f),
                )
                OutlinedTextField(
                    value = genre,
                    onValueChange = { genre = it },
                    label = { Text("Genre Vibe") },
                    singleLine = true,
                    modifier = Modifier.weight(0.6f),
                )
            }
            OutlinedTextField(
                value = lyrics,
                onValueChange = { lyrics = it },
                label = { Text("Synced / Plain Lyrics") },
                modifier = Modifier.fillMaxWidth().height(112.dp),
            )
            OutlinedButton(
                onClick = { coverPicker.launch("image/*") },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (pickedCoverSizeKb != null) "Cover Ready (${pickedCoverSizeKb} KB • <= 2 MB)" else "Pick Cover Art (<= 2 MB)",
                )
            }

            var huntingCover by remember { mutableStateOf(false) }
            var coverCandidates by remember { mutableStateOf<List<com.specttre404.lastxwave.data.metadata.CoverArtCandidate>>(emptyList()) }
            OutlinedButton(
                onClick = {
                    huntingCover = true
                    scope.launch {
                        coverCandidates = com.specttre404.lastxwave.data.metadata.CoverArtFetcher.searchCandidates(artist, album.ifBlank { title })
                        huntingCover = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (huntingCover) "Hunting Studio Covers..." else "Hunt Hi-Res Cover")
            }
            if (coverCandidates.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    coverCandidates.take(4).chunked(2).forEach { colItems ->
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            colItems.forEach { cand ->
                                androidx.compose.material3.Surface(
                                    onClick = {
                                        scope.launch {
                                            val bytes = com.specttre404.lastxwave.data.metadata.CoverArtFetcher.downloadCoverBytes(cand.highResUrl)
                                            if (bytes != null) {
                                                pickedCoverSizeKb = (bytes.size / 1024).coerceAtLeast(1)
                                                Toast.makeText(context, "Staged ${cand.source} cover (${pickedCoverSizeKb} KB)", Toast.LENGTH_SHORT).show()
                                                coverCandidates = emptyList()
                                            } else {
                                                Toast.makeText(context, "Cover pull blocked or >2 MB", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(Modifier.padding(8.dp)) {
                                        Text(cand.album.ifBlank { cand.title }, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Text(cand.source, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            validationError?.let { err ->
                Text(err, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Dip")
                }
                Button(
                    enabled = !saving,
                    onClick = {
                        val check = validateTagEdit(title, artist, year)
                        if (!check.isValid) {
                            validationError = check.errorMessage
                            return@Button
                        }
                        saving = true
                        scope.launch {
                            val localRef = track.playbackUrl.orEmpty()
                            val ok = withContext(Dispatchers.IO) {
                                when {
                                    localRef.startsWith("content://") -> {
                                        val ext = track.playbackMimeType?.substringAfterLast('/')?.ifBlank { "flac" } ?: "flac"
                                        ScopedStorageTagWriter.writeTagsAtomically(
                                            context = context,
                                            mediaUri = Uri.parse(localRef),
                                            extension = ext,
                                            title = title.trim(),
                                            artist = artist.trim(),
                                            album = album.trim().ifBlank { null },
                                            syncedLyrics = lyrics.trim().ifBlank { null },
                                        )
                                    }
                                    localRef.startsWith("/") || localRef.startsWith("file://") -> {
                                        val f = File(localRef.removePrefix("file://"))
                                        val written = ScopedStorageTagWriter.writeTagsToFile(
                                            file = f,
                                            title = title.trim(),
                                            artist = artist.trim(),
                                            album = album.trim().ifBlank { null },
                                            syncedLyrics = lyrics.trim().ifBlank { null },
                                        )
                                        if (written) {
                                            MediaScannerConnection.scanFile(context, arrayOf(f.absolutePath), null, null)
                                        }
                                        written
                                    }
                                    else -> true // Stream metadata update handled via callback
                                }
                            }
                            saving = false
                            if (ok) {
                                onTagsCommitted(title.trim(), artist.trim(), album.trim())
                                Toast.makeText(context, "Locked fresh tags into $title", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            } else {
                                validationError = "Couldn't write tags on this file right now"
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (saving) "Writing…" else "Lock Tags In")
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
