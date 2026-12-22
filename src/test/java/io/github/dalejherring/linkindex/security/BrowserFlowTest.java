package io.github.dalejherring.linkindex.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The same steps a browser takes, over real HTTP on a random port: cookies are kept between calls
 * and the XSRF-TOKEN cookie is copied into the X-XSRF-TOKEN header, exactly as app.js does.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:linkindex-browser;DB_CLOSE_DELAY=-1"
})
class BrowserFlowTest {

    @LocalServerPort int port;
    @Autowired ObjectMapper json;

    private CookieManager cookies;
    private HttpClient http;

    @BeforeEach
    void newBrowser() {
        cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        http = HttpClient.newBuilder().cookieHandler(cookies).proxy(HttpClient.Builder.NO_PROXY).build();
    }

    @Test
    void theCsrfCookieIsReadableByScriptAndRequiredOnWrites() throws Exception {
        HttpResponse<String> first = send("GET", "/api/health", null, null);
        assertThat(first.statusCode()).isEqualTo(200);
        assertThat(first.headers().allValues("Set-Cookie"))
                .anySatisfy(c -> assertThat(c).startsWith("XSRF-TOKEN=").doesNotContainIgnoringCase("HttpOnly"));

        String suggestion = "{\"url\":\"https://youtu.be/3c66w6fVqOI\",\"title\":\"Contingency\",\"status\":\"approved\"}";
        HttpResponse<String> noHeader = sendRaw("POST", "/api/links", suggestion, "application/json", false);
        assertThat(noHeader.statusCode()).isEqualTo(403);

        HttpResponse<String> withHeader = send("POST", "/api/links", suggestion, "application/json");
        assertThat(withHeader.statusCode()).isEqualTo(201);
        assertThat(json.readTree(withHeader.body()).get("status").asText()).isEqualTo("pending");
    }

    @Test
    void theOwnerSignsInReviewsTheQueueAndSignsOut() throws Exception {
        send("GET", "/api/health", null, null);
        assertThat(send("GET", "/api/links?status=pending", null, null).statusCode()).isEqualTo(401);

        HttpResponse<String> wrong = send("POST", "/api/auth/login", "username=owner&password=nope",
                "application/x-www-form-urlencoded");
        assertThat(wrong.statusCode()).isEqualTo(401);

        HttpResponse<String> login = send("POST", "/api/auth/login", "username=owner&password=test-secret",
                "application/x-www-form-urlencoded");
        assertThat(login.statusCode()).isEqualTo(200);
        assertThat(login.headers().allValues("Set-Cookie"))
                .anySatisfy(c -> assertThat(c).startsWith("JSESSIONID=").containsIgnoringCase("HttpOnly"));
        JsonNode me = json.readTree(send("GET", "/api/auth/me", null, null).body());
        assertThat(me.get("owner").asBoolean()).isTrue();

        assertThat(send("GET", "/api/links?status=pending", null, null).statusCode()).isEqualTo(200);
        HttpResponse<String> added = send("POST", "/api/links",
                "{\"url\":\"https://youtu.be/vyDvpwpRPM4\",\"title\":\"Animals\"}", "application/json");
        assertThat(added.statusCode()).isEqualTo(201);
        assertThat(json.readTree(added.body()).get("status").asText()).isEqualTo("approved");

        assertThat(send("POST", "/api/auth/logout", null, null).statusCode()).isEqualTo(204);
        assertThat(send("GET", "/api/links?status=pending", null, null).statusCode()).isEqualTo(401);
    }

    private HttpResponse<String> send(String method, String path, String body, String type) throws Exception {
        return sendRaw(method, path, body, type, true);
    }

    private HttpResponse<String> sendRaw(String method, String path, String body, String type, boolean csrfHeader)
            throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Accept", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (type != null) b.header("Content-Type", type);
        if (csrfHeader && !method.equals("GET")) {
            cookies.getCookieStore().getCookies().stream()
                    .filter(c -> c.getName().equals("XSRF-TOKEN"))
                    .map(HttpCookie::getValue)
                    .findFirst()
                    .ifPresent(token -> b.header("X-XSRF-TOKEN", token));
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }
}
