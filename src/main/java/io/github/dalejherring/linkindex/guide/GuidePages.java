package io.github.dalejherring.linkindex.guide;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.dalejherring.linkindex.link.Link;
import io.github.dalejherring.linkindex.link.LinkRepository;
import io.github.dalejherring.linkindex.link.LinkStatus;
import io.github.dalejherring.linkindex.settings.SettingsController;
import io.github.dalejherring.linkindex.support.Coin;
import io.github.dalejherring.linkindex.web.SitePage;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static io.github.dalejherring.linkindex.web.SitePage.esc;

/** The written guides: a list at /guides, one page per series, and the files that point search engines at them. */
@RestController
public class GuidePages {

    /** Amazon's own wording, which its Associates agreement asks for word for word. */
    static final String DISCLOSURE = "As an Amazon Associate I earn from qualifying purchases.";

    /** What the front-end needs to link a video to its series' guide. */
    public record GuideRef(String series, String url) {
    }

    private final Map<String, Guide> guides = new LinkedHashMap<>();
    private final Map<String, String> bodies = new LinkedHashMap<>();
    private final LinkRepository links;
    private final SettingsController settings;
    private final SitePage page;

    public GuidePages(LinkRepository links, SettingsController settings, SitePage page, ObjectMapper json)
            throws IOException {
        this.links = links;
        this.settings = settings;
        this.page = page;
        for (Guide g : json.readValue(read("guides.json"), new TypeReference<List<Guide>>() { })) {
            guides.put(g.slug(), g);
            bodies.put(g.slug(), read(g.slug() + ".html"));
        }
    }

    private static String read(String file) throws IOException {
        return new ClassPathResource("guides/" + file).getContentAsString(StandardCharsets.UTF_8);
    }

    @GetMapping("/api/guides")
    public List<GuideRef> refs() {
        return guides.values().stream().map(g -> new GuideRef(g.series(), path(g))).toList();
    }

    @GetMapping("/guides")
    public ResponseEntity<String> list() {
        String cards = guides.values().stream().map(g -> """
                <li>
                  <h2><a href="%s">%s</a></h2>
                  <p>%s</p>
                  <p class="by">%s. %s. %s.</p>
                </li>
                """.formatted(path(g), esc(name(g)), esc(g.summary()), esc(g.creator()), esc(g.years()), esc(g.status())))
                .collect(Collectors.joining());
        return page.render(new SitePage.Content(HttpStatus.OK, "/guides", "Analog horror series guides",
                "Where to start, what order to watch and what to know first, for LOCAL58, Gemini Home Entertainment, "
                        + "Kane Pixels' Backrooms, Marble Hornets and Petscop.",
                """
                <div class="prose">
                  <h1>Series guides</h1>
                  <p>Where to start, what order to watch, and what to know before you press play. Spoilers stay folded away until you open them.</p>
                </div>
                <ul class="guides">
                %s</ul>
                """.formatted(cards)));
    }

    @GetMapping("/guides/{slug}")
    public ResponseEntity<String> guide(@PathVariable String slug) {
        Guide g = guides.get(slug);
        if (g == null) return page.notFound("No such guide", "There is no guide at this address. The list is under Series guides.");
        String main = """
                <article class="prose">
                  <h1>%s</h1>
                  <dl class="facts">
                    <div><dt>Made by</dt><dd>%s</dd></div>
                    <div><dt>Years</dt><dd>%s</dd></div>
                    <div><dt>Status</dt><dd>%s</dd></div>
                    <div><dt>Length</dt><dd>%s</dd></div>
                  </dl>
                %s
                %s%s
                  <p class="note">Facts last checked %s. This is an independent guide, not made or approved by the series' creators.</p>
                </article>
                """.formatted(esc(g.title()), esc(g.creator()), esc(g.years()), esc(g.status()), esc(g.size()),
                bodies.get(slug), videos(g), products(g), esc(g.checked()));
        return page.render(new SitePage.Content(HttpStatus.OK, path(g), g.title(), g.summary(), main));
    }

    /** The approved videos of this series, in watch order. Titles and notes are the owner's own text, so escaped. */
    private String videos(Guide g) {
        List<Link> found = links.findByStatus(LinkStatus.APPROVED).stream()
                .filter(l -> g.series().equalsIgnoreCase(l.getSeries().trim()))
                .sorted(Comparator.comparingInt((Link l) -> l.getWatchOrder() == 0 ? Integer.MAX_VALUE : l.getWatchOrder())
                        .thenComparing(Link::getCreatedAt))
                .toList();
        if (found.isEmpty()) return "";
        return found.stream().map(l -> """
                <li>%s<a href="%s" target="_blank" rel="noopener">%s</a>%s</li>
                """.formatted(l.getWatchOrder() == 0 ? "" : "<span class=\"part\">Part " + l.getWatchOrder() + "</span> ",
                esc(l.getUrl()), esc(l.getTitle()), l.getNote().isBlank() ? "" : "<br><span class=\"by\">" + esc(l.getNote()) + "</span>"))
                .collect(Collectors.joining("", "<h2>Watch from the index</h2>\n<ul class=\"watch\">\n", "</ul>\n"));
    }

    /**
     * Plain links to Amazon until the owner saves an Associates tag. With one, each link carries it and the
     * disclosure stands right above them. No prices, pictures or ratings: Amazon allows those only through its API.
     */
    private String products(Guide g) {
        if (g.products().isEmpty()) return "";
        String tag = settings.get().getAmazonTag();
        boolean paid = !tag.isEmpty();
        return g.products().stream().map(p -> """
                <li><a href="https://www.amazon.com/dp/%s/ref=nosim%s" target="_blank" rel="%snoopener">%s on Amazon</a><br><span class="by">%s</span></li>
                """.formatted(p.asin(), paid ? "?tag=" + esc(tag) : "", paid ? "sponsored " : "", esc(p.title()), esc(p.why())))
                .collect(Collectors.joining("", "<h2>If you liked this</h2>\n"
                        + (paid ? "<p class=\"disclosure\">" + DISCLOSURE + " The links below are paid links.</p>\n" : "")
                        + "<ul class=\"watch\">\n", "</ul>\n"));
    }

    @GetMapping("/privacy")
    public ResponseEntity<String> privacy() {
        boolean paid = !settings.get().getAmazonTag().isEmpty();
        String main = """
                <div class="prose">
                  <h1>Privacy</h1>
                  <p>This site has no visitor accounts, no analytics and no ads. Here is what it does use.</p>
                  <h2>Cookies</h2>
                  <p>One security cookie, <code>XSRF-TOKEN</code>, protects the forms from being sent by other sites. The owner's sign-in uses one more. Neither follows you anywhere else.</p>
                  <h2>What you send</h2>
                  <p>If you suggest a link, the site keeps what you typed. If you open a video from here, it adds one to that video's click count, without recording who clicked.</p>
                  <h2>Other companies</h2>
                  <p>Pages load their fonts from Google. The video list loads preview pictures from YouTube, and playing a video here loads YouTube's or Vimeo's player, which may set cookies of its own. Those companies can see your IP address when that happens, and their own privacy policies apply.</p>
                %s%s</div>
                """.formatted(
                paid ? "<p>Some links go to Amazon and are paid links. If you follow one, Amazon and its partners may set cookies on your browser to see that you came from here, and may collect information from you directly.</p>\n" : "",
                Coin.anySet(settings.get()) ? "<p>Crypto tips are recorded on public blockchains, where anyone can see the amount and the sending address.</p>\n" : "");
        return page.render(new SitePage.Content(HttpStatus.OK, "/privacy", "Privacy",
                "What this site stores, which cookies it sets and which other companies it loads things from.", main));
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String sitemap() {
        return Stream.concat(Stream.of("/", "/guides"), guides.values().stream().map(GuidePages::path))
                .map(p -> "  <url><loc>" + esc(SitePage.url(p)) + "</loc></url>\n")
                .collect(Collectors.joining("", "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                        + "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n", "</urlset>\n"));
    }

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public String robots() {
        return "User-agent: *\nAllow: /\n\nSitemap: " + SitePage.url("/sitemap.xml") + "\n";
    }

    private static String path(Guide g) {
        return "/guides/" + g.slug();
    }

    /** "LOCAL58" out of "LOCAL58: where to start and what order to watch". */
    private static String name(Guide g) {
        return g.title().split(":", 2)[0];
    }
}
