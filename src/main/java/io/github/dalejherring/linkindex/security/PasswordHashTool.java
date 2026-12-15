package io.github.dalejherring.linkindex.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * java -jar link-index.jar --hash-password
 * <p>
 * Asks for the owner password twice and prints its BCrypt hash, to put in LINKINDEX_OWNER_PASSWORD_HASH,
 * so the real password never sits in the server's settings. Runs without starting the app.
 */
public final class PasswordHashTool {

    public static final String FLAG = "--hash-password";
    static final int MIN_LENGTH = 12;

    private PasswordHashTool() {
    }

    public static void run(PrintStream out) throws IOException {
        Console console = System.console();
        char[] first;
        char[] second;
        if (console != null) {
            first = console.readPassword("Owner password: ");
            second = console.readPassword("Same password again: ");
        } else {
            BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
            out.println("Type the owner password, press Enter, then type it again:");
            first = nz(in.readLine()).toCharArray();
            second = nz(in.readLine()).toCharArray();
        }
        try {
            out.println(hashOrProblem(first, second));
        } finally {
            Arrays.fill(first, '\0');
            Arrays.fill(second, '\0');
        }
    }

    /** The line to print: the {bcrypt} hash, or what's wrong with the password. */
    static String hashOrProblem(char[] first, char[] second) {
        if (first == null || second == null || !Arrays.equals(first, second)) {
            return "The two passwords don't match. Nothing was hashed.";
        }
        if (first.length < MIN_LENGTH) {
            return "Use at least " + MIN_LENGTH + " characters. Nothing was hashed.";
        }
        String hash = "{bcrypt}" + new BCryptPasswordEncoder().encode(new String(first));
        return "LINKINDEX_OWNER_PASSWORD_HASH=" + hash;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
