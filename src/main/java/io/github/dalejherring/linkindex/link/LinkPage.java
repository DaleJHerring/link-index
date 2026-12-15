package io.github.dalejherring.linkindex.link;

import java.util.List;

/** Response of GET /api/links: {"items": [Link], "total": n}. */
public record LinkPage(List<Link> items, int total) {
}
