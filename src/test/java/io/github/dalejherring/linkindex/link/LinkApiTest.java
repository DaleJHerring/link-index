package io.github.dalejherring.linkindex.link;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.dalejherring.linkindex.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The links API as the owner uses it. Visitor rules are in SecurityTest. */
class LinkApiTest extends ApiTestSupport {

    private static final String LOCAL58 = "https://youtu.be/3c66w6fVqOI";
    private static final String GEMINI = "https://www.youtube.com/watch?v=vyDvpwpRPM4";

    @Test
    void healthAnswersOk() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void ownerAddsALinkAndTheServerFillsInProviderAndVideoId() throws Exception {
        mvc.perform(post("/api/links").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("url", LOCAL58, "title", " Contingency ", "author", "LOCAL58TV",
                                "tags", List.of("#Local-58", "VHS"), "featured", true,
                                "provider", "vimeo", "videoId", "spoofed", "clicks", 999))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/links/l-")))
                .andExpect(jsonPath("$.url").value("https://www.youtube.com/watch?v=3c66w6fVqOI"))
                .andExpect(jsonPath("$.provider").value("youtube"))
                .andExpect(jsonPath("$.videoId").value("3c66w6fVqOI"))
                .andExpect(jsonPath("$.title").value("Contingency"))
                .andExpect(jsonPath("$.tags[0]").value("local-58"))
                .andExpect(jsonPath("$.tags[1]").value("vhs"))
                .andExpect(jsonPath("$.status").value("approved"))
                .andExpect(jsonPath("$.featured").value(true))
                .andExpect(jsonPath("$.clicks").value(0))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.videoKey").doesNotExist());
    }

    @Test
    void theSameVideoCannotBeAddedTwice() throws Exception {
        addLink(LOCAL58, "Contingency");
        mvc.perform(post("/api/links").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("url", "https://www.youtube.com/watch?v=3c66w6fVqOI&t=5", "title", "Again"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This video is already on the index as “Contingency”."));
    }

    @Test
    void badInputGetsA400WithAMessageForThePerson() throws Exception {
        mvc.perform(post("/api/links").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("url", "http://example.com/v", "title", "Plain http"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("bad_request"))
                .andExpect(jsonPath("$.message").value("Use a full address that starts with https://"));

        mvc.perform(post("/api/links").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("url", LOCAL58))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Give the video a title."));

        mvc.perform(post("/api/links").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("url", LOCAL58, "title", "x", "note", "n".repeat(501)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Keep the note under 500 characters."));

        mvc.perform(post("/api/links").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listShowsApprovedLinksNewestFirstWithTotal() throws Exception {
        addLink(LOCAL58, "Contingency");
        addLink(GEMINI, "World's Weirdest Animals");
        mvc.perform(get("/api/links"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].title").value("World's Weirdest Animals"));
    }

    @Test
    void listFiltersBySearchTagAndCollectionAndSortsByPopularity() throws Exception {
        JsonNode col = addCollection("Broadcast intrusions");
        String colId = col.get("id").asText();
        JsonNode a = addLink(Map.of("url", LOCAL58, "title", "Contingency", "tags", List.of("local-58"),
                "collection", colId, "note", "Emergency broadcast"));
        JsonNode b = addLink(Map.of("url", GEMINI, "title", "World's Weirdest Animals", "tags", List.of("gemini")));
        setClicks(a.get("id").asText(), 7);
        setClicks(b.get("id").asText(), 2);

        mvc.perform(get("/api/links").param("q", "EMERGENCY"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].title").value("Contingency"));
        mvc.perform(get("/api/links").param("tag", "#gemini"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].title").value("World's Weirdest Animals"));
        mvc.perform(get("/api/links").param("collection", colId))
                .andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/api/links").param("sort", "popular"))
                .andExpect(jsonPath("$.items[0].clicks").value(7))
                .andExpect(jsonPath("$.items[1].clicks").value(2));
        mvc.perform(get("/api/links").param("sort", "random"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchChangesOnlyTheFieldsSent() throws Exception {
        String id = addLink(Map.of("url", LOCAL58, "title", "Contingency", "author", "LOCAL58TV")).get("id").asText();
        JsonNode l = patchAsOwner(id, Map.of("series", "LOCAL58", "watchOrder", 2, "seriesStatus", "ongoing",
                "note", "Watch it after Weather Service."));
        assertThat(l.get("title").asText()).isEqualTo("Contingency");
        assertThat(l.get("author").asText()).isEqualTo("LOCAL58TV");
        assertThat(l.get("series").asText()).isEqualTo("LOCAL58");
        assertThat(l.get("watchOrder").asInt()).isEqualTo(2);
        assertThat(l.get("seriesStatus").asText()).isEqualTo("ongoing");
        assertThat(l.get("note").asText()).isEqualTo("Watch it after Weather Service.");
    }

    @Test
    void patchRejectsBadCurationValues() throws Exception {
        String id = addLink(LOCAL58, "Contingency").get("id").asText();
        mvc.perform(patch("/api/links/" + id).with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("seriesStatus", "cancelled"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Series status must be ongoing, complete, hiatus or standalone."));
        mvc.perform(patch("/api/links/" + id).with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("watchOrder", 10000))))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/links/" + id).with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("collection", "c-missing"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("That collection no longer exists."));
    }

    @Test
    void aCheckedSuggestionFromAChannelAlreadyOnTheIndexApprovesInOneStep() throws Exception {
        addLink(Map.of("url", GEMINI, "title", "World's Weirdest Animals", "author", "LOCAL58TV"));
        String id = addLink(Map.of("url", LOCAL58, "title", "Contingency", "author", "LOCAL58TV", "status", "pending"))
                .get("id").asText();
        // YouTube can't be asked in tests, so the channel waits for a check (see LinkCheckApiTest)
        mvc.perform(get("/api/links").with(owner()).param("status", "pending"))
                .andExpect(jsonPath("$.items[0].flags[0]").value("unchecked"));
        links.findById(id).ifPresent(l -> {
            l.setChannelCheckedAt(java.time.Instant.now());
            links.save(l);
        });
        mvc.perform(get("/api/links").with(owner()).param("status", "pending"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].flags", hasSize(0)));
        assertThat(patchAsOwner(id, Map.of("status", "approved")).get("status").asText()).isEqualTo("approved");
        mvc.perform(get("/api/links")).andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void aFlaggedSuggestionNeedsTheOwnerToConfirm() throws Exception {
        String id = addLink(Map.of("url", LOCAL58, "title", "LOCAL58 Contingency REACTION", "author", "TapeFan",
                "status", "pending")).get("id").asText();
        mvc.perform(get("/api/links").with(owner()).param("status", "pending"))
                .andExpect(jsonPath("$.items[0].flags[0]").value("reaction"))
                .andExpect(jsonPath("$.items[0].flags[1]").value("new-channel"));

        mvc.perform(patch("/api/links/" + id).with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("status", "approved"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("needs_confirmation"))
                .andExpect(jsonPath("$.message").value(containsString("reaction")));
        mvc.perform(get("/api/links")).andExpect(jsonPath("$.total").value(0));

        JsonNode l = patchAsOwner(id, Map.of("status", "approved", "confirm", true));
        assertThat(l.get("status").asText()).isEqualTo("approved");
    }

    @Test
    void theOwnerConfirmsBeforeAddingAReuploadDirectly() throws Exception {
        mvc.perform(post("/api/links").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("url", LOCAL58, "title", "Contingency (reupload)"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("needs_confirmation"));
        addLink(Map.of("url", LOCAL58, "title", "Contingency (reupload)", "confirm", true));
        mvc.perform(get("/api/links"))
                .andExpect(jsonPath("$.items[0].flags[0]").value("reupload"));
    }

    @Test
    void rejectingNeedsNoConfirmation() throws Exception {
        String id = addLink(Map.of("url", LOCAL58, "title", "Top 10 tapes", "status", "pending")).get("id").asText();
        assertThat(patchAsOwner(id, Map.of("status", "rejected")).get("status").asText()).isEqualTo("rejected");
    }

    @Test
    void deleteRemovesTheLink() throws Exception {
        String id = addLink(LOCAL58, "Contingency").get("id").asText();
        mvc.perform(delete("/api/links/" + id).with(owner()).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/links/" + id).with(owner()).with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("That link no longer exists."));
    }

    @Test
    void clickCountsGoUpOneAtATime() throws Exception {
        String id = addLink(LOCAL58, "Contingency").get("id").asText();
        mvc.perform(post("/api/links/" + id + "/click").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clicks").value(1));
        mvc.perform(post("/api/links/" + id + "/click").with(csrf()))
                .andExpect(jsonPath("$.clicks").value(2));
    }

    @Test
    void pendingLinksDoNotCountClicks() throws Exception {
        String id = addLink(Map.of("url", LOCAL58, "title", "Contingency", "status", "pending")).get("id").asText();
        mvc.perform(post("/api/links/" + id + "/click").with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void tagsCountApprovedLinksOnly() throws Exception {
        addLink(Map.of("url", LOCAL58, "title", "Contingency", "tags", List.of("vhs", "local-58")));
        addLink(Map.of("url", GEMINI, "title", "Animals", "tags", List.of("vhs")));
        addLink(Map.of("url", "https://youtu.be/ZPdgWYB9fdw", "title", "Show For Children",
                "tags", List.of("cartoon"), "status", "pending"));
        mvc.perform(get("/api/tags"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].tag").value("vhs"))
                .andExpect(jsonPath("$[0].count").value(2))
                .andExpect(jsonPath("$[1].tag").value("local-58"));
    }
}
