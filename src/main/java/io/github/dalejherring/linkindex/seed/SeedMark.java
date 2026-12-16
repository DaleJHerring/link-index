package io.github.dalejherring.linkindex.seed;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Remembers that a batch of seeded links was loaded, so a link the owner deletes doesn't come back. */
@Entity
@Table(name = "seed_marks")
public class SeedMark {

    @Id
    @Column(length = 80)
    private String batch;

    @Column(nullable = false)
    private Instant loadedAt;

    protected SeedMark() {
        // for JPA
    }

    public SeedMark(String batch, Instant loadedAt) {
        this.batch = batch;
        this.loadedAt = loadedAt;
    }

    public String getBatch() { return batch; }
    public Instant getLoadedAt() { return loadedAt; }
}
