package io.github.dalejherring.linkindex.link;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A parsed video address: the canonical URL, its provider, the provider's video id,
 * and a key used to spot the same video added twice.
 * Mirrors parseVideo() in the front-end so both sides agree on what a valid link is.
 */
public record VideoUrl(String url, Provider provider, String videoId) {

    private static final List<String> YOUTUBE_HOSTS =
            List.of("youtube.com", "m.youtube.com", "music.youtube.com", "youtube-nocookie.com");
    private static final Pattern YOUTUBE_ID = Pattern.compile("^[A-Za-z0-9_-]{11}$");
    private static final Pattern YOUTUBE_PATH = Pattern.compile("^/(?:shorts|embed|live|v)/([^/?#]+)");
    private static final Pattern VIMEO_ID = Pattern.compile("(?:^|/)(\\d{5,12})(?=/|$)");

    /** Thrown when an address can't be used; the message is shown to the person who typed it. */
    public static class InvalidVideoUrlException extends IllegalArgumentException {
        public InvalidVideoUrlException(String message) {
            super(message);
        }
    }

    public static VideoUrl parse(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.isEmpty()) throw new InvalidVideoUrlException("Paste the address of a video.");
        if (!s.regionMatches(true, 0, "https://", 0, 8)) {
            throw new InvalidVideoUrlException("Use a full address that starts with https://");
        }
        URI uri;
        try {
            uri = new URI(s);
        } catch (URISyntaxException e) {
            throw new InvalidVideoUrlException("That address is not valid. Copy it again from the video page.");
        }
        if (uri.getHost() == null) {
            throw new InvalidVideoUrlException("That address is not valid. Copy it again from the video page.");
        }
        String host = uri.getHost().toLowerCase(Locale.ROOT).replaceFirst("^www\\.", "");
        String path = uri.getRawPath() == null ? "" : uri.getRawPath();

        if (host.equals("youtu.be")) {
            String id = path.length() > 1 ? path.substring(1).split("/")[0] : "";
            if (YOUTUBE_ID.matcher(id).matches()) return youtube(id);
            throw new InvalidVideoUrlException("This YouTube address has no video id in it.");
        }
        if (YOUTUBE_HOSTS.contains(host)) {
            String id = "";
            if (path.equals("/watch")) {
                id = queryParam(uri.getRawQuery(), "v");
            } else {
                Matcher m = YOUTUBE_PATH.matcher(path);
                if (m.find()) id = m.group(1);
            }
            if (YOUTUBE_ID.matcher(id).matches()) return youtube(id);
            throw new InvalidVideoUrlException(
                    "This YouTube address has no video id in it. Copy the address from the video itself.");
        }
        if (host.equals("vimeo.com") || host.equals("player.vimeo.com")) {
            Matcher m = VIMEO_ID.matcher(path);
            if (m.find()) return new VideoUrl(s, Provider.VIMEO, m.group(1));
        }
        return new VideoUrl(s, Provider.OTHER, "");
    }

    /** Same video, same key: "youtube:abc", "vimeo:123", or the lower-cased host + path + query. */
    public String key() {
        if (provider != Provider.OTHER && !videoId.isEmpty()) {
            return provider.json() + ":" + videoId;
        }
        URI uri = URI.create(url);
        String host = uri.getHost().toLowerCase(Locale.ROOT).replaceFirst("^www\\.", "");
        String path = uri.getRawPath() == null ? "" : uri.getRawPath().replaceFirst("/$", "");
        String query = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();
        return (host + path + query).toLowerCase(Locale.ROOT);
    }

    private static VideoUrl youtube(String id) {
        return new VideoUrl("https://www.youtube.com/watch?v=" + id, Provider.YOUTUBE, id);
    }

    private static String queryParam(String rawQuery, String name) {
        if (rawQuery == null) return "";
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && pair.substring(0, eq).equals(name)) return pair.substring(eq + 1);
        }
        return "";
    }
}
