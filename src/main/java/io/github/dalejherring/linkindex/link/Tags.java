package io.github.dalejherring.linkindex.link;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Tag rules shared by every write: lower case, no leading #, single spaces, 40 characters, 15 tags. */
public final class Tags {

    public static final int MAX_TAGS = 15;
    public static final int MAX_LENGTH = 40;

    private Tags() {
    }

    public static List<String> normalize(List<String> raw) {
        List<String> out = new ArrayList<>();
        if (raw == null) return out;
        for (String t : raw) {
            if (t == null) continue;
            for (String part : t.split(",")) {
                String v = part.trim().toLowerCase(Locale.ROOT).replaceFirst("^#+", "").replaceAll("\\s+", " ");
                if (v.length() > MAX_LENGTH) v = v.substring(0, MAX_LENGTH).trim();
                if (!v.isEmpty() && !out.contains(v)) out.add(v);
                if (out.size() == MAX_TAGS) return out;
            }
        }
        return out;
    }
}
