package io.github.dalejherring.linkindex.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "linkindex.cloudfront=true",
        "spring.datasource.url=jdbc:h2:mem:linkindex-cloudfront;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
class CloudFrontFilterTest {

    @Autowired MockMvc mvc;

    @Test
    void readsTheAddressAndDropsThePort() {
        assertThat(CloudFrontFilter.addressOf("198.51.100.10:46532")).isEqualTo("198.51.100.10");
        assertThat(CloudFrontFilter.addressOf("2001:db8::7:46532")).isEqualTo("2001:db8::7");
        assertThat(CloudFrontFilter.addressOf(null)).isNull();
        assertThat(CloudFrontFilter.addressOf("nonsense")).isNull();
    }

    @Test
    void theSignInLimitCountsEachVisitorNotCloudFront() throws Exception {
        for (int i = 0; i < 5; i++) mvc.perform(wrongPassword("198.51.100.10:" + (40000 + i))).andExpect(status().isUnauthorized());
        mvc.perform(wrongPassword("198.51.100.10:50000")).andExpect(status().isTooManyRequests());
        mvc.perform(wrongPassword("203.0.113.5:50000")).andExpect(status().isUnauthorized());
    }

    @Test
    void visitorsCountAsBeingOnHttps() throws Exception {
        mvc.perform(get("/api/health").header(CloudFrontFilter.VIEWER, "198.51.100.10:46532"))
                .andExpect(status().isOk())
                .andExpect(cookie().secure("XSRF-TOKEN", true))
                .andExpect(header().exists("Strict-Transport-Security"));
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Strict-Transport-Security"));
    }

    private static MockHttpServletRequestBuilder wrongPassword(String viewer) {
        return post("/api/auth/login").with(csrf()).header(CloudFrontFilter.VIEWER, viewer)
                .param("username", "owner").param("password", "nope");
    }
}
