package io.github.dalejherring.linkindex.link;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** One video link on the index, with the curation fields that make each page original content. */
@Entity
@Table(name = "links", indexes = @Index(name = "ix_links_status", columnList = "status"))
public class Link {

    @Id
    @Column(length = 40)
    private String id;

    @Column(nullable = false, length = 2048)
    private String url;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Provider provider;

    @Column(nullable = false, length = 40)
    private String videoId = "";

    /** Duplicate guard: "youtube:VIDEO_ID", "vimeo:ID" or the normalized address. */
    @Column(nullable = false, unique = true, length = 2100)
    private String videoKey;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 120)
    private String author = "";

    @Column(nullable = false, length = 2000)
    private String description = "";

    @Convert(converter = TagListConverter.class)
    @Column(nullable = false, length = 1000)
    private List<String> tags = new ArrayList<>();

    /** Id of the collection this link sits in, or "" for none. */
    @Column(name = "collection_id", nullable = false, length = 40)
    private String collection = "";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private LinkStatus status;

    private boolean featured;

    private long clicks;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false, length = 80)
    private String series = "";

    /** Part number within the series; 0 means no order. */
    private int watchOrder;

    /** ongoing, complete, hiatus, standalone, or "" when not set. */
    @Column(nullable = false, length = 12)
    private String seriesStatus = "";

    @Column(nullable = false, length = 500)
    private String note = "";

    /** When YouTube or Vimeo last confirmed the channel in author; null until then (see LinkService.check). */
    private Instant channelCheckedAt;

    /** Review flags worked out when the link is read (see LinkReview); never stored. */
    @Transient
    private Set<ReviewFlag> flags = EnumSet.noneOf(ReviewFlag.class);

    protected Link() {
        // for JPA
    }

    public Link(String id, VideoUrl video, String title, LinkStatus status, Instant createdAt) {
        this.id = id;
        setVideo(video);
        this.title = title;
        this.status = status;
        this.createdAt = createdAt;
    }

    public final void setVideo(VideoUrl video) {
        this.url = video.url();
        this.provider = video.provider();
        this.videoId = video.videoId();
        this.videoKey = video.key();
    }

    public String getId() { return id; }
    public String getUrl() { return url; }
    public Provider getProvider() { return provider; }
    public String getVideoId() { return videoId; }
    @JsonIgnore
    public String getVideoKey() { return videoKey; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getDescription() { return description; }
    public List<String> getTags() { return tags; }
    public String getCollection() { return collection; }
    public LinkStatus getStatus() { return status; }
    public boolean isFeatured() { return featured; }
    public long getClicks() { return clicks; }
    public Instant getCreatedAt() { return createdAt; }
    public String getSeries() { return series; }
    public int getWatchOrder() { return watchOrder; }
    public String getSeriesStatus() { return seriesStatus; }
    public String getNote() { return note; }
    public Instant getChannelCheckedAt() { return channelCheckedAt; }
    public Set<ReviewFlag> getFlags() { return flags; }

    public void setFlags(Set<ReviewFlag> flags) { this.flags = flags.isEmpty() ? EnumSet.noneOf(ReviewFlag.class) : EnumSet.copyOf(flags); }

    public void setTitle(String title) { this.title = title; }
    public void setAuthor(String author) { this.author = author; }
    public void setDescription(String description) { this.description = description; }
    public void setTags(List<String> tags) { this.tags = new ArrayList<>(tags); }
    public void setCollection(String collection) { this.collection = collection; }
    public void setStatus(LinkStatus status) { this.status = status; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public void setClicks(long clicks) { this.clicks = clicks; }
    public void setSeries(String series) { this.series = series; }
    public void setWatchOrder(int watchOrder) { this.watchOrder = watchOrder; }
    public void setSeriesStatus(String seriesStatus) { this.seriesStatus = seriesStatus; }
    public void setNote(String note) { this.note = note; }
    public void setChannelCheckedAt(Instant channelCheckedAt) { this.channelCheckedAt = channelCheckedAt; }
}
