package io.github.dalejherring.linkindex.video;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.dalejherring.linkindex.link.Provider;
import io.github.dalejherring.linkindex.link.VideoUrl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Looks up a YouTube or Vimeo video's title and channel through oEmbed.
 * A failed lookup (video private or deleted, site down, timeout) returns empty and never breaks a save.
 */
@Component
public class OEmbedClient {

    private static final Logger log = LoggerFactory.getLogger(OEmbedClient.class);
    private static final int CACHE_SIZE = 500;

    @JsonIgnoreProperties(ignoreUnknown = true)
    record OEmbedResponse(String title,
                          @JsonProperty("author_name") String authorName,
                          @JsonProperty("author_url") String authorUrl) {
    }

    private final OEmbedProperties props;
    private final RestClient http;
    /** Recent answers, so typing the same address twice asks YouTube once. Oldest entries drop first. */
    private final Map<String, VideoInfo> cache = Collections.synchronizedMap(new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, VideoInfo> eldest) {
            return size() > CACHE_SIZE;
        }
    });

    @Autowired
    public OEmbedClient(RestClient.Builder builder, OEmbedProperties props) {
        this(builder.requestFactory(timeouts(props)).build(), props);
    }

    /** For tests: bring your own RestClient (e.g. one bound to MockRestServiceServer). */
    OEmbedClient(RestClient http, OEmbedProperties props) {
        this.http = http;
        this.props = props;
    }

    private static SimpleClientHttpRequestFactory timeouts(OEmbedProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.timeout());
        factory.setReadTimeout(props.timeout());
        return factory;
    }

    public Optional<VideoInfo> lookup(VideoUrl video) {
        if (!props.enabled() || video.provider() == Provider.OTHER) return Optional.empty();
        VideoInfo cached = cache.get(video.key());
        if (cached != null) return Optional.of(cached);
        URI endpoint = video.provider() == Provider.YOUTUBE ? props.youtubeUrl() : props.vimeoUrl();
        // a URI variable is encoded strictly, so the video address's own ?, = and & can't leak out
        URI uri = UriComponentsBuilder.fromUri(endpoint)
                .queryParam("format", "json")
                .queryParam("url", "{url}")
                .encode()
                .buildAndExpand(video.url())
                .toUri();
        try {
            OEmbedResponse r = http.get().uri(uri).accept(MediaType.APPLICATION_JSON)
                    .retrieve().body(OEmbedResponse.class);
            if (r == null || r.title() == null || r.title().isBlank()) return Optional.empty();
            VideoInfo info = new VideoInfo(r.title().trim(), r.authorName() == null ? "" : r.authorName().trim(),
                    r.authorUrl() == null ? "" : r.authorUrl());
            cache.put(video.key(), info);
            return Optional.of(info);
        } catch (RuntimeException e) {
            log.debug("oEmbed lookup failed for {}: {}", video.url(), e.toString());
            return Optional.empty();
        }
    }
}
