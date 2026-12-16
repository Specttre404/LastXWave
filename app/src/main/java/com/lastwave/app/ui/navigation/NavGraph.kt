package com.lastwave.app.ui.navigation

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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.runtime.remember

import androidx.navigation3.runtime.*
import androidx.navigation3.ui.*
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastwave.app.data.model.AuthState
import com.lastwave.app.ui.auth.AuthViewModel
import com.lastwave.app.ui.auth.LoginScreen
import com.lastwave.app.ui.settings.SettingsScreen
import com.lastwave.app.ui.search.SearchScreen
import com.lastwave.app.ui.discover.DiscoverScreen
import com.lastwave.app.ui.genres.GenresScreen
import com.lastwave.app.ui.shell.MainShell
import com.lastwave.app.ui.common.PredictiveBackScreen
import com.lastwave.app.ui.common.ExpressiveLoadingIndicator
import com.lastwave.app.ui.common.ExpressiveMotion
import com.lastwave.app.ui.genres.GenreExplorer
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
class MixLauncherNavBridge @Inject constructor(val mixLauncher: com.lastwave.app.ui.generate.MixLauncher) : ViewModel()

@HiltViewModel
class ArtistAlbumNavBridge @Inject constructor(val navigator: ArtistAlbumNavigator) : ViewModel()

@HiltViewModel
class AppRouteNavBridge @Inject constructor(val routeNavigator: AppRouteNavigator) : ViewModel()

@HiltViewModel
class LaunchGateViewModel @Inject constructor(
    authRepository: com.lastwave.app.data.repository.AuthRepository,
    sessionPreferences: com.lastwave.app.data.local.SessionPreferences,
    ytAuthManager: com.lastwave.app.data.ytmusic.YtMusicAuthManager,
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
    backStack: MutableList<Any>,
    modifier: Modifier = Modifier,
) {
    fun navigateTo(key: Any) {
        if (backStack.lastOrNull() != key) {
            backStack.add(key)
        }
    }

    fun popBackStack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.size - 1)
        }
    }

    fun replaceRoot(key: Any) {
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
    val currentRoute = backStack.lastOrNull()
    LaunchedEffect(pendingAppRoute, currentRoute) {
        val route = pendingAppRoute
        if (route != null && currentRoute != null &&
            currentRoute != Screen.Splash && currentRoute != Screen.Login
        ) {
            if (currentRoute != route) {
                navigateTo(route)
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
                    navigateTo(Screen.ArtistDetail.createRoute(target.name, target.browseId))
                }
                is ArtistAlbumNavTarget.Album -> {
                    navigateTo(Screen.AlbumDetail.createRoute(target.title, target.artist, target.browseId))
                }
            }
        }
    }

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { popBackStack() },
        entryDecorators = listOf(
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

                com.lastwave.app.ui.splash.SplashScreen()
            }

            Screen.Login -> {
                val authViewModel: AuthViewModel = hiltViewModel()
                val gateViewModel: LaunchGateViewModel = hiltViewModel()
                val gateTarget by gateViewModel.gateTarget.collectAsStateWithLifecycle()
                val webAuthState by authViewModel.webAuthState.collectAsStateWithLifecycle()

                LaunchedEffect(gateTarget, webAuthState) {
                    if (gateTarget == LaunchGateViewModel.GateTarget.MainShell &&
                        webAuthState == com.lastwave.app.ui.auth.WebAuthState.Idle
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
                        navigateTo(Screen.FriendProfile.createRoute(username, displayName, avatarUrl))
                    },
                    onOpenPlaylist = { playlistId -> navigateTo(Screen.PlaylistDetail.createRoute(playlistId)) },
                    onOpenFeedPlaylist = { playlistId -> navigateTo(Screen.FeedPlaylistDetail.createRoute(playlistId)) },
                    onOpenNewReleases = { navigateTo(Screen.NewReleases) },
                )
            }

            Screen.Create -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.lastwave.app.ui.generate.GenerateScreen(
                        onBack = { popBackStack() },
                        onNavigateToPlaylist = { playlistId ->
                            if (playlistId != null) {
                                navigateTo(Screen.PlaylistDetail.createRoute(playlistId))
                            }
                        },
                    )
                }
            }

            Screen.Friends -> {
                val homeViewModel: com.lastwave.app.ui.home.HomeViewModel = hiltViewModel()
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.lastwave.app.ui.home.FriendsScreen(
                        viewModel = homeViewModel,
                        onBack = { popBackStack() },
                        onOpenFriendProfile = { username, displayName, avatarUrl ->
                            navigateTo(Screen.FriendProfile.createRoute(username, displayName, avatarUrl))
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
                    com.lastwave.app.ui.settings.YouTubePlaylistImportScreen(
                        onBack = { popBackStack() },
                        onImportSuccess = { popBackStack() },
                    )
                }
            }

            Screen.YouTubeLogin -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.lastwave.app.ui.settings.YouTubeLoginScreen(
                        onBack = { popBackStack() },
                        onConnected = { popBackStack() },
                    )
                }
            }

            Screen.ExternalPlaylistImport -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.lastwave.app.ui.settings.ExternalPlaylistImportScreen(
                        onBack = { popBackStack() },
                        onImportSuccess = { popBackStack() },
                    )
                }
            }

            Screen.Downloads -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.lastwave.app.ui.settings.DownloadsScreen(onBack = { popBackStack() })
                }
            }

            Screen.HomeSections -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.lastwave.app.ui.settings.HomeSectionsScreen(onBack = { popBackStack() })
                }
            }

            Screen.ExcludedSongs -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.lastwave.app.ui.settings.ExcludedSongsScreen(onBack = { popBackStack() })
                }
            }

            Screen.ScrobblerApps -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.lastwave.app.ui.settings.ScrobblerAppsScreen(onBack = { popBackStack() })
                }
            }

            Screen.Settings.Diagnostics -> {
                val playerViewModel: com.lastwave.app.ui.player.PlayerViewModel = hiltViewModel()
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    com.lastwave.app.ui.settings.DiagnosticsScreen(
                        player = playerViewModel.player,
                        onBackClick = { popBackStack() },
                    )
                }
            }

            Screen.Search -> {
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    SearchScreen(
                        onBack = { popBackStack() },
                        onOpenArtist = { name, browseId -> navigateTo(Screen.ArtistDetail.createRoute(name, browseId)) },
                        onOpenAlbum = { title, artist, browseId -> navigateTo(Screen.AlbumDetail.createRoute(title, artist, browseId)) },
                        onOpenPlaylist = { playlistId -> navigateTo(Screen.FeedPlaylistDetail.createRoute(playlistId)) },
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
                    com.lastwave.app.ui.newreleases.NewReleasesScreen(
                        onBack = { popBackStack() },
                    )
                }
            }

            is String -> {
                val route = key
                PredictiveBackScreen(onBack = { popBackStack() }) {
                    when {
                        route.startsWith("artist_detail/") -> {
                            val name = route.substringAfter("artist_detail/").substringBefore("?")
                            com.lastwave.app.ui.artist.ArtistDetailScreen(
                                artistName = android.net.Uri.decode(name),
                                browseId = null,
                                onBack = { popBackStack() },
                                onOpenAlbum = { title, artist, id -> navigateTo(Screen.AlbumDetail.createRoute(title, artist, id)) },
                                onOpenArtist = { aName, id -> navigateTo(Screen.ArtistDetail.createRoute(aName, id)) },
                            )
                        }
                        route.startsWith("album_detail/") -> {
                            val title = route.substringAfter("album_detail/").substringBefore("?")
                            com.lastwave.app.ui.album.AlbumDetailScreen(
                                albumTitle = android.net.Uri.decode(title),
                                artistName = "",
                                browseId = null,
                                onBack = { popBackStack() },
                                onOpenArtist = { name, id -> navigateTo(Screen.ArtistDetail.createRoute(name, id)) },
                                onOpenAlbum = { aTitle, artist, id -> navigateTo(Screen.AlbumDetail.createRoute(aTitle, artist, id)) },
                            )
                        }
                        route.startsWith("playlist_detail/") -> {
                            val id = route.substringAfter("playlist_detail/").toLongOrNull() ?: 0L
                            com.lastwave.app.ui.playlist.PlaylistDetailScreen(
                                playlistId = id,
                                onBack = { popBackStack() },
                                onOpenPlaylist = { newId -> navigateTo(Screen.PlaylistDetail.createRoute(newId)) },
                            )
                        }
                        route.startsWith("feed_playlist/") -> {
                            val id = route.substringAfter("feed_playlist/")
                            com.lastwave.app.ui.feed.FeedPlaylistDetailScreen(
                                playlistId = id,
                                onBack = { popBackStack() },
                            )
                        }
                        else -> {
                            com.lastwave.app.ui.splash.SplashScreen()
                        }
                    }
                }
            }

            else -> {
                com.lastwave.app.ui.splash.SplashScreen()
            }
        }
    }
}
}
