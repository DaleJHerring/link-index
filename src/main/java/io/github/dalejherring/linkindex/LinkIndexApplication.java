package io.github.dalejherring.linkindex;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Link Index: a curated directory of video links.
 * Serves the REST API under /api and the web front-end from /static.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class LinkIndexApplication {

    public static void main(String[] args) {
        SpringApplication.run(LinkIndexApplication.class, args);
    }
}
