package com.specttre404.lastxwave

import com.specttre404.lastxwave.ui.navigation.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM4CNav3HotfixTest {

    @Test
    fun testScreenFromRouteString_ParsesStaticAndParameterizedRoutes() {
        val staticKey = Screen.fromRouteString("downloads")
        assertEquals(Screen.Downloads, staticKey)

        val diagKey = Screen.fromRouteString("settings/diagnostics")
        assertEquals(Screen.Settings.Diagnostics, diagKey)

        val artistKey = Screen.fromRouteString("artist_detail/AC%2FDC?browseId=UC123") as? Screen.ArtistDetailKey
        assertNotNull(artistKey)
        assertEquals("AC/DC", artistKey?.artistName)
        assertEquals("UC123", artistKey?.browseId)

        val albumKey = Screen.fromRouteString("album_detail/Dark%20Side?artistName=Pink%20Floyd&browseId=MPREb1") as? Screen.AlbumDetailKey
        assertNotNull(albumKey)
        assertEquals("Dark Side", albumKey?.albumTitle)
        assertEquals("Pink Floyd", albumKey?.artistName)
        assertEquals("MPREb1", albumKey?.browseId)

        val friendKey = Screen.fromRouteString("friend_profile/alex?displayName=Alex%20M&avatarUrl=https%3A%2F%2Fimg.test%2Fa.png") as? Screen.FriendProfileKey
        assertNotNull(friendKey)
        assertEquals("alex", friendKey?.username)
        assertEquals("Alex M", friendKey?.displayName)
        assertEquals("https://img.test/a.png", friendKey?.avatarUrl)
    }

    @Test
    fun testMainActivity_UsesRememberNavBackStackAndChecksMainShellForBottomNav() {
        val mainActivityFile = File("src/main/java/com/specttre404/lastxwave/MainActivity.kt")
        assertTrue(mainActivityFile.exists())
        val content = mainActivityFile.readText()

        assertTrue(
            "MainActivity must use rememberNavBackStack",
            content.contains("rememberNavBackStack"),
        )
        assertFalse(
            "MainActivity must not use raw ArrayList saver",
            content.contains("ArrayList(it)"),
        )
        assertTrue(
            "MainActivity must check == Screen.MainShell for hasBottomNavigation",
            content.contains("backStack.lastOrNull() == Screen.MainShell"),
        )
    }

    @Test
    fun testNavGraph_RendersTypedDestinationsAndRegistersSaveableDecorator() {
        val navGraphFile = File("src/main/java/com/specttre404/lastxwave/ui/navigation/NavGraph.kt")
        assertTrue(navGraphFile.exists())
        val content = navGraphFile.readText()

        assertTrue(
            "NavGraph must register rememberSaveableStateHolderNavEntryDecorator",
            content.contains("rememberSaveableStateHolderNavEntryDecorator()"),
        )
        assertTrue(
            "NavGraph must handle Screen.FriendProfileKey",
            content.contains("Screen.FriendProfileKey"),
        )
        assertTrue(
            "NavGraph must pass browseId to ArtistDetailScreen",
            content.contains("key.browseId"),
        )
    }
}
