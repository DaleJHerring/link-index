package io.github.dalejherring.linkindex.video;

import io.github.dalejherring.linkindex.link.VideoUrl;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * GET /api/video-info?url=... fills in the add and suggest forms.
 * Answers {"found": true, "title", "author", "provider", "videoId"} or {"found": false};
 * an address that isn't a valid https link answers 400.
 */
@RestController
public class VideoInfoController {

    private final OEmbedClient oembed;

    public VideoInfoController(OEmbedClient oembed) {
        this.oembed = oembed;
    }

    @GetMapping("/api/video-info")
    public Map<String, Object> info(@RequestParam String url) {
        VideoUrl video = VideoUrl.parse(url);
        Map<String, Object> body = new LinkedHashMap<>();
        oembed.lookup(video).ifPresentOrElse(info -> {
            body.put("found", true);
            body.put("title", info.title());
            body.put("author", info.author());
            body.put("provider", video.provider());
            body.put("videoId", video.videoId());
        }, () -> body.put("found", false));
        return body;
    }
}
