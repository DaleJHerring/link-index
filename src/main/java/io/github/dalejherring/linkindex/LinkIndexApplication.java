package io.github.dalejherring.linkindex;

import io.github.dalejherring.linkindex.security.PasswordHashTool;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Link Index: a curated directory of video links.
 * Serves the REST API under /api and the web front-end from /static.
 * {@code java -jar link-index.jar --hash-password} prints a BCrypt hash for the owner password instead.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class LinkIndexApplication {

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && PasswordHashTool.FLAG.equals(args[0])) {
            PasswordHashTool.run(System.out);
            return;
        }
        SpringApplication.run(LinkIndexApplication.class, args);
    }
}
