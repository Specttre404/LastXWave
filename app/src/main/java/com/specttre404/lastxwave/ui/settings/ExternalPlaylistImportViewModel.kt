package com.specttre404.lastxwave.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.specttre404.lastxwave.data.playlist.AppleMusicPlaylistImporter
import com.specttre404.lastxwave.data.playlist.ExternalImportResult
import com.specttre404.lastxwave.data.playlist.ExternalPlaylistLink
import com.specttre404.lastxwave.data.playlist.ExternalPlaylistResult
import com.specttre404.lastxwave.data.playlist.ExternalPlaylistSource
import com.specttre404.lastxwave.data.playlist.ImportedTrackCandidate
import com.specttre404.lastxwave.data.playlist.PlaylistAiScanReport
import com.specttre404.lastxwave.data.playlist.PlaylistAiScanner
import com.specttre404.lastxwave.data.playlist.PlaylistImportManager
import com.specttre404.lastxwave.data.playlist.PlaylistRepository
import com.specttre404.lastxwave.data.playlist.SavedPlaylist
import com.specttre404.lastxwave.data.playlist.SpotifyPlaylistImporter
import com.specttre404.lastxwave.data.playlist.UniversalPlaylistImporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UI state for the "paste a Spotify / Apple Music link" importer.
 *
 * Mirrors [YouTubeImportUiState]: one immutable data class pushed through a
 * single [StateFlow], so the screen is a pure function of it.
 */
data class ExternalImportUiState(
    val link: String = "",
    val isLoading: Boolean = false,
    val preview: ExternalPlaylistResult? = null,
    val isImporting: Boolean = false,
    val progress: String? = null,
    val errorMessage: String? = null,
    val importedCount: Int = 0,
    val lastResult: ExternalImportResult? = null,
)

/**
 * Backs [ExternalPlaylistImportScreen]: detects the provider from the pasted
 * link, previews the public playlist's track list, and hands the link to
 * [PlaylistImportManager] for the actual match + save pass.
 */
@HiltViewModel
class ExternalPlaylistImportViewModel @Inject constructor(
    private val importManager: PlaylistImportManager,
    private val spotifyPlaylistImporter: SpotifyPlaylistImporter,
    private val appleMusicPlaylistImporter: AppleMusicPlaylistImporter,
    val universalPlaylistImporter: UniversalPlaylistImporter,
    val playlistAiScanner: PlaylistAiScanner,
    private val playlistRepository: PlaylistRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExternalImportUiState())
    val uiState: StateFlow<ExternalImportUiState> = _uiState.asStateFlow()

    private val _scanReport = MutableStateFlow<PlaylistAiScanReport?>(null)
    val scanReport: StateFlow<PlaylistAiScanReport?> = _scanReport.asStateFlow()

    fun onLinkChange(value: String) {
        _uiState.update {
            it.copy(
                link = value,
                errorMessage = null,
                preview = if (value.isBlank()) null else it.preview,
            )
        }
    }

    /** Which provider the pasted link points at, or null when unrecognised. */
    fun detectSource(): ExternalPlaylistSource? = ExternalPlaylistLink.detect(_uiState.value.link)

    fun showError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    /** Clears a loaded preview so the user can paste a different link. */
    fun clearPreview() {
        _uiState.update {
            it.copy(preview = null, lastResult = null, importedCount = 0, progress = null, errorMessage = null)
        }
        _scanReport.value = null
    }

    fun scanAndImportLocalFile(content: String, filename: String, onSuccess: (SavedPlaylist) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val candidates = when {
                filename.endsWith(".m3u8", true) || filename.endsWith(".m3u", true) -> universalPlaylistImporter.parseM3u8(content)
                filename.endsWith(".xspf", true) -> universalPlaylistImporter.parseXspf(content)
                filename.endsWith(".csv", true) -> universalPlaylistImporter.parseCsv(content)
                else -> emptyList()
            }
            if (candidates.isEmpty()) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "No valid tracks found in file.") }
                return@launch
            }

            val title = filename.substringBeforeLast('.').ifBlank { "Imported Playlist" }
            val report = playlistAiScanner.scan(title, "Local File", candidates)
            _scanReport.value = report
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun saveReportTracks(tracks: List<ImportedTrackCandidate>, onSuccess: (SavedPlaylist) -> Unit) {
        val report = _scanReport.value ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, progress = "Saving playlist...") }
            val genTracks = tracks.map { it.toGeneratedTrack() }
            val saved = playlistRepository.save(
                title = report.playlistTitle,
                subtitle = "${report.sourceLabel} \u2022 ${genTracks.size} tracks",
                mode = "custom",
                tracks = genTracks,
            )
            _uiState.update { it.copy(isImporting = false, importedCount = genTracks.size, progress = "${genTracks.size} tracks saved!") }
            onSuccess(saved)
        }
    }

    /**
     * Resolves the pasted link into a preview (title + track rows) without
     * saving anything — the user confirms with the Import CTA afterwards.
     */
    fun loadPreview() {
        val raw = _uiState.value.link
        if (raw.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Paste a Spotify or Apple Music playlist link.") }
            return
        }
        val source = ExternalPlaylistLink.detect(raw)
        if (source == null) {
            _uiState.update { it.copy(errorMessage = "Paste a Spotify or Apple Music playlist link.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val result: ExternalPlaylistResult? = when (source) {
                    ExternalPlaylistSource.SPOTIFY -> spotifyPlaylistImporter.fetchPlaylist(raw.trim())
                    ExternalPlaylistSource.APPLE_MUSIC -> appleMusicPlaylistImporter.fetchPlaylist(raw.trim())
                }
                val rows = result?.rows.orEmpty()
                if (rows.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            preview = null,
                            errorMessage = "No tracks found in that playlist. Make sure it is public.",
                        )
                    }
                } else {
                    val candidates = rows.map { ImportedTrackCandidate(title = it.title, artist = it.artist, album = it.album) }
                    val report = playlistAiScanner.scan(result?.title.orEmpty().ifBlank { "Imported Playlist" }, source.label, candidates)
                    _scanReport.value = report
                    _uiState.update {
                        it.copy(isLoading = false, preview = result, errorMessage = null, lastResult = null)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Couldn't read that playlist: ${e.localizedMessage ?: e.message}",
                    )
                }
            }
        }
    }

    /**
     * Runs the real import: [PlaylistImportManager] re-reads the playlist,
     * matches every row to a playable track and saves the playlist.
     */
    fun import(onSuccess: (SavedPlaylist) -> Unit) {
        if (_uiState.value.isImporting) return
        val raw = _uiState.value.link
        if (raw.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Paste a Spotify or Apple Music playlist link.") }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isImporting = true, progress = "Importing playlist...", errorMessage = null)
            }
            try {
                val (saved, result) = importManager.importExternalPlaylist(raw.trim())
                val skipped = (result.totalRows - result.matchedCount).coerceAtLeast(0)
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        progress = "${result.matchedCount} imported, $skipped skipped",
                        importedCount = result.matchedCount,
                        lastResult = result,
                    )
                }
                onSuccess(saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        progress = null,
                        errorMessage = "Import failed: ${e.localizedMessage ?: e.message}",
                    )
                }
            }
        }
    }
}
