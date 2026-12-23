package io.github.dalejherring.linkindex.web;

import io.github.dalejherring.linkindex.settings.SettingsController;
import io.github.dalejherring.linkindex.settings.SiteSettings;
import io.github.dalejherring.linkindex.support.Coin;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;

/**
 * The frame around every page the server writes itself (guides, Support, Privacy). These arrive as finished
 * HTML, in the site's skin and name, so search engines and visitors without JavaScript can read them.
 */
@Component
public class SitePage {

    private final SettingsController settings;

    public SitePage(SettingsController settings) {
        this.settings = settings;
    }

    /** One page. main is HTML and goes in as it is; the rest is plain text and is escaped here. */
    public record Content(HttpStatus status, String path, String title, String description, String main) {
    }

    public ResponseEntity<String> render(Content c) {
        SiteSettings s = settings.get();
        String site = esc(s.getSiteName());
        String title = esc(c.title());
        String html = """
                <!DOCTYPE html>
                <html lang="en" data-skin="%s"%s>
                <head>
                <meta charset="utf-8">
                <title>%s | %s</title>
                <meta name="viewport" content="width=device-width, initial-scale=1">
                %s<link rel="preconnect" href="https://fonts.googleapis.com">
                <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
                <link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Archivo:wdth,wght@62..125,400..900&amp;family=VT323&amp;display=swap">
                <link rel="stylesheet" href="/app.css">
                </head>
                <body class="page">
                <a class="skip" href="#main">Skip to the page</a>
                <div class="wrap">
                  <header class="top">
                    <div class="brand">
                      <p class="home"><a href="/">%s</a></p>
                      <nav class="sitenav" aria-label="Site"><a href="/">All videos</a><a href="/guides">Series guides</a>%s</nav>
                    </div>
                  </header>
                  <main id="main">
                %s
                  </main>
                  <footer class="foot"><p>%s. <a href="/privacy">Privacy</a></p></footer>
                </div>
                </body>
                </html>
                """.formatted(s.getSkin(), accentStyle(s.getAccent()), title, site, head(c, title, site), site,
                Coin.anySet(s) ? "<a href=\"/support\">Support the site</a>" : "", c.main(), site);
        return ResponseEntity.status(c.status())
                .cacheControl(CacheControl.noCache())
                .contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8))
                .body(html);
    }

    public ResponseEntity<String> notFound(String title, String text) {
        return render(new Content(HttpStatus.NOT_FOUND, null, title, "",
                "<div class=\"prose\"><h1>" + esc(title) + "</h1><p>" + esc(text) + "</p></div>"));
    }

    private static String head(Content c, String title, String site) {
        if (c.path() == null) return "<meta name=\"robots\" content=\"noindex\">\n";
        String url = esc(url(c.path()));
        String description = esc(c.description());
        return """
                <meta name="description" content="%s">
                <link rel="canonical" href="%s">
                <meta property="og:type" content="website">
                <meta property="og:site_name" content="%s">
                <meta property="og:title" content="%s">
                <meta property="og:description" content="%s">
                <meta property="og:url" content="%s">
                """.formatted(description, url, site, title, description, url);
    }

    /** A full address on whichever host the visitor used. */
    public static String url(String path) {
        return ServletUriComponentsBuilder.fromCurrentContextPath().path(path).toUriString();
    }

    public static String esc(String s) {
        return HtmlUtils.htmlEscape(s, "UTF-8");
    }

    /** The owner's accent, with black or white text on it, whichever reads better (as onColor in app.js). */
    private static String accentStyle(String accent) {
        if (!accent.matches("#[0-9a-f]{6}")) return "";
        int n = Integer.parseInt(accent.substring(1), 16);
        double light = 0.2126 * linear(n >> 16 & 255) + 0.7152 * linear(n >> 8 & 255) + 0.0722 * linear(n & 255);
        String on = 1.05 / (light + 0.05) >= (light + 0.05) / 0.05 ? "#ffffff" : "#16110a";
        return " style=\"--accent:" + accent + ";--on-accent:" + on + "\"";
    }

    private static double linear(int channel) {
        double v = channel / 255.0;
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }
}
