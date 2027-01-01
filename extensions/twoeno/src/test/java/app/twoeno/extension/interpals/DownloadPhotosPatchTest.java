package app.twoeno.extension.interpals;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/**
 * Tests the file-name sanitization of the photo download.
 * <p>
 * {@link DownloadPhotosPatch#sanitizeFileNameBase(String)} must never produce
 * characters that could create sub-paths or invalid {@code DISPLAY_NAME}
 * values, e.g. from a decoded {@code %2F} in the photo URL.
 */
@RunWith(RobolectricTestRunner.class)
public class DownloadPhotosPatchTest {
    @Test
    public void stripsSlashesFromDecodedSegments() {
        // Uri.getLastPathSegment() decodes photo%2F.jpg to "photo/.jpg".
        assertEquals("photo", DownloadPhotosPatch.sanitizeFileNameBase("photo/.jpg"));
        assertEquals("abc", DownloadPhotosPatch.sanitizeFileNameBase("a/b/c"));
    }

    @Test
    public void fallsBackToPhotoForMissingOrEmptySegments() {
        assertEquals("photo", DownloadPhotosPatch.sanitizeFileNameBase(null));
        assertEquals("photo", DownloadPhotosPatch.sanitizeFileNameBase(""));
        assertEquals("photo", DownloadPhotosPatch.sanitizeFileNameBase("///"));
        assertEquals("photo", DownloadPhotosPatch.sanitizeFileNameBase(".."));
    }

    @Test
    public void keepsSegmentsWithoutExtension() {
        assertEquals("sunset", DownloadPhotosPatch.sanitizeFileNameBase("sunset"));
    }

    @Test
    public void dropsTheExtensionOfTheSegment() {
        assertEquals("photo", DownloadPhotosPatch.sanitizeFileNameBase("photo.jpg"));
        assertEquals("archive.tar", DownloadPhotosPatch.sanitizeFileNameBase("archive.tar.gz"));
    }

    @Test
    public void capsOverlongSegments() {
        String segment = "a".repeat(300) + ".jpg";
        String base = DownloadPhotosPatch.sanitizeFileNameBase(segment);
        assertEquals(64, base.length());
    }

    @Test
    public void keepsOnlyWhitelistedCharacters() {
        assertEquals("ab-c", DownloadPhotosPatch.sanitizeFileNameBase("a b-c.9z"));
        assertEquals("ab", DownloadPhotosPatch.sanitizeFileNameBase("a\u0001b"));
        assertEquals("ab", DownloadPhotosPatch.sanitizeFileNameBase("a\u00e9b"));
    }
}
