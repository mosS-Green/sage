package com.mossgreen.sage.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaDownloaderTest {

    @Test
    fun extractYouTubeUrl_standardVideoUrl() {
        val text = "Check out this video https://www.youtube.com/watch?v=dQw4w9WgXcQ ?dl"
        val extracted = MediaDownloader.extractYouTubeUrl(text)
        assertNotNull(extracted)
        assertTrue(extracted!!.contains("youtube.com/watch?v=dQw4w9WgXcQ"))
    }

    @Test
    fun extractYouTubeUrl_shortenedUrl() {
        val text = "https://youtu.be/dQw4w9WgXcQ ?dl"
        val extracted = MediaDownloader.extractYouTubeUrl(text)
        assertNotNull(extracted)
        assertTrue(extracted!!.contains("youtu.be/dQw4w9WgXcQ"))
    }

    @Test
    fun extractYouTubeUrl_musicUrl() {
        val text = "Song: https://music.youtube.com/watch?v=dQw4w9WgXcQ ?dl"
        val extracted = MediaDownloader.extractYouTubeUrl(text)
        assertNotNull(extracted)
        assertTrue(extracted!!.contains("music.youtube.com/watch?v=dQw4w9WgXcQ"))
    }

    @Test
    fun extractYouTubeUrl_noMatch() {
        val text = "Check out https://example.com/watch?v=12345 ?dl"
        val extracted = MediaDownloader.extractYouTubeUrl(text)
        assertNull(extracted)
    }

    @Test
    fun isAudioOnlyUrl_detection() {
        assertTrue(MediaDownloader.isAudioOnlyUrl("https://music.youtube.com/watch?v=12345"))
        assertFalse(MediaDownloader.isAudioOnlyUrl("https://www.youtube.com/watch?v=12345"))
        assertFalse(MediaDownloader.isAudioOnlyUrl("https://youtu.be/12345"))
    }

    @Test
    fun extractVideoUrl_facebookUrls() {
        assertEquals(
            "https://www.facebook.com/watch?v=123456789",
            MediaDownloader.extractVideoUrl("Check this https://www.facebook.com/watch?v=123456789 ?dl")
        )
        assertEquals(
            "https://www.facebook.com/reel/987654321",
            MediaDownloader.extractVideoUrl("https://www.facebook.com/reel/987654321 ?dl")
        )
        assertEquals(
            "https://fb.watch/abcDEF123/",
            MediaDownloader.extractVideoUrl("Watch https://fb.watch/abcDEF123/ ?dl")
        )
        assertEquals(
            "https://www.facebook.com/share/v/123abc/",
            MediaDownloader.extractVideoUrl("https://www.facebook.com/share/v/123abc/ ?dl")
        )
    }

    @Test
    fun extractVideoUrl_instagramUrls() {
        assertEquals(
            "https://www.instagram.com/reel/C12345abc/",
            MediaDownloader.extractVideoUrl("Look https://www.instagram.com/reel/C12345abc/ ?dl")
        )
        assertEquals(
            "https://instagram.com/p/XYZ789/",
            MediaDownloader.extractVideoUrl("https://instagram.com/p/XYZ789/ ?dl")
        )
        assertEquals(
            "https://www.instagram.com/someuser/reel/ABC123/",
            MediaDownloader.extractVideoUrl("https://www.instagram.com/someuser/reel/ABC123/ ?dl")
        )
        assertEquals(
            "https://www.instagram.com/share/reel/BA12345/",
            MediaDownloader.extractVideoUrl("https://www.instagram.com/share/reel/BA12345/ ?dl")
        )
    }
}
