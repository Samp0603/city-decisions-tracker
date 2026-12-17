package com.citytracker.util;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** Implements the approved conservative URL matching rules. */
public final class OfficialUrlNormalizer {

    private OfficialUrlNormalizer() {
    }

    public static String normalize(String value) {
        if (value == null) {
            throw new IllegalArgumentException("URL is required.");
        }

        String original = value.strip();
        if (original.isEmpty()) {
            throw new IllegalArgumentException("URL is required.");
        }

        try {
            URI uri = new URI(original);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (!uri.isAbsolute()
                    || scheme == null
                    || !(scheme.equalsIgnoreCase("http")
                    || scheme.equalsIgnoreCase("https"))
                    || host == null
                    || uri.getRawUserInfo() != null
                    || uri.getPort() < -1
                    || uri.getPort() == 0
                    || uri.getPort() > 65535) {
                throw new IllegalArgumentException(
                        "URL must be absolute HTTP or HTTPS without user-info."
                );
            }

            scheme = scheme.toLowerCase(Locale.ROOT);
            int zoneIdentifier = host.indexOf("%25");
            host = zoneIdentifier < 0
                    ? host.toLowerCase(Locale.ROOT)
                    : host.substring(0, zoneIdentifier).toLowerCase(Locale.ROOT)
                    + host.substring(zoneIdentifier);
            int port = uri.getPort();
            if ((scheme.equals("http") && port == 80)
                    || (scheme.equals("https") && port == 443)) {
                port = -1;
            }

            StringBuilder normalized = new StringBuilder()
                    .append(scheme)
                    .append("://")
                    .append(host);
            if (port != -1) {
                normalized.append(':').append(port);
            }
            if (uri.getRawPath() != null) {
                normalized.append(uri.getRawPath());
            }
            if (uri.getRawQuery() != null) {
                normalized.append('?').append(uri.getRawQuery());
            }
            if (uri.getRawFragment() != null) {
                normalized.append('#').append(uri.getRawFragment());
            }
            return normalized.toString();
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("Invalid URL.", exception);
        }
    }
}
