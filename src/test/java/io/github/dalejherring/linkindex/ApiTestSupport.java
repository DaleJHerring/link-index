package io.github.dalejherring.linkindex;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.dalejherring.linkindex.collection.CollectionRepository;
import io.github.dalejherring.linkindex.link.LinkRepository;
import io.github.dalejherring.linkindex.settings.SettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Shared setup for API tests: an empty database before each test and helpers to act as the owner. */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class ApiTestSupport {

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected LinkRepository links;
    @Autowired protected CollectionRepository collections;
    @Autowired protected SettingsRepository settings;

    @BeforeEach
    void emptyDatabase() {
        links.deleteAll();
        collections.deleteAll();
        settings.deleteAll();
    }

    /** Signed in as the owner. */
    protected static RequestPostProcessor owner() {
        return user("owner").roles("OWNER");
    }

    protected String body(Object value) throws Exception {
        return json.writeValueAsString(value);
    }

    protected JsonNode read(String content) throws Exception {
        return json.readTree(content);
    }

    /** Adds an approved link as the owner and returns its JSON. */
    protected JsonNode addLink(Map<String, ?> fields) throws Exception {
        String res = mvc.perform(post("/api/links").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(fields)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return read(res);
    }

    protected JsonNode addLink(String url, String title) throws Exception {
        return addLink(Map.of("url", url, "title", title));
    }

    protected void setClicks(String id, int clicks) throws Exception {
        links.findById(id).ifPresent(l -> {
            l.setClicks(clicks);
            links.save(l);
        });
    }

    protected JsonNode patchAsOwner(String id, Map<String, ?> fields) throws Exception {
        String res = mvc.perform(patch("/api/links/" + id).with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(fields)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return read(res);
    }

    protected JsonNode addCollection(String name) throws Exception {
        String res = mvc.perform(post("/api/collections").with(owner()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("name", name))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return read(res);
    }
}
