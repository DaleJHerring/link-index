package io.github.dalejherring.linkindex.video;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.net.URI;
import java.time.Duration;

/**
 * Where to look up a video's title and channel. YouTube and Vimeo both answer oEmbed requests
 * without an API key. Turn lookups off with linkindex.oembed.enabled=false.
 */
@ConfigurationProperties("linkindex.oembed")
public record OEmbedProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("https://www.youtube.com/oembed") URI youtubeUrl,
        @DefaultValue("https://vimeo.com/api/oembed.json") URI vimeoUrl,
        @DefaultValue("4s") Duration timeout
) {
}
