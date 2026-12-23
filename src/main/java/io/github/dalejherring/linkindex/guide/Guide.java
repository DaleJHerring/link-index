package io.github.dalejherring.linkindex.guide;

import java.util.List;

/**
 * One series guide. The facts come from guides/guides.json and the writing from guides/{slug}.html.
 *
 * @param series  the series name exactly as links carry it, so the guide can list the index's own videos
 * @param checked when the facts were last checked, as shown on the page
 */
record Guide(String slug, String series, String title, String summary, String creator, String years, String status,
             String size, String checked, List<Product> products) {

    /** A book or film on Amazon.com, by its product number (ASIN; for books, the ISBN-10). */
    record Product(String asin, String title, String why) {
    }
}
