package io.github.dalejherring.linkindex.collection;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** Body of POST and PATCH /api/collections. null means "not sent"; POST needs a name. */
public record CollectionRequest(
        @Size(max = 80, message = "Keep the collection name under 80 characters.")
        String name,

        @Size(max = 500, message = "Keep the description under 500 characters.")
        String description,

        @Min(value = -9999, message = "Order is out of range.")
        @Max(value = 9999, message = "Order is out of range.")
        Integer order
) {
}
