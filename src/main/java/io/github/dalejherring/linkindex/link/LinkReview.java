package io.github.dalejherring.linkindex.link;

import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Spots links that probably aren't from the creator's own channel: compilations, reaction and
 * commentary videos, re-uploads, and channels the index hasn't approved before.
 * The same rules run in the browser (reviewFlags in app.js) for the claude.ai prototype.
 */
@Component
public class LinkReview {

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

    /** Lower-cased channel names of approved links: the channels the owner has already vetted. */
    public Set<String> knownChannels(List<Link> approved) {
        return approved.stream()
                .map(Link::getAuthor)
                .filter(a -> a != null && !a.isBlank())
                .map(LinkReview::key)
                .collect(Collectors.toSet());
    }

    public Set<ReviewFlag> flags(Link l, Set<String> knownChannels) {
        Set<ReviewFlag> flags = EnumSet.noneOf(ReviewFlag.class);
        String text = String.join(" ", l.getTitle(), l.getDescription(), l.getAuthor());
        if (COMPILATION.matcher(text).find()) flags.add(ReviewFlag.COMPILATION);
        String channel = l.getAuthor() == null ? "" : l.getAuthor().toLowerCase(Locale.ROOT);
        // channel names run words together ("TapeFanReacts"), so look for "react" anywhere in them
        if (REACTION.matcher(text).find() || channel.contains("react")) flags.add(ReviewFlag.REACTION);
        if (REUPLOAD.matcher(text).find()) flags.add(ReviewFlag.REUPLOAD);
        if (l.getAuthor() == null || l.getAuthor().isBlank()) {
            flags.add(ReviewFlag.NO_CHANNEL);
        } else if (!knownChannels.contains(key(l.getAuthor()))) {
            flags.add(ReviewFlag.NEW_CHANNEL);
        }
        return flags;
    }

    private static String key(String channel) {
        return channel.trim().toLowerCase(Locale.ROOT);
    }
}
