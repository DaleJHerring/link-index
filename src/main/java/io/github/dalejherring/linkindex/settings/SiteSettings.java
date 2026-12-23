package io.github.dalejherring.linkindex.settings;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Site name, tagline, accent color, skin, tip addresses and Amazon tag. There is only ever one row (id 1). */
@Entity
@Table(name = "settings")
public class SiteSettings {

    public static final String DEFAULT_NAME = "Link Index";
    public static final String DEFAULT_TAGLINE = "Hand-picked videos, organized.";
    public static final String DEFAULT_SKIN = "broadcast";
    /** The looks app.css can draw, as a pattern for validation. */
    static final String SKINS = "broadcast|halcyon";
    static final long SINGLE_ROW = 1L;

    @Id
    private Long id = SINGLE_ROW;

    @Column(nullable = false, length = 80)
    private String siteName = DEFAULT_NAME;

    @Column(nullable = false, length = 200)
    private String tagline = DEFAULT_TAGLINE;

    /** "#rrggbb", or "" for the theme's own accent. */
    @Column(nullable = false, length = 7)
    private String accent = "";

    /** Which look the site wears. Nullable: rows saved before skins existed have none and read as the default. */
    @Column(length = 20)
    private String skin = DEFAULT_SKIN;

    /* Public receiving addresses and the Amazon Associates tag. Nullable for the same reason; null and "" both mean "not set". */
    @Column(length = 100)
    private String tipBtc;
    @Column(length = 100)
    private String tipEth;
    @Column(length = 100)
    private String tipLtc;
    @Column(length = 60)
    private String amazonTag;

    public SiteSettings() {
        // defaults above
    }

    public SiteSettings(String siteName, String tagline, String accent) {
        this.siteName = siteName;
        this.tagline = tagline;
        this.accent = accent;
    }

    @JsonIgnore
    public Long getId() { return id; }
    public String getSiteName() { return siteName; }
    public String getTagline() { return tagline; }
    public String getAccent() { return accent; }
    public String getSkin() { return skin == null ? DEFAULT_SKIN : skin; }
    public String getTipBtc() { return tipBtc == null ? "" : tipBtc; }
    public String getTipEth() { return tipEth == null ? "" : tipEth; }
    public String getTipLtc() { return tipLtc == null ? "" : tipLtc; }
    public String getAmazonTag() { return amazonTag == null ? "" : amazonTag; }

    public void setSiteName(String siteName) { this.siteName = siteName; }
    public void setTagline(String tagline) { this.tagline = tagline; }
    public void setAccent(String accent) { this.accent = accent; }
    public void setSkin(String skin) { this.skin = skin; }
    public void setTipBtc(String tipBtc) { this.tipBtc = tipBtc; }
    public void setTipEth(String tipEth) { this.tipEth = tipEth; }
    public void setTipLtc(String tipLtc) { this.tipLtc = tipLtc; }
    public void setAmazonTag(String amazonTag) { this.amazonTag = amazonTag; }
}
