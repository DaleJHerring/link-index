package io.github.dalejherring.linkindex.security;

import io.github.dalejherring.linkindex.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Owner sign-in: visitors can only suggest links and count clicks; everything else needs the owner. */
class SecurityTest extends ApiTestSupport {

    private static final String VIDEO = "https://youtu.be/3c66w6fVqOI";

    @Test
    void aVisitorSuggestionAlwaysArrivesPendingAndUnfeatured() throws Exception {
        mvc.perform(post("/api/links").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("url", VIDEO, "title", "Contingency", "status", "approved", "featured", true))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("pending"))
                .andExpect(jsonPath("$.featured").value(false));
        mvc.perform(get("/api/links")).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void visitorsCannotSeeTheReviewQueue() throws Exception {
        mvc.perform(get("/api/links").param("status", "pending"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Sign in as the owner to do that."));
        mvc.perform(get("/api/links").param("status", "rejected"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/links").param("status", "approved"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/links").with(owner()).param("status", "pending"))
                .andExpect(status().isOk());
    }

    @Test
    void visitorsCannotChangeLinksCollectionsOrSettings() throws Exception {
        String id = addLink(VIDEO, "Contingency").get("id").asText();
        String colId = addCollection("Tapes").get("id").asText();
        String json = body(Map.of("title", "Hacked", "name", "Hacked", "siteName", "Hacked"));

        mvc.perform(patch("/api/links/" + id).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/links/" + id).with(csrf()))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/collections").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/collections/" + colId).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/collections/" + colId).with(csrf()))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/settings").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isUnauthorized());

        assertThat(links.findById(id)).get().extracting("title").isEqualTo("Contingency");
        assertThat(collections.count()).isEqualTo(1);
    }

    @Test
    void visitorsCanCountClicks() throws Exception {
        String id = addLink(VIDEO, "Contingency").get("id").asText();
        mvc.perform(post("/api/links/" + id + "/click").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clicks").value(1));
    }

    @Test
    void writesWithoutTheCsrfHeaderAreRefused() throws Exception {
        mvc.perform(post("/api/links").contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("url", VIDEO, "title", "No token"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("forbidden"));
        mvc.perform(put("/api/settings").with(owner()).contentType(MediaType.APPLICATION_JSON)
                        .content(body(Map.of("siteName", "No token"))))
                .andExpect(status().isForbidden());
        assertThat(links.count()).isZero();
    }

    @Test
    void theOwnerSignsInChangesALinkAndSignsOut() throws Exception {
        String id = addLink(VIDEO, "Contingency").get("id").asText();

        mvc.perform(get("/api/auth/me"))
                .andExpect(jsonPath("$.owner").value(false))
                .andExpect(jsonPath("$.username").isEmpty());

        MvcResult login = mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", "owner").param("password", "test-secret"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.owner").value(true))
                .andExpect(jsonPath("$.username").value("owner"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(jsonPath("$.owner").value(true));
        mvc.perform(patch("/api/links/" + id).session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(body(Map.of("featured", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.featured").value(true));

        mvc.perform(post("/api/auth/logout").session(session).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(jsonPath("$.owner").value(false));
    }

    @Test
    void aWrongPasswordIsRefused() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", "owner").param("password", "guess"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Wrong username or password."));
        mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", "admin").param("password", "test-secret"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void fiveWrongPasswordsPauseSignInFromThatAddress() throws Exception {
        RequestPostProcessor guesser = from("203.0.113.77");
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").with(csrf()).with(guesser)
                            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                            .param("username", "owner").param("password", "guess-" + i))
                    .andExpect(status().isUnauthorized());
        }
        // even the right password waits now
        mvc.perform(post("/api/auth/login").with(csrf()).with(guesser)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", "owner").param("password", "test-secret"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", matchesPattern("8[89]\\d|900")))
                .andExpect(jsonPath("$.error").value("too_many_requests"))
                .andExpect(jsonPath("$.message").value("Too many wrong passwords. Try again in 15 minutes."));
        // the owner, somewhere else, is not locked out
        mvc.perform(post("/api/auth/login").with(csrf()).with(from("198.51.100.20"))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", "owner").param("password", "test-secret"))
                .andExpect(status().isOk());
    }

    private static RequestPostProcessor from(String address) {
        return request -> {
            request.setRemoteAddr(address);
            return request;
        };
    }

    @Test
    void signingInNeedsTheCsrfHeaderToo() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", "owner").param("password", "test-secret"))
                .andExpect(status().isForbidden());
    }

    @Test
    void theFrontEndIsPublic() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/app.js")).andExpect(status().isOk());
    }
}
