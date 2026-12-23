package io.github.dalejherring.linkindex.settings;

import io.github.dalejherring.linkindex.support.Coin;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

/** GET is public; PUT is owner-only (see SecurityConfig). */
@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    public record SettingsRequest(
            @Size(max = 80, message = "Keep the site name under 80 characters.")
            String siteName,

            @Size(max = 200, message = "Keep the tagline under 200 characters.")
            String tagline,

            @Pattern(regexp = "|#[0-9a-fA-F]{6}", message = "Accent must be a color like #ffcc00, or empty.")
            String accent,

            /* left out: the skin stays as it is, so callers from before skins keep working */
            @Pattern(regexp = SiteSettings.SKINS, message = "Skin must be broadcast or halcyon.")
            String skin,

            /* left out: stays as it is; empty: taken off the site. Checked by Coin, which gives the reason. */
            String tipBtc,
            String tipEth,
            String tipLtc,

            @Pattern(regexp = "\\s*|\\s*[A-Za-z0-9][A-Za-z0-9-]{0,40}-20\\s*",
                    message = "An Amazon.com Associates tag looks like yourname-20.")
            String amazonTag
    ) {
    }

    private final SettingsRepository repository;

    public SettingsController(SettingsRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public SiteSettings get() {
        return repository.findById(SiteSettings.SINGLE_ROW).orElseGet(SiteSettings::new);
    }

    @PutMapping
    @Transactional
    public SiteSettings put(@Valid @RequestBody SettingsRequest req) {
        SiteSettings s = repository.findById(SiteSettings.SINGLE_ROW).orElseGet(SiteSettings::new);
        String name = req.siteName() == null ? "" : req.siteName().trim();
        s.setSiteName(name.isEmpty() ? SiteSettings.DEFAULT_NAME : name);
        s.setTagline(req.tagline() == null ? "" : req.tagline().trim());
        s.setAccent(req.accent() == null ? "" : req.accent().toLowerCase(Locale.ROOT));
        if (req.skin() != null) s.setSkin(req.skin());
        if (req.tipBtc() != null) s.setTipBtc(Coin.BTC.check(req.tipBtc()));
        if (req.tipEth() != null) s.setTipEth(Coin.ETH.check(req.tipEth()));
        if (req.tipLtc() != null) s.setTipLtc(Coin.LTC.check(req.tipLtc()));
        if (req.amazonTag() != null) s.setAmazonTag(req.amazonTag().trim());
        return repository.save(s);
    }
}
