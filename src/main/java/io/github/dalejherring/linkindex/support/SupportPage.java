package io.github.dalejherring.linkindex.support;

import io.github.dalejherring.linkindex.settings.SettingsController;
import io.github.dalejherring.linkindex.settings.SiteSettings;
import io.github.dalejherring.linkindex.web.SitePage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static io.github.dalejherring.linkindex.web.SitePage.esc;

/** Crypto tips: one panel per address the owner has saved. With none saved there is no page and no link to it. */
@RestController
public class SupportPage {

    private final SettingsController settings;
    private final SitePage page;

    public SupportPage(SettingsController settings, SitePage page) {
        this.settings = settings;
        this.page = page;
    }

    @GetMapping("/support")
    public ResponseEntity<String> support() {
        SiteSettings s = settings.get();
        if (!Coin.anySet(s)) return page.notFound("Nothing here", "This page doesn't exist.");
        StringBuilder panels = new StringBuilder();
        for (Coin c : Coin.values()) {
            String address = c.addressIn(s);
            if (address.isEmpty()) continue;
            String id = "tip-" + c.name().toLowerCase();
            panels.append("""
                    <li class="tip">
                      %s
                      <div class="tipbody">
                        <h2>%s <span>%s</span></h2>
                        <p>%s</p>
                        <p class="addr" id="%s">%s</p>
                        <button class="btn primary" type="button" data-copy="%s" hidden>Copy %s address</button>
                        <p class="msg ok" role="status"></p>
                      </div>
                    </li>
                    """.formatted(QrCode.svg(c.uri(address), c.label() + " address as a QR code"), c.label(), c.name(),
                    esc(c.warning()), id, esc(address), id, c.label()));
        }
        String main = """
                <div class="prose">
                  <h1>Support the site</h1>
                  <p>Everything here is free to read and watch. If it helped you find something good, you can leave a tip in crypto. Scan a code with your wallet, or copy the address.</p>
                </div>
                <ul class="tips">
                %s</ul>
                <div class="prose">
                  <p class="note">Check that the address in your wallet matches the one here before you send. Crypto payments can't be reversed. Tips go to this site and not to the creators of the videos.</p>
                </div>
                <script src="/support.js"></script>
                """.formatted(panels);
        return page.render(new SitePage.Content(HttpStatus.OK, "/support", "Support the site",
                "Leave a tip in crypto to help keep the site running.", main));
    }
}
