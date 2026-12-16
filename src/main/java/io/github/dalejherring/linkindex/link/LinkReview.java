package io.github.dalejherring.linkindex.link;

import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Spots links that probably aren't from the creator's own channel: compilations, reaction and
 * commentary videos, re-uploads, channels the index hasn't approved before, a channel that differs
 * from the rest of its series, and suggestions whose channel YouTube or Vimeo hasn't confirmed.
 * The content and channel rules also run in the browser (reviewFlags in app.js) for the claude.ai prototype.
 */
@Component
public class LinkReview {

    /**
     * What the approved links vouch for: the channels the owner has already vetted, and for each
     * series (keyed by its lower-cased name) the channels its approved parts come from.
     */
    public record Context(Set<String> channels, Map<String, Set<String>> seriesChannels) {
    }

    private static final Pattern COMPILATION = Pattern.compile(
            "\\b(compilations?|supercut|marathon|full series|complete series|full playlist"
                    + "|all (?:the )?(?:episodes|parts|tapes|videos)|every (?:episode|tape|part)"
                    + "|in order|top \\d+|\\d+ (?:scariest|creepiest|best|most))\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern REACTION = Pattern.compile(
            "\\b(reacts?|reacting|reactions?|first time watching|explained|explaining|analysis"
                    + "|theory|theories|breakdown|review(?:s|ing)?|commentary)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern REUPLOAD = Pattern.compile(
            "\\b(re-?uploade?d?|reup|mirror(?:ed)?|not mine|i (?:do not|don'?t) own"
                    + "|no copyright infringement|all rights (?:go|belong) to|credits? (?:to|goes to)"
                    + "|fan[- ]?(?:edit|made|upload)|slowed|reversed)\\b",
            Pattern.CASE_INSENSITIVE);

    /** Builds the context from the approved links. */
    public Context context(List<Link> approved) {
        Set<String> channels = new HashSet<>();
        Map<String, Set<String>> series = new HashMap<>();
        for (Link a : approved) {
            if (blank(a.getAuthor())) continue;
            String channel = key(a.getAuthor());
            channels.add(channel);
            if (!blank(a.getSeries())) series.computeIfAbsent(key(a.getSeries()), k -> new HashSet<>()).add(channel);
        }
        return new Context(channels, series);
    }

    /** Flags for the link as it stands: UNCHECKED applies only while it waits for review. */
    public Set<ReviewFlag> flags(Link l, Context context) {
        return flags(l, context, l.getStatus() != LinkStatus.APPROVED);
    }

    /**
     * awaitingReview: treat the link as waiting for the owner's approval, as when it is being
     * approved (its status already reads approved by then).
     */
    public Set<ReviewFlag> flags(Link l, Context context, boolean awaitingReview) {
        Set<ReviewFlag> flags = EnumSet.noneOf(ReviewFlag.class);
        String text = String.join(" ", l.getTitle(), l.getDescription(), l.getAuthor());
        if (COMPILATION.matcher(text).find()) flags.add(ReviewFlag.COMPILATION);
        String channel = l.getAuthor() == null ? "" : l.getAuthor().toLowerCase(Locale.ROOT);
        // channel names run words together ("TapeFanReacts"), so look for "react" anywhere in them
        if (REACTION.matcher(text).find() || channel.contains("react")) flags.add(ReviewFlag.REACTION);
        if (REUPLOAD.matcher(text).find()) flags.add(ReviewFlag.REUPLOAD);
        if (blank(l.getAuthor())) {
            flags.add(ReviewFlag.NO_CHANNEL);
        } else {
            if (!context.channels().contains(key(l.getAuthor()))) flags.add(ReviewFlag.NEW_CHANNEL);
            Set<String> seriesChannels = blank(l.getSeries())
                    ? Set.of()
                    : context.seriesChannels().getOrDefault(key(l.getSeries()), Set.of());
            if (!seriesChannels.isEmpty() && !seriesChannels.contains(key(l.getAuthor()))) {
                flags.add(ReviewFlag.SERIES_CHANNEL);
            }
        }
        // a link waiting for review whose channel no lookup has confirmed: it may be a guess
        if (awaitingReview && l.getProvider() != Provider.OTHER && l.getChannelCheckedAt() == null) {
            flags.add(ReviewFlag.UNCHECKED);
        }
        return flags;
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static String key(String s) {
        return s.trim().toLowerCase(Locale.ROOT);
    }
}
