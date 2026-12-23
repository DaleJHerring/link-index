package io.github.dalejherring.linkindex.collection;

import io.github.dalejherring.linkindex.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CollectionAndSettingsApiTest extends ApiTestSupport {

    @Autowired JdbcTemplate sql;

    @Test
    void collectionsListInTheirOrder() throws Exception {
        addCollection("Found footage");
        addCollection("Broadcast intrusions");
        mvc.perform(get("/api/collections"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Found footage"))
                .andExpect(jsonPath("$[0].order").value(0))
                .andExpect(jsonPath("$[1].order").value(1));
    }

    @Test
    void collectionNamesMustBeUniqueAndPresent() throws Exception {
        addCollection("Broadcast intrusions");
        mvc.perform(post("/api/collections").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("name", "broadcast INTRUSIONS"))))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/collections").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("name", "  "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Give the collection a name."));
    }

    @Test
    void patchRenamesAndReorders() throws Exception {
        String id = addCollection("Tapes").get("id").asText();
        mvc.perform(patch("/api/collections/" + id).with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("name", "Cursed tapes", "order", 5))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cursed tapes"))
                .andExpect(jsonPath("$.order").value(5));
    }

    @Test
    void deletingACollectionKeepsItsLinks() throws Exception {
        String id = addCollection("Tapes").get("id").asText();
        String linkId = addLink(Map.of("url", "https://youtu.be/vyDvpwpRPM4", "title", "Animals", "collection", id))
                .get("id").asText();
        mvc.perform(delete("/api/collections/" + id).with(owner()).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/links"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].id").value(linkId))
                .andExpect(jsonPath("$.items[0].collection").value(""));
    }

    @Test
    void settingsStartWithDefaults() throws Exception {
        mvc.perform(get("/api/settings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.siteName").value("Link Index"))
                .andExpect(jsonPath("$.tagline").value("Hand-picked videos, organized."))
                .andExpect(jsonPath("$.accent").value(""))
                .andExpect(jsonPath("$.skin").value("broadcast"))
                .andExpect(jsonPath("$.id").doesNotExist());
    }

    @Test
    void ownerSavesSettings() throws Exception {
        mvc.perform(put("/api/settings").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("siteName", "Analog Horror Index", "tagline", "Dead air.", "accent", "#FFCC00"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accent").value("#ffcc00"));
        mvc.perform(get("/api/settings"))
                .andExpect(jsonPath("$.siteName").value("Analog Horror Index"))
                .andExpect(jsonPath("$.tagline").value("Dead air."));
    }

    @Test
    void accentMustBeAColor() throws Exception {
        mvc.perform(put("/api/settings").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("siteName", "X", "tagline", "", "accent", "yellow"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Accent must be a color like #ffcc00, or empty."));
    }

    @Test
    void ownerPicksASkinAndThePageArrivesWearingIt() throws Exception {
        mvc.perform(get("/")).andExpect(content().string(containsString("<html lang=\"en\" data-skin=\"broadcast\">")));
        saveSettings(Map.of("siteName", "Index", "tagline", "", "accent", "", "skin", "halcyon"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skin").value("halcyon"));
        mvc.perform(get("/api/settings")).andExpect(jsonPath("$.skin").value("halcyon"));
        for (String page : new String[]{"/", "/index.html"}) {
            mvc.perform(get(page)).andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                    .andExpect(content().string(containsString("<html lang=\"en\" data-skin=\"halcyon\">")));
        }
    }

    @Test
    void savingWithoutASkinKeepsTheCurrentOne() throws Exception {
        saveSettings(Map.of("siteName", "Index", "skin", "halcyon")).andExpect(status().isOk());
        saveSettings(Map.of("siteName", "Renamed", "tagline", "", "accent", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.siteName").value("Renamed"))
                .andExpect(jsonPath("$.skin").value("halcyon"));
    }

    @Test
    void skinMustBeOneTheSiteHas() throws Exception {
        for (String bad : new String[]{"neon", "", "halcyon\" onload=\"x"}) {
            saveSettings(Map.of("siteName", "Index", "skin", bad))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Skin must be broadcast or halcyon."));
        }
    }

    @Test
    void settingsSavedBeforeSkinsExistedReadAsBroadcast() throws Exception {
        saveSettings(Map.of("siteName", "Old index")).andExpect(status().isOk());
        sql.update("update settings set skin = null");  // what an upgraded database holds
        mvc.perform(get("/api/settings"))
                .andExpect(jsonPath("$.siteName").value("Old index"))
                .andExpect(jsonPath("$.skin").value("broadcast"));
    }

    private ResultActions saveSettings(Map<String, ?> fields) throws Exception {
        return mvc.perform(put("/api/settings").with(owner()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body(fields)));
    }
}
