package com.mossgreen.sage.manager

import org.junit.Assert.assertEquals
import org.junit.Test

class NowPlayingManagerTest {

    @Test
    fun formatOutput_playingWithCustomNameAndArtist() {
        val track = NowPlayingTrackInfo("Blinding Lights", "The Weeknd", isPlaying = true)
        val output = NowPlayingManager.formatOutput("Leaf", "listening", track)
        assertEquals("Leaf is listening to\n> *Blinding Lights* by _The Weeknd_", output)
    }

    @Test
    fun formatOutput_pausedWithDefaultI() {
        val track = NowPlayingTrackInfo("Bohemian Rhapsody", "Queen", isPlaying = false)
        val output = NowPlayingManager.formatOutput("", "", track)
        assertEquals("I was listening to\n> *Bohemian Rhapsody* by _Queen_", output)
    }

    @Test
    fun formatOutput_playingWithIAndCustomVerb() {
        val track = NowPlayingTrackInfo("Track", "Artist", isPlaying = true)
        val output = NowPlayingManager.formatOutput("I", "vibing", track)
        assertEquals("I am vibing to\n> *Track* by _Artist_", output)
    }

    @Test
    fun formatOutput_withoutArtist() {
        val track = NowPlayingTrackInfo("Podcast Episode 1", "", isPlaying = true)
        val output = NowPlayingManager.formatOutput("Leaf", "listening", track)
        assertEquals("Leaf is listening to\n> *Podcast Episode 1*", output)
    }
}
