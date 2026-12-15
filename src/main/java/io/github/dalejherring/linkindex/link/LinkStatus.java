package io.github.dalejherring.linkindex.link;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** Review state of a link. Visitors' suggestions start as PENDING; only APPROVED links are public. */
public enum LinkStatus {
    APPROVED, PENDING, REJECTED;

    @JsonValue
    public String json() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Parses "approved", "pending" or "rejected" (any case); returns null for anything else. */
    @JsonCreator
    public static LinkStatus parse(String value) {
        if (value == null) return null;
        for (LinkStatus s : values()) {
            if (s.name().equalsIgnoreCase(value.trim())) return s;
        }
        return null;
    }
}
