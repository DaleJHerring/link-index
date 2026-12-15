package io.github.dalejherring.linkindex.web;

import java.util.UUID;

/** Short random ids with a type prefix: "l-…" for links, "c-…" for collections. */
public final class Ids {

    private Ids() {
    }

    public static String next(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
