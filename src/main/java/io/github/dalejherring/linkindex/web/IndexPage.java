package io.github.dalejherring.linkindex.web;

import io.github.dalejherring.linkindex.settings.SettingsController;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Serves the front-end's page with the saved skin already on its html tag, so a visitor never sees
 * the default look flash by before app.js has loaded the settings.
 */
@RestController
public class IndexPage {

    private static final String TAG = "<html lang=\"en\">";

    private final SettingsController settings;
    private final String page;

    public IndexPage(SettingsController settings, @Value("classpath:static/index.html") Resource source)
            throws IOException {
        this.settings = settings;
        this.page = source.getContentAsString(StandardCharsets.UTF_8);
        if (!page.contains(TAG)) throw new IllegalStateException("index.html has no " + TAG + " to put the skin on.");
    }

    @GetMapping({"/", "/index.html"})
    public ResponseEntity<String> index() {
        // the skin is one of the names SettingsController accepts, so it is safe inside an attribute
        String html = page.replace(TAG, "<html lang=\"en\" data-skin=\"" + settings.get().getSkin() + "\">");
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noCache())
                .contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8))
                .body(html);
    }
}
