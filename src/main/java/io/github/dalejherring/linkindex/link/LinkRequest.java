package io.github.dalejherring.linkindex.link;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Body of POST /api/links and PATCH /api/links/{id}.
 * Every field is optional here: null means "not sent". POST checks that url and title are present.
 * provider, videoId, clicks and createdAt are set by the server, so they aren't accepted.
 */
public record LinkRequest(
        @Size(max = 2048, message = "The address is too long.")
        String url,

        @Size(max = 200, message = "Keep the title under 200 characters.")
        String title,

        @Size(max = 120, message = "Keep the channel or author under 120 characters.")
        String author,

        @Size(max = 2000, message = "Keep the description under 2,000 characters.")
        String description,

        List<String> tags,

        @Size(max = 40)
        String collection,

        @Pattern(regexp = "(?i)approved|pending|rejected", message = "Status must be approved, pending or rejected.")
        String status,

        Boolean featured,

        @Size(max = 80, message = "Keep the series name under 80 characters.")
        String series,

        @Min(value = 0, message = "Watch order can't be negative.")
        @Max(value = 9999, message = "Watch order must be under 10,000.")
        Integer watchOrder,

        @Pattern(regexp = "|ongoing|complete|hiatus|standalone",
                message = "Series status must be ongoing, complete, hiatus or standalone.")
        String seriesStatus,

        @Size(max = 500, message = "Keep the note under 500 characters.")
        String note,

        /** The owner confirms a flagged link comes from the creator's own channel (see LinkReview). */
        Boolean confirm
) {
    public boolean confirmed() {
        return Boolean.TRUE.equals(confirm);
    }
}
