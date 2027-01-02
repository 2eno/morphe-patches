package app.twoeno.extension.spotify;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Tests the pure ad-detection logic of {@link MuteAudioAdsPatch#isAd}.
 */
class MuteAudioAdsPatchIsAdTest {
    @Test
    void doesNotTreatRealTracksAsAds() {
        assertFalse(MuteAudioAdsPatch.isAd(
                "spotify:track:3nJnY162uHp0OnK8TQ2fdM", "Blinding Lights", "The Weeknd", 253000));
        assertFalse(MuteAudioAdsPatch.isAd(
                "spotify:track:6habFhsOp2NvshS2dBAK98", "Adagio in G minor", "Albinoni", 300000));
        assertFalse(MuteAudioAdsPatch.isAd(
                "spotify:album:0jX9tADPydBm1z9CA16UGP", "Random Access Memories", "Daft Punk", 372000));
    }

    @Test
    void detectsAdsByEveryIdMarker() {
        String[] ids = {
                "spotify:ad:6a0b1c2d", // "spotify:ad"
                "spotifyad:abc123", // "spotifyad:"
                "brand:ad:xyz", // ":ad:"
                "https://cdn.example.com/creative/ad/123.mp3", // "/ad/"
                "promo-audio-ad-2026", // "audio-ad"
                "promo-video-ad-2026", // "video-ad"
        };
        for (String id : ids) {
            assertTrue(MuteAudioAdsPatch.isAd(id, "Some Track", "Some Artist", 30000),
                    "expected an ad marker to be detected in " + id);
        }
    }

    @Test
    void detectsIdMarkersCaseInsensitively() {
        assertTrue(MuteAudioAdsPatch.isAd("SPOTIFY:AD:XYZ", null, null, 0));
        assertTrue(MuteAudioAdsPatch.isAd("BrAnD:Ad:xyz", null, null, 0));
    }

    @Test
    void detectsAnAdTitleEvenWithoutAnId() {
        assertTrue(MuteAudioAdsPatch.isAd(null, "Werbung", null, 0));
    }

    @Test
    void detectsAdsByEveryLocalizedAdTitle() {
        String[] titles = {"Advertisement", "Werbung", "Publicité", "Anuncio", "Advertentie", "Reklama"};
        for (String title : titles) {
            assertTrue(MuteAudioAdsPatch.isAd(
                    "spotify:track:000000000000000000000000", title, "Some Artist", 30000),
                    "expected the localized ad title to be detected: " + title);
        }
    }

    @Test
    void detectsAdTitlesIgnoringSurroundingWhitespaceAndCase() {
        assertTrue(MuteAudioAdsPatch.isAd(
                "spotify:track:000000000000000000000000", "  Advertisement  ", "Some Artist", 30000));
        assertTrue(MuteAudioAdsPatch.isAd(
                "spotify:track:000000000000000000000000", "werbung", "Some Artist", 30000));
    }

    @Test
    void doesNotMatchAdTitlesPartially() {
        assertFalse(MuteAudioAdsPatch.isAd(
                "spotify:track:000000000000000000000000", "Advertorials", "Some Artist", 200000));
        assertFalse(MuteAudioAdsPatch.isAd(
                "spotify:track:000000000000000000000000", "Publicité en France", "Some Artist", 200000));
    }

    @Test
    void treatsShortItemsBySpotifyWithoutATitleAsAds() {
        assertTrue(MuteAudioAdsPatch.isAd(
                "spotify:episode:000000000000000000000000", "", "Spotify", 30000));
        assertTrue(MuteAudioAdsPatch.isAd(
                "spotify:episode:000000000000000000000000", null, "Spotify", 30000));
        assertTrue(MuteAudioAdsPatch.isAd(
                "spotify:episode:000000000000000000000000", "   ", "Spotify", 30000));
        assertTrue(MuteAudioAdsPatch.isAd(
                "spotify:episode:000000000000000000000000", "Spotify", "Spotify", 30000));
    }

    @Test
    void spotifyArtistMatchingIsCaseInsensitiveAndTrimmed() {
        assertTrue(MuteAudioAdsPatch.isAd(
                "spotify:episode:000000000000000000000000", "", "spotify", 10000));
        assertTrue(MuteAudioAdsPatch.isAd(
                "spotify:episode:000000000000000000000000", "", "  SPOTIFY  ", 10000));
    }

    @Test
    void respectsTheShortItemDurationBounds() {
        assertFalse(MuteAudioAdsPatch.isAd(
                "spotify:episode:000000000000000000000000", "", "Spotify", 999));
        assertTrue(MuteAudioAdsPatch.isAd(
                "spotify:episode:000000000000000000000000", "", "Spotify", 1000));
        assertTrue(MuteAudioAdsPatch.isAd(
                "spotify:episode:000000000000000000000000", "", "Spotify", 45000));
        assertFalse(MuteAudioAdsPatch.isAd(
                "spotify:episode:000000000000000000000000", "", "Spotify", 45001));
    }

    @Test
    void doesNotTreatShortItemsWithoutATitleByOtherArtistsAsAds() {
        assertFalse(MuteAudioAdsPatch.isAd(
                "spotify:episode:000000000000000000000000", "", "Some Artist", 30000));
        assertFalse(MuteAudioAdsPatch.isAd(
                "spotify:episode:000000000000000000000000", "", null, 30000));
    }

    @Test
    void doesNotTreatRealTracksBySpotifyAsArtistAsAds() {
        assertFalse(MuteAudioAdsPatch.isAd(
                "spotify:track:000000000000000000000000", "Songs for Spotify", "Spotify", 240000));
    }

    @Test
    void handlesNullMetadata() {
        assertFalse(MuteAudioAdsPatch.isAd(null, null, null, 0));
    }
}
