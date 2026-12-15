package io.github.dalejherring.linkindex.link;

import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** Where a video is hosted. Derived from the URL on the server; clients can't set it. */
public enum Provider {
    YOUTUBE, VIMEO, OTHER;

    @JsonValue
    public String json() {
        return name().toLowerCase(Locale.ROOT);
    }
}
