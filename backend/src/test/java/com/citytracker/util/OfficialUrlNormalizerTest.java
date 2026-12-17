package com.citytracker.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OfficialUrlNormalizerTest {

    @Test
    void lowercasesSchemeAndHostnameAndRemovesOnlyDefaultPort() {
        assertEquals(
                "http://example.com/Path/Agenda.pdf",
                OfficialUrlNormalizer.normalize(" HTTP://Example.COM:80/Path/Agenda.pdf ")
        );
        assertEquals(
                "https://example.com:8443/Agenda.pdf",
                OfficialUrlNormalizer.normalize("https://EXAMPLE.com:8443/Agenda.pdf")
        );
    }

    @Test
    void preservesPathCaseEncodingQueryOrderRepeatsAndFragment() {
        assertEquals(
                "https://example.com/A%2fb?x=1&x=2#Page3",
                OfficialUrlNormalizer.normalize(
                        "https://EXAMPLE.com/A%2fb?x=1&x=2#Page3")
        );
    }

    @Test
    void rejectsRelativeUrlsAndUserInfo() {
        assertThrows(IllegalArgumentException.class,
                () -> OfficialUrlNormalizer.normalize("example.com/file.pdf"));
        assertThrows(IllegalArgumentException.class,
                () -> OfficialUrlNormalizer.normalize("https://user@example.com/file.pdf"));
    }
}
