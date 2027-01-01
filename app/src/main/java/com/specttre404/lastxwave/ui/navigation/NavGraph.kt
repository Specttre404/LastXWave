package com.specttre404.lastxwave.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.specttre404.lastxwave.data.model.AuthState
import com.specttre404.lastxwave.ui.auth.AuthViewModel
import com.specttre404.lastxwave.ui.auth.LoginScreen
import com.specttre404.lastxwave.ui.settings.SettingsScreen
import com.specttre404.lastxwave.ui.search.SearchScreen
import com.specttre404.lastxwave.ui.discover.DiscoverScreen
import com.specttre404.lastxwave.ui.genres.GenresScreen
import com.specttre404.lastxwave.ui.shell.MainShell
import com.specttre404.lastxwave.ui.common.PredictiveBackScreen
import com.specttre404.lastxwave.ui.common.ExpressiveLoadingIndicator
import com.specttre404.lastxwave.ui.theme.fusion.ExpressiveMotion
import com.specttre404.lastxwave.ui.genres.GenreExplorer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class GenreExplorerNavBridge @Inject constructor(genreExplorer: GenreExplorer) : ViewModel() {
    val pendingGenre = genreExplorer.pendingGenre
}

@HiltViewModel
class MixLauncherNavBridge @Inject constructor(val mixLauncher: com.specttre404.lastxwave.ui.generate.MixLauncher) : ViewModel()

@HiltViewModel
class ArtistAlbumNavBridge @Inject constructor(val navigator: ArtistAlbumNavigator) : ViewModel()

@HiltViewModel
class AppRouteNavBridge @Inject constructor(val routeNavigator: AppRouteNavigator) : ViewModel()

@HiltViewModel
class LaunchGateViewModel @Inject constructor(
    authRepository: com.specttre404.lastxwave.data.repository.AuthRepository,
    sessionPreferences: com.specttre404.lastxwave.data.local.SessionPreferences,
    ytAuthManager: com.specttre404.lastxwave.data.ytmusic.YtMusicAuthManager,
) : ViewModel() {
    sealed interface GateTarget {
        data object Loading : GateTarget
        data object Login : GateTarget
        data object MainShell : GateTarget
    }

    val gateTarget: kotlinx.coroutines.flow.StateFlow<GateTarget> =
        kotlinx.coroutines.flow.combine(
            authRepository.authState,
            sessionPreferences.session,
            sessionPreferences.guestMode,
            ytAuthManager.connection,
        ) { authState, session, guestMode, ytConnection ->
            if (!session.isLoaded) {
                GateTarget.Loading
            } else if (authState is AuthState.Unknown) {
                GateTarget.Loading
            } else if (authState is AuthState.SignedIn) {
                GateTarget.MainShell
            } else if (guestMode) {
                GateTarget.MainShell
            } else if (ytConnection.isConnected) {
                GateTarget.MainShell
            } else {
                GateTarget.Login
            }
        }.stateIn(
            scope = viewModelScope,
            started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000),
            initialValue = GateTarget.Loading,
        )
}

@Composable
fun LastWaveNavHost(
    backStack: NavBackStack<NavKey>,
    modifier: Modifier = Modifier,
) {
    fun navigateTo(key: NavKey) {
        if (backStack.lastOrNull() != key) {
            backStack.add(key)
        }
    }

    fun popBackStack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.size - 1)
        }
    }

    fun replaceRoot(key: NavKey) {
        backStack.clear()
        backStack.add(key)
    }

    val mixNavBridge: MixLauncherNavBridge = hiltViewModel()
    val pendingMixSeed by mixNavBridge.mixLauncher.pendingSeed.collectAsStateWithLifecycle()
    LaunchedEffect(pendingMixSeed) {
        if (pendingMixSeed != null) {
            navigateTo(Screen.Create)
        }
    }

    val appRouteBridge: AppRouteNavBridge = hiltViewModel()
    val pendingAppRoute by appRouteBridge.routeNavigator.pendingRoute.collectAsStateWithLifecycle()
    val currentKey = backStack.lastOrNull()
    LaunchedEffect(pendingAppRoute, currentKey) {
        val routeStr = pendingAppRoute
        if (routeStr != null && currentKey != null &&
            currentKey != Screen.Splash && currentKey != Screen.Login
        ) {
            val parsedKey = Screen.fromRouteString(routeStr)
            if (parsedKey != null && currentKey != parsedKey) {
                navigateTo(parsedKey)
            }
            appRouteBridge.routeNavigator.consumeRoute()
        }
    }

    val genreExplorerBridge: GenreExplorerNavBridge = hiltViewModel()
    val pendingGenre by genreExplorerBridge.pendingGenre.collectAsStateWithLifecycle()
    LaunchedEffect(pendingGenre) {
        if (pendingGenre != null) {
            navigateTo(Screen.Genres)
        }
    }

    val navBridge: ArtistAlbumNavBridge = hiltViewModel()
    LaunchedEffect(Unit) {
        navBridge.navigator.events.collect { target ->
            when (target) {
                is ArtistAlbumNavTarget.Artist -> {
                    navigateTo(Screen.ArtistDetailKey(target.name, target.browseId))
                }
                is ArtistAlbumNavTarget.Album -> {
                    navigateTo(Screen.AlbumDetailKey(target.title, target.artist, target.browseId))
                }
            }
        }
    }

    NavDisplay(
        backStack = backStack,
        modifier = modifier.background(MaterialTheme.colorScheme.background),
        onBack = { popBackStack() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
    ) { key ->
        NavEntry(key) {
            when (key) {
            Screen.Splash -> {
                val gateViewModel: LaunchGateViewModel = hiltViewModel()
                val gateTarget by gateViewModel.gateTarget.collectAsStateWithLifecycle()

                LaunchedEffect(gateTarget) {
                    when (gateTarget) {
                        LaunchGateViewModel.GateTarget.MainShell -> replaceRoot(Screen.MainShell)
                        LaunchGateViewModel.GateTarget.Login -> replaceRoot(Screen.Login)
                        LaunchGateViewModel.GateTarget.Loading -> Unit
                    }
                }

                com.specttre404.lastxwave.ui.splash.SplashScreen()
            }

            Screen.Login -> {
                val authViewModel: AuthViewModel = hiltViewModel()
                val gateViewModel: LaunchGateViewModel = hiltViewModel()
                val gateTarget by gateViewModel.gateTarget.collectAsStateWithLifecycle()
                val webAuthState by authViewModel.webAuthState.collectAsStateWithLifecycle()

                LaunchedEffect(gateTarget, webAuthState) {
                    if (gateTarget == LaunchGateViewModel.GateTarget.MainShell &&
                        webAuthState == com.specttre404.lastxwave.ui.auth.WebAuthState.Idle
                    ) {
                        replaceRoot(Screen.MainShell)
                    }
                }

                LoginScreen(
                    onLoginWithYouTube = { navigateTo(Screen.YouTubeLogin) },
                    onContinueAsGuest = {
                        authViewModel.continueAsGuest()
                        replaceRoot(Screen.MainShell)
                    },
                )
            }

            Screen.MainShell -> {
                MainShell(
                    onOpenSettings = { navigateTo(Screen.Settings) },
                    onOpenSearch = { navigateTo(Screen.Search) },
                    onOpenDiscover = { navigateTo(Screen.Discover) },
                    onOpenFriends = { navigateTo(Screen.Friends) },
                    onOpenFriendProfile = { username, displayName, avatarUrl ->
                        navigateTo(Screen.FriendProfileKey(username, displayName, avatarUrl))
                    },
                    onOpenPlaylist = { playlistId -> navigateTo(Screen.PlaylistDetailKey(playlistId)) },
                    onOpenFeedPlaylist = { playlistId -> navigateTo(Screen.FeedPlaylistDetailKey(playlistId)) },
                    onOpenNewReleases = { navigateTo(Screen.NewReleases) },
                )
            }

            Screen.Create -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.generate.GenerateScreen(
                        onBack = { popBackStack() },
                        onNavigateToPlaylist = { playlistId ->
                            if (playlistId != null) {
                                navigateTo(Screen.PlaylistDetailKey(playlistId))
                            }
                        },
                    )
                }
            }

            Screen.Friends -> {
                val homeViewModel: com.specttre404.lastxwave.ui.home.HomeViewModel = hiltViewModel()
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.home.FriendsScreen(
                        viewModel = homeViewModel,
                        onBack = { popBackStack() },
                        onOpenFriendProfile = { username, displayName, avatarUrl ->
                            navigateTo(Screen.FriendProfileKey(username, displayName, avatarUrl))
                        },
                    )
                }
            }

            Screen.Genres -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    GenresScreen(
                        onBack = { popBackStack() },
                        onNavigateToPlaylist = { popBackStack() },
                    )
                }
            }

            Screen.Settings -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    SettingsScreen(
                        onBack = { popBackStack() },
                        onLoggedOut = { replaceRoot(Screen.Login) },
                        onOpenChooseApps = { navigateTo(Screen.ScrobblerApps) },
                        onOpenDownloads = { navigateTo(Screen.Downloads) },
                        onOpenHomeSections = { navigateTo(Screen.HomeSections) },
                        onOpenExcludedSongs = { navigateTo(Screen.ExcludedSongs) },
                        onOpenYouTubeImport = { navigateTo(Screen.YouTubeImport) },
                        onOpenYouTubeLogin = { navigateTo(Screen.YouTubeLogin) },
                        onOpenExternalImport = { navigateTo(Screen.ExternalPlaylistImport) },
                    )
                }
            }

            Screen.YouTubeImport -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.settings.YouTubePlaylistImportScreen(
                        onBack = { popBackStack() },
                        onImportSuccess = { popBackStack() },
                    )
                }
            }

            Screen.YouTubeLogin -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.settings.YouTubeLoginScreen(
                        onBack = { popBackStack() },
                        onConnected = { popBackStack() },
                    )
                }
            }

            Screen.ExternalPlaylistImport -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.settings.ExternalPlaylistImportScreen(
                        onBack = { popBackStack() },
                        onImportSuccess = { popBackStack() },
                    )
                }
            }

            Screen.Downloads -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.settings.DownloadsScreen(onBack = { popBackStack() })
                }
            }

            Screen.HomeSections -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.settings.HomeSectionsScreen(onBack = { popBackStack() })
                }
            }

            Screen.ExcludedSongs -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.settings.ExcludedSongsScreen(onBack = { popBackStack() })
                }
            }

            Screen.ScrobblerApps -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.settings.ScrobblerAppsScreen(onBack = { popBackStack() })
                }
            }

            Screen.Settings.Diagnostics -> {
                val playerViewModel: com.specttre404.lastxwave.ui.player.PlayerViewModel = hiltViewModel()
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.settings.DiagnosticsScreen(
                        player = playerViewModel.player,
                        onBackClick = { popBackStack() },
                    )
                }
            }

            Screen.Search -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    SearchScreen(
                        onBack = { popBackStack() },
                        onOpenArtist = { name, browseId -> navigateTo(Screen.ArtistDetailKey(name, browseId)) },
                        onOpenAlbum = { title, artist, browseId -> navigateTo(Screen.AlbumDetailKey(title, artist, browseId)) },
                        onOpenPlaylist = { playlistId -> navigateTo(Screen.FeedPlaylistDetailKey(playlistId)) },
                    )
                }
            }

            Screen.Discover -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    DiscoverScreen(onBack = { popBackStack() })
                }
            }

            Screen.NewReleases -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.newreleases.NewReleasesScreen(
                        onBack = { popBackStack() },
                    )
                }
            }

            is Screen.ArtistDetailKey -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.artist.ArtistDetailScreen(
                        artistName = key.artistName,
                        browseId = key.browseId,
                        onBack = { popBackStack() },
                        onOpenAlbum = { title, artist, id -> navigateTo(Screen.AlbumDetailKey(title, artist, id)) },
                        onOpenArtist = { aName, id -> navigateTo(Screen.ArtistDetailKey(aName, id)) },
                    )
                }
            }

            is Screen.AlbumDetailKey -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.album.AlbumDetailScreen(
                        albumTitle = key.albumTitle,
                        artistName = key.artistName,
                        browseId = key.browseId,
                        onBack = { popBackStack() },
                        onOpenArtist = { name, id -> navigateTo(Screen.ArtistDetailKey(name, id)) },
                        onOpenAlbum = { aTitle, artist, id -> navigateTo(Screen.AlbumDetailKey(aTitle, artist, id)) },
                    )
                }
            }

            is Screen.PlaylistDetailKey -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.playlist.PlaylistDetailScreen(
                        playlistId = key.playlistId,
                        onBack = { popBackStack() },
                        onOpenPlaylist = { newId -> navigateTo(Screen.PlaylistDetailKey(newId)) },
                    )
                }
            }

            is Screen.FeedPlaylistDetailKey -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.feed.FeedPlaylistDetailScreen(
                        playlistId = key.playlistId,
                        onBack = { popBackStack() },
                    )
                }
            }

            is Screen.FriendProfileKey -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.specttre404.lastxwave.ui.home.FriendProfileScreen(
                        username = key.username,
                        initialDisplayName = key.displayName,
                        initialAvatarUrl = key.avatarUrl,
                        onBack = { popBackStack() },
                        onOpenArtist = { artistName -> navigateTo(Screen.ArtistDetailKey(artistName)) },
                        onOpenAlbum = { albumTitle, artistName -> navigateTo(Screen.AlbumDetailKey(albumTitle, artistName)) },
                    )
                }
            }

            else -> {
                com.specttre404.lastxwave.ui.splash.SplashScreen()
            }
        }
    }
}
}
