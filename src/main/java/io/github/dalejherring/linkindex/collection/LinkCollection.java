package io.github.dalejherring.linkindex.collection;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A shelf that groups links, e.g. "Broadcast intrusions". JSON: {id, name, description, order}. */
@Entity
@Table(name = "collections")
public class LinkCollection {

    @Id
    @Column(length = 40)
    private String id;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 500)
    private String description = "";

    /** "order" is an SQL keyword, so the column is sort_order. */
    @Column(name = "sort_order", nullable = false)
    private int order;

    protected LinkCollection() {
        // for JPA
    }

    public LinkCollection(String id, String name, String description, int order) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.order = order;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }

    @JsonProperty("order")
    public int getOrder() { return order; }

    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setOrder(int order) { this.order = order; }
}
