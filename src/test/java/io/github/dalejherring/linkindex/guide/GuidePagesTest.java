package io.github.dalejherring.linkindex.guide;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.dalejherring.linkindex.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GuidePagesTest extends ApiTestSupport {

    @ParameterizedTest
    @ValueSource(strings = {"local58", "gemini-home-entertainment", "backrooms", "marble-hornets", "petscop",
            "walten-files", "vita-carnis", "angel-hare", "dont-hug-me-im-scared", "ben-drowned"})
    void eachGuideArrivesAsReadableHtml(String slug) throws Exception {
        String html = page("/guides/" + slug);
        assertThat(html).contains("<h2>Where to start</h2>", "<h2>Watch order</h2>", "<h2>What it's about</h2>",
                "<h2>Who made it, and is it finished?</h2>", "<details class=\"spoiler\">", "<meta name=\"description\"",
                "<link rel=\"canonical\" href=\"http://localhost/guides/" + slug + "\">");
        // enough of its own writing to stand without a single video
        int words = html.replaceAll("(?s)<head>.*</head>", "").replaceAll("<[^>]+>", " ").trim().split("\\s+").length;
        assertThat(words).isGreaterThan(450);
        assertThat(html).doesNotContain("%s", "null");
    }

    @Test
    void everySeriesInTheSeedHasAGuideUnderTheSameName() throws Exception {
        JsonNode seed = json.readTree(new ClassPathResource("seed/seed.json").getInputStream());
        Set<String> series = new TreeSet<>();
        seed.get("links").forEach(l -> series.add(l.get("series").asText()));
        seed.get("candidates").forEach(b -> b.get("links").forEach(l -> series.add(l.get("series").asText())));
        series.removeAll(Set.of("", "Adult Swim Infomercials")); // one-off shorts
        Set<String> guides = new TreeSet<>();
        read(mvc.perform(get("/api/guides")).andReturn().getResponse().getContentAsString())
                .forEach(g -> guides.add(g.get("series").asText()));
        assertThat(guides).isEqualTo(series);
    }

    @Test
    void everyProductHasAnAmazonNumberAndAppearsOnce() throws Exception {
        List<String> asins = new ArrayList<>();
        json.readTree(new ClassPathResource("guides/guides.json").getInputStream())
                .forEach(g -> g.get("products").forEach(p -> asins.add(p.get("asin").asText())));
        assertThat(asins).isNotEmpty().doesNotHaveDuplicates().allMatch(a -> a.matches("[0-9A-Z]{10}"));
    }

    @Test
    void aGuideListsItsApprovedVideosInOrderWithTheirTextEscaped() throws Exception {
        addLink(Map.of("url", "https://youtu.be/teJDdkWHAdw", "title", "Petscop 2", "author", "Petscop", "series", "Petscop", "watchOrder", 2));
        addLink(Map.of("url", "https://youtu.be/6e6RK8o1fcs", "title", "Petscop <b>1", "author", "Petscop", "series", "petscop", "watchOrder", 1, "note", "Start & stay"));
        addLink(Map.of("url", "https://youtu.be/vyDvpwpRPM4", "title", "Animals", "author", "Gemini", "series", "Gemini Home Entertainment"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/links")
                .with(SecurityMockMvcRequestPostProcessors.csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("url", "https://youtu.be/FqyhmoMdeC8", "title", "Pending part", "series", "Petscop"))));
        String html = page("/guides/petscop");
        assertThat(html).contains("Watch from the index", "Petscop &lt;b&gt;1", "Start &amp; stay")
                .doesNotContain("Petscop <b>1", "Animals", "Pending part");
        assertThat(html.indexOf("6e6RK8o1fcs")).isLessThan(html.indexOf("teJDdkWHAdw"));
        assertThat(page("/guides/local58")).doesNotContain("Watch from the index");
    }

    @Test
    void amazonLinksArePlainUntilATagIsSavedThenDisclosed() throws Exception {
        assertThat(page("/guides/backrooms"))
                .contains("https://www.amazon.com/dp/0375703764/ref=nosim\"")
                .doesNotContain("tag=", "Amazon Associate", "sponsored", "paid link");
        assertThat(page("/privacy")).doesNotContain("Amazon");

        saveTag("deadair-20", 200);
        String html = page("/guides/backrooms");
        assertThat(html).contains("https://www.amazon.com/dp/0375703764/ref=nosim?tag=deadair-20\" target=\"_blank\" rel=\"sponsored noopener\"")
                .doesNotContain("ref=nosim\"");
        assertThat(html.indexOf("As an Amazon Associate I earn from qualifying purchases.")).isPositive()
                .isLessThan(html.indexOf("amazon.com/dp/"));
        assertThat(page("/privacy")).contains("Some links go to Amazon and are paid links");
    }

    @Test
    void theTagMustLookLikeOne() throws Exception {
        for (String bad : new String[]{"deadair", "dead air-20", "x\" onclick=\"y-20", "deadair-21"}) saveTag(bad, 400);
        saveTag("", 200);
    }

    @Test
    void listSitemapAndRobotsNameEveryGuide() throws Exception {
        String list = page("/guides");
        String map = mvc.perform(get("/sitemap.xml")).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML)).andReturn().getResponse().getContentAsString();
        for (JsonNode g : read(mvc.perform(get("/api/guides")).andReturn().getResponse().getContentAsString())) {
            String url = g.get("url").asText();
            assertThat(list).contains("href=\"" + url + "\"");
            assertThat(map).contains("<loc>http://localhost" + url + "</loc>");
        }
        mvc.perform(get("/robots.txt")).andExpect(content().string(containsString("Sitemap: http://localhost/sitemap.xml")));
        mvc.perform(get("/")).andExpect(content().string(containsString("href=\"/guides\"")));
    }

    @Test
    void anUnknownGuideIsANotFoundPage() throws Exception {
        mvc.perform(get("/guides/nope")).andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("noindex")));
    }

    @Test
    void pagesWearTheSkinNameAndAccentSafely() throws Exception {
        mvc.perform(put("/api/settings").with(owner()).with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("siteName", "Dead <i>Air", "skin", "halcyon", "accent", "#ffcc00")))).andExpect(status().isOk());
        assertThat(page("/guides/petscop"))
                .contains("<html lang=\"en\" data-skin=\"halcyon\" style=\"--accent:#ffcc00;--on-accent:#16110a\">", "Dead &lt;i&gt;Air")
                .doesNotContain("Dead <i>Air");
    }

    private String page(String path) throws Exception {
        return mvc.perform(get(path)).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andReturn().getResponse().getContentAsString();
    }

    private void saveTag(String tag, int expected) throws Exception {
        mvc.perform(put("/api/settings").with(owner()).with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("siteName", "Index", "amazonTag", tag))))
                .andExpect(status().is(expected))
                .andExpect(expected == 200 ? jsonPath("$.amazonTag").value(tag)
                        : jsonPath("$.message").value("An Amazon.com Associates tag looks like yourname-20."));
    }
}
