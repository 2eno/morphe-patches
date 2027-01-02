package app.twoeno.extension.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LinkSanitizerTest {
    private final LinkSanitizer sanitizer = new LinkSanitizer("utm_*");

    @Test
    void keepsUrlUnchangedWhenTheFragmentContainsAQuestionMark() {
        // A '?' inside the fragment must not be parsed as the start of a query.
        assertEquals("https://example.com/#a?utm_source=x",
                sanitizer.sanitizeUrl("https://example.com/#a?utm_source=x"));
    }

    @Test
    void removesTrackingParametersFromAQueryBeforeTheFragment() {
        assertEquals("https://example.com/#f",
                sanitizer.sanitizeUrl("https://example.com/?utm_source=a#f"));
    }

    @Test
    void removesTrackingParametersFromAQueryWithoutFragment() {
        assertEquals("https://example.com/?id=1",
                sanitizer.sanitizeUrl("https://example.com/?utm_source=x&id=1"));
    }

    @Test
    void keepsTheSentencePunctuationAfterASanitizedUrlInText() {
        LinkSanitizer spotify = new LinkSanitizer("si");
        assertEquals("Hör zu: https://open.spotify.com/playlist/xyz.",
                spotify.sanitizeText("Hör zu: https://open.spotify.com/playlist/xyz?si=abc."));
    }

    @Test
    void keepsTheClosingQuoteAfterASanitizedUrlInText() {
        LinkSanitizer spotify = new LinkSanitizer("si");
        assertEquals("Hör zu: \"https://open.spotify.com/playlist/xyz.\"",
                spotify.sanitizeText("Hör zu: \"https://open.spotify.com/playlist/xyz?si=abc.\""));
    }

    @Test
    void keepsTheSentencePunctuationWhenOtherQueryParametersRemain() {
        assertEquals("Link: https://example.com/?id=1.",
                sanitizer.sanitizeText("Link: https://example.com/?utm_source=x&id=1."));
    }
}
