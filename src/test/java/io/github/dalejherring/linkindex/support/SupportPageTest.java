package io.github.dalejherring.linkindex.support;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import io.github.dalejherring.linkindex.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Arrays;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SupportPageTest extends ApiTestSupport {

    private static final String BTC = "bc1qar0srrr7xfkvy5l643lydnw9re59gtzzwf5mdq";
    private static final String ETH = "0x5aAeb6053F3E94C9b9A09f33669435E7Ef1BeAed";

    @Autowired JdbcTemplate sql;

    @Test
    void withNoAddressesThereIsNoPageAndNoLinkToIt() throws Exception {
        mvc.perform(get("/support")).andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(not(containsString("wallet"))));
        mvc.perform(get("/guides")).andExpect(content().string(not(containsString("/support"))));
    }

    @Test
    void onlySavedAddressesShowEachWithItsOwnCodeAndCopyButton() throws Exception {
        save(Map.of("siteName", "Index", "tipBtc", BTC, "tipEth", ETH, "tipLtc", "")).andExpect(status().isOk());
        String html = mvc.perform(get("/support")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("id=\"tip-btc\">" + BTC + "<", "id=\"tip-eth\">" + ETH + "<",
                "data-copy=\"tip-btc\"", "can't be reversed").doesNotContain("Litecoin", "tip-ltc");
        assertThat(scan(html, 0)).isEqualTo("bitcoin:" + BTC);
        assertThat(scan(html, 1)).isEqualTo("ethereum:" + ETH);
        mvc.perform(get("/guides")).andExpect(content().string(containsString("href=\"/support\"")));
    }

    @Test
    void savingOtherSettingsKeepsTheAddressesAndEmptyTakesOneOff() throws Exception {
        save(Map.of("siteName", "Index", "tipBtc", BTC)).andExpect(jsonPath("$.tipBtc").value(BTC));
        save(Map.of("siteName", "Renamed")).andExpect(jsonPath("$.tipBtc").value(BTC));
        save(Map.of("siteName", "Renamed", "tipBtc", "")).andExpect(jsonPath("$.tipBtc").value(""));
        mvc.perform(get("/support")).andExpect(status().isNotFound());
    }

    @Test
    void aBadAddressOrAPrivateKeySavesNothing() throws Exception {
        save(Map.of("siteName", "Index", "tipBtc", BTC)).andExpect(status().isOk());
        String key = "5HueCGU8rMjxEXxiPuD5BDku4MkFqeZyd4dZ1jvhTVqvbTLvyTJ"; // a published example
        save(Map.of("siteName", "Changed", "tipBtc", key)).andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString(key))))
                .andExpect(jsonPath("$.message").value(Coin.SECRET));
        save(Map.of("siteName", "Changed", "tipEth", ETH.toLowerCase())).andExpect(status().isBadRequest());
        mvc.perform(get("/api/settings"))
                .andExpect(jsonPath("$.siteName").value("Index"))
                .andExpect(jsonPath("$.tipBtc").value(BTC))
                .andExpect(jsonPath("$.tipEth").value(""));
    }

    @Test
    void visitorsCannotChangeWhereTipsGo() throws Exception {
        mvc.perform(put("/api/settings").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("siteName", "X", "tipBtc", BTC)))).andExpect(status().isUnauthorized());
        mvc.perform(get("/support")).andExpect(status().isNotFound());
    }

    @Test
    void settingsSavedBeforeTipsExistedReadAsNotSet() throws Exception {
        save(Map.of("siteName", "Old index")).andExpect(status().isOk());
        sql.update("update settings set tip_btc = null, tip_eth = null, tip_ltc = null, amazon_tag = null");
        mvc.perform(get("/api/settings")).andExpect(jsonPath("$.tipBtc").value(""))
                .andExpect(jsonPath("$.amazonTag").value(""));
        mvc.perform(get("/guides/petscop")).andExpect(status().isOk());
    }

    /** Draws the nth code on the page from its SVG and reads it back, as a phone would. */
    private static String scan(String html, int nth) throws Exception {
        String svg = html.split("<svg class=\"qr\"")[nth + 1].split("</svg>")[0];
        Matcher box = Pattern.compile("viewBox=\"0 0 (\\d+) ").matcher(svg);
        assertThat(box.find()).isTrue();
        int size = Integer.parseInt(box.group(1)), zoom = 6, wide = size * zoom;
        int[] pixels = new int[wide * wide];
        Arrays.fill(pixels, 0xffffff);
        Matcher run = Pattern.compile("M(\\d+) (\\d+)h(\\d+)v1h-\\d+z").matcher(svg);
        while (run.find()) {
            int x = Integer.parseInt(run.group(1)) * zoom, y = Integer.parseInt(run.group(2)) * zoom;
            for (int dy = 0; dy < zoom; dy++) {
                int from = (y + dy) * wide + x;
                Arrays.fill(pixels, from, from + Integer.parseInt(run.group(3)) * zoom, 0);
            }
        }
        return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(wide, wide, pixels)))).getText();
    }

    private ResultActions save(Map<String, ?> fields) throws Exception {
        return mvc.perform(put("/api/settings").with(owner()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body(fields)));
    }
}
