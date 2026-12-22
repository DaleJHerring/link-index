package io.github.dalejherring.linkindex.link;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Reasons a link may not come from the creator's or rights holder's own channel.
 * The owner sees them in the review queue and has to confirm before approving a flagged link.
 */
public enum ReviewFlag {
    COMPILATION("compilation", "Looks like a compilation", true),
    REACTION("reaction", "Looks like a reaction or commentary video", true),
    REUPLOAD("reupload", "Looks like a re-upload", true),
    NO_CHANNEL("no-channel", "No channel given: check who uploaded it", false),
    NEW_CHANNEL("new-channel", "Channel isn't on the index yet: check it's the creator's own", false),
    SERIES_CHANNEL("series-channel", "Other parts of this series come from a different channel", false),
    UNCHECKED("unchecked", "Channel not confirmed with YouTube or Vimeo yet: use Check channel", false);

    private final String code;
    private final String label;
    private final boolean aboutContent;

    ReviewFlag(String code, String label, boolean aboutContent) {
        this.code = code;
        this.label = label;
        this.aboutContent = aboutContent;
    }

    @JsonValue
    public String code() {
        return code;
    }

    public String label() {
        return label;
    }

    /** True for flags read from the title and description; false for flags about the channel. */
    public boolean aboutContent() {
        return aboutContent;
    }
}
