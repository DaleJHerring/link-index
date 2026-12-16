package io.github.dalejherring.linkindex.link;

import io.github.dalejherring.linkindex.collection.CollectionRepository;
import io.github.dalejherring.linkindex.video.VideoInfo;
import io.github.dalejherring.linkindex.web.ApiException;
import io.github.dalejherring.linkindex.web.Ids;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Business rules for links. Who may call what is decided in SecurityConfig; this class trusts its caller. */
@Service
@Transactional
public class LinkService {

    /** One entry of GET /api/tags. */
    public record TagCount(String tag, long count) {
    }

    /** Answer of POST /api/links/{id}/check: the link as saved, and what YouTube or Vimeo said. */
    public record CheckResult(Link link, VideoInfo found) {
    }

    private static final Comparator<Link> NEWEST = Comparator
            .comparing(Link::getCreatedAt, Comparator.reverseOrder())
            .thenComparing(Link::getClicks, Comparator.reverseOrder());
    private static final Comparator<Link> POPULAR = Comparator
            .comparing(Link::getClicks, Comparator.reverseOrder())
            .thenComparing(Link::getCreatedAt, Comparator.reverseOrder());

    private final LinkRepository links;
    private final CollectionRepository collections;
    private final LinkReview review;
    private final Clock clock;

    public LinkService(LinkRepository links, CollectionRepository collections, LinkReview review, Clock clock) {
        this.links = links;
        this.collections = collections;
        this.review = review;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public LinkPage list(String q, String tag, String collection, String status, String sort) {
        LinkStatus wanted = status == null || status.isBlank() ? LinkStatus.APPROVED : LinkStatus.parse(status);
        if (wanted == null) throw ApiException.badRequest("Status must be approved, pending or rejected.");
        Comparator<Link> order = switch (sort == null || sort.isBlank() ? "new" : sort.trim().toLowerCase(Locale.ROOT)) {
            case "new" -> NEWEST;
            case "popular" -> POPULAR;
            default -> throw ApiException.badRequest("Sort must be new or popular.");
        };

        Stream<Link> found = links.findByStatus(wanted).stream();
        if (q != null && !q.isBlank()) {
            String needle = q.trim().toLowerCase(Locale.ROOT);
            found = found.filter(l -> searchText(l).contains(needle));
        }
        if (tag != null && !tag.isBlank()) {
            String t = tag.trim().toLowerCase(Locale.ROOT).replaceFirst("^#+", "");
            found = found.filter(l -> l.getTags().contains(t));
        }
        if (collection != null && !collection.isBlank()) {
            found = found.filter(l -> l.getCollection().equals(collection.trim()));
        }
        List<Link> items = found.sorted(order).toList();
        LinkReview.Context context = review.context(links.findByStatus(LinkStatus.APPROVED));
        items.forEach(l -> l.setFlags(review.flags(l, context)));
        return new LinkPage(items, items.size());
    }

    public Link create(LinkRequest req, boolean owner) {
        return create(req, owner, Optional.empty());
    }

    /**
     * Adds a link. The owner's links go live straight away, unless the title looks like a
     * compilation, reaction or re-upload: then the owner has to confirm. A visitor's link is always
     * a pending suggestion that isn't featured, whatever the request says.
     * <p>
     * found is what YouTube or Vimeo said about the video (see OEmbedClient). It fills a missing
     * title, and it sets the channel: always for visitors, so a suggestion can't claim to come from
     * a channel it doesn't, and for the owner when the form left it blank. When the saved channel is
     * the one the lookup gave, the channel counts as checked.
     */
    public Link create(LinkRequest req, boolean owner, Optional<VideoInfo> found) {
        VideoUrl video = VideoUrl.parse(req.url());
        String title = req.title() != null && !req.title().isBlank()
                ? req.title().trim()
                : found.map(VideoInfo::title).orElse("");
        if (title.isEmpty()) throw ApiException.badRequest("Give the video a title.");
        requireNew(video, null);

        LinkStatus status = LinkStatus.PENDING;
        if (owner) status = req.status() == null ? LinkStatus.APPROVED : LinkStatus.parse(req.status());

        Link l = new Link(Ids.next("l"), video, title, status, Instant.now(clock));
        apply(l, req);
        found.filter(info -> !info.author().isBlank())
                .filter(info -> !owner || l.getAuthor().isBlank())
                .ifPresent(info -> l.setAuthor(info.author()));
        found.filter(info -> sameChannel(info.author(), l.getAuthor()))
                .ifPresent(info -> l.setChannelCheckedAt(Instant.now(clock)));
        if (!owner) l.setFeatured(false);
        if (l.getStatus() == LinkStatus.APPROVED) requireConfirmedIfFlagged(l, req, true);
        return withFlags(links.save(l));
    }

    /**
     * Owner-only: changes the fields that were sent and leaves the rest alone. Approving a flagged
     * link (see LinkReview) needs "confirm": true.
     */
    public Link update(String id, LinkRequest req) {
        Link l = find(id);
        LinkStatus before = l.getStatus();
        String videoBefore = l.getVideoKey();
        String channelBefore = l.getAuthor();
        if (req.url() != null) {
            VideoUrl video = VideoUrl.parse(req.url());
            requireNew(video, l.getId());
            l.setVideo(video);
        }
        if (req.title() != null) {
            if (req.title().isBlank()) throw ApiException.badRequest("Give the video a title.");
            l.setTitle(req.title().trim());
        }
        if (req.status() != null) l.setStatus(LinkStatus.parse(req.status()));
        apply(l, req);
        // a different video or a channel typed by hand hasn't been checked
        if (!l.getVideoKey().equals(videoBefore) || !sameChannel(l.getAuthor(), channelBefore)) {
            l.setChannelCheckedAt(null);
        }
        if (l.getStatus() == LinkStatus.APPROVED && before != LinkStatus.APPROVED) {
            requireConfirmedIfFlagged(l, req, false);
        }
        return withFlags(l);
    }

    /** Owner-only: one link, with its flags. */
    @Transactional(readOnly = true)
    public Link get(String id) {
        return withFlags(find(id));
    }

    /**
     * Owner-only: sets the link's channel to the one YouTube or Vimeo gave for its video (found) and
     * marks it checked. The title stays as curated; the answer carries the site's own title to compare.
     */
    public CheckResult check(String id, Optional<VideoInfo> found) {
        Link l = find(id);
        if (l.getProvider() == Provider.OTHER) {
            throw ApiException.badRequest("Only YouTube and Vimeo videos can be checked here. Open the link and check who posted it.");
        }
        VideoInfo info = found.filter(i -> !i.author().isBlank())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_GATEWAY, "lookup_failed",
                        (l.getProvider() == Provider.VIMEO ? "Vimeo" : "YouTube")
                                + " didn't answer, so the channel can't be checked from here. Open the video and check who uploaded it."));
        String channel = info.author().trim();
        l.setAuthor(channel.length() > 120 ? channel.substring(0, 120) : channel);
        l.setChannelCheckedAt(Instant.now(clock));
        return new CheckResult(withFlags(l), info);
    }

    public void delete(String id) {
        links.delete(find(id));
    }

    /** Counts a visit. Only approved links count; anything else answers 404. */
    public long click(String id) {
        if (links.incrementClicks(id, LinkStatus.APPROVED) == 0) {
            throw ApiException.notFound("That link no longer exists.");
        }
        return find(id).getClicks();
    }

    /** Tags in use on approved links, most used first. */
    @Transactional(readOnly = true)
    public List<TagCount> tags() {
        Map<String, Long> counts = new TreeMap<>();
        for (Link l : links.findByStatus(LinkStatus.APPROVED)) {
            for (String t : l.getTags()) counts.merge(t, 1L, Long::sum);
        }
        return counts.entrySet().stream()
                .map(e -> new TagCount(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(TagCount::count).reversed().thenComparing(TagCount::tag))
                .toList();
    }

    /**
     * Stops a flagged link from going live until the owner confirms it.
     * contentOnly: check only the title and description (used when the owner adds a link directly).
     */
    private void requireConfirmedIfFlagged(Link l, LinkRequest req, boolean contentOnly) {
        if (req.confirmed()) return;
        List<ReviewFlag> blocking = review.flags(l, contextExcept(l.getId()), true).stream()
                .filter(f -> !contentOnly || f.aboutContent())
                .toList();
        if (blocking.isEmpty()) return;
        String reasons = blocking.stream().map(ReviewFlag::label).collect(Collectors.joining(". "));
        throw ApiException.needsConfirmation(
                reasons + ". Approve it only if it comes from the creator's or rights holder's own channel.");
    }

    /** Built from approved links other than this one; a link can't vouch for its own channel. */
    private LinkReview.Context contextExcept(String id) {
        return review.context(links.findByStatus(LinkStatus.APPROVED).stream()
                .filter(other -> !other.getId().equals(id))
                .toList());
    }

    private Link withFlags(Link l) {
        l.setFlags(review.flags(l, review.context(links.findByStatus(LinkStatus.APPROVED))));
        return l;
    }

    /** The optional fields shared by create and update. */
    private void apply(Link l, LinkRequest req) {
        if (req.author() != null) l.setAuthor(req.author().trim());
        if (req.description() != null) l.setDescription(req.description().trim());
        if (req.tags() != null) l.setTags(Tags.normalize(req.tags()));
        if (req.collection() != null) {
            String c = req.collection().trim();
            if (!c.isEmpty() && !collections.existsById(c)) {
                throw ApiException.badRequest("That collection no longer exists.");
            }
            l.setCollection(c);
        }
        if (req.featured() != null) l.setFeatured(req.featured());
        if (req.series() != null) l.setSeries(req.series().trim());
        if (req.watchOrder() != null) l.setWatchOrder(req.watchOrder());
        if (req.seriesStatus() != null) l.setSeriesStatus(req.seriesStatus());
        if (req.note() != null) l.setNote(req.note().trim());
    }

    private Link find(String id) {
        return links.findById(id).orElseThrow(() -> ApiException.notFound("That link no longer exists."));
    }

    private void requireNew(VideoUrl video, String exceptId) {
        links.findByVideoKey(video.key())
                .filter(other -> !other.getId().equals(exceptId))
                .ifPresent(other -> {
                    throw ApiException.conflict(other.getStatus() == LinkStatus.PENDING
                            ? "This video is already waiting for approval."
                            : "This video is already on the index as “" + other.getTitle() + "”.");
                });
    }

    private static boolean sameChannel(String a, String b) {
        return a != null && b != null && !a.isBlank() && a.trim().equalsIgnoreCase(b.trim());
    }

    private static String searchText(Link l) {
        return String.join(" ", l.getTitle(), l.getAuthor(), l.getDescription(), l.getSeries(), l.getNote(),
                String.join(" ", l.getTags())).toLowerCase(Locale.ROOT);
    }
}
